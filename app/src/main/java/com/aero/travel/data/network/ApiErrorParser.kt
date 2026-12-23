package com.aero.travel.data.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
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
        is UnknownHostException -> SERVER_UNREACHABLE_MESSAGE
        is SocketTimeoutException, is InterruptedIOException -> SERVER_UNAVAILABLE_WAKING_MESSAGE
        is ConnectException -> SERVER_UNAVAILABLE_WAKING_MESSAGE
        is IOException -> SERVER_UNAVAILABLE_NETWORK_MESSAGE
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
            502, 503, 504 -> SERVER_UNAVAILABLE_WAKING_MESSAGE
            in 500..599 -> "Server is not available right now (HTTP ${ex.code()}). Please try again shortly."
            else -> "Request failed with HTTP ${ex.code()}."
        }
    }

    companion object {
        const val SERVER_UNAVAILABLE_WAKING_MESSAGE =
            "Server is not available right now (it may be waking up). Please wait ~45 seconds and try again."
        const val SERVER_UNAVAILABLE_NETWORK_MESSAGE =
            "Server is not available right now. Check your connection and try again."
        const val SERVER_UNREACHABLE_MESSAGE =
            "Server is not reachable. Check your internet connection and try again."
    }
}
