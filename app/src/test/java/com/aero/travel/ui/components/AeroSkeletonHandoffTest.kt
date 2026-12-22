package com.aero.travel.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aero.travel.domain.auth.AeroUser
import com.aero.travel.domain.auth.AuthProvider
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.trips.TripSummary
import com.aero.travel.ui.navigation.AeroRoute
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTheme
import com.aero.travel.ui.theme.AeroThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp-xxhdpi")
class AeroSkeletonHandoffTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun registry_rendersScreenMatchedSkeletonsWithoutAuthCopyOnNonAuthScreens() {
        var target by mutableStateOf<AeroHandoffTarget>(AeroHandoffTarget.TripsHome(isFirstRun = false))
        composeRule.setContent {
            AeroTheme(themeMode = AeroThemeMode.DARK) {
                AeroSkeletonHandoffHost(target = target)
            }
        }

        // TripsHome -> Voyager Deck skeleton matching TripsDeckScreen
        composeRule.onNodeWithTag("trips_loading_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("expedition_hero_skeleton").assertIsDisplayed()
        composeRule.onNodeWithTag("workspace_bottom_bar").assertIsDisplayed()
        composeRule.onNodeWithText("VOYAGER DECK").assertIsDisplayed()
        composeRule.onNodeWithText("Your Expeditions").assertIsDisplayed()
        composeRule.onNodeWithText("SYNCING TRIPS...").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasText("Verifying Google session...")).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodes(hasText("EXCHANGING TOKEN")).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodes(hasText("AERO Backend Handshake")).fetchSemanticsNodes().size)

        // ProfileSettings -> Traveler Passport + Settings + Sign Out slot skeleton
        target = AeroHandoffTarget.ProfileSettings
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_loading_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("passport_hero_skeleton").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_loading_back_button").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_signout_skeleton").assertIsDisplayed()
        composeRule.onNodeWithText("TRAVELER PASSPORT").assertIsDisplayed()
        composeRule.onNodeWithText("Profile & Settings").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasText("Verifying Google session...")).fetchSemanticsNodes().size)

        // ByoAiWizard -> BYO-AI Sync header + segmented bar + form wizard skeleton
        target = AeroHandoffTarget.ByoAiWizard
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("byo_ai_loading_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("byo_form_skeleton").assertIsDisplayed()
        composeRule.onNodeWithTag("byo_ai_loading_back_button").assertIsDisplayed()
        composeRule.onNodeWithText("BYO-AI • $0 API COST").assertIsDisplayed()
        composeRule.onNodeWithText("Claude / ChatGPT Sync").assertIsDisplayed()
        composeRule.onNodeWithText("STEP 1/3").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasText("Verifying Google session...")).fetchSemanticsNodes().size)

        // EmptyTrips (isFirstRun = true) -> Dashed onboarding card + Sample Routes skeleton
        target = AeroHandoffTarget.TripsHome(isFirstRun = true)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trips_loading_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("empty_onboarding_skeleton").assertIsDisplayed()
        composeRule.onNodeWithText("PASSPORT READY").assertIsDisplayed()
        composeRule.onNodeWithText("Ready for takeoff?").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasTestTag("expedition_hero_skeleton")).fetchSemanticsNodes().size)

        // TripWorkspace -> Specific Trip Plan skeleton
        target = AeroHandoffTarget.TripWorkspace(
            tripSummary = TripSummary(
                id = "t1",
                title = "Kyoto Escape",
                destination = "Kyoto, Japan",
                startDate = "2026-10-12",
                endDate = "2026-10-15"
            ),
            workspaceTab = AeroWorkspaceTab.PLAN
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trip_detail_loading_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("trip_detail_plan_skeleton").assertIsDisplayed()
        composeRule.onNodeWithText("Kyoto Escape").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasText("Verifying Google session...")).fetchSemanticsNodes().size)

        // AuthSession -> Also renders Trips-matched Voyager Deck layout, never legacy OAuth handshake copy
        target = AeroHandoffTarget.AuthSession
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skeleton_handoff_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("expedition_hero_skeleton").assertIsDisplayed()
        composeRule.onNodeWithTag("workspace_bottom_bar").assertIsDisplayed()
        composeRule.onNodeWithText("VOYAGER DECK").assertIsDisplayed()
        composeRule.onNodeWithText("Your Expeditions").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasText("Verifying Google session...")).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodes(hasText("EXCHANGING TOKEN")).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodes(hasText("AERO Backend Handshake")).fetchSemanticsNodes().size)
    }

    @Test
    fun tripsHome_supportsConfigurableHeaderAndCardCountOptions() {
        composeRule.setContent {
            AeroTheme(themeMode = AeroThemeMode.LIGHT) {
                AeroSkeletonHandoffHost(
                    target = AeroHandoffTarget.TripsHome(
                        eyebrow = "PASSPORT READY",
                        title = "Preparing Expeditions",
                        statusLabel = "RESTORING DECK...",
                        showHeaderActionSkeleton = false,
                        secondaryRowCount = 0,
                        showActionButtons = false
                    )
                )
            }
        }

        composeRule.onNodeWithTag("trips_loading_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("expedition_hero_skeleton").assertIsDisplayed()
        composeRule.onNodeWithText("PASSPORT READY").assertIsDisplayed()
        composeRule.onNodeWithText("Preparing Expeditions").assertIsDisplayed()
        composeRule.onNodeWithText("RESTORING DECK...").assertIsDisplayed()
    }

    @Test
    fun defaultRouteResolver_mapsAuthHandoffToTripsHomeAndPreservesOtherDestinations() {
        val sampleSession = AuthSession(
            user = AeroUser(id = "u1", displayName = "Traveler", email = "traveler@aero.app"),
            provider = AuthProvider.GOOGLE,
            accessToken = "token"
        )
        val summary = TripSummary(
            id = "trip-1",
            title = "Kyoto Escape",
            destination = "Kyoto, Japan",
            startDate = "2026-10-12",
            endDate = "2026-10-15"
        )

        assertEquals(
            AeroHandoffTarget.TripsHome(isFirstRun = false),
            DefaultAeroRouteHandoffResolver.resolveTarget(AeroRoute.AuthHandoff, null)
        )
        assertEquals(
            AeroHandoffTarget.TripsHome(isFirstRun = true),
            DefaultAeroRouteHandoffResolver.resolveTarget(AeroRoute.EmptyTrips(sampleSession), null)
        )
        assertEquals(
            AeroHandoffTarget.TripsHome(isFirstRun = false),
            DefaultAeroRouteHandoffResolver.resolveTarget(AeroRoute.TripsDeck(sampleSession), summary)
        )
        assertEquals(
            AeroHandoffTarget.ProfileSettings,
            DefaultAeroRouteHandoffResolver.resolveTarget(AeroRoute.Profile(sampleSession), summary)
        )
        assertEquals(
            AeroHandoffTarget.ByoAiWizard,
            DefaultAeroRouteHandoffResolver.resolveTarget(AeroRoute.AddTripByoAi(sampleSession), summary)
        )
        assertEquals(
            AeroHandoffTarget.TripWorkspace(tripSummary = summary, workspaceTab = AeroWorkspaceTab.MAP),
            DefaultAeroRouteHandoffResolver.resolveTarget(
                AeroRoute.TripDetail(sampleSession, "trip-1", AeroWorkspaceTab.MAP),
                summary
            )
        )
    }

    @Test
    fun registry_supportsPrependingCustomStrategyOverrideWithoutModifyingHost() {
        var customRetryTapped = false
        val customStrategy = object : AeroHandoffStrategy {
            override fun supports(target: AeroHandoffTarget): Boolean =
                target is AeroHandoffTarget.Custom && target.testTag == "recap_skeleton"

            @Composable
            override fun Render(
                target: AeroHandoffTarget,
                state: AeroHandoffUiState,
                shimmerBrush: Brush,
                actions: AeroHandoffActions,
                modifier: Modifier
            ) {
                AeroScreenShell(modifier = modifier.testTag(target.testTag)) {
                    Text("Custom Recap Skeleton")
                    AeroSecondaryButton(
                        onClick = actions.onRetry,
                        modifier = Modifier.testTag("custom_retry_button")
                    ) {
                        Text("Reload Recap")
                    }
                }
            }
        }
        val extendedRegistry = DefaultAeroHandoffRegistry.withPrepended(customStrategy)

        composeRule.setContent {
            AeroTheme(themeMode = AeroThemeMode.DARK) {
                AeroSkeletonHandoffHost(
                    target = AeroHandoffTarget.Custom("recap_skeleton"),
                    actions = AeroHandoffActions(onRetry = { customRetryTapped = true }),
                    registry = extendedRegistry
                )
            }
        }

        composeRule.onNodeWithTag("recap_skeleton").assertIsDisplayed()
        composeRule.onNodeWithText("Custom Recap Skeleton").assertIsDisplayed()
        composeRule.onNodeWithTag("custom_retry_button").performClick()
        assertEquals(true, customRetryTapped)
    }
}
