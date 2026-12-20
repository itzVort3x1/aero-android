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
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aero.travel.domain.trips.TripSummary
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

        // TripsHome -> Voyager Deck skeleton
        composeRule.onNodeWithTag("trips_loading_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Your Expeditions").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasText("Verifying Google session...")).fetchSemanticsNodes().size)

        // ProfileSettings -> Traveler Passport skeleton
        target = AeroHandoffTarget.ProfileSettings
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_loading_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Profile & Settings").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasText("Verifying Google session...")).fetchSemanticsNodes().size)

        // ByoAiWizard -> BYO-AI Importer skeleton
        target = AeroHandoffTarget.ByoAiWizard
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("byo_ai_loading_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Building itinerary...").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(hasText("Verifying Google session...")).fetchSemanticsNodes().size)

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

        // AuthSession -> Google OAuth handoff remains scoped to AuthSession only
        target = AeroHandoffTarget.AuthSession
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skeleton_handoff_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Verifying Google session...").assertIsDisplayed()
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
