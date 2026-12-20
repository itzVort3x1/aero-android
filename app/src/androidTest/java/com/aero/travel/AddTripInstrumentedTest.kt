package com.aero.travel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aero.travel.domain.auth.AeroUser
import com.aero.travel.domain.auth.AuthProvider
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.trips.InMemoryTripRepository
import com.aero.travel.domain.trips.OnlineViewer
import com.aero.travel.ui.theme.AeroTheme
import com.aero.travel.ui.theme.AeroThemeMode
import com.aero.travel.ui.trips.ByoAiWizardScreen
import com.aero.travel.ui.trips.EmptyTripsScreen
import com.aero.travel.ui.trips.TripDetailScreen
import com.aero.travel.ui.trips.TripsViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AddTripInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun byoAiAndEmptyState_cloneAndSaveTripOnDevice() {
        val repo = InMemoryTripRepository()
        val viewModel = TripsViewModel(repo)
        val session = AuthSession(
            user = AeroUser("u1", "Sarah Lin", "sarah.lin@gmail.com"),
            provider = AuthProvider.GOOGLE,
            accessToken = "jwt"
        )

        var screenMode by mutableStateOf("empty")

        composeRule.setContent {
            val state = viewModel.uiState.collectAsStateWithLifecycle().value
            AeroTheme(themeMode = AeroThemeMode.DARK) {
                when (screenMode) {
                    "empty" -> EmptyTripsScreen(
                        session = session,
                        sampleRoutes = state.sampleRoutes,
                        isCloningTemplateId = state.cloningTemplateId,
                        bannerMessage = state.bannerMessage,
                        isBannerError = state.isBannerError,
                        onDismissBanner = {},
                        onOpenByoAi = {
                            viewModel.openByoAiWizard()
                            screenMode = "byo"
                        },
                        onOpenBlankTrip = {},
                        onOpenScanOrPastePass = {},
                        onCloneSampleRoute = {},
                        onOpenProfile = {}
                    )

                    "byo" -> ByoAiWizardScreen(
                        step = state.byoStep,
                        destination = state.byoDestination,
                        startDate = state.byoStartDate,
                        endDate = state.byoEndDate,
                        selectedVibes = state.byoSelectedVibes,
                        budgetTier = state.byoBudgetTier,
                        promptBundle = state.byoPromptBundle,
                        rawSharedText = state.byoRawSharedText,
                        receivedFromAndroidShare = state.byoReceivedFromShare,
                        parseResult = state.byoParseResult,
                        editableDraft = state.byoEditableDraft,
                        selectedEditDayNumber = state.byoSelectedEditDay,
                        isSavingTrip = state.isSavingByoTrip,
                        errorMessage = state.byoError,
                        onBack = { screenMode = "empty" },
                        onSelectStep = viewModel::onSelectByoStep,
                        onDestinationChange = viewModel::onByoDestinationChange,
                        onStartDateChange = viewModel::onByoStartDateChange,
                        onEndDateChange = viewModel::onByoEndDateChange,
                        onToggleVibe = viewModel::onToggleByoVibe,
                        onSelectBudget = viewModel::onSelectByoBudget,
                        onLaunchedExternalAi = viewModel::onLaunchedExternalAi,
                        onRawTextChange = viewModel::onByoRawTextChange,
                        onHydrateAndOpenStep3 = viewModel::onHydrateAndOpenStep3,
                        onLoadSampleAiReply = viewModel::onLoadSampleAiReply,
                        onSimulateForgotJson = viewModel::onSimulateForgotJson,
                        onSelectEditDay = viewModel::onSelectEditDay,
                        onMoveStop = viewModel::onMoveDraftStop,
                        onEditStop = viewModel::onUpdateDraftStop,
                        onRemoveStop = viewModel::onRemoveDraftStop,
                        onDraftTitleChange = viewModel::onDraftTitleChange,
                        onSaveDraftAndOpenPlan = {
                            viewModel.onSaveByoDraft { screenMode = "detail" }
                        },
                        onDismissError = viewModel::onDismissByoError
                    )

                    else -> TripDetailScreen(
                        trip = state.activeTripDetail!!,
                        selectedDayId = state.selectedDetailDayId,
                        isMutatingStop = state.isMutatingStop,
                        bannerMessage = state.detailBannerMessage,
                        isBannerError = state.isDetailBannerError,
                        onDismissBanner = viewModel::onDismissDetailBanner,
                        onBackToTrips = { screenMode = "empty" },
                        onSelectDay = viewModel::onSelectDetailDay,
                        onAddStop = viewModel::onAddStop,
                        onDeleteStop = viewModel::onDeleteStop,
                        onlineViewers = listOf(
                            OnlineViewer("u-k", "Ken", "timeline"),
                            OnlineViewer("u-m", "Maya", "timeline")
                        ),
                        onVotePoll = viewModel::onVotePoll
                    )
                }
            }
        }

        composeRule.onNodeWithText("Ready for takeoff, Sarah?").assertIsDisplayed()
        composeRule.onNodeWithTag("draft_with_ai_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("byo_ai_wizard_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("already_have_reply_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("load_sample_reply_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("hydrate_edit_stops_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_trip_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodes(hasTestTag("trip_detail_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Autumn in Kyoto & Osaka").assertIsDisplayed()
        composeRule.onNodeWithText("Lunch Consensus: Soba or Kaiseki?").performScrollTo().assertIsDisplayed()
        val pollStopId = viewModel.uiState.value.activeTripDetail!!.stops.first { it.groupPoll != null }.id
        val optionTag = "poll_${pollStopId}_option_B"
        val optionNode = composeRule.onNodeWithTag(optionTag).performScrollTo()
        val dockNodes = composeRule.onAllNodes(hasTestTag("workspace_bottom_dock")).fetchSemanticsNodes()
        val scrollNodes = composeRule.onAllNodes(hasTestTag("workspace_scroll_container")).fetchSemanticsNodes()
        if (dockNodes.isNotEmpty() && scrollNodes.isNotEmpty()) {
            val dockTop = dockNodes.first().boundsInWindow.top
            val nodeBottom = optionNode.fetchSemanticsNode().boundsInWindow.bottom
            if (nodeBottom > dockTop) {
                composeRule.onNodeWithTag("workspace_scroll_container")
                    .performSemanticsAction(SemanticsActions.ScrollBy) { action ->
                        action.invoke(0f, (nodeBottom - dockTop) + 48f)
                    }
                composeRule.waitForIdle()
            }
        }
        composeRule.onNodeWithTag(optionTag).performClick()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            viewModel.uiState.value.activeTripDetail?.stops?.first { it.id == pollStopId }?.groupPoll?.selectedOptionId == "B"
        }
    }
}
