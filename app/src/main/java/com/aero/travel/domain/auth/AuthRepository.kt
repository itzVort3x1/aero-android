package com.aero.travel.domain.auth

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Strategy contract for individual authentication providers (Google, Dev Login, Guest Demo, etc.).
 */
interface AuthProviderStrategy {
    fun supports(request: AuthSignInRequest): Boolean
    suspend fun authenticate(request: AuthSignInRequest): AuthResult
}

/**
 * Result of checking whether aero-backend is awake and reachable before opening external auth UI.
 */
sealed interface ServerAvailability {
    data object Available : ServerAvailability
    data class Unavailable(val message: String) : ServerAvailability
}

fun interface ServerAvailabilityChecker {
    suspend fun checkAvailability(): ServerAvailability
}

/**
 * Port managing the active AERO session independently of UI or backend transport details.
 */
interface AuthRepository {
    val session: StateFlow<AuthSession?>
    val sessionExpiredEvents: SharedFlow<String>
    suspend fun restoreSession(): AuthSession?
    suspend fun signIn(request: AuthSignInRequest): AuthResult
    suspend fun verifyAuthenticatedTrips(): Result<Int>
    suspend fun fetchPassportTripSummary(): Result<PassportTripSummary> =
        verifyAuthenticatedTrips().map { count -> PassportTripSummary(tripCount = count, cityCount = 0) }
    suspend fun handleUnauthorized()
    suspend fun signOut()
}
