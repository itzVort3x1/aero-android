package com.aero.travel.data.network

import android.os.Build
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Attaches mobile client observability headers without leaking PII or auth tokens.
 */
class AeroTelemetryHeadersInterceptor(
    private val appVersion: String
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request().newBuilder()
            .header("Accept", "application/json")
            .header("X-App-Version", appVersion)
            .header("X-Platform", "android")
            .header("X-OS-Version", Build.VERSION.RELEASE ?: "unknown")
            .header("X-Request-ID", UUID.randomUUID().toString())
            .build()
        return chain.proceed(req)
    }
}

/**
 * Automatically injects the AERO Bearer JWT on protected API endpoints (skipping auth endpoints)
 * and notifies listeners if a protected endpoint rejects the token with HTTP 401.
 */
class AeroAuthTokenInterceptor(
    private val tokenProvider: () -> String?,
    private val onUnauthorized: () -> Unit = {}
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val isAuthRoute = original.url.encodedPath.startsWith("/api/auth/")
        val existingAuth = original.header("Authorization")

        val token = if (!isAuthRoute && existingAuth == null) tokenProvider() else null
        val requestToSend = if (token != null) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }

        val response = chain.proceed(requestToSend)
        val sentBearer = !isAuthRoute && (token != null || existingAuth != null)
        if (sentBearer && response.code == HTTP_UNAUTHORIZED) {
            onUnauthorized()
        }
        return response
    }

    private companion object {
        const val HTTP_UNAUTHORIZED = 401
    }
}

object AeroNetworkFactory {

    val defaultJson: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    fun createOkHttpClient(
        appVersion: String,
        tokenProvider: () -> String?,
        onUnauthorized: () -> Unit = {}
    ): OkHttpClient = OkHttpClient.Builder()
        // Render free tier can take ~45s+ on cold wake-up
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(75, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(AeroTelemetryHeadersInterceptor(appVersion))
        .addInterceptor(AeroAuthTokenInterceptor(tokenProvider, onUnauthorized))
        .build()

    fun createHealthCheckOkHttpClient(appVersion: String): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.SECONDS)
        .addInterceptor(AeroTelemetryHeadersInterceptor(appVersion))
        .build()

    fun createPublicMediaOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun createRetrofit(
        baseUrl: String,
        okHttpClient: OkHttpClient,
        json: Json = defaultJson
    ): Retrofit {
        val normalizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(normalizedUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }
}
