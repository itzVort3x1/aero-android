package com.aero.travel.data.auth

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URI
import java.util.Base64

@Serializable
private data class JwtPayloadClaims(
    val exp: Long? = null,
    val picture: String? = null
)

/**
 * Extracts non-secret identity claims (`exp`, `picture`) from a JWT payload without logging tokens.
 */
object JwtExpiryDecoder {
    private val json = Json { ignoreUnknownKeys = true }

    fun decodeExpiryEpochMs(jwt: String): Long? =
        decodePayload(jwt)?.exp?.times(1000L)

    fun decodePictureUrl(jwt: String): String? =
        sanitizeHttpsAvatarUrl(decodePayload(jwt)?.picture)

    fun sanitizeHttpsAvatarUrl(rawUrl: String?): String? {
        val candidate = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val parsed = runCatching { URI(candidate) }.getOrNull() ?: return null
        val isHttps = parsed.scheme.equals("https", ignoreCase = true)
        val hasHost = !parsed.host.isNullOrBlank()
        return if (isHttps && hasHost) candidate else null
    }

    private fun decodePayload(jwt: String): JwtPayloadClaims? {
        val parts = jwt.split('.')
        if (parts.size < 2) return null
        return runCatching {
            val payloadBytes = Base64.getUrlDecoder().decode(parts[1])
            json.decodeFromString(JwtPayloadClaims.serializer(), payloadBytes.decodeToString())
        }.getOrNull()
    }
}
