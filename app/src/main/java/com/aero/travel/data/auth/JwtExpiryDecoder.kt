package com.aero.travel.data.auth

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Base64

@Serializable
private data class JwtExpPayload(
    val exp: Long? = null
)

/**
 * Extracts the `exp` claim from an unsigned/signed JWT payload without logging or exposing the token.
 */
object JwtExpiryDecoder {
    private val json = Json { ignoreUnknownKeys = true }

    fun decodeExpiryEpochMs(jwt: String): Long? {
        val parts = jwt.split('.')
        if (parts.size < 2) return null
        return runCatching {
            val payloadBytes = Base64.getUrlDecoder().decode(parts[1])
            val payload = json.decodeFromString(JwtExpPayload.serializer(), payloadBytes.decodeToString())
            payload.exp?.times(1000L)
        }.getOrNull()
    }
}
