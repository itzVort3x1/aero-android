package com.aero.travel.data.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Matches Spring Boot GlobalExceptionHandler.ApiError JSON responses.
 */
@Serializable
data class BackendApiError(
    val code: String? = null,
    val message: String? = null,
    val timestamp: String? = null,
    val details: Map<String, String> = emptyMap()
)

class ApiErrorParser(
    private val json: Json = AeroNetworkFactory.defaultJson
) {
    fun toUserMessage(throwable: Throwable): String = when (throwable) {
        is HttpException -> parseHttpException(throwable)
        is SocketTimeoutException ->
            "AERO server took too long to respond (it may be waking up). Please try again."
        is UnknownHostException ->
            "No internet connection or cannot reach AERO server."
        is IOException ->
            "Network error while contacting AERO server. Please retry."
        else ->
            throwable.message?.takeIf { it.isNotBlank() }
                ?: "Unexpected error while signing in."
    }

    private fun parseHttpException(ex: HttpException): String {
        val rawBody = runCatching { ex.response()?.errorBody()?.string() }.getOrNull()
        val parsed = if (!rawBody.isNullOrBlank()) {
            runCatching { json.decodeFromString(BackendApiError.serializer(), rawBody) }.getOrNull()
        } else {
            null
        }
        val parsedMsg = parsed?.message?.takeIf { it.isNotBlank() }
        if (parsedMsg != null) return parsedMsg

        return when (ex.code()) {
            400 -> "Invalid sign-in request."
            401, 403 -> "Google token was rejected by AERO backend. Verify GOOGLE_CLIENT_ID matches."
            503 -> "AERO Google Sign-In is not configured on the server yet."
            in 500..599 -> "AERO server error (${ex.code()}). Please try again shortly."
            else -> "Request failed with HTTP ${ex.code()}."
        }
    }
}
