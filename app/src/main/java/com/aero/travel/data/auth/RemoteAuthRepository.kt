package com.aero.travel.data.auth

import com.aero.travel.data.network.ApiErrorParser
import com.aero.travel.domain.auth.AeroUser
import com.aero.travel.domain.auth.AuthProvider
import com.aero.travel.domain.auth.AuthProviderStrategy
import com.aero.travel.domain.auth.AuthRepository
import com.aero.travel.domain.auth.AuthResult
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.auth.AuthSignInRequest
import com.aero.travel.domain.auth.PassportTripSummary
import com.aero.travel.domain.auth.ServerAvailability
import com.aero.travel.domain.auth.ServerAvailabilityChecker
import com.aero.travel.domain.auth.SessionStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.HttpException

/**
 * Exchanges a Google ID token from Credential Manager for a 7-day AERO JWT via POST /api/auth/google.
 */
class RemoteGoogleAuthStrategy(
    private val authApi: AeroAuthApi
) : AuthProviderStrategy {

    override fun supports(request: AuthSignInRequest): Boolean =
        request is AuthSignInRequest.GoogleIdToken

    override suspend fun authenticate(request: AuthSignInRequest): AuthResult {
        val googleReq = request as AuthSignInRequest.GoogleIdToken
        val response = authApi.loginWithGoogle(OAuthLoginRequest(idToken = googleReq.idToken))
        val resolvedAvatar = JwtExpiryDecoder.sanitizeHttpsAvatarUrl(response.avatarUrl)
            ?: JwtExpiryDecoder.sanitizeHttpsAvatarUrl(googleReq.fallbackAvatarUrl)
            ?: JwtExpiryDecoder.decodePictureUrl(googleReq.idToken)
        return AuthResult.Success(response.toAuthSession(AuthProvider.GOOGLE, resolvedAvatar))
    }
}

/**
 * Optional strategy for local/debug development login via POST /api/auth/dev-login.
 */
class RemoteDevAuthStrategy(
    private val authApi: AeroAuthApi
) : AuthProviderStrategy {

    override fun supports(request: AuthSignInRequest): Boolean =
        request is AuthSignInRequest.DevCredentials

    override suspend fun authenticate(request: AuthSignInRequest): AuthResult {
        val devReq = request as AuthSignInRequest.DevCredentials
        val response = authApi.devLogin(
            DevLoginRequest(email = devReq.email, displayName = devReq.displayName)
        )
        return AuthResult.Success(response.toAuthSession(AuthProvider.DEV))
    }
}

/**
 * Guest demo strategy operating offline without calling aero-backend.
 */
class GuestDemoAuthStrategy : AuthProviderStrategy {

    override fun supports(request: AuthSignInRequest): Boolean =
        request is AuthSignInRequest.GuestDemo

    override suspend fun authenticate(request: AuthSignInRequest): AuthResult =
        AuthResult.Success(
            AuthSession(
                user = AeroUser(
                    id = "guest-kyoto-demo",
                    displayName = "Kyoto Explorer",
                    email = "demo@aero.app"
                ),
                provider = AuthProvider.GUEST_DEMO,
                isGuestDemo = true
            )
        )
}

/**
 * Production AuthRepository backed by aero-backend REST APIs, Strategy dispatch, and encrypted SessionStore.
 */
class RemoteAuthRepository(
    private val strategies: List<AuthProviderStrategy>,
    private val sessionStore: SessionStore,
    private val authApi: AeroAuthApi,
    private val errorParser: ApiErrorParser = ApiErrorParser()
) : AuthRepository {

    private val _session = MutableStateFlow<AuthSession?>(null)
    override val session: StateFlow<AuthSession?> = _session.asStateFlow()

    private val _sessionExpiredEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    override val sessionExpiredEvents: SharedFlow<String> = _sessionExpiredEvents.asSharedFlow()

    override suspend fun restoreSession(): AuthSession? {
        val stored = sessionStore.loadSession() ?: return null
        if (stored.isExpired() || stored.accessToken.isNullOrBlank()) {
            sessionStore.clearSession()
            _session.value = null
            return null
        }
        _session.value = stored
        return stored
    }

    override suspend fun signIn(request: AuthSignInRequest): AuthResult {
        val strategy = strategies.firstOrNull { it.supports(request) }
            ?: return AuthResult.Failure("Unsupported sign-in method")

        return try {
            val result = strategy.authenticate(request)
            if (result is AuthResult.Success) {
                _session.value = result.session
                if (!result.session.isGuestDemo) {
                    sessionStore.saveSession(result.session)
                }
            }
            result
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (ex: Throwable) {
            AuthResult.Failure(errorParser.toUserMessage(ex))
        }
    }

    override suspend fun verifyAuthenticatedTrips(): Result<Int> =
        fetchPassportTripSummary().map { it.tripCount }

    override suspend fun fetchPassportTripSummary(): Result<PassportTripSummary> {
        return try {
            val trips = authApi.listMyTrips()
            val distinctCities = trips
                .map { it.destination.trim().lowercase() }
                .filter { it.isNotBlank() }
                .distinct()
                .count()
            Result.success(
                PassportTripSummary(
                    tripCount = trips.size,
                    cityCount = distinctCities
                )
            )
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (ex: HttpException) {
            if (ex.code() == 401) {
                handleUnauthorized()
            }
            Result.failure(IllegalStateException(errorParser.toUserMessage(ex), ex))
        } catch (ex: Throwable) {
            Result.failure(IllegalStateException(errorParser.toUserMessage(ex), ex))
        }
    }

    override suspend fun handleUnauthorized() {
        val hadActiveSession = _session.value != null
        sessionStore.clearSession()
        _session.value = null
        if (hadActiveSession) {
            _sessionExpiredEvents.tryEmit(SESSION_EXPIRED_MESSAGE)
        }
    }

    override suspend fun signOut() {
        sessionStore.clearSession()
        _session.value = null
    }

    companion object {
        const val SESSION_EXPIRED_MESSAGE =
            "Your AERO session expired or was rejected. Please sign in again."
    }
}

/**
 * Probes GET /actuator/health with a short timeout before starting Google Credential Manager
 * so sleeping/unavailable servers surface a clear server-unavailable message immediately.
 */
class BackendServerAvailabilityChecker(
    private val healthApi: AeroAuthApi,
    private val errorParser: ApiErrorParser = ApiErrorParser()
) : ServerAvailabilityChecker {

    override suspend fun checkAvailability(): ServerAvailability {
        return try {
            val response = healthApi.checkHealth()
            if (response.isSuccessful) {
                ServerAvailability.Available
            } else {
                ServerAvailability.Unavailable(
                    errorParser.toUserMessage(HttpException(response))
                )
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (ex: Throwable) {
            ServerAvailability.Unavailable(errorParser.toUserMessage(ex))
        }
    }
}

private fun AuthResponse.toAuthSession(
    provider: AuthProvider,
    resolvedAvatarUrl: String? = JwtExpiryDecoder.sanitizeHttpsAvatarUrl(avatarUrl)
): AuthSession = AuthSession(
    user = AeroUser(
        id = userId,
        displayName = displayName,
        email = email,
        avatarUrl = resolvedAvatarUrl
    ),
    provider = provider,
    isGuestDemo = false,
    accessToken = accessToken,
    expiresAtEpochMs = JwtExpiryDecoder.decodeExpiryEpochMs(accessToken)
)
