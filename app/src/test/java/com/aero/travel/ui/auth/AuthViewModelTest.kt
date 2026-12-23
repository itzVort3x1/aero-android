package com.aero.travel.ui.auth

import android.content.Context
import android.content.ContextWrapper
import com.aero.travel.data.auth.GoogleCredentialResult
import com.aero.travel.data.auth.GoogleIdTokenClient
import com.aero.travel.domain.auth.AeroUser
import com.aero.travel.domain.auth.AuthProvider
import com.aero.travel.domain.auth.AuthRepository
import com.aero.travel.domain.auth.AuthResult
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.auth.AuthSignInRequest
import com.aero.travel.domain.auth.PassportTripSummary
import com.aero.travel.domain.auth.ServerAvailability
import com.aero.travel.domain.media.AvatarImageLoader
import com.aero.travel.domain.preferences.AeroToggleKey
import com.aero.travel.domain.preferences.FixedOfflineCacheStatsProvider
import com.aero.travel.domain.preferences.InMemoryUserPreferencesRepository
import com.aero.travel.domain.preferences.TravelCurrency
import com.aero.travel.domain.preferences.TravelUnits
import com.aero.travel.domain.trips.InMemoryTripRepository
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.ui.navigation.AeroRoute
import com.aero.travel.ui.theme.AeroThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dummyContext: Context = ContextWrapper(null)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeAuthRepository(
        private val restoredSession: AuthSession? = null,
        private val exchangeDelayMs: Long = 0L,
        private val signInResult: AuthResult = AuthResult.Success(SAMPLE_SESSION),
        private val tripsResult: Result<Int> = Result.success(2)
    ) : AuthRepository {
        private val _session = MutableStateFlow<AuthSession?>(null)
        override val session: StateFlow<AuthSession?> = _session
        private val _sessionExpiredEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
        override val sessionExpiredEvents: SharedFlow<String> = _sessionExpiredEvents
        var signOutCount = 0
        var lastGoogleRequest: AuthSignInRequest.GoogleIdToken? = null

        override suspend fun restoreSession(): AuthSession? {
            _session.value = restoredSession
            return restoredSession
        }

        override suspend fun signIn(request: AuthSignInRequest): AuthResult {
            if (request is AuthSignInRequest.GoogleIdToken && exchangeDelayMs > 0L) {
                delay(exchangeDelayMs)
            }
            if (request is AuthSignInRequest.GoogleIdToken) {
                lastGoogleRequest = request
            }
            if (request is AuthSignInRequest.GuestDemo) {
                return AuthResult.Success(
                    AuthSession(
                        user = AeroUser("guest", "Kyoto Explorer", "demo@aero.app"),
                        provider = AuthProvider.GUEST_DEMO,
                        isGuestDemo = true
                    )
                )
            }
            if (signInResult is AuthResult.Success) {
                _session.value = signInResult.session
            }
            return signInResult
        }

        override suspend fun verifyAuthenticatedTrips(): Result<Int> = tripsResult

        override suspend fun fetchPassportTripSummary(): Result<PassportTripSummary> =
            tripsResult.map { count -> PassportTripSummary(tripCount = count, cityCount = count * 2) }

        override suspend fun handleUnauthorized() {
            _session.value = null
            _sessionExpiredEvents.tryEmit("Session expired.")
        }

        override suspend fun signOut() {
            signOutCount++
            _session.value = null
        }
    }

    private class FakeGoogleClient(
        private val result: GoogleCredentialResult = GoogleCredentialResult.Success("google-token-123")
    ) : GoogleIdTokenClient {
        var clearCount = 0

        override suspend fun requestGoogleIdToken(activityContext: Context): GoogleCredentialResult = result

        override suspend fun clearCredentialState() {
            clearCount++
        }
    }

    @Test
    fun init_restoresPersistedSessionStraightToProfile() = runTest(testDispatcher) {
        val viewModel = AuthViewModel(
            authRepository = FakeAuthRepository(restoredSession = SAMPLE_SESSION),
            googleIdTokenClient = FakeGoogleClient()
        )

        runCurrent()
        assertEquals(AeroRoute.Profile(SAMPLE_SESSION), viewModel.uiState.value.route)
        assertEquals(AeroThemeMode.SYSTEM, viewModel.uiState.value.themeMode)
    }

    @Test
    fun sessionExpiredEvent_routesBackToLoginWithMessage() = runTest(testDispatcher) {
        val repo = FakeAuthRepository(restoredSession = SAMPLE_SESSION)
        val viewModel = AuthViewModel(repo, FakeGoogleClient())

        runCurrent()
        assertEquals(AeroRoute.Profile(SAMPLE_SESSION), viewModel.uiState.value.route)

        repo.handleUnauthorized()
        runCurrent()

        assertEquals(AeroRoute.Login, viewModel.uiState.value.route)
        assertEquals("Session expired.", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun continueWithGoogle_showsHandoffDuringBackendExchangeThenOpensProfile() = runTest(testDispatcher) {
        val viewModel = AuthViewModel(
            authRepository = FakeAuthRepository(exchangeDelayMs = 400L),
            googleIdTokenClient = FakeGoogleClient()
        )

        runCurrent()
        viewModel.onContinueWithGoogle(dummyContext)
        runCurrent()

        assertEquals(AeroRoute.AuthHandoff, viewModel.uiState.value.route)
        assertTrue(viewModel.uiState.value.isSubmittingGoogle)

        // Duplicate tap ignored while submitting
        viewModel.onContinueWithGoogle(dummyContext)
        advanceTimeBy(399L)
        runCurrent()
        assertEquals(AeroRoute.AuthHandoff, viewModel.uiState.value.route)

        advanceTimeBy(1L)
        runCurrent()
        assertFalse(viewModel.uiState.value.isSubmittingGoogle)
        assertEquals(AeroRoute.Profile(SAMPLE_SESSION), viewModel.uiState.value.route)
    }

    @Test
    fun continueWithGoogle_surfacesDiagnosticReasonWhenCancelledOrAborted() = runTest(testDispatcher) {
        val viewModel = AuthViewModel(
            authRepository = FakeAuthRepository(),
            googleIdTokenClient = FakeGoogleClient(
                GoogleCredentialResult.Cancelled("Google sign-in didn't complete.")
            )
        )

        runCurrent()
        viewModel.onContinueWithGoogle(dummyContext)
        runCurrent()

        assertEquals(AeroRoute.Login, viewModel.uiState.value.route)
        assertFalse(viewModel.uiState.value.isSubmittingGoogle)
        assertEquals("Google sign-in didn't complete.", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun continueWithGoogle_surfacesBackendErrorsAndDismisses() = runTest(testDispatcher) {
        val viewModel = AuthViewModel(
            authRepository = FakeAuthRepository(signInResult = AuthResult.Failure("Backend offline")),
            googleIdTokenClient = FakeGoogleClient()
        )

        runCurrent()
        viewModel.onContinueWithGoogle(dummyContext)
        runCurrent()

        assertEquals(AeroRoute.Login, viewModel.uiState.value.route)
        assertEquals("Backend offline", viewModel.uiState.value.errorMessage)

        viewModel.onDismissError()
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun verifyProtectedApi_updatesVerificationStatusBanner() = runTest(testDispatcher) {
        val viewModel = AuthViewModel(
            authRepository = FakeAuthRepository(
                restoredSession = SAMPLE_SESSION,
                tripsResult = Result.success(3)
            ),
            googleIdTokenClient = FakeGoogleClient()
        )

        runCurrent()
        viewModel.onVerifyProtectedApi()
        runCurrent()

        assertFalse(viewModel.uiState.value.isVerifyingApi)
        assertEquals(true, viewModel.uiState.value.apiVerificationSucceeded)
        assertEquals("GET /api/trips 200 OK • 3 trip(s) returned", viewModel.uiState.value.apiVerificationStatus)
    }

    @Test
    fun exploreKyotoDemoAndSignOut_clearsSessionAndCredentialState() = runTest(testDispatcher) {
        val repo = FakeAuthRepository()
        val googleClient = FakeGoogleClient()
        val viewModel = AuthViewModel(repo, googleClient)

        runCurrent()
        viewModel.onExploreKyotoDemo()
        runCurrent()
        assertEquals(AeroRoute.KyotoDemoPreview(), viewModel.uiState.value.route)

        viewModel.onReturnToLogin()
        runCurrent()
        assertEquals(AeroRoute.Login, viewModel.uiState.value.route)
        assertEquals(1, repo.signOutCount)
        assertEquals(1, googleClient.clearCount)
    }

    @Test
    fun toggleTheme_switchesBetweenLightAndDark() = runTest(testDispatcher) {
        val viewModel = AuthViewModel(FakeAuthRepository(), FakeGoogleClient())
        runCurrent()

        viewModel.onToggleTheme(currentlyDark = true)
        assertEquals(AeroThemeMode.LIGHT, viewModel.uiState.value.themeMode)

        viewModel.onToggleTheme(currentlyDark = false)
        assertEquals(AeroThemeMode.DARK, viewModel.uiState.value.themeMode)
    }

    @Test
    fun profilePreferencesAndTripsPreviewNavigation_updateAndPreserveSession() = runTest(testDispatcher) {
        val prefsRepo = InMemoryUserPreferencesRepository()
        val authRepo = FakeAuthRepository(restoredSession = SAMPLE_SESSION, tripsResult = Result.success(3))
        val viewModel = AuthViewModel(
            authRepository = authRepo,
            googleIdTokenClient = FakeGoogleClient(),
            userPreferencesRepository = prefsRepo,
            offlineCacheStatsProvider = FixedOfflineCacheStatsProvider("48.2 MB")
        )

        runCurrent()
        assertEquals("48.2 MB", viewModel.uiState.value.passportStats.cachedMbLabel)

        viewModel.onTogglePreference(AeroToggleKey.STRIP_EXIF_GPS, false)
        viewModel.onTogglePreference(AeroToggleKey.BIOMETRIC_QR_LOCK, true)
        viewModel.onSelectThemeMode(AeroThemeMode.DARK)
        viewModel.onCycleUnits()
        viewModel.onCycleCurrency()
        runCurrent()

        assertFalse(viewModel.uiState.value.preferences.stripExifGpsOnShares)
        assertTrue(viewModel.uiState.value.preferences.biometricQrPassLock)
        assertEquals(AeroThemeMode.DARK, viewModel.uiState.value.themeMode)
        assertEquals(TravelUnits.MILES, viewModel.uiState.value.preferences.units)
        assertEquals(TravelCurrency.JPY, viewModel.uiState.value.preferences.currency)

        viewModel.onVerifyProtectedApi()
        runCurrent()
        assertEquals(3, viewModel.uiState.value.passportStats.tripCount)
        assertEquals(6, viewModel.uiState.value.passportStats.cityCount)

        viewModel.onNavigateBackToTrips()
        assertEquals(AeroRoute.KyotoDemoPreview(SAMPLE_SESSION), viewModel.uiState.value.route)

        viewModel.onBackFromKyotoPreview()
        assertEquals(AeroRoute.Profile(SAMPLE_SESSION), viewModel.uiState.value.route)
        assertEquals(0, authRepo.signOutCount)
    }

    @Test
    fun googleSignIn_passesAvatarFallbackAndClearsAvatarCacheOnSignOut() = runTest(testDispatcher) {
        val repo = FakeAuthRepository()
        val googleClient = object : GoogleIdTokenClient {
            override suspend fun requestGoogleIdToken(activityContext: Context): GoogleCredentialResult =
                GoogleCredentialResult.Success(
                    idToken = "id-token-1",
                    profilePictureUrl = "https://lh3.googleusercontent.com/a/user-photo=s96-c"
                )
        }
        var clearCacheCount = 0
        val avatarLoader = object : AvatarImageLoader {
            override suspend fun loadAvatar(url: String) = null
            override suspend fun clearCache() {
                clearCacheCount++
            }
        }
        val viewModel = AuthViewModel(
            authRepository = repo,
            googleIdTokenClient = googleClient,
            avatarImageLoader = avatarLoader
        )

        runCurrent()
        viewModel.onContinueWithGoogle(dummyContext)
        runCurrent()

        assertEquals(
            "https://lh3.googleusercontent.com/a/user-photo=s96-c",
            repo.lastGoogleRequest?.fallbackAvatarUrl
        )

        viewModel.onReturnToLogin()
        runCurrent()
        assertEquals(1, clearCacheCount)
    }

    @Test
    fun tripRepositoryIntegration_routesToEmptyOrDeckBasedOnTripsAndClearsOnSignOut() = runTest(testDispatcher) {
        val emptyTripsRepo = InMemoryTripRepository()
        val authWithEmptyTrips = AuthViewModel(
            authRepository = FakeAuthRepository(restoredSession = SAMPLE_SESSION),
            googleIdTokenClient = FakeGoogleClient(),
            tripRepository = emptyTripsRepo
        )
        runCurrent()
        assertEquals(AeroRoute.EmptyTrips(SAMPLE_SESSION), authWithEmptyTrips.uiState.value.route)

        val populatedTripsRepo = InMemoryTripRepository(
            initialTrips = listOf(
                TripDetail("t-1", "Kyoto", "Kyoto, Japan", "2026-10-12", "2026-10-15")
            )
        )
        val authWithTrips = AuthViewModel(
            authRepository = FakeAuthRepository(restoredSession = SAMPLE_SESSION),
            googleIdTokenClient = FakeGoogleClient(),
            tripRepository = populatedTripsRepo
        )
        runCurrent()
        assertEquals(AeroRoute.TripsDeck(SAMPLE_SESSION), authWithTrips.uiState.value.route)
        assertEquals(1, authWithTrips.uiState.value.passportStats.tripCount)

        authWithTrips.onReturnToLogin()
        runCurrent()
        assertEquals(1, populatedTripsRepo.clearCacheCount)
        assertEquals(AeroRoute.Login, authWithTrips.uiState.value.route)
    }

    @Test
    fun continueWithGoogle_stopsWithServerUnavailableAndSkipsGoogleWhenServerIsWakingUp() = runTest(testDispatcher) {
        var googleClientInvoked = false
        var warmUpCalled = 0
        val googleClient = object : GoogleIdTokenClient {
            override suspend fun requestGoogleIdToken(activityContext: Context): GoogleCredentialResult {
                googleClientInvoked = true
                return GoogleCredentialResult.Error("Should not be called while server is unavailable")
            }
        }
        val viewModel = AuthViewModel(
            authRepository = FakeAuthRepository(),
            googleIdTokenClient = googleClient,
            serverAvailabilityChecker = {
                ServerAvailability.Unavailable("Server is not available right now (it may be waking up).")
            },
            warmUpServer = { warmUpCalled++ }
        )

        runCurrent()
        assertEquals(1, warmUpCalled)

        viewModel.onContinueWithGoogle(dummyContext)
        runCurrent()

        assertFalse(googleClientInvoked)
        assertFalse(viewModel.uiState.value.isSubmittingGoogle)
        assertEquals(AeroRoute.Login, viewModel.uiState.value.route)
        assertEquals(
            "Server is not available right now (it may be waking up).",
            viewModel.uiState.value.errorMessage
        )
    }

    companion object {
        val SAMPLE_SESSION = AuthSession(
            user = AeroUser(
                id = "8f2b0d30-2c44-4fa9-9f7e-48a8e3828200",
                displayName = "Sarah Chen",
                email = "sarah.chen@aero.app"
            ),
            provider = AuthProvider.GOOGLE,
            isGuestDemo = false,
            accessToken = "jwt.sample.token",
            expiresAtEpochMs = System.currentTimeMillis() + 600_000L
        )
    }
}
