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
import com.aero.travel.ui.navigation.AeroRoute
import com.aero.travel.ui.theme.AeroThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordinates Google Credential Manager sign-in, encrypted session restoration, and AERO backend calls.
 */
class AuthViewModel(
    private val authRepository: AuthRepository,
    private val googleIdTokenClient: GoogleIdTokenClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var authJob: Job? = null

    init {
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
                _uiState.update {
                    it.copy(
                        isSubmittingGoogle = false,
                        isVerifyingApi = false,
                        apiVerificationStatus = null,
                        apiVerificationSucceeded = null,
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

                is GoogleCredentialResult.Success -> exchangeGoogleTokenWithBackend(credResult.idToken)
            }
        }
    }

    private suspend fun exchangeGoogleTokenWithBackend(idToken: String) {
        _uiState.update {
            it.copy(
                route = AeroRoute.AuthHandoff,
                errorMessage = null
            )
        }

        when (val result = authRepository.signIn(AuthSignInRequest.GoogleIdToken(idToken))) {
            is AuthResult.Success -> _uiState.update {
                it.copy(
                    isSubmittingGoogle = false,
                    errorMessage = null,
                    apiVerificationStatus = null,
                    apiVerificationSucceeded = null,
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
            val result = authRepository.verifyAuthenticatedTrips()
            result.fold(
                onSuccess = { count ->
                    _uiState.update {
                        it.copy(
                            isVerifyingApi = false,
                            apiVerificationSucceeded = true,
                            apiVerificationStatus = "GET /api/trips 200 OK • $count trip(s) returned"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isVerifyingApi = false,
                            apiVerificationSucceeded = false,
                            apiVerificationStatus = err.message ?: "Failed to verify protected endpoint"
                        )
                    }
                }
            )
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
                        route = AeroRoute.KyotoDemoPreview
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
        }
        _uiState.update {
            it.copy(
                isSubmittingGoogle = false,
                isVerifyingApi = false,
                errorMessage = null,
                apiVerificationStatus = null,
                apiVerificationSucceeded = null,
                route = AeroRoute.Login
            )
        }
    }

    fun onDismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun onToggleTheme(currentlyDark: Boolean) {
        val nextMode = if (currentlyDark) AeroThemeMode.LIGHT else AeroThemeMode.DARK
        _uiState.update { it.copy(themeMode = nextMode) }
    }

    companion object {
        fun provideFactory(
            authRepository: AuthRepository,
            googleIdTokenClient: GoogleIdTokenClient
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                    return AuthViewModel(authRepository, googleIdTokenClient) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
