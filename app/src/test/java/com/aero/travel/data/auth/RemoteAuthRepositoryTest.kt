package com.aero.travel.data.auth

import com.aero.travel.data.network.AeroNetworkFactory
import com.aero.travel.data.network.ApiErrorParser
import com.aero.travel.domain.auth.AeroUser
import com.aero.travel.domain.auth.AuthProvider
import com.aero.travel.domain.auth.AuthResult
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.auth.AuthSignInRequest
import com.aero.travel.domain.auth.InMemorySessionStore
import com.aero.travel.domain.auth.ServerAvailability
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Base64

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteAuthRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var sessionStore: InMemorySessionStore
    private lateinit var authApi: AeroAuthApi
    private lateinit var repository: RemoteAuthRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        sessionStore = InMemorySessionStore()

        var repoRef: RemoteAuthRepository? = null
        val client = AeroNetworkFactory.createOkHttpClient(
            appVersion = "1.0.0-test",
            tokenProvider = { repoRef?.session?.value?.accessToken }
        )
        val retrofit = AeroNetworkFactory.createRetrofit(
            baseUrl = server.url("/").toString(),
            okHttpClient = client
        )
        val api = retrofit.create(AeroAuthApi::class.java)
        this.authApi = api

        repository = RemoteAuthRepository(
            strategies = listOf(
                RemoteGoogleAuthStrategy(api),
                RemoteDevAuthStrategy(api),
                GuestDemoAuthStrategy()
            ),
            sessionStore = sessionStore,
            authApi = api,
            errorParser = ApiErrorParser()
        )
        repoRef = repository
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun googleSignIn_exchangesTokenStoresSessionAndAuthorizesTripsCall() = runTest {
        val futureExpSec = (System.currentTimeMillis() / 1000L) + 3600L
        val fakeJwt = buildUnsignedJwt(futureExpSec)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "accessToken": "$fakeJwt",
                      "userId": "8f2b0d30-2c44-4fa9-9f7e-48a8e3828200",
                      "email": "traveler@aero.app",
                      "displayName": "AERO Traveler"
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""[{"id":"trip-1","title":"Kyoto","destination":"Kyoto"}]""")
        )

        val result = repository.signIn(AuthSignInRequest.GoogleIdToken("google-id-token-xyz"))
        assertTrue(result is AuthResult.Success)

        val session = (result as AuthResult.Success).session
        assertEquals("AERO Traveler", session.user.displayName)
        assertEquals("traveler@aero.app", session.user.email)
        assertEquals(fakeJwt, session.accessToken)
        assertEquals(futureExpSec * 1000L, session.expiresAtEpochMs)
        assertEquals(session, sessionStore.loadSession())

        val authReq = server.takeRequest()
        assertEquals("/api/auth/google", authReq.path)
        assertEquals("android", authReq.getHeader("X-Platform"))
        assertNull(authReq.getHeader("Authorization"))
        assertTrue(authReq.body.readUtf8().contains("google-id-token-xyz"))

        val tripsResult = repository.verifyAuthenticatedTrips()
        assertTrue(tripsResult.isSuccess)
        assertEquals(1, tripsResult.getOrNull())

        val tripsReq = server.takeRequest()
        assertEquals("/api/trips", tripsReq.path)
        assertEquals("Bearer $fakeJwt", tripsReq.getHeader("Authorization"))
    }

    @Test
    fun verifyAuthenticatedTrips_purgesSessionAndEmitsEventOn401() = runTest {
        val futureExpSec = (System.currentTimeMillis() / 1000L) + 3600L
        val fakeJwt = buildUnsignedJwt(futureExpSec)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "accessToken": "$fakeJwt",
                      "userId": "u1",
                      "email": "traveler@aero.app",
                      "displayName": "AERO Traveler"
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(MockResponse().setResponseCode(401))

        val events = mutableListOf<String>()
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            events.add(repository.sessionExpiredEvents.first())
        }

        repository.signIn(AuthSignInRequest.GoogleIdToken("google-id-token"))
        assertNotNull(repository.session.value)

        val tripsResult = repository.verifyAuthenticatedTrips()
        assertTrue(tripsResult.isFailure)
        assertNull(repository.session.value)
        assertNull(sessionStore.loadSession())
        assertEquals(listOf(RemoteAuthRepository.SESSION_EXPIRED_MESSAGE), events)
        collectJob.cancel()
    }

    @Test
    fun verifyAuthenticatedTrips_doesNotPurgeSessionOn403() = runTest {
        val futureExpSec = (System.currentTimeMillis() / 1000L) + 3600L
        val fakeJwt = buildUnsignedJwt(futureExpSec)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "accessToken": "$fakeJwt",
                      "userId": "u1",
                      "email": "traveler@aero.app",
                      "displayName": "AERO Traveler"
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(MockResponse().setResponseCode(403))

        repository.signIn(AuthSignInRequest.GoogleIdToken("google-id-token"))
        val tripsResult = repository.verifyAuthenticatedTrips()
        assertTrue(tripsResult.isFailure)
        assertNotNull(repository.session.value)
        assertNotNull(sessionStore.loadSession())
    }

    @Test
    fun googleSignIn_mapsBackendJsonErrorCleanly() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(503)
                .setBody("""{"code":"SERVICE_UNAVAILABLE","message":"GOOGLE_CLIENT_ID is not configured"}""")
        )

        val result = repository.signIn(AuthSignInRequest.GoogleIdToken("bad-token"))
        assertTrue(result is AuthResult.Failure)
        assertEquals("GOOGLE_CLIENT_ID is not configured", (result as AuthResult.Failure).message)
        assertNull(sessionStore.loadSession())
    }

    @Test
    fun googleSignIn_mapsEmpty403ResponseCleanly() = runTest {
        server.enqueue(MockResponse().setResponseCode(403))

        val result = repository.signIn(AuthSignInRequest.GoogleIdToken("invalid-token"))
        assertTrue(result is AuthResult.Failure)
        assertTrue((result as AuthResult.Failure).message.contains("Google token was rejected"))
    }

    @Test
    fun restoreSession_clearsExpiredSessionAndLoadsValidSession() = runTest {
        val expiredSession = AuthSession(
            user = AeroUser("u1", "Expired", "expired@aero.app"),
            provider = AuthProvider.GOOGLE,
            accessToken = "old.jwt.token",
            expiresAtEpochMs = System.currentTimeMillis() - 10_000L
        )
        sessionStore.saveSession(expiredSession)

        assertNull(repository.restoreSession())
        assertNull(sessionStore.loadSession())

        val validSession = expiredSession.copy(expiresAtEpochMs = System.currentTimeMillis() + 60_000L)
        sessionStore.saveSession(validSession)

        assertEquals(validSession, repository.restoreSession())
        assertEquals(validSession, repository.session.value)

        repository.signOut()
        assertNull(repository.session.value)
        assertNull(sessionStore.loadSession())
    }

    @Test
    fun googleSignIn_resolvesHttpsAvatarUrlFromBackendFallbackOrGoogleClaims() = runTest {
        val futureExpSec = (System.currentTimeMillis() / 1000L) + 3600L
        val aeroJwt = buildUnsignedJwt(futureExpSec)
        val googleIdWithPicture = buildUnsignedJwt(
            expSeconds = futureExpSec,
            picture = "https://lh3.googleusercontent.com/a/token-claim=s96-c"
        )

        // 1) Backend returns avatarUrl -> backend value wins
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "accessToken": "$aeroJwt",
                  "userId": "u-1",
                  "email": "sarah.lin@gmail.com",
                  "displayName": "Sarah Lin",
                  "avatarUrl": "https://lh3.googleusercontent.com/a/backend-avatar=s96-c"
                }
                """.trimIndent()
            )
        )
        val backendRes = repository.signIn(
            AuthSignInRequest.GoogleIdToken(
                idToken = googleIdWithPicture,
                fallbackAvatarUrl = "https://lh3.googleusercontent.com/a/cred-avatar=s96-c"
            )
        ) as AuthResult.Success
        assertEquals(
            "https://lh3.googleusercontent.com/a/backend-avatar=s96-c",
            backendRes.session.user.avatarUrl
        )

        // 2) Backend omits avatarUrl (or sends insecure http://) -> Credential Manager URI / Google JWT picture used
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "accessToken": "$aeroJwt",
                  "userId": "u-1",
                  "email": "sarah.lin@gmail.com",
                  "displayName": "Sarah Lin",
                  "avatarUrl": "http://insecure.example.com/photo.png"
                }
                """.trimIndent()
            )
        )
        val claimRes = repository.signIn(
            AuthSignInRequest.GoogleIdToken(
                idToken = googleIdWithPicture,
                fallbackAvatarUrl = "http://also-insecure.example.com/photo.png"
            )
        ) as AuthResult.Success
        assertEquals(
            "https://lh3.googleusercontent.com/a/token-claim=s96-c",
            claimRes.session.user.avatarUrl
        )
    }

    @Test
    fun serverAvailabilityChecker_reportsAvailableOn200AndUnavailableOn503() = runTest {
        val checker = BackendServerAvailabilityChecker(authApi, ApiErrorParser())

        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"status":"UP"}"""))
        assertEquals(ServerAvailability.Available, checker.checkAvailability())

        server.enqueue(MockResponse().setResponseCode(503).setBody("<html>Waking up</html>"))
        val unavailable = checker.checkAvailability()
        assertTrue(unavailable is ServerAvailability.Unavailable)
        assertEquals(
            ApiErrorParser.SERVER_UNAVAILABLE_WAKING_MESSAGE,
            (unavailable as ServerAvailability.Unavailable).message
        )
    }

    private fun buildUnsignedJwt(expSeconds: Long, picture: String? = null): String {
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val header = encoder.encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val pictureField = if (picture != null) ""","picture":"$picture"""" else ""
        val payload = encoder.encodeToString(
            """{"sub":"user-1","exp":$expSeconds$pictureField}""".toByteArray()
        )
        return "$header.$payload.sig"
    }
}
