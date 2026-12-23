package com.aero.travel.data.auth

import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

@Serializable
data class OAuthLoginRequest(
    val idToken: String
)

@Serializable
data class DevLoginRequest(
    val email: String,
    val displayName: String
)

@Serializable
data class AuthResponse(
    val accessToken: String,
    val userId: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String? = null
)

@Serializable
data class TripSummaryDto(
    val id: String,
    val title: String = "",
    val destination: String = ""
)

/**
 * Retrofit contract matching aero-backend AuthController and TripController endpoints.
 */
interface AeroAuthApi {
    @POST("api/auth/google")
    suspend fun loginWithGoogle(@Body request: OAuthLoginRequest): AuthResponse

    @POST("api/auth/oauth/{provider}")
    suspend fun loginWithProvider(
        @Path("provider") provider: String,
        @Body request: OAuthLoginRequest
    ): AuthResponse

    @POST("api/auth/dev-login")
    suspend fun devLogin(@Body request: DevLoginRequest): AuthResponse

    @GET("actuator/health")
    suspend fun checkHealth(): Response<Unit>

    @GET("api/trips")
    suspend fun listMyTrips(): List<TripSummaryDto>
}
