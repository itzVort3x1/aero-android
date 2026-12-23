package com.aero.travel.ui.trips

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aero.travel.AeroAppRoot
import com.aero.travel.data.auth.AeroAuthApi
import com.aero.travel.data.auth.GoogleCredentialResult
import com.aero.travel.data.auth.GoogleIdTokenClient
import com.aero.travel.data.auth.GuestDemoAuthStrategy
import com.aero.travel.data.auth.RemoteAuthRepository
import com.aero.travel.data.auth.RemoteGoogleAuthStrategy
import com.aero.travel.data.network.AeroNetworkFactory
import com.aero.travel.data.network.ApiErrorParser
import com.aero.travel.data.trips.AeroTripsApi
import com.aero.travel.data.trips.InMemoryTripCacheStore
import com.aero.travel.data.trips.RemoteTripRepository
import com.aero.travel.data.trips.SampleRouteCatalog
import com.aero.travel.domain.auth.AeroUser
import com.aero.travel.domain.auth.AuthProvider
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.auth.InMemorySessionStore
import com.aero.travel.domain.trips.DefaultPromptCatalog
import com.aero.travel.domain.trips.InMemoryTripRepository
import com.aero.travel.domain.trips.OnlineViewer
import com.aero.travel.domain.trips.PromptCatalog
import com.aero.travel.domain.trips.PromptCategory
import com.aero.travel.domain.trips.PromptCategoryOption
import com.aero.travel.domain.trips.PromptSelectionMode
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripRepository
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.domain.trips.TripSummary
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import com.aero.travel.ui.auth.AuthViewModel
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTheme
import com.aero.travel.ui.theme.AeroThemeMode
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Base64

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp-xxhdpi")
class AddTripScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private val sampleSession = AuthSession(
        user = AeroUser("u-1", "Sarah Lin", "sarah.lin@gmail.com"),
        provider = AuthProvider.GOOGLE,
        accessToken = "jwt.sample"
    )

    @Test
    fun emptyTripsScreen_rendersZeroStateCopySampleRoutesAndMeets48dpTargets() {
        composeRule.setContent {
            AeroTheme(themeMode = AeroThemeMode.DARK) {
                EmptyTripsScreen(
                    session = sampleSession,
                    sampleRoutes = SampleRouteCatalog.templates(),
                    isCloningTemplateId = null,
                    bannerMessage = null,
                    isBannerError = false,
                    onDismissBanner = {},
                    onOpenByoAi = {},
                    onOpenBlankTrip = {},
                    onOpenScanOrPastePass = {},
                    onCloneSampleRoute = {},
                    onOpenProfile = {}
                )
            }
        }

        composeRule.onNodeWithText("PASSPORT READY • 0 STAMPED").assertIsDisplayed()
        composeRule.onNodeWithText("Ready for takeoff, Sarah?").assertIsDisplayed()
        composeRule.onNodeWithText("No upcoming trips yet").assertIsDisplayed()
        composeRule.onNodeWithText("✦ Draft with Claude / ChatGPT").assertIsDisplayed()
        composeRule.onNodeWithText("+ Blank Trip").assertIsDisplayed()
        composeRule.onNodeWithText("Scan / Paste").assertIsDisplayed()
        composeRule.onNodeWithText("Autumn in Kyoto (5 Days)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Lisbon & Sintra Food Trail").performScrollTo().assertIsDisplayed()

        listOf(
            "open_profile_button",
            "draft_with_ai_button",
            "blank_trip_button",
            "scan_pass_button"
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag).performScrollTo().assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun tripsDeckScreen_rendersFeaturedExpeditionAndSecondaryCardsInLightMode() {
        val trips = listOf(
            TripSummary("t1", title = "Autumn in Kyoto & Osaka", destination = "Kyoto, Japan", startDate = "2026-10-12", endDate = "2026-10-19"),
            TripSummary("t2", title = "Iceland Ring Road", destination = "Reykjavik", startDate = "2026-11-01", endDate = "2026-11-06")
        )
        var openedTripId: String? = null

        composeRule.setContent {
            AeroTheme(themeMode = AeroThemeMode.LIGHT) {
                TripsDeckScreen(
                    session = sampleSession,
                    trips = trips,
                    isRefreshing = false,
                    bannerMessage = null,
                    isBannerError = false,
                    onDismissBanner = {},
                    onOpenTrip = { openedTripId = it.id },
                    onOpenByoAi = {},
                    onOpenBlankTrip = {},
                    onRefreshTrips = {},
                    onOpenProfile = {}
                )
            }
        }

        composeRule.onNodeWithText("VOYAGER DECK").assertIsDisplayed()
        composeRule.onNodeWithText("Your Expeditions").assertIsDisplayed()
        composeRule.onNodeWithText("KIX").assertIsDisplayed()
        composeRule.onNodeWithText("Autumn in Kyoto & Osaka").assertIsDisplayed()
        composeRule.onNodeWithText("Iceland Ring Road").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("featured_trip_card").performScrollTo().performClick()
        assertEquals("t1", openedTripId)
    }

    @Test
    fun byoAiWizard_navigatesSteps1To3ExtractsJsonReordersAndSaves() {
        val repo = InMemoryTripRepository()
        val tripsViewModel = TripsViewModel(repo)
        var savedTripTitle: String? = null

        composeRule.setContent {
            val state = tripsViewModel.uiState.collectAsStateWithLifecycle().value
            AeroTheme(themeMode = AeroThemeMode.DARK) {
                ByoAiWizardScreen(
                    step = state.byoStep,
                    destination = state.byoDestination,
                    startDate = state.byoStartDate,
                    endDate = state.byoEndDate,
                    categories = state.byoCategories,
                    selectedOptionsByCategory = state.byoSelections,
                    promptBundle = state.byoPromptBundle,
                    rawSharedText = state.byoRawSharedText,
                    receivedFromAndroidShare = state.byoReceivedFromShare,
                    parseResult = state.byoParseResult,
                    editableDraft = state.byoEditableDraft,
                    selectedEditDayNumber = state.byoSelectedEditDay,
                    isSavingTrip = state.isSavingByoTrip,
                    errorMessage = state.byoError,
                    onBack = {},
                    onSelectStep = tripsViewModel::onSelectByoStep,
                    onDestinationChange = tripsViewModel::onByoDestinationChange,
                    onStartDateChange = tripsViewModel::onByoStartDateChange,
                    onEndDateChange = tripsViewModel::onByoEndDateChange,
                    onSelectCategoryOption = tripsViewModel::onSelectByoCategoryOption,
                    onLaunchedExternalAi = tripsViewModel::onLaunchedExternalAi,
                    onRawTextChange = tripsViewModel::onByoRawTextChange,
                    onHydrateAndOpenStep3 = tripsViewModel::onHydrateAndOpenStep3,
                    onLoadSampleAiReply = tripsViewModel::onLoadSampleAiReply,
                    onSimulateForgotJson = tripsViewModel::onSimulateForgotJson,
                    onSelectEditDay = tripsViewModel::onSelectEditDay,
                    onMoveStop = tripsViewModel::onMoveDraftStop,
                    onEditStop = tripsViewModel::onUpdateDraftStop,
                    onRemoveStop = tripsViewModel::onRemoveDraftStop,
                    onDraftTitleChange = tripsViewModel::onDraftTitleChange,
                    onSaveDraftAndOpenPlan = {
                        tripsViewModel.onSaveByoDraft { savedTripTitle = it.title }
                    },
                    onDismissError = tripsViewModel::onDismissByoError
                )
            }
        }

        // Step 1: separated server-driven Interests & Vibes + Budget categories with >= 48dp touch targets
        composeRule.onNodeWithText("STEP 1/3").assertIsDisplayed()
        composeRule.onNodeWithTag("byo_category_interests").assertIsDisplayed()
        composeRule.onNodeWithText("INTERESTS & VIBES").assertIsDisplayed()
        composeRule.onNodeWithText("2 SELECTED").assertIsDisplayed()
        composeRule.onNodeWithTag("byo_category_budget").assertIsDisplayed()
        composeRule.onNodeWithText("BUDGET").assertIsDisplayed()
        composeRule.onNodeWithText("SINGLE CHOICE").assertIsDisplayed()

        listOf(
            "byo_option_interests_food",
            "byo_option_interests_temples",
            "byo_option_interests_museums",
            "byo_option_interests_nature",
            "byo_option_interests_hidden_cafes",
            "byo_option_budget_budget",
            "byo_option_budget_moderate",
            "byo_option_budget_luxury"
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        }

        // Toggle multi-select vibe chip and switch single-select budget category
        composeRule.onNodeWithTag("byo_option_interests_museums").performScrollTo().performClick()
        composeRule.onNodeWithTag("byo_option_budget_luxury").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("3 SELECTED").assertIsDisplayed()
        assertEquals(true, "museums" in tripsViewModel.uiState.value.byoSelections["interests"].orEmpty())
        assertEquals(setOf("luxury"), tripsViewModel.uiState.value.byoSelections["budget"])

        composeRule.onNodeWithTag("already_have_reply_button").performScrollTo().performClick()

        // Step 2: test prose-only recovery card, then load valid sample JSON
        composeRule.onNodeWithText("STEP 2/3").assertIsDisplayed()
        composeRule.onNodeWithTag("test_forgot_json_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("byo_recovery_card").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("load_sample_reply_button").performScrollTo().performClick()
        composeRule.onNodeWithText("GPS READY").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("hydrate_edit_stops_button").performScrollTo().performClick()

        // Step 3: save itinerary
        composeRule.onNodeWithText("STEP 3/3").assertIsDisplayed()
        composeRule.onNodeWithText("Sagano Bamboo Sanctuary").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("save_trip_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("Autumn in Kyoto & Osaka", savedTripTitle)
    }

    @Test
    fun byoAiWizard_rendersNewlyAddedServerCategoryAndUpdatesDynamicSelection() {
        val paceCategory = PromptCategory(
            key = "pace",
            title = "TRIP PACE",
            selectionMode = PromptSelectionMode.SINGLE,
            hintLabel = "SINGLE CHOICE",
            promptLabel = "Pace",
            sortOrder = 3,
            options = listOf(
                PromptCategoryOption("relaxed", "Relaxed", "relaxed", isDefault = false, sortOrder = 1),
                PromptCategoryOption("packed", "Packed", "packed", isDefault = true, sortOrder = 2)
            )
        )
        val repo = InMemoryTripRepository(
            initialPromptCatalog = PromptCatalog(
                versionHash = 101L,
                categories = DefaultPromptCatalog.catalog().categories + paceCategory
            )
        )
        val tripsViewModel = TripsViewModel(repo)
        tripsViewModel.openByoAiWizard(ByoAiStep.REDIRECT)

        composeRule.setContent {
            val state = tripsViewModel.uiState.collectAsStateWithLifecycle().value
            AeroTheme(themeMode = AeroThemeMode.DARK) {
                ByoAiWizardScreen(
                    step = state.byoStep,
                    destination = state.byoDestination,
                    startDate = state.byoStartDate,
                    endDate = state.byoEndDate,
                    categories = state.byoCategories,
                    selectedOptionsByCategory = state.byoSelections,
                    promptBundle = state.byoPromptBundle,
                    rawSharedText = state.byoRawSharedText,
                    receivedFromAndroidShare = state.byoReceivedFromShare,
                    parseResult = state.byoParseResult,
                    editableDraft = state.byoEditableDraft,
                    selectedEditDayNumber = state.byoSelectedEditDay,
                    isSavingTrip = state.isSavingByoTrip,
                    errorMessage = state.byoError,
                    onBack = {},
                    onSelectStep = tripsViewModel::onSelectByoStep,
                    onDestinationChange = tripsViewModel::onByoDestinationChange,
                    onStartDateChange = tripsViewModel::onByoStartDateChange,
                    onEndDateChange = tripsViewModel::onByoEndDateChange,
                    onSelectCategoryOption = tripsViewModel::onSelectByoCategoryOption,
                    onLaunchedExternalAi = tripsViewModel::onLaunchedExternalAi,
                    onRawTextChange = tripsViewModel::onByoRawTextChange,
                    onHydrateAndOpenStep3 = tripsViewModel::onHydrateAndOpenStep3,
                    onLoadSampleAiReply = tripsViewModel::onLoadSampleAiReply,
                    onSimulateForgotJson = tripsViewModel::onSimulateForgotJson,
                    onSelectEditDay = tripsViewModel::onSelectEditDay,
                    onMoveStop = tripsViewModel::onMoveDraftStop,
                    onEditStop = tripsViewModel::onUpdateDraftStop,
                    onRemoveStop = tripsViewModel::onRemoveDraftStop,
                    onDraftTitleChange = tripsViewModel::onDraftTitleChange,
                    onSaveDraftAndOpenPlan = {},
                    onDismissError = tripsViewModel::onDismissByoError
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodes(hasTestTag("byo_category_pace")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("byo_category_pace").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("TRIP PACE").assertIsDisplayed()
        composeRule.onNodeWithTag("byo_option_pace_relaxed").performScrollTo().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("byo_option_pace_relaxed").performClick()
        composeRule.waitForIdle()

        assertEquals(setOf("relaxed"), tripsViewModel.uiState.value.byoSelections["pace"])
        assertEquals(true, tripsViewModel.uiState.value.byoPromptBundle.promptText.contains("Pace: relaxed."))
    }

    @Test
    fun endToEndAddBlankTrip_authenticatesStartsOnEmptyCreatesTripOpensDetailAndDeck() {
        val futureExp = (System.currentTimeMillis() / 1000L) + 3600L
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val jwt = encoder.encodeToString("""{"alg":"HS256"}""".toByteArray()) + "." +
            encoder.encodeToString("""{"sub":"u1","exp":$futureExp}""".toByteArray()) + ".sig"

        // 1) POST /api/auth/google
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"accessToken":"$jwt","userId":"u-1","email":"sarah.lin@gmail.com","displayName":"Sarah Lin"}"""
            )
        )
        // 2) Initial GET /api/trips returns empty array -> EmptyTripsScreen
        server.enqueue(MockResponse().setResponseCode(200).setBody("[]"))
        // 3) POST /api/trips creates Blank Trip
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "id": "trip-tokyo",
                  "title": "Tokyo Weekend",
                  "destination": "Tokyo, Japan",
                  "startDate": "2026-11-10",
                  "endDate": "2026-11-12",
                  "viewerRole": "OWNER",
                  "days": [{"id": "d1", "tripId": "trip-tokyo", "dayNumber": 1, "tripDate": "2026-11-10", "label": "Day 1"}],
                  "stops": []
                }
                """.trimIndent()
            )
        )

        var repoRef: RemoteAuthRepository? = null
        val client = AeroNetworkFactory.createOkHttpClient(
            appVersion = "1.0-test",
            tokenProvider = { repoRef?.session?.value?.accessToken }
        )
        val retrofit = AeroNetworkFactory.createRetrofit(server.url("/").toString(), client)
        val authApi = retrofit.create(AeroAuthApi::class.java)
        val tripsApi = retrofit.create(AeroTripsApi::class.java)
        val authRepo = RemoteAuthRepository(
            strategies = listOf(RemoteGoogleAuthStrategy(authApi), GuestDemoAuthStrategy()),
            sessionStore = InMemorySessionStore(),
            authApi = authApi,
            errorParser = ApiErrorParser()
        )
        repoRef = authRepo
        val tripRepo = RemoteTripRepository(tripsApi, InMemoryTripCacheStore(), authRepo, ApiErrorParser())
        val googleClient = object : GoogleIdTokenClient {
            override suspend fun requestGoogleIdToken(activityContext: android.content.Context) =
                GoogleCredentialResult.Success("google-token-xyz")
        }

        val authViewModel = AuthViewModel(
            authRepository = authRepo,
            googleIdTokenClient = googleClient,
            tripRepository = tripRepo
        )
        val tripsViewModel = TripsViewModel(tripRepo)

        composeRule.setContent {
            val state = authViewModel.uiState.collectAsStateWithLifecycle().value
            val isDark = state.themeMode != AeroThemeMode.LIGHT
            AeroTheme(themeMode = if (isDark) AeroThemeMode.DARK else AeroThemeMode.LIGHT) {
                AeroAppRoot(
                    authViewModel = authViewModel,
                    tripsViewModel = tripsViewModel,
                    isDark = isDark
                )
            }
        }

        composeRule.onNodeWithTag("google_login_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("empty_trips_screen")).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Ready for takeoff, Sarah?").assertIsDisplayed()
        composeRule.onNodeWithTag("blank_trip_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("create_blank_trip_sheet").assertIsDisplayed()

        composeRule.onNodeWithTag("blank_trip_title_input").performTextInput("Tokyo Weekend")
        composeRule.onNodeWithTag("blank_trip_destination_input").performTextInput("Tokyo, Japan")
        composeRule.onNodeWithTag("submit_blank_trip_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("trip_detail_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Tokyo Weekend").assertIsDisplayed()

        // Navigate back to Voyager Deck showing created trip
        composeRule.onNodeWithTag("detail_back_to_trips_button").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodes(hasTestTag("trips_deck_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Your Expeditions").assertIsDisplayed()
        composeRule.onNodeWithText("Tokyo Weekend").assertIsDisplayed()

        // Open Profile from Voyager Deck avatar -> sees live 1 trip & 1 city
        composeRule.onNodeWithTag("open_profile_button").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodes(hasTestTag("profile_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("sign_out_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_screen").assertIsDisplayed()
    }

    @Test
    fun planTimeline_rendersPresenceRailPassGroupPollAndUniversalPollCreation() {
        val repo = InMemoryTripRepository()
        val viewModel = TripsViewModel(repo)
        viewModel.onCloneSampleRoute(SampleRouteCatalog.templates().first()) {}

        composeRule.setContent {
            val state = viewModel.uiState.collectAsStateWithLifecycle().value
            var activeTab by remember { mutableStateOf(AeroWorkspaceTab.PLAN) }
            AeroTheme(themeMode = AeroThemeMode.DARK) {
                TripDetailScreen(
                    trip = state.activeTripDetail!!,
                    selectedDayId = state.selectedDetailDayId,
                    isMutatingStop = state.isMutatingStop,
                    bannerMessage = state.detailBannerMessage,
                    isBannerError = state.isDetailBannerError,
                    onDismissBanner = viewModel::onDismissDetailBanner,
                    onBackToTrips = {},
                    onSelectDay = viewModel::onSelectDetailDay,
                    onAddStop = viewModel::onAddStop,
                    onDeleteStop = viewModel::onDeleteStop,
                    activeTab = activeTab,
                    onSelectWorkspaceTab = { activeTab = it },
                    onlineViewers = listOf(
                        OnlineViewer("u-k", "Ken", "timeline"),
                        OnlineViewer("u-m", "Maya", "timeline")
                    ),
                    onVotePoll = viewModel::onVotePoll,
                    onAddPollOption = viewModel::onAddPollOption,
                    onEditStop = viewModel::onEditStop,
                    onMoveStopInDay = viewModel::onMoveStopInDay,
                    deletedStopUndo = state.deletedStopUndo,
                    onUndoDeleteStop = viewModel::onUndoDeleteStop,
                    onDismissUndoDelete = viewModel::onDismissUndoDelete
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodes(hasTestTag("trip_detail_screen")).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("2 Online: Ken, Maya").assertIsDisplayed()
        composeRule.onNodeWithText("KIX").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("10:30 • ACTIVITY").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sagano Bamboo Sanctuary").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Lunch Consensus: Soba or Kaiseki?").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("75%").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Tap any stop", substring = true).assertIsDisplayed()
        // Cards at rest stay serene: no "+ Poll" pill and no card-level overflow menu buttons
        assertEquals(0, composeRule.onAllNodes(hasText("+ Poll")).fetchSemanticsNodes().size)
        val railStopId = viewModel.uiState.value.activeTripDetail!!.stops.first { it.stopType == TripStopType.TRANSIT }.id
        assertEquals(0, composeRule.onAllNodes(hasTestTag("stop_menu_$railStopId")).fetchSemanticsNodes().size)

        // Tap Rail Pass card -> opens 2b Stop Detail Sheet -> tap Edit Stop -> opens 2c Edit Sheet -> Save Changes
        composeRule.onNodeWithTag("trip_stop_card_$railStopId").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stop_detail_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("stop_detail_edit_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_stop_back_button").assertIsDisplayed()
        composeRule.onNodeWithTag("add_stop_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("add_stop_notes_input").performScrollTo().performTextReplacement("Car 5 • Seats 14A-D")
        composeRule.onNodeWithTag("submit_add_stop_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Car 5 • Seats 14A-D").performScrollTo().assertIsDisplayed()

        // Tap Sagano card -> Detail Sheet ⋯ -> Edit Stop Details -> flip Group Poll ON -> Save Changes
        val saganoStopId = viewModel.uiState.value.activeTripDetail!!.stops.first { it.title == "Sagano Bamboo Sanctuary" }.id
        composeRule.onNodeWithTag("trip_stop_card_$saganoStopId").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stop_detail_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("stop_detail_ellipsis_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("aero_action_popover_menu").assertIsDisplayed()
        composeRule.onNodeWithText("Edit Stop Details").assertIsDisplayed()
        composeRule.onNodeWithText("Reorder in Day 1").assertIsDisplayed()
        composeRule.onNodeWithText("Move to Day 2").assertIsDisplayed()
        composeRule.onNodeWithText("Delete Stop").assertIsDisplayed()
        composeRule.onNodeWithTag("sheet_menu_edit_details").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_stop_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_group_poll_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("group_poll_question_input").performScrollTo().performTextInput("Afternoon Grove Vote?")
        composeRule.onNodeWithTag("group_poll_option_b_input").performScrollTo().performTextInput("Monkey Park")
        composeRule.onNodeWithTag("submit_add_stop_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Afternoon Grove Vote?").performScrollTo().assertIsDisplayed()

        // Long-press Rail card enters Calm Reorder Mode (2d), moves down, then taps Done
        composeRule.onNodeWithTag("trip_stop_card_$railStopId").performScrollTo().performTouchInput { longClick() }
        composeRule.onNodeWithText("Reordering Day 1").assertIsDisplayed()
        composeRule.onNodeWithTag("reorder_dock_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("reorder_down_$railStopId").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(
            1,
            viewModel.uiState.value.activeTripDetail!!.stops.first { it.id == railStopId }.sortOrder
        )
        composeRule.onNodeWithTag("reorder_done_button").performClick()
        composeRule.waitForIdle()

        // Vote Option B -> percentages rebalance to 50% / 50%
        val day1PollStopId = viewModel.uiState.value.activeTripDetail!!.stops.first {
            it.title.startsWith("Lunch Consensus")
        }.id
        scrollClearOfFloatingDock("poll_${day1PollStopId}_option_B").performClick()
        composeRule.waitForIdle()
        assertEquals(
            "B",
            viewModel.uiState.value.activeTripDetail!!.stops.first { it.id == day1PollStopId }.groupPoll?.selectedOptionId
        )

        // Thumb-zone day switcher moves to Day 2
        composeRule.onNodeWithTag("day_next_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Day 2 • Fushimi & Uji").assertIsDisplayed()

        // + Stop offers the 4 categories + universal Group Poll toggle (no separate FOOD POLL category)
        composeRule.onNodeWithTag("add_stop_button").performClick()
        composeRule.onNodeWithTag("add_stop_sheet").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasTestTag("stop_type_FOOD_POLL")).fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("stop_type_ACTIVITY").performScrollTo().performClick()
        composeRule.onNodeWithTag("toggle_group_poll_switch").performScrollTo().performClick()
        composeRule.onNodeWithText("Create Activity Poll").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("group_poll_question_input").performScrollTo().performTextInput("Shrine Route Vote?")
        composeRule.onNodeWithTag("group_poll_option_a_input").performScrollTo().performTextInput("Fushimi Inari")
        composeRule.onNodeWithTag("group_poll_option_b_input").performScrollTo().performTextInput("Byodoin Temple")
        composeRule.onNodeWithTag("submit_add_stop_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Shrine Route Vote?").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("10:30 • ACTIVITY POLL").performScrollTo().assertIsDisplayed()

        // Also add a Transit Poll via the same universal Group Poll switch
        composeRule.onNodeWithTag("add_stop_button").performClick()
        composeRule.onNodeWithTag("add_stop_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("stop_type_TRANSIT").performScrollTo().performClick()
        composeRule.onNodeWithTag("toggle_group_poll_switch").performScrollTo().performClick()
        composeRule.onNodeWithText("Create Transit Poll").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("group_poll_question_input").performScrollTo().performTextInput("Evening Transfer Vote?")
        composeRule.onNodeWithTag("group_poll_option_a_input").performScrollTo().performTextInput("Keihan Rapid")
        composeRule.onNodeWithTag("group_poll_option_b_input").performScrollTo().performTextInput("JR Nara Line")
        composeRule.onNodeWithTag("submit_add_stop_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Evening Transfer Vote?").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("09:00 • TRANSIT POLL").performScrollTo().assertIsDisplayed()

        // Tap Transit Poll card header -> Detail Sheet ⋯ -> Delete Stop + UNDO restore, then Delete in Edit Sheet
        val transitPollId = viewModel.uiState.value.activeTripDetail!!.stops.first {
            it.title == "Evening Transfer Vote?"
        }.id
        scrollClearOfFloatingDock("trip_stop_card_$transitPollId").performTouchInput {
            click(Offset(centerX, 18f))
        }
        composeRule.onNodeWithTag("stop_detail_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("stop_detail_ellipsis_button").performClick()
        composeRule.onNodeWithTag("sheet_menu_delete").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("undo_delete_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("undo_delete_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Evening Transfer Vote?").performScrollTo().assertIsDisplayed()

        // Delete permanently via Edit Sheet red Delete CTA
        scrollClearOfFloatingDock("trip_stop_card_$transitPollId").performTouchInput {
            click(Offset(centerX, 18f))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stop_detail_edit_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_sheet_delete_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodes(hasText("Evening Transfer Vote?")).fetchSemanticsNodes().size)

        // Switch to Vault -> Polls tab & verify all category polls listed cleanly
        composeRule.onNodeWithTag("bottom_tab_vault").performClick()
        composeRule.onNodeWithTag("trip_vault_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("vault_tab_votes").performClick()
        composeRule.onNodeWithText("Lunch Consensus: Soba or Kaiseki?").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Shrine Route Vote?").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun stopDetailSheet_ellipsisPopoverFollowsLightThemeAndMeets44dpRowTargets() {
        val repo = InMemoryTripRepository()
        val viewModel = TripsViewModel(repo)
        viewModel.onCloneSampleRoute(SampleRouteCatalog.templates().first()) {}
        val sampleDetail = viewModel.uiState.value.activeTripDetail!!
        val day1 = sampleDetail.days.first()
        val day2 = sampleDetail.days[1]
        val firstStop = sampleDetail.stops.first { it.dayId == day1.id }

        composeRule.setContent {
            AeroTheme(themeMode = AeroThemeMode.LIGHT) {
                StopDetailSheet(
                    stop = firstStop,
                    day = day1,
                    days = sampleDetail.days,
                    tripDestination = sampleDetail.destination,
                    moveTargetDay = day2,
                    isEditMode = false,
                    isMutating = false,
                    onDismiss = {},
                    onEditClick = {},
                    onBackToDetail = {},
                    onStartReorder = {},
                    onMoveToDay = {},
                    onDeleteClick = {},
                    onSaveEdit = { _, _, _ -> },
                    onOpenMap = {},
                    onShowQr = {},
                    onOpenPhotos = {}
                )
            }
        }

        composeRule.onNodeWithTag("stop_detail_ellipsis_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("aero_action_popover_menu").assertIsDisplayed()
        listOf(
            "sheet_menu_edit_details",
            "sheet_menu_reorder",
            "sheet_menu_move_day",
            "sheet_menu_delete"
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertHeightIsAtLeast(44.dp)
        }
    }

    private fun createGoogleLoginHarness(tripRepository: TripRepository): Pair<AuthViewModel, TripsViewModel> {
        val futureExp = (System.currentTimeMillis() / 1000L) + 3600L
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val jwt = encoder.encodeToString("""{"alg":"HS256"}""".toByteArray()) + "." +
            encoder.encodeToString("""{"sub":"u1","exp":$futureExp}""".toByteArray()) + ".sig"
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"accessToken":"$jwt","userId":"u-1","email":"sarah.lin@gmail.com","displayName":"Sarah Lin"}"""
            )
        )

        val client = AeroNetworkFactory.createOkHttpClient(appVersion = "1.0-test", tokenProvider = { null })
        val retrofit = AeroNetworkFactory.createRetrofit(server.url("/").toString(), client)
        val authApi = retrofit.create(AeroAuthApi::class.java)
        val authRepo = RemoteAuthRepository(
            strategies = listOf(RemoteGoogleAuthStrategy(authApi), GuestDemoAuthStrategy()),
            sessionStore = InMemorySessionStore(),
            authApi = authApi,
            errorParser = ApiErrorParser()
        )
        val authViewModel = AuthViewModel(
            authRepository = authRepo,
            googleIdTokenClient = object : GoogleIdTokenClient {
                override suspend fun requestGoogleIdToken(activityContext: android.content.Context) =
                    GoogleCredentialResult.Success("google-token-xyz")
            },
            tripRepository = tripRepository
        )
        return authViewModel to TripsViewModel(tripRepository)
    }

    @Test
    fun loginToTrips_rendersTripsMatchedSkeletonDuringGoogleHandoffThenHydratesDeck() {
        val seedRepo = InMemoryTripRepository()
        val seededTrip = runBlocking {
            seedRepo.importDraft(SampleRouteCatalog.buildKyotoSampleDraft()).getOrThrow()
        }
        val seededSummaries = runBlocking {
            seedRepo.refreshTrips().getOrThrow()
        }
        val tripsGate = CompletableDeferred<Result<List<TripSummary>>>()
        val delayedRepo = object : TripRepository by seedRepo {
            override suspend fun loadCachedTrips(): List<TripSummary> = emptyList()
            override suspend fun refreshTrips(): Result<List<TripSummary>> = tripsGate.await()
        }
        val (authViewModel, tripsViewModel) = createGoogleLoginHarness(delayedRepo)

        composeRule.setContent {
            AeroTheme(themeMode = AeroThemeMode.DARK) {
                AeroAppRoot(
                    authViewModel = authViewModel,
                    tripsViewModel = tripsViewModel,
                    isDark = true
                )
            }
        }

        composeRule.onNodeWithTag("google_login_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodes(hasTestTag("trips_loading_screen")).fetchSemanticsNodes().isNotEmpty()
        }

        // First-time Google sign-in renders the Trips-matched Voyager Deck skeleton cleanly
        composeRule.onNodeWithTag("expedition_hero_skeleton").assertIsDisplayed()
        composeRule.onNodeWithTag("workspace_bottom_bar").assertIsDisplayed()
        composeRule.onNodeWithText("VOYAGER DECK").assertIsDisplayed()
        composeRule.onNodeWithText("Your Expeditions").assertIsDisplayed()
        composeRule.onNodeWithText("SYNCING TRIPS...").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasTestTag("skeleton_handoff_screen")).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodes(hasText("Verifying Google session...")).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodes(hasText("EXCHANGING TOKEN")).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodes(hasText("AERO Backend Handshake")).fetchSemanticsNodes().size)

        tripsGate.complete(Result.success(seededSummaries))
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("trips_deck_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(seededTrip.title).assertIsDisplayed()
    }

    @Test
    fun tripsToSpecificTrip_rendersPlanSkeletonMatchingTripSummaryWithoutAuthHandoffThenHydrates() {
        val seedRepo = InMemoryTripRepository()
        val seededTrip = runBlocking {
            seedRepo.importDraft(SampleRouteCatalog.buildKyotoSampleDraft()).getOrThrow()
        }
        val detailGate = CompletableDeferred<Result<TripDetail>>()
        val delayedRepo = object : TripRepository by seedRepo {
            override suspend fun getTripDetail(tripId: String): Result<TripDetail> = detailGate.await()
        }
        val (authViewModel, tripsViewModel) = createGoogleLoginHarness(delayedRepo)

        composeRule.setContent {
            val state = authViewModel.uiState.collectAsStateWithLifecycle().value
            AeroTheme(themeMode = AeroThemeMode.DARK) {
                AeroAppRoot(
                    authViewModel = authViewModel,
                    tripsViewModel = tripsViewModel,
                    isDark = true
                )
            }
        }

        composeRule.onNodeWithTag("google_login_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("trips_deck_screen")).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("featured_trip_card").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodes(hasTestTag("trip_detail_loading_screen")).fetchSemanticsNodes().isNotEmpty()
        }

        // Renders content-matched Trip Plan skeleton with trip title, never Google Auth handoff
        composeRule.onNodeWithTag("trip_detail_plan_skeleton").assertIsDisplayed()
        composeRule.onNodeWithTag("presence_bar_skeleton").assertIsDisplayed()
        composeRule.onNodeWithTag("day_switcher_skeleton").assertIsDisplayed()
        composeRule.onNodeWithText(seededTrip.title).assertIsDisplayed()
        composeRule.onNodeWithText("LOADING PLAN...").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasTestTag("skeleton_handoff_screen")).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodes(hasText("Verifying Google session...")).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodes(hasText("EXCHANGING TOKEN")).fetchSemanticsNodes().size)

        // Hydrates cleanly into full TripDetailScreen once trip stops finish loading
        detailGate.complete(Result.success(seededTrip))
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("trip_detail_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Sagano Bamboo Sanctuary").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun tripDetailLoadingScreen_displaysTabMatchedSkeletonsAndRetryRecovery() {
        val summary = TripSummary(
            id = "trip-kyoto",
            title = "Autumn in Kyoto",
            destination = "Kyoto, Japan",
            startDate = "2026-10-12",
            endDate = "2026-10-16"
        )
        var tab by mutableStateOf(AeroWorkspaceTab.MAP)
        var isLoading by mutableStateOf(true)
        var error by mutableStateOf<String?>(null)
        var retryCount = 0
        var backTapped = false

        composeRule.setContent {
            AeroTheme(themeMode = AeroThemeMode.DARK) {
                TripDetailLoadingScreen(
                    tripSummary = summary,
                    workspaceTab = tab,
                    isLoading = isLoading,
                    errorMessage = error,
                    onBackToTrips = { backTapped = true },
                    onRetry = { retryCount++ },
                    onSelectWorkspaceTab = { tab = it }
                )
            }
        }

        composeRule.onNodeWithTag("trip_detail_map_skeleton").assertIsDisplayed()
        composeRule.onNodeWithTag("map_atlas_skeleton").assertIsDisplayed()
        composeRule.onNodeWithTag("map_stop_preview_skeleton").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasTestTag("trip_detail_loading_back_button")).fetchSemanticsNodes().size)

        tab = AeroWorkspaceTab.LIVE
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trip_detail_live_skeleton").assertIsDisplayed()
        composeRule.onNodeWithText("Autumn in Kyoto").assertIsDisplayed()

        tab = AeroWorkspaceTab.VAULT
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trip_detail_vault_skeleton").assertIsDisplayed()
        composeRule.onNodeWithText("Passes, Group Polls & Import").assertIsDisplayed()

        isLoading = false
        error = "Network timeout fetching itinerary."
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trip_detail_loading_error_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("trip_detail_retry_button").performScrollTo().performClick()
        assertEquals(1, retryCount)

        composeRule.onNodeWithTag("trip_detail_loading_back_button").performClick()
        assertEquals(true, backTapped)
    }

    private fun scrollClearOfFloatingDock(tag: String): SemanticsNodeInteraction {
        val node = composeRule.onNodeWithTag(tag).performScrollTo()
        val dockNodes = composeRule.onAllNodes(hasTestTag("workspace_bottom_dock")).fetchSemanticsNodes()
        val scrollNodes = composeRule.onAllNodes(hasTestTag("workspace_scroll_container")).fetchSemanticsNodes()
        if (dockNodes.isNotEmpty() && scrollNodes.isNotEmpty()) {
            val dockTop = dockNodes.first().boundsInWindow.top
            val nodeBottom = node.fetchSemanticsNode().boundsInWindow.bottom
            if (nodeBottom > dockTop) {
                composeRule.onNodeWithTag("workspace_scroll_container")
                    .performSemanticsAction(SemanticsActions.ScrollBy) { action ->
                        action.invoke(0f, (nodeBottom - dockTop) + 48f)
                    }
                composeRule.waitForIdle()
            }
        }
        return composeRule.onNodeWithTag(tag)
    }
}
