package com.aero.travel.di

import android.content.Context
import com.aero.travel.BuildConfig
import com.aero.travel.data.auth.AeroAuthApi
import com.aero.travel.data.auth.AndroidKeystoreSessionStore
import com.aero.travel.data.auth.CredentialManagerGoogleIdTokenClient
import com.aero.travel.data.auth.GoogleIdTokenClient
import com.aero.travel.data.auth.GuestDemoAuthStrategy
import com.aero.travel.data.auth.RemoteAuthRepository
import com.aero.travel.data.auth.RemoteDevAuthStrategy
import com.aero.travel.data.auth.RemoteGoogleAuthStrategy
import com.aero.travel.data.network.AeroNetworkFactory
import com.aero.travel.data.network.ApiErrorParser
import com.aero.travel.domain.auth.AuthRepository
import com.aero.travel.domain.auth.SessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application dependency container wiring networking, encrypted token persistence, and Credential Manager.
 */
interface AeroAppContainer {
    val authRepository: AuthRepository
    val googleIdTokenClient: GoogleIdTokenClient
    val backendBaseUrl: String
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

    override val googleIdTokenClient: GoogleIdTokenClient by lazy {
        CredentialManagerGoogleIdTokenClient(
            applicationContext = applicationContext,
            webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        )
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
