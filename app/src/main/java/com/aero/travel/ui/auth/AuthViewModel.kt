package com.aero.travel.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aero.travel.data.auth.GoogleCredentialResult
import com.aero.travel.data.auth.GoogleIdTokenClient
import com.aero.travel.domain.auth.AuthRepository
import com.aero.travel.domain.auth.AuthResult
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.auth.AuthSignInRequest
import com.aero.travel.domain.auth.ServerAvailability
import com.aero.travel.domain.auth.ServerAvailabilityChecker
import com.aero.travel.domain.media.AvatarImageLoader
import com.aero.travel.domain.preferences.AeroToggleKey
import com.aero.travel.domain.preferences.FixedOfflineCacheStatsProvider
import com.aero.travel.domain.preferences.InMemoryUserPreferencesRepository
import com.aero.travel.domain.preferences.OfflineCacheStatsProvider
import com.aero.travel.domain.preferences.PassportStats
import com.aero.travel.domain.preferences.TravelPreferences
import com.aero.travel.domain.preferences.UserPreferencesRepository
import com.aero.travel.domain.trips.TripRepository
import com.aero.travel.domain.trips.TripSummary
import com.aero.travel.ui.navigation.AeroRoute
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Coordinates Google Credential Manager sign-in, encrypted session restoration,
 * user privacy/offline preferences, route state, and AERO backend calls.
 */
class AuthViewModel(
    private val authRepository: AuthRepository,
    private val googleIdTokenClient: GoogleIdTokenClient,
    private val userPreferencesRepository: UserPreferencesRepository = InMemoryUserPreferencesRepository(),
    private val offlineCacheStatsProvider: OfflineCacheStatsProvider = FixedOfflineCacheStatsProvider(),
    private val avatarImageLoader: AvatarImageLoader? = null,
    private val tripRepository: TripRepository? = null,
    private val serverAvailabilityChecker: ServerAvailabilityChecker = ServerAvailabilityChecker { ServerAvailability.Available },
    private val warmUpServer: suspend () -> Unit = {}
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(
            themeMode = userPreferencesRepository.preferences.value.themeMode,
            preferences = userPreferencesRepository.preferences.value,
            passportStats = PassportStats(
                cachedMbLabel = offlineCacheStatsProvider.currentCachedMbLabel()
            )
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var authJob: Job? = null

    init {
        viewModelScope.launch {
            userPreferencesRepository.preferences.collect { prefs ->
                _uiState.update {
                    it.copy(
                        preferences = prefs,
                        themeMode = prefs.themeMode
                    )
                }
            }
        }

        if (tripRepository != null) {
            viewModelScope.launch {
                tripRepository.trips.collect { tripList ->
                    val stats = statsFromTrips(tripList)
                    _uiState.update { state ->
                        val updatedRoute = when (val route = state.route) {
                            is AeroRoute.EmptyTrips ->
                                if (tripList.isNotEmpty()) AeroRoute.TripsDeck(route.session) else route
                            is AeroRoute.TripsDeck ->
                                if (tripList.isEmpty()) AeroRoute.EmptyTrips(route.session) else route
                            else -> route
                        }
                        state.copy(passportStats = stats, route = updatedRoute)
                    }
                }
            }
        }

        viewModelScope.launch {
            val restored = authRepository.restoreSession()
            if (restored == null || restored.isGuestDemo) {
                launch {
                    runCatching { warmUpServer() }
                }
            }
            if (restored != null && !restored.isGuestDemo) {
                val cachedTrips = tripRepository?.loadCachedTrips().orEmpty()
                val targetRoute = resolveInitialAuthenticatedRoute(restored, cachedTrips)
                _uiState.update { state ->
                    if (state.route is AeroRoute.Login && !state.isSubmittingGoogle) {
                        state.copy(
                            route = targetRoute,
                            passportStats = if (tripRepository != null) {
                                statsFromTrips(cachedTrips)
                            } else {
                                state.passportStats
                            }
                        )
                    } else {
                        state
                    }
                }
                if (tripRepository != null) {
                    val refreshed = tripRepository.refreshTrips().getOrNull()
                    if (refreshed != null) {
                        _uiState.update { state ->
                            val currentSession = activeSessionFrom(state.route) ?: return@update state
                            val syncedRoute = when (state.route) {
                                is AeroRoute.EmptyTrips, is AeroRoute.TripsDeck ->
                                    if (refreshed.isEmpty()) AeroRoute.EmptyTrips(currentSession) else AeroRoute.TripsDeck(currentSession)
                                else -> state.route
                            }
                            state.copy(
                                route = syncedRoute,
                                passportStats = statsFromTrips(refreshed)
                            )
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            authRepository.sessionExpiredEvents.collect { reason ->
                authJob?.cancel()
                avatarImageLoader?.clearCache()
                tripRepository?.clearLocalCache()
                _uiState.update {
                    it.copy(
                        isSubmittingGoogle = false,
                        isVerifyingApi = false,
                        apiVerificationStatus = null,
                        apiVerificationSucceeded = null,
                        passportStats = PassportStats(
                            cachedMbLabel = offlineCacheStatsProvider.currentCachedMbLabel()
                        ),
                        errorMessage = reason,
                        route = AeroRoute.Login
                    )
                }
            }
        }
    }

    fun onContinueWithGoogle(activityContext: Context) {
        if (_uiState.value.isSubmittingGoogle) return

        authJob?.cancel()
        _uiState.update {
            it.copy(
                isSubmittingGoogle = true,
                errorMessage = null
            )
        }

        authJob = viewModelScope.launch {
            when (val health = serverAvailabilityChecker.checkAvailability()) {
                is ServerAvailability.Unavailable -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingGoogle = false,
                            errorMessage = health.message,
                            route = AeroRoute.Login
                        )
                    }
                    return@launch
                }

                ServerAvailability.Available -> Unit
            }

            when (val credResult = googleIdTokenClient.requestGoogleIdToken(activityContext)) {
                is GoogleCredentialResult.Cancelled -> _uiState.update {
                    it.copy(
                        isSubmittingGoogle = false,
                        errorMessage = credResult.reason,
                        route = AeroRoute.Login
                    )
                }

                is GoogleCredentialResult.Error -> _uiState.update {
                    it.copy(
                        isSubmittingGoogle = false,
                        errorMessage = credResult.message,
                        route = AeroRoute.Login
                    )
                }

                is GoogleCredentialResult.Success -> exchangeGoogleTokenWithBackend(
                    idToken = credResult.idToken,
                    fallbackAvatarUrl = credResult.profilePictureUrl
                )
            }
        }
    }

    private suspend fun exchangeGoogleTokenWithBackend(
        idToken: String,
        fallbackAvatarUrl: String?
    ) {
        _uiState.update {
            it.copy(
                route = AeroRoute.AuthHandoff,
                errorMessage = null
            )
        }

        when (
            val result = authRepository.signIn(
                AuthSignInRequest.GoogleIdToken(
                    idToken = idToken,
                    fallbackAvatarUrl = fallbackAvatarUrl
                )
            )
        ) {
            is AuthResult.Success -> {
                val repo = tripRepository
                val initialTrips = if (repo != null) {
                    repo.refreshTrips().getOrElse { repo.loadCachedTrips() }
                } else {
                    emptyList()
                }
                val destination = resolveInitialAuthenticatedRoute(result.session, initialTrips)
                _uiState.update {
                    it.copy(
                        isSubmittingGoogle = false,
                        errorMessage = null,
                        apiVerificationStatus = null,
                        apiVerificationSucceeded = null,
                        passportStats = if (repo != null) {
                            statsFromTrips(initialTrips)
                        } else {
                            PassportStats(cachedMbLabel = offlineCacheStatsProvider.currentCachedMbLabel())
                        },
                        route = destination
                    )
                }
            }

            AuthResult.Cancelled -> _uiState.update {
                it.copy(
                    isSubmittingGoogle = false,
                    errorMessage = null,
                    route = AeroRoute.Login
                )
            }

            is AuthResult.Failure -> _uiState.update {
                it.copy(
                    isSubmittingGoogle = false,
                    errorMessage = result.message,
                    route = AeroRoute.Login
                )
            }
        }
    }

    fun onVerifyProtectedApi() {
        if (_uiState.value.isVerifyingApi) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isVerifyingApi = true,
                    apiVerificationStatus = null,
                    apiVerificationSucceeded = null
                )
            }
            val cachedLabel = offlineCacheStatsProvider.currentCachedMbLabel()
            val result = authRepository.fetchPassportTripSummary()
            result.fold(
                onSuccess = { summary ->
                    _uiState.update {
                        it.copy(
                            isVerifyingApi = false,
                            apiVerificationSucceeded = true,
                            apiVerificationStatus = "GET /api/trips 200 OK • ${summary.tripCount} trip(s) returned",
                            passportStats = PassportStats(
                                tripCount = summary.tripCount,
                                cityCount = summary.cityCount,
                                cachedMbLabel = cachedLabel
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isVerifyingApi = false,
                            apiVerificationSucceeded = false,
                            apiVerificationStatus = err.message ?: "Failed to verify protected endpoint",
                            passportStats = it.passportStats.copy(cachedMbLabel = cachedLabel)
                        )
                    }
                }
            )
        }
    }

    fun onDismissApiStatus() {
        _uiState.update {
            it.copy(
                apiVerificationStatus = null,
                apiVerificationSucceeded = null
            )
        }
    }

    fun openProfile() {
        val session = activeSessionFrom(_uiState.value.route) ?: return
        _uiState.update { it.copy(route = AeroRoute.Profile(session)) }
    }

    fun openAddTripByoAi() {
        val session = activeSessionFrom(_uiState.value.route) ?: return
        _uiState.update { it.copy(route = AeroRoute.AddTripByoAi(session)) }
    }

    fun openTripDetail(tripId: String, workspaceTab: AeroWorkspaceTab = AeroWorkspaceTab.PLAN) {
        val session = activeSessionFrom(_uiState.value.route) ?: return
        _uiState.update { it.copy(route = AeroRoute.TripDetail(session, tripId, workspaceTab)) }
    }

    fun switchTripWorkspaceTab(tab: AeroWorkspaceTab, tripId: String?) {
        val session = activeSessionFrom(_uiState.value.route) ?: return
        if (tab == AeroWorkspaceTab.TRIPS) {
            navigateToTripsHome()
            return
        }
        val currentRouteTripId = (_uiState.value.route as? AeroRoute.TripDetail)?.tripId
        val targetTripId = tripId ?: currentRouteTripId ?: tripRepository?.trips?.value?.firstOrNull()?.id
        if (targetTripId != null) {
            _uiState.update { it.copy(route = AeroRoute.TripDetail(session, targetTripId, tab)) }
        } else {
            navigateToTripsHome()
        }
    }

    fun navigateToTripsHome() {
        val session = activeSessionFrom(_uiState.value.route) ?: return
        val hasTrips = tripRepository?.trips?.value?.isNotEmpty() == true
        val target = if (hasTrips) AeroRoute.TripsDeck(session) else AeroRoute.EmptyTrips(session)
        _uiState.update { it.copy(route = target) }
    }

    fun onNavigateBackToTrips() {
        val session = (uiState.value.route as? AeroRoute.Profile)?.session ?: return
        if (tripRepository != null) {
            navigateToTripsHome()
        } else {
            _uiState.update {
                it.copy(route = AeroRoute.KyotoDemoPreview(returnToProfileSession = session))
            }
        }
    }

    fun onBackFromKyotoPreview() {
        val previewRoute = _uiState.value.route as? AeroRoute.KyotoDemoPreview ?: return
        val returnSession = previewRoute.returnToProfileSession
        if (returnSession != null) {
            _uiState.update { it.copy(route = AeroRoute.Profile(returnSession)) }
        } else {
            onReturnToLogin()
        }
    }

    fun onExploreKyotoDemo() {
        if (_uiState.value.isSubmittingGoogle) return

        authJob?.cancel()
        viewModelScope.launch {
            when (val result = authRepository.signIn(AuthSignInRequest.GuestDemo)) {
                is AuthResult.Success -> _uiState.update {
                    it.copy(
                        isSubmittingGoogle = false,
                        errorMessage = null,
                        route = AeroRoute.KyotoDemoPreview(returnToProfileSession = null)
                    )
                }

                AuthResult.Cancelled -> Unit

                is AuthResult.Failure -> _uiState.update {
                    it.copy(
                        isSubmittingGoogle = false,
                        errorMessage = result.message,
                        route = AeroRoute.Login
                    )
                }
            }
        }
    }

    fun onReturnToLogin() {
        authJob?.cancel()
        viewModelScope.launch {
            authRepository.signOut()
            googleIdTokenClient.clearCredentialState()
            avatarImageLoader?.clearCache()
            tripRepository?.clearLocalCache()
        }
        _uiState.update {
            it.copy(
                isSubmittingGoogle = false,
                isVerifyingApi = false,
                errorMessage = null,
                apiVerificationStatus = null,
                apiVerificationSucceeded = null,
                passportStats = PassportStats(
                    cachedMbLabel = offlineCacheStatsProvider.currentCachedMbLabel()
                ),
                route = AeroRoute.Login
            )
        }
    }

    fun onDismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun onToggleTheme(currentlyDark: Boolean) {
        val nextMode = if (currentlyDark) AeroThemeMode.LIGHT else AeroThemeMode.DARK
        onSelectThemeMode(nextMode)
    }

    fun onSelectThemeMode(mode: AeroThemeMode) {
        updatePreferences { it.copy(themeMode = mode) }
    }

    fun onTogglePreference(key: AeroToggleKey, enabled: Boolean) {
        updatePreferences { it.withToggle(key, enabled) }
    }

    fun onCycleUnits() {
        updatePreferences { it.copy(units = it.units.next()) }
    }

    fun onCycleCurrency() {
        updatePreferences { it.copy(currency = it.currency.next()) }
    }

    private fun updatePreferences(transform: (TravelPreferences) -> TravelPreferences) {
        userPreferencesRepository.update(transform)
        val latest = userPreferencesRepository.preferences.value
        _uiState.update {
            it.copy(
                preferences = latest,
                themeMode = latest.themeMode
            )
        }
    }

    private fun resolveInitialAuthenticatedRoute(
        session: AuthSession,
        trips: List<TripSummary>
    ): AeroRoute {
        if (tripRepository == null) return AeroRoute.Profile(session)
        return if (trips.isNotEmpty()) AeroRoute.TripsDeck(session) else AeroRoute.EmptyTrips(session)
    }

    private fun activeSessionFrom(route: AeroRoute): AuthSession? = when (route) {
        is AeroRoute.EmptyTrips -> route.session
        is AeroRoute.TripsDeck -> route.session
        is AeroRoute.AddTripByoAi -> route.session
        is AeroRoute.TripDetail -> route.session
        is AeroRoute.Profile -> route.session
        is AeroRoute.KyotoDemoPreview -> route.returnToProfileSession
        AeroRoute.Login, AeroRoute.AuthHandoff -> authRepository.session.value
    }

    private fun statsFromTrips(trips: List<TripSummary>): PassportStats {
        val distinctCities = trips
            .map { it.destination.trim().lowercase(Locale.US) }
            .filter { it.isNotBlank() }
            .distinct()
            .count()
        return PassportStats(
            tripCount = trips.size,
            cityCount = distinctCities,
            cachedMbLabel = offlineCacheStatsProvider.currentCachedMbLabel()
        )
    }

    companion object {
        fun provideFactory(
            authRepository: AuthRepository,
            googleIdTokenClient: GoogleIdTokenClient,
            userPreferencesRepository: UserPreferencesRepository = InMemoryUserPreferencesRepository(),
            offlineCacheStatsProvider: OfflineCacheStatsProvider = FixedOfflineCacheStatsProvider(),
            avatarImageLoader: AvatarImageLoader? = null,
            tripRepository: TripRepository? = null,
            serverAvailabilityChecker: ServerAvailabilityChecker = ServerAvailabilityChecker { ServerAvailability.Available },
            warmUpServer: suspend () -> Unit = {}
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                    return AuthViewModel(
                        authRepository = authRepository,
                        googleIdTokenClient = googleIdTokenClient,
                        userPreferencesRepository = userPreferencesRepository,
                        offlineCacheStatsProvider = offlineCacheStatsProvider,
                        avatarImageLoader = avatarImageLoader,
                        tripRepository = tripRepository,
                        serverAvailabilityChecker = serverAvailabilityChecker,
                        warmUpServer = warmUpServer
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
