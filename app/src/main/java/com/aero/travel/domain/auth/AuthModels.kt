package com.aero.travel.domain.auth

enum class AuthProvider(val displayLabel: String) {
    GOOGLE("Google Sign-In"),
    DEV("Dev Login"),
    GUEST_DEMO("Guest Demo")
}

data class AeroUser(
    val id: String,
    val displayName: String,
    val email: String,
    val avatarUrl: String? = null
)

data class AuthSession(
    val user: AeroUser,
    val provider: AuthProvider,
    val isGuestDemo: Boolean = false,
    val accessToken: String? = null,
    val expiresAtEpochMs: Long? = null
) {
    fun isExpired(nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        val exp = expiresAtEpochMs ?: return false
        return nowEpochMs >= exp
    }
}

/**
 * Extensible sign-in request contract supporting Google OAuth ID token exchange, Dev Login, and Guest Demo.
 */
sealed interface AuthSignInRequest {
    data class GoogleIdToken(
        val idToken: String,
        val fallbackAvatarUrl: String? = null
    ) : AuthSignInRequest
    data class DevCredentials(val email: String, val displayName: String) : AuthSignInRequest
    data object GuestDemo : AuthSignInRequest
}

sealed interface AuthResult {
    data class Success(val session: AuthSession) : AuthResult
    data object Cancelled : AuthResult
    data class Failure(val message: String) : AuthResult
}

data class PassportTripSummary(
    val tripCount: Int,
    val cityCount: Int
)
