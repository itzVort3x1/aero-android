package com.aero.travel.data.trips

import com.aero.travel.data.network.AeroNetworkFactory
import com.aero.travel.data.network.ApiErrorParser
import com.aero.travel.domain.auth.AuthProvider
import com.aero.travel.domain.auth.AuthRepository
import com.aero.travel.domain.auth.AuthResult
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.auth.AuthSignInRequest
import com.aero.travel.domain.trips.AddStopInput
import com.aero.travel.domain.trips.AiDraftDay
import com.aero.travel.domain.trips.AiDraftStop
import com.aero.travel.domain.trips.AiDraftTrip
import com.aero.travel.domain.trips.DefaultPromptCatalog
import com.aero.travel.domain.trips.GroupPoll
import com.aero.travel.domain.trips.PollOption
import com.aero.travel.domain.trips.PromptSelectionMode
import com.aero.travel.domain.trips.StopRichMetadataCodec
import com.aero.travel.domain.trips.TripRole
import com.aero.travel.domain.trips.TripStopType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RemoteTripRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var fakeAuth: FakeAuthRepo
    private lateinit var cacheStore: InMemoryTripCacheStore
    private lateinit var repository: RemoteTripRepository

    private class FakeAuthRepo : AuthRepository {
        override val session: StateFlow<AuthSession?> = MutableStateFlow<AuthSession?>(null)
        override val sessionExpiredEvents: SharedFlow<String> = MutableSharedFlow()
        var unauthorizedCount = 0

        override suspend fun restoreSession(): AuthSession? = null
        override suspend fun signIn(request: AuthSignInRequest): AuthResult = AuthResult.Cancelled
        override suspend fun verifyAuthenticatedTrips(): Result<Int> = Result.success(0)
        override suspend fun handleUnauthorized() {
            unauthorizedCount++
        }
        override suspend fun signOut() {}
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        fakeAuth = FakeAuthRepo()
        cacheStore = InMemoryTripCacheStore()

        val client = AeroNetworkFactory.createOkHttpClient(
            appVersion = "1.0-test",
            tokenProvider = { "test.jwt.token" },
            onUnauthorized = {}
        )
        val retrofit = AeroNetworkFactory.createRetrofit(
            baseUrl = server.url("/").toString(),
            okHttpClient = client
        )
        repository = RemoteTripRepository(
            tripsApi = retrofit.create(AeroTripsApi::class.java),
            cacheStore = cacheStore,
            authRepository = fakeAuth,
            errorParser = ApiErrorParser()
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun createBlankTripImportDraftAndUpsertStop_updateRemoteAndOfflineCache() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "id": "trip-1",
                  "title": "Summer in Kyoto",
                  "destination": "Kyoto, Japan",
                  "startDate": "2026-10-12",
                  "endDate": "2026-10-13",
                  "viewerRole": "OWNER",
                  "days": [
                    {"id": "day-1", "tripId": "trip-1", "dayNumber": 1, "tripDate": "2026-10-12", "label": "Day 1"}
                  ],
                  "stops": []
                }
                """.trimIndent()
            )
        )

        val blankResult = repository.createBlankTrip(
            title = "Summer in Kyoto",
            destination = "Kyoto, Japan",
            startDate = "2026-10-12",
            endDate = "2026-10-13"
        )
        assertTrue(blankResult.isSuccess)
        assertEquals("trip-1", blankResult.getOrThrow().id)
        assertEquals(1, repository.trips.value.size)

        val createReq = server.takeRequest()
        assertEquals("/api/trips", createReq.path)
        assertEquals("Bearer test.jwt.token", createReq.getHeader("Authorization"))
        assertTrue(createReq.body.readUtf8().contains("Summer in Kyoto"))

        // Import structured AI draft
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "id": "trip-2",
                  "title": "Kyoto AI",
                  "destination": "Kyoto, Japan",
                  "startDate": "2026-10-12",
                  "endDate": "2026-10-12",
                  "viewerRole": "OWNER",
                  "days": [
                    {"id": "day-2", "tripId": "trip-2", "dayNumber": 1, "tripDate": "2026-10-12", "label": "Arashiyama"}
                  ],
                  "stops": [
                    {"id": "stop-1", "dayId": "day-2", "stopType": "ACTIVITY", "title": "Bamboo Grove", "sortOrder": 0}
                  ]
                }
                """.trimIndent()
            )
        )

        val draft = AiDraftTrip(
            title = "Kyoto AI",
            destination = "Kyoto, Japan",
            startDate = "2026-10-12",
            endDate = "2026-10-12",
            days = listOf(
                AiDraftDay(
                    dayNumber = 1,
                    label = "Arashiyama",
                    stops = listOf(AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Bamboo Grove"))
                )
            )
        )
        val imported = repository.importDraft(draft)
        assertTrue(imported.isSuccess)
        assertEquals(1, imported.getOrThrow().stops.size)
        assertEquals("/api/trips/import/ai-json", server.takeRequest().path)

        // Add stop via /sync
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"serverTime":"2026-10-12T00:00:00Z","appliedCount":1}"""))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "id": "trip-2",
                  "title": "Kyoto AI",
                  "destination": "Kyoto, Japan",
                  "startDate": "2026-10-12",
                  "endDate": "2026-10-12",
                  "viewerRole": "OWNER",
                  "days": [{"id": "day-2", "tripId": "trip-2", "dayNumber": 1, "tripDate": "2026-10-12", "label": "Arashiyama"}],
                  "stops": [
                    {"id": "stop-1", "dayId": "day-2", "stopType": "ACTIVITY", "title": "Bamboo Grove", "sortOrder": 0},
                    {"id": "stop-2", "dayId": "day-2", "stopType": "FOOD", "title": "Nishiki Ramen", "sortOrder": 1}
                  ]
                }
                """.trimIndent()
            )
        )
        val synced = repository.upsertStop(
            tripId = "trip-2",
            dayId = "day-2",
            dayDateIso = "2026-10-12",
            stopId = null,
            input = AddStopInput(TripStopType.FOOD, "Nishiki Ramen", "Spicy broth", "12:30"),
            sortOrder = 1
        )
        assertTrue(synced.isSuccess)
        assertEquals(2, synced.getOrThrow().stops.size)

        val syncReq = server.takeRequest()
        assertEquals("/api/trips/trip-2/sync", syncReq.path)
        assertTrue(syncReq.body.readUtf8().contains("UPSERT_STOP"))
        assertEquals("/api/trips/trip-2", server.takeRequest().path)

        // Offline fallback serves cached trip detail when server errors
        server.enqueue(MockResponse().setResponseCode(500))
        val offlineDetail = repository.getTripDetail("trip-2")
        assertTrue(offlineDetail.isSuccess)
        assertEquals(2, offlineDetail.getOrThrow().stops.size)
    }

    @Test
    fun voteGroupPollPresenceAndShareLink_persistLocallyAndSyncBackend() = runTest {
        val encodedNotes = StopRichMetadataCodec.encode(
            visibleNotes = "Lunch vote",
            groupPoll = GroupPoll(
                question = "Lunch Consensus: Soba or Kaiseki?",
                options = listOf(
                    PollOption("A", "Yoshimura River Soba", baseVotes = 2),
                    PollOption("B", "Shoraian Tofu Kaiseki", baseVotes = 1)
                ),
                selectedOptionId = "A"
            ),
            districtLabel = "GROUP POLL"
        )!!
        val jsonEscapedNotes = kotlinx.serialization.json.Json.encodeToString(
            kotlinx.serialization.serializer<String>(),
            encodedNotes
        )

        val tripJson = """
            {
              "id": "trip-poll",
              "title": "Kyoto Food Trip",
              "destination": "Kyoto, Japan",
              "startDate": "2026-10-12",
              "endDate": "2026-10-12",
              "viewerRole": "OWNER",
              "days": [{"id": "d1", "tripId": "trip-poll", "dayNumber": 1, "tripDate": "2026-10-12", "label": "Arashiyama"}],
              "stops": [{"id": "s1", "dayId": "d1", "stopType": "FOOD", "title": "Lunch Consensus: Soba or Kaiseki?", "notes": $jsonEscapedNotes, "sortOrder": 0}]
            }
        """.trimIndent()

        // 1) Load detail
        server.enqueue(MockResponse().setResponseCode(200).setBody(tripJson))
        val initial = repository.getTripDetail("trip-poll").getOrThrow()
        assertEquals("A", initial.stops.first().groupPoll?.selectedOptionId)

        // 2) Vote Option B -> outbox sync + refreshed detail
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"serverTime":"2026-10-12T00:00:00Z","appliedCount":1}"""))
        server.enqueue(MockResponse().setResponseCode(200).setBody(tripJson))
        val voted = repository.voteGroupPoll("trip-poll", "s1", "B").getOrThrow()
        assertEquals("B", voted.stops.first().groupPoll?.selectedOptionId)
        assertEquals(50, voted.stops.first().groupPoll?.percentageFor(voted.stops.first().groupPoll!!.options[1]))
        server.takeRequest() // GET detail
        val voteSyncReq = server.takeRequest()
        assertEquals("/api/trips/trip-poll/sync", voteSyncReq.path)
        server.takeRequest() // refreshed GET

        // 3) Presence heartbeat & Share link
        server.enqueue(MockResponse().setResponseCode(200).setBody("""[{"userId":"u2","displayName":"Ken","activeScreen":"timeline"}]"""))
        val viewers = repository.pingPresence("trip-poll", "timeline")
        assertEquals(1, viewers.size)
        assertEquals("Ken", viewers.first().displayName)
        assertEquals("/api/trips/trip-poll/presence/heartbeat", server.takeRequest().path)

        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"token":"tok123","sharePath":"/api/shared/tok123","expiresAt":"2026-10-19T00:00:00Z"}"""))
        val share = repository.createShareLink("trip-poll", TripRole.VIEWER).getOrThrow()
        assertTrue(share.fullShareUrl.endsWith("/api/shared/tok123"))
        assertEquals("/api/trips/trip-poll/share-link", server.takeRequest().path)

        // 4) Cross-day move uses atomic DELETE_STOP + UPSERT_STOP batch so backend updates dayId cleanly
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"serverTime":"2026-10-12T00:00:00Z","appliedCount":2}"""))
        server.enqueue(MockResponse().setResponseCode(200).setBody(tripJson))
        val stopToMove = voted.stops.first()
        val moved = repository.moveStopToDay(
            tripId = "trip-poll",
            stop = stopToMove,
            targetDayId = "d2",
            targetDayDateIso = "2026-10-13",
            input = stopToMove.toUpsertInput()
        )
        assertTrue(moved.isSuccess)
        val moveSyncBody = server.takeRequest().body.readUtf8()
        assertTrue(moveSyncBody.contains("DELETE_STOP"))
        assertTrue(moveSyncBody.contains("UPSERT_STOP"))
        assertTrue(moveSyncBody.contains("\"dayId\":\"d2\""))
    }

    @Test
    fun unauthorizedTripsResponse_notifiesAuthRepository() = runTest {
        server.enqueue(MockResponse().setResponseCode(401))
        val res = repository.refreshTrips()
        assertTrue(res.isFailure)
        assertEquals(1, fakeAuth.unauthorizedCount)
    }

    @Test
    fun promptCatalog_fetchesCachesHandles304FallsBackOfflineAndSendsCategorySelections() = runTest {
        // Uncached offline start returns instant bundled catalog matching V2 seed
        assertEquals(2, repository.loadCachedPromptCatalog().categories.size)

        // 1) Backend returns dynamic 3rd category ("pace")
        val serverCatalogJson = """
            {
              "versionHash": 987654,
              "categories": [
                {
                  "key": "pace",
                  "title": "TRIP PACE",
                  "selectionMode": "SINGLE",
                  "hintLabel": "SINGLE CHOICE",
                  "promptLabel": "Pace",
                  "sortOrder": 3,
                  "options": [
                    {"id": "packed", "label": "Packed", "promptValue": "packed", "isDefault": false, "sortOrder": 2},
                    {"id": "relaxed", "label": "Relaxed", "promptValue": "relaxed", "isDefault": true, "sortOrder": 1}
                  ]
                },
                {
                  "key": "interests",
                  "title": "INTERESTS & VIBES",
                  "selectionMode": "MULTI",
                  "hintLabel": "MULTI-SELECT",
                  "promptLabel": "Interests",
                  "sortOrder": 1,
                  "options": [
                    {"id": "food", "label": "Food", "promptValue": "Food", "isDefault": true, "sortOrder": 1}
                  ]
                }
              ]
            }
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(serverCatalogJson))

        val refreshed = repository.refreshPromptCatalog().getOrThrow()
        assertEquals(987654L, refreshed.versionHash)
        // Sorted by sortOrder ascending -> interests (1), pace (3)
        assertEquals(listOf("interests", "pace"), refreshed.categories.map { it.key })
        assertEquals(PromptSelectionMode.SINGLE, refreshed.categories[1].selectionMode)
        assertEquals(listOf("relaxed", "packed"), refreshed.categories[1].options.map { it.id })
        assertEquals("/api/trips/import/categories", server.takeRequest().path)

        // 2) Subsequent refresh sends If-None-Match ETag and keeps cached catalog on 304
        server.enqueue(MockResponse().setResponseCode(304))
        val notModified = repository.refreshPromptCatalog().getOrThrow()
        assertEquals(2, notModified.categories.size)
        val conditionalReq = server.takeRequest()
        assertEquals("\"987654\"", conditionalReq.getHeader("If-None-Match"))

        // 3) Network 500 falls back to last cached server catalog cleanly
        server.enqueue(MockResponse().setResponseCode(500))
        val offlineFallback = repository.refreshPromptCatalog().getOrThrow()
        assertEquals(listOf("interests", "pace"), offlineFallback.categories.map { it.key })
        server.takeRequest()

        // 4) buildAiPrompt sends dynamic categorySelections + legacy compatibility fields
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"promptText":"Server dynamic prompt","claudePrefillUrl":"https://claude.ai/new?q=ok","chatgptPrefillUrl":"https://chatgpt.com/?q=ok"}"""
            )
        )
        val promptBundle = repository.buildAiPrompt(
            destination = "Kyoto, Japan",
            startDate = "2026-10-12",
            endDate = "2026-10-16",
            categories = refreshed.categories,
            selections = mapOf("interests" to setOf("food"), "pace" to setOf("relaxed"))
        )
        assertEquals("Server dynamic prompt", promptBundle.promptText)
        val promptReq = server.takeRequest()
        assertEquals("/api/trips/import/prompt", promptReq.path)
        val promptBody = promptReq.body.readUtf8()
        assertTrue(promptBody.contains("\"categorySelections\""))
        assertTrue(promptBody.contains("\"pace\":[\"relaxed\"]"))
        assertTrue(promptBody.contains("\"interests\":\"Food\""))

        // 5) Sign-out cache clear reverts cached catalog cleanly to DefaultPromptCatalog
        repository.clearLocalCache()
        assertEquals(DefaultPromptCatalog.catalog(), repository.loadCachedPromptCatalog())
    }
}
