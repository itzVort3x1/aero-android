package com.aero.travel.di

import android.content.Context
import com.aero.travel.BuildConfig
import com.aero.travel.data.auth.AeroAuthApi
import com.aero.travel.data.auth.AndroidKeystoreSessionStore
import com.aero.travel.data.auth.BackendServerAvailabilityChecker
import com.aero.travel.data.auth.CredentialManagerGoogleIdTokenClient
import com.aero.travel.data.auth.GoogleIdTokenClient
import com.aero.travel.data.auth.GuestDemoAuthStrategy
import com.aero.travel.data.auth.RemoteAuthRepository
import com.aero.travel.data.auth.RemoteDevAuthStrategy
import com.aero.travel.data.auth.RemoteGoogleAuthStrategy
import com.aero.travel.data.media.NetworkAvatarImageLoader
import com.aero.travel.data.network.AeroNetworkFactory
import com.aero.travel.data.network.ApiErrorParser
import com.aero.travel.data.preferences.AndroidOfflineCacheStatsProvider
import com.aero.travel.data.preferences.SharedPreferencesUserPreferencesRepository
import com.aero.travel.data.trips.AeroTripsApi
import com.aero.travel.data.trips.FilePollVoteStore
import com.aero.travel.data.trips.FileTripCacheStore
import com.aero.travel.data.trips.RemoteTripRepository
import com.aero.travel.domain.auth.AuthRepository
import com.aero.travel.domain.auth.ServerAvailability
import com.aero.travel.domain.auth.ServerAvailabilityChecker
import com.aero.travel.domain.auth.SessionStore
import com.aero.travel.domain.media.AvatarImageLoader
import com.aero.travel.domain.preferences.OfflineCacheStatsProvider
import com.aero.travel.domain.preferences.UserPreferencesRepository
import com.aero.travel.domain.trips.TripRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application dependency container wiring networking, encrypted token persistence, and Credential Manager.
 */
interface AeroAppContainer {
    val authRepository: AuthRepository
    val tripRepository: TripRepository
    val googleIdTokenClient: GoogleIdTokenClient
    val avatarImageLoader: AvatarImageLoader
    val userPreferencesRepository: UserPreferencesRepository
    val offlineCacheStatsProvider: OfflineCacheStatsProvider
    val backendBaseUrl: String
    val serverAvailabilityChecker: ServerAvailabilityChecker
        get() = ServerAvailabilityChecker { ServerAvailability.Available }
    val warmUpServer: suspend () -> Unit
        get() = {}
}

class DefaultAeroAppContainer(
    private val applicationContext: Context
) : AeroAppContainer {

    override val backendBaseUrl: String = BuildConfig.AERO_API_BASE_URL

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = AeroNetworkFactory.defaultJson
    private val errorParser = ApiErrorParser(json)

    private val sessionStore: SessionStore by lazy {
        AndroidKeystoreSessionStore(context = applicationContext, json = json)
    }

    // Mutable token reference breaks circular init between OkHttp AuthInterceptor and AuthRepository
    @Volatile
    private var currentAuthRepository: AuthRepository? = null

    private val okHttpClient by lazy {
        AeroNetworkFactory.createOkHttpClient(
            appVersion = BuildConfig.VERSION_NAME,
            tokenProvider = { currentAuthRepository?.session?.value?.accessToken },
            onUnauthorized = {
                appScope.launch {
                    currentAuthRepository?.handleUnauthorized()
                }
            }
        )
    }

    private val retrofit by lazy {
        AeroNetworkFactory.createRetrofit(
            baseUrl = backendBaseUrl,
            okHttpClient = okHttpClient,
            json = json
        )
    }

    private val authApi: AeroAuthApi by lazy {
        retrofit.create(AeroAuthApi::class.java)
    }

    private val healthApi: AeroAuthApi by lazy {
        AeroNetworkFactory.createRetrofit(
            baseUrl = backendBaseUrl,
            okHttpClient = AeroNetworkFactory.createHealthCheckOkHttpClient(BuildConfig.VERSION_NAME),
            json = json
        ).create(AeroAuthApi::class.java)
    }

    override val serverAvailabilityChecker: ServerAvailabilityChecker by lazy {
        BackendServerAvailabilityChecker(healthApi = healthApi, errorParser = errorParser)
    }

    override val warmUpServer: suspend () -> Unit = {
        runCatching { authApi.checkHealth() }
    }

    private val tripsApi: AeroTripsApi by lazy {
        retrofit.create(AeroTripsApi::class.java)
    }

    override val tripRepository: TripRepository by lazy {
        RemoteTripRepository(
            tripsApi = tripsApi,
            cacheStore = FileTripCacheStore(context = applicationContext, json = json),
            authRepository = authRepository,
            errorParser = errorParser,
            pollVoteStore = FilePollVoteStore(context = applicationContext, json = json)
        )
    }

    override val googleIdTokenClient: GoogleIdTokenClient by lazy {
        CredentialManagerGoogleIdTokenClient(
            applicationContext = applicationContext,
            webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        )
    }

    private val publicMediaOkHttpClient by lazy {
        AeroNetworkFactory.createPublicMediaOkHttpClient()
    }

    override val avatarImageLoader: AvatarImageLoader by lazy {
        NetworkAvatarImageLoader(
            context = applicationContext,
            okHttpClient = publicMediaOkHttpClient
        )
    }

    override val userPreferencesRepository: UserPreferencesRepository by lazy {
        SharedPreferencesUserPreferencesRepository(context = applicationContext)
    }

    override val offlineCacheStatsProvider: OfflineCacheStatsProvider by lazy {
        AndroidOfflineCacheStatsProvider(context = applicationContext)
    }

    override val authRepository: AuthRepository by lazy {
        RemoteAuthRepository(
            strategies = listOf(
                RemoteGoogleAuthStrategy(authApi),
                RemoteDevAuthStrategy(authApi),
                GuestDemoAuthStrategy()
            ),
            sessionStore = sessionStore,
            authApi = authApi,
            errorParser = errorParser
        ).also { repo ->
            currentAuthRepository = repo
        }
    }
}
