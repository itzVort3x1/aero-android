package com.aero.travel.domain.auth

/**
 * Encrypted persistence port for the active AERO JWT session across cold launches.
 */
interface SessionStore {
    suspend fun loadSession(): AuthSession?
    suspend fun saveSession(session: AuthSession)
    suspend fun clearSession()
}

/**
 * Lightweight in-memory store for JVM unit tests and non-persisted runs.
 */
class InMemorySessionStore : SessionStore {
    private var current: AuthSession? = null

    override suspend fun loadSession(): AuthSession? = current

    override suspend fun saveSession(session: AuthSession) {
        current = session
    }

    override suspend fun clearSession() {
        current = null
    }
}
