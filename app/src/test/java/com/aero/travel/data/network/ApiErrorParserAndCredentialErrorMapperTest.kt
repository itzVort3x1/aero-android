package com.aero.travel.data.network

import com.aero.travel.data.auth.CredentialErrorMapper
import com.aero.travel.data.auth.GoogleCredentialResult
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ApiErrorParserAndCredentialErrorMapperTest {

    private val parser = ApiErrorParser()

    @Test
    fun mapsRenderColdStart502_503_504HtmlAndTimeoutsToServerUnavailable() {
        val html502 = HttpException(Response.error<Unit>(502, "<html>Bad Gateway</html>".toResponseBody()))
        val html503 = HttpException(Response.error<Unit>(503, "<html>Service Unavailable</html>".toResponseBody()))
        val html504 = HttpException(Response.error<Unit>(504, "<html>Gateway Timeout</html>".toResponseBody()))

        assertEquals(ApiErrorParser.SERVER_UNAVAILABLE_WAKING_MESSAGE, parser.toUserMessage(html502))
        assertEquals(ApiErrorParser.SERVER_UNAVAILABLE_WAKING_MESSAGE, parser.toUserMessage(html503))
        assertEquals(ApiErrorParser.SERVER_UNAVAILABLE_WAKING_MESSAGE, parser.toUserMessage(html504))
        assertEquals(
            ApiErrorParser.SERVER_UNAVAILABLE_WAKING_MESSAGE,
            parser.toUserMessage(SocketTimeoutException("timeout"))
        )
        assertEquals(
            ApiErrorParser.SERVER_UNAVAILABLE_WAKING_MESSAGE,
            parser.toUserMessage(InterruptedIOException("call timeout"))
        )
        assertEquals(
            ApiErrorParser.SERVER_UNAVAILABLE_WAKING_MESSAGE,
            parser.toUserMessage(ConnectException("Failed to connect"))
        )
        assertEquals(
            ApiErrorParser.SERVER_UNREACHABLE_MESSAGE,
            parser.toUserMessage(UnknownHostException("aero-backend-muy9.onrender.com"))
        )
        assertEquals(
            ApiErrorParser.SERVER_UNAVAILABLE_NETWORK_MESSAGE,
            parser.toUserMessage(IOException("Stream reset"))
        )
    }

    @Test
    fun preservesExplicitBackendJson503Message() {
        val json503 = HttpException(
            Response.error<Unit>(
                503,
                """{"code":"SERVICE_UNAVAILABLE","message":"GOOGLE_CLIENT_ID is not configured"}"""
                    .toResponseBody()
            )
        )

        assertEquals("GOOGLE_CLIENT_ID is not configured", parser.toUserMessage(json503))
    }

    @Test
    fun credentialMapper_neverBlamesSha1OnCancellationOrMissingCredential() {
        val cancelResult = CredentialErrorMapper.mapCancellation("activity is cancelled by the user.")
        assertTrue(cancelResult is GoogleCredentialResult.Cancelled)
        val cancelReason = (cancelResult as GoogleCredentialResult.Cancelled).reason.orEmpty()
        assertFalse(cancelReason.contains("SHA-1", ignoreCase = true))

        val networkCancel = CredentialErrorMapper.mapCancellation("7: NETWORK_ERROR while fetching credential")
        assertTrue(networkCancel is GoogleCredentialResult.Error)
        assertTrue((networkCancel as GoogleCredentialResult.Error).message.contains("connection"))

        val noCredentialMsg = CredentialErrorMapper.mapNoCredential("Cannot find a matching credential.")
        assertFalse(noCredentialMsg.contains("SHA-1", ignoreCase = true))
        assertTrue(noCredentialMsg.contains("Google account"))
    }
}
