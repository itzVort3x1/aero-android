package com.aero.travel.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aero.travel.data.auth.GoogleCredentialResult
import com.aero.travel.data.auth.GoogleIdTokenClient
import com.aero.travel.domain.auth.AuthRepository
import com.aero.travel.domain.auth.AuthResult
import com.aero.travel.domain.auth.AuthSignInRequest
import com.aero.travel.domain.media.AvatarImageLoader
import com.aero.travel.domain.preferences.AeroToggleKey
import com.aero.travel.domain.preferences.FixedOfflineCacheStatsProvider
import com.aero.travel.domain.preferences.InMemoryUserPreferencesRepository
import com.aero.travel.domain.preferences.OfflineCacheStatsProvider
import com.aero.travel.domain.preferences.PassportStats
import com.aero.travel.domain.preferences.TravelPreferences
import com.aero.travel.domain.preferences.UserPreferencesRepository
import com.aero.travel.ui.navigation.AeroRoute
import com.aero.travel.ui.theme.AeroThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordinates Google Credential Manager sign-in, encrypted session restoration,
 * user privacy/offline preferences, and AERO backend API verification.
 */
class AuthViewModel(
    private val authRepository: AuthRepository,
    private val googleIdTokenClient: GoogleIdTokenClient,
    private val userPreferencesRepository: UserPreferencesRepository = InMemoryUserPreferencesRepository(),
    private val offlineCacheStatsProvider: OfflineCacheStatsProvider = FixedOfflineCacheStatsProvider(),
    private val avatarImageLoader: AvatarImageLoader? = null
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

        viewModelScope.launch {
            val restored = authRepository.restoreSession()
            if (restored != null && !restored.isGuestDemo) {
                _uiState.update { state ->
                    if (state.route is AeroRoute.Login && !state.isSubmittingGoogle) {
                        state.copy(route = AeroRoute.Profile(restored))
                    } else {
                        state
                    }
                }
            }
        }

        viewModelScope.launch {
            authRepository.sessionExpiredEvents.collect { reason ->
                authJob?.cancel()
                avatarImageLoader?.clearCache()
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
            is AuthResult.Success -> _uiState.update {
                it.copy(
                    isSubmittingGoogle = false,
                    errorMessage = null,
                    apiVerificationStatus = null,
                    apiVerificationSucceeded = null,
                    passportStats = PassportStats(
                        cachedMbLabel = offlineCacheStatsProvider.currentCachedMbLabel()
                    ),
                    route = AeroRoute.Profile(result.session)
                )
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

    fun onNavigateBackToTrips() {
        val currentRoute = _uiState.value.route as? AeroRoute.Profile ?: return
        _uiState.update {
            it.copy(
                route = AeroRoute.KyotoDemoPreview(returnToProfileSession = currentRoute.session)
            )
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

    companion object {
        fun provideFactory(
            authRepository: AuthRepository,
            googleIdTokenClient: GoogleIdTokenClient,
            userPreferencesRepository: UserPreferencesRepository = InMemoryUserPreferencesRepository(),
            offlineCacheStatsProvider: OfflineCacheStatsProvider = FixedOfflineCacheStatsProvider(),
            avatarImageLoader: AvatarImageLoader? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                    return AuthViewModel(
                        authRepository = authRepository,
                        googleIdTokenClient = googleIdTokenClient,
                        userPreferencesRepository = userPreferencesRepository,
                        offlineCacheStatsProvider = offlineCacheStatsProvider,
                        avatarImageLoader = avatarImageLoader
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
