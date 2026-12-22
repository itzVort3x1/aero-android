package com.aero.travel.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.TripSummary
import com.aero.travel.ui.navigation.AeroRoute
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme
import java.util.Locale

/**
 * Typed destination identifier for screen-matched skeleton handoffs across navigation transitions.
 */
sealed interface AeroHandoffTarget {
    val testTag: String

    data object AuthSession : AeroHandoffTarget {
        override val testTag: String = "skeleton_handoff_screen"
    }

    data class TripWorkspace(
        val tripSummary: TripSummary? = null,
        val workspaceTab: AeroWorkspaceTab = AeroWorkspaceTab.PLAN
    ) : AeroHandoffTarget {
        override val testTag: String = "trip_detail_loading_screen"
    }

    data class TripsHome(
        val isFirstRun: Boolean = false,
        val eyebrow: String = if (isFirstRun) "PASSPORT READY" else "VOYAGER DECK",
        val title: String? = if (isFirstRun) "Ready for takeoff?" else "Your Expeditions",
        val statusLabel: String = "SYNCING TRIPS...",
        val showHeaderActionSkeleton: Boolean = !isFirstRun,
        val showEmptyOnboardingCard: Boolean = isFirstRun,
        val secondaryRowCount: Int = 2,
        val showActionButtons: Boolean = !isFirstRun,
        override val testTag: String = "trips_loading_screen"
    ) : AeroHandoffTarget

    data object ProfileSettings : AeroHandoffTarget {
        override val testTag: String = "profile_loading_screen"
    }

    data object ByoAiWizard : AeroHandoffTarget {
        override val testTag: String = "byo_ai_loading_screen"
    }

    data class Custom(override val testTag: String) : AeroHandoffTarget
}

/**
 * Transient load and recoverable failure state rendered inside any screen-matched handoff.
 */
@Immutable
data class AeroHandoffUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val retryLabel: String = "Retry"
)

/**
 * Callback surface shared across skeleton handoffs for back escape, retry, theme switch, and dock routing.
 */
@Immutable
data class AeroHandoffActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onDismissError: () -> Unit = onBack,
    val onToggleTheme: () -> Unit = {},
    val onSelectWorkspaceTab: (AeroWorkspaceTab) -> Unit = {}
)

/**
 * Pluggable renderer strategy producing a screen-matched skeleton for supported [AeroHandoffTarget]s.
 */
interface AeroHandoffStrategy {
    fun supports(target: AeroHandoffTarget): Boolean

    @Composable
    fun Render(
        target: AeroHandoffTarget,
        state: AeroHandoffUiState,
        shimmerBrush: Brush,
        actions: AeroHandoffActions,
        modifier: Modifier
    )
}

/**
 * Ordered registry resolving the active [AeroHandoffStrategy] for a destination target.
 * Prepending custom strategies overrides built-in screens without modifying host or route glue.
 */
class AeroHandoffRegistry(
    private val strategies: List<AeroHandoffStrategy>
) {
    fun withPrepended(strategy: AeroHandoffStrategy): AeroHandoffRegistry =
        AeroHandoffRegistry(listOf(strategy) + strategies)

    fun resolve(target: AeroHandoffTarget): AeroHandoffStrategy =
        strategies.firstOrNull { it.supports(target) } ?: FallbackHandoffStrategy
}

val DefaultAeroHandoffRegistry = AeroHandoffRegistry(
    listOf(
        AuthSessionHandoffStrategy,
        TripWorkspaceHandoffStrategy,
        TripsHomeHandoffStrategy,
        ProfileSettingsHandoffStrategy,
        ByoAiWizardHandoffStrategy
    )
)

/**
 * Maps app navigation [AeroRoute] transitions to their destination-matched [AeroHandoffTarget].
 * Wrap or replace [DefaultAeroRouteHandoffResolver] when introducing new flows or alternate post-login homes.
 */
fun interface AeroRouteHandoffResolver {
    fun resolveTarget(route: AeroRoute, selectedTripSummary: TripSummary?): AeroHandoffTarget
}

object DefaultAeroRouteHandoffResolver : AeroRouteHandoffResolver {
    override fun resolveTarget(route: AeroRoute, selectedTripSummary: TripSummary?): AeroHandoffTarget =
        when (route) {
            AeroRoute.Login,
            AeroRoute.AuthHandoff,
            is AeroRoute.TripsDeck -> AeroHandoffTarget.TripsHome(isFirstRun = false)
            is AeroRoute.EmptyTrips -> AeroHandoffTarget.TripsHome(isFirstRun = true)
            is AeroRoute.AddTripByoAi -> AeroHandoffTarget.ByoAiWizard
            is AeroRoute.TripDetail -> AeroHandoffTarget.TripWorkspace(
                tripSummary = selectedTripSummary,
                workspaceTab = route.workspaceTab
            )
            is AeroRoute.Profile -> AeroHandoffTarget.ProfileSettings
            is AeroRoute.KyotoDemoPreview -> AeroHandoffTarget.TripWorkspace(
                tripSummary = selectedTripSummary
            )
        }
}

/**
 * Unified host displaying the destination-matched skeleton handoff resolved via [registry].
 */
@Composable
fun AeroSkeletonHandoffHost(
    target: AeroHandoffTarget,
    modifier: Modifier = Modifier,
    state: AeroHandoffUiState = AeroHandoffUiState(),
    actions: AeroHandoffActions = AeroHandoffActions(),
    registry: AeroHandoffRegistry = DefaultAeroHandoffRegistry
) {
    val shimmerBrush = rememberAeroShimmerBrush()
    registry.resolve(target).Render(
        target = target,
        state = state,
        shimmerBrush = shimmerBrush,
        actions = actions,
        modifier = modifier
    )
}

@Composable
private fun CenteredSkeletonStatusPill(
    label: String,
    indicatorColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        AeroStatusPill(
            label = label,
            indicatorColor = indicatorColor
        )
    }
}

/**
 * Shared error/retry recovery block reusable inside any skeleton screen body.
 */
@Composable
private fun HandoffErrorRecoveryBlock(
    state: AeroHandoffUiState,
    errorTag: String,
    retryTag: String,
    actions: AeroHandoffActions,
    backLabel: String? = null,
    backTag: String? = null
) {
    val palette = AeroTheme.colors
    val error = state.errorMessage
    if (!state.isLoading && error != null) {
        AeroFeedbackBanner(
            message = error,
            isError = true,
            onDismiss = actions.onDismissError,
            modifier = Modifier.testTag(errorTag)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (backLabel != null && backTag != null) {
                AeroSecondaryButton(
                    onClick = actions.onBack,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(backTag)
                ) {
                    Text(
                        text = backLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                        color = palette.primaryText
                    )
                }
            }
            AeroSecondaryButton(
                onClick = actions.onRetry,
                modifier = Modifier
                    .weight(1f)
                    .testTag(retryTag)
            ) {
                Text(
                    text = state.retryLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = palette.primaryText
                )
            }
        }
    }
}

/**
 * Shared workspace skeleton scaffold anchoring floating bottom navigation and optional trip header chrome.
 */
@Composable
private fun WorkspaceSkeletonScaffold(
    screenTag: String,
    showsTripHeaderChrome: Boolean,
    eyebrow: String,
    title: String?,
    statusLabel: String,
    backLabel: String,
    backTag: String,
    activeTab: AeroWorkspaceTab,
    state: AeroHandoffUiState,
    shimmerBrush: Brush,
    actions: AeroHandoffActions,
    errorTag: String,
    retryTag: String,
    modifier: Modifier = Modifier,
    extraBottomBar: (@Composable ColumnScope.(Brush) -> Unit)? = null,
    bodyContent: @Composable ColumnScope.(Brush) -> Unit
) {
    val palette = AeroTheme.colors
    val statusColor = if (!state.isLoading && state.errorMessage != null) palette.error else palette.accent

    AeroPinnedWorkspaceShell(
        modifier = modifier.testTag(screenTag),
        pinnedBottomBar = {
            extraBottomBar?.invoke(this, shimmerBrush)
            AeroWorkspaceBottomBar(
                activeTab = activeTab,
                onSelectTab = actions.onSelectWorkspaceTab
            )
        }
    ) {
        if (showsTripHeaderChrome) {
            AeroTripHeaderChrome(
                eyebrow = eyebrow,
                title = title,
                statusLabel = statusLabel,
                statusColor = statusColor,
                backButtonLabel = backLabel,
                backButtonTestTag = backTag,
                onBackToTrips = actions.onBack,
                onOpenShareSheet = null,
                titleSkeletonContent = {
                    AeroSkeletonBox(
                        brush = shimmerBrush,
                        modifier = Modifier
                            .fillMaxWidth(0.74f)
                            .padding(top = 4.dp),
                        height = 22.dp,
                        cornerRadius = 8.dp
                    )
                },
                shareSkeletonContent = {
                    AeroSkeletonBox(
                        brush = shimmerBrush,
                        modifier = Modifier.width(86.dp),
                        height = AeroTheme.spacing.minTouchTarget,
                        cornerRadius = 16.dp
                    )
                }
            )
            HandoffErrorRecoveryBlock(
                state = state,
                errorTag = errorTag,
                retryTag = retryTag,
                actions = actions
            )
        }

        bodyContent(shimmerBrush)
    }
}

private object AuthSessionHandoffStrategy : AeroHandoffStrategy {
    override fun supports(target: AeroHandoffTarget): Boolean = target is AeroHandoffTarget.AuthSession

    @Composable
    override fun Render(
        target: AeroHandoffTarget,
        state: AeroHandoffUiState,
        shimmerBrush: Brush,
        actions: AeroHandoffActions,
        modifier: Modifier
    ) {
        // Post-auth handoff previews the destination Voyager Deck rather than generic OAuth handshake copy.
        TripsHomeHandoffStrategy.Render(
            target = AeroHandoffTarget.TripsHome(testTag = target.testTag),
            state = state,
            shimmerBrush = shimmerBrush,
            actions = actions,
            modifier = modifier
        )
    }
}

private data class TripTabSkeletonSpec(
    val containerTag: String,
    val showsTripHeaderChrome: Boolean,
    val showsDaySwitcher: Boolean,
    val content: @Composable (
        brush: Brush,
        tripSummary: TripSummary?,
        state: AeroHandoffUiState,
        actions: AeroHandoffActions
    ) -> Unit
)

private object TripWorkspaceHandoffStrategy : AeroHandoffStrategy {
    private val tabSpecs: Map<AeroWorkspaceTab, TripTabSkeletonSpec> = mapOf(
        AeroWorkspaceTab.PLAN to TripTabSkeletonSpec(
            containerTag = "trip_detail_plan_skeleton",
            showsTripHeaderChrome = true,
            showsDaySwitcher = true
        ) { brush, _, _, _ ->
            val palette = AeroTheme.colors
            AeroPresenceBarSkeleton(brush = brush)
            AeroTimelineSpineItem(nodeColor = palette.accent, isLastItem = false) {
                AeroTicketSkeletonCard(brush = brush)
            }
            AeroTimelineSpineItem(nodeColor = palette.success, isLastItem = false) {
                AeroTimelineActivitySkeletonCard(brush = brush)
            }
            AeroTimelineSpineItem(nodeColor = palette.warning, isLastItem = true) {
                AeroTimelinePollSkeletonCard(brush = brush)
            }
        },
        AeroWorkspaceTab.MAP to TripTabSkeletonSpec(
            containerTag = "trip_detail_map_skeleton",
            showsTripHeaderChrome = false,
            showsDaySwitcher = false
        ) { brush, _, state, actions ->
            val palette = AeroTheme.colors
            val hasError = !state.isLoading && state.errorMessage != null
            CenteredSkeletonStatusPill(
                label = if (hasError) "LOAD FAILED" else "LOADING MAP...",
                indicatorColor = if (hasError) palette.error else palette.accent
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AeroStatusPill(label = "LOADING MAP ATLAS...", indicatorColor = palette.accent)
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(88.dp), height = 11.dp, cornerRadius = 6.dp)
            }
            HandoffErrorRecoveryBlock(
                state = state,
                errorTag = "trip_detail_loading_error_banner",
                retryTag = "trip_detail_retry_button",
                actions = actions,
                backLabel = "← Trips",
                backTag = "trip_detail_loading_back_button"
            )
            AeroMapAtlasSkeletonCard(brush = brush)
            AeroSelectedStopPreviewSkeletonCard(brush = brush)
        },
        AeroWorkspaceTab.LIVE to TripTabSkeletonSpec(
            containerTag = "trip_detail_live_skeleton",
            showsTripHeaderChrome = false,
            showsDaySwitcher = false
        ) { brush, summary, state, actions ->
            val palette = AeroTheme.colors
            val hasError = !state.isLoading && state.errorMessage != null
            CenteredSkeletonStatusPill(
                label = if (hasError) "LOAD FAILED" else "LIVE COCKPIT • SYNCING",
                indicatorColor = if (hasError) palette.error else palette.success
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("● LIVE COCKPIT", style = AeroTextStyles.telemetryMono, color = palette.success)
                    if (summary != null) {
                        Text(
                            text = summary.title,
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                            color = palette.primaryText,
                            maxLines = 1
                        )
                    } else {
                        AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.70f), height = 22.dp, cornerRadius = 8.dp)
                    }
                }
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(78.dp), height = 26.dp, cornerRadius = 13.dp)
            }
            HandoffErrorRecoveryBlock(
                state = state,
                errorTag = "trip_detail_loading_error_banner",
                retryTag = "trip_detail_retry_button",
                actions = actions,
                backLabel = "← Trips",
                backTag = "trip_detail_loading_back_button"
            )
            AeroHeroSkeletonCard(brush = brush, includeActionRow = true)
            AeroRowSkeletonCard(brush = brush)
        },
        AeroWorkspaceTab.VAULT to TripTabSkeletonSpec(
            containerTag = "trip_detail_vault_skeleton",
            showsTripHeaderChrome = false,
            showsDaySwitcher = false
        ) { brush, _, state, actions ->
            val palette = AeroTheme.colors
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("TRIP VAULT", style = AeroTextStyles.telemetryMono, color = palette.accent)
                    Text(
                        text = "Passes, Group Polls & Import",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                        color = palette.primaryText
                    )
                }
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(72.dp), height = 11.dp, cornerRadius = 6.dp)
            }
            HandoffErrorRecoveryBlock(
                state = state,
                errorTag = "trip_detail_loading_error_banner",
                retryTag = "trip_detail_retry_button",
                actions = actions,
                backLabel = "← Trips",
                backTag = "trip_detail_loading_back_button"
            )
            AeroSegmentedBarSkeleton(brush = brush, segmentCount = 3)
            AeroRowSkeletonCard(brush = brush, showTrailingPill = true)
            AeroRowSkeletonCard(brush = brush, showTrailingPill = true)
        }
    )

    override fun supports(target: AeroHandoffTarget): Boolean = target is AeroHandoffTarget.TripWorkspace

    @Composable
    override fun Render(
        target: AeroHandoffTarget,
        state: AeroHandoffUiState,
        shimmerBrush: Brush,
        actions: AeroHandoffActions,
        modifier: Modifier
    ) {
        val tripTarget = target as AeroHandoffTarget.TripWorkspace
        val summary = tripTarget.tripSummary
        val resolvedTab = if (tripTarget.workspaceTab == AeroWorkspaceTab.TRIPS) {
            AeroWorkspaceTab.PLAN
        } else {
            tripTarget.workspaceTab
        }
        val spec = tabSpecs.getValue(resolvedTab)
        val tabLabel = resolvedTab.label.uppercase(Locale.US)
        val destinationBadge = summary?.destination?.substringBefore(',')?.trim()
            ?.takeIf { it.isNotEmpty() }?.uppercase(Locale.US)
        val eyebrow = if (summary != null && destinationBadge != null) {
            "${summary.destinationCode} • $destinationBadge • $tabLabel"
        } else {
            "TRIP WORKSPACE • $tabLabel"
        }
        val statusLabel = if (!state.isLoading && state.errorMessage != null) {
            "LOAD FAILED"
        } else {
            "LOADING $tabLabel..."
        }

        WorkspaceSkeletonScaffold(
            screenTag = tripTarget.testTag,
            showsTripHeaderChrome = spec.showsTripHeaderChrome,
            eyebrow = eyebrow,
            title = summary?.title,
            statusLabel = statusLabel,
            backLabel = "← Trips",
            backTag = "trip_detail_loading_back_button",
            activeTab = resolvedTab,
            state = state,
            shimmerBrush = shimmerBrush,
            actions = actions,
            errorTag = "trip_detail_loading_error_banner",
            retryTag = "trip_detail_retry_button",
            modifier = modifier,
            extraBottomBar = if (spec.showsDaySwitcher && (state.isLoading || state.errorMessage == null)) {
                { brush -> AeroThumbDaySwitcherSkeletonBar(brush = brush) }
            } else {
                null
            }
        ) { brush ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(spec.containerTag),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                spec.content(brush, summary, state, actions)
            }
        }
    }
}

private object TripsHomeHandoffStrategy : AeroHandoffStrategy {
    override fun supports(target: AeroHandoffTarget): Boolean = target is AeroHandoffTarget.TripsHome

    @Composable
    override fun Render(
        target: AeroHandoffTarget,
        state: AeroHandoffUiState,
        shimmerBrush: Brush,
        actions: AeroHandoffActions,
        modifier: Modifier
    ) {
        val tripsTarget = target as AeroHandoffTarget.TripsHome
        val palette = AeroTheme.colors
        val hasError = !state.isLoading && state.errorMessage != null

        AeroPinnedWorkspaceShell(
            modifier = modifier.testTag(tripsTarget.testTag),
            pinnedBottomBar = {
                AeroWorkspaceBottomBar(
                    activeTab = AeroWorkspaceTab.TRIPS,
                    onSelectTab = actions.onSelectWorkspaceTab
                )
            }
        ) {
            CenteredSkeletonStatusPill(
                label = if (hasError) "SYNC ERROR" else tripsTarget.statusLabel,
                indicatorColor = if (hasError) palette.error else palette.accent
            )
            AeroWorkspaceTopHeaderSkeleton(
                brush = shimmerBrush,
                eyebrow = tripsTarget.eyebrow,
                title = tripsTarget.title,
                showActionButtonSkeleton = tripsTarget.showHeaderActionSkeleton
            )
            HandoffErrorRecoveryBlock(
                state = state,
                errorTag = "trips_loading_error_banner",
                retryTag = "trips_loading_retry_button",
                actions = actions
            )
            if (tripsTarget.showEmptyOnboardingCard) {
                AeroEmptyOnboardingSkeletonCard(brush = shimmerBrush)
                if (tripsTarget.secondaryRowCount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AeroSkeletonBox(brush = shimmerBrush, modifier = Modifier.width(172.dp), height = 14.dp)
                        AeroSkeletonBox(brush = shimmerBrush, modifier = Modifier.width(78.dp), height = 11.dp, cornerRadius = 5.dp)
                    }
                }
            } else {
                AeroExpeditionHeroSkeletonCard(brush = shimmerBrush)
            }
            repeat(tripsTarget.secondaryRowCount.coerceAtLeast(0)) {
                AeroRowSkeletonCard(brush = shimmerBrush, showTrailingPill = true)
            }
            if (tripsTarget.showActionButtons) {
                AeroDualActionRowSkeleton(brush = shimmerBrush)
            }
        }
    }
}

/**
 * Shared standalone sub-page skeleton scaffold matching `ProfileScreen` & `ByoAiWizardScreen`
 * (`AeroStatusPill` + `AeroNavigationHeader` + error recovery + optional bottom button).
 */
@Composable
private fun NavigationBackSkeletonScaffold(
    screenTag: String,
    eyebrow: String,
    title: String,
    loadingStatusLabel: String,
    errorStatusLabel: String,
    pillStatusLabel: String,
    backLabel: String,
    backTag: String,
    errorTag: String,
    retryTag: String,
    state: AeroHandoffUiState,
    shimmerBrush: Brush,
    actions: AeroHandoffActions,
    modifier: Modifier = Modifier,
    bottomBar: (@Composable ColumnScope.(Brush) -> Unit)? = null,
    bodyContent: @Composable ColumnScope.(Brush) -> Unit
) {
    val palette = AeroTheme.colors
    val hasError = !state.isLoading && state.errorMessage != null
    val statusColor = if (hasError) palette.error else palette.accent

    AeroScreenShell(
        modifier = modifier.testTag(screenTag),
        bottomBar = bottomBar?.let { footer -> { footer(shimmerBrush) } }
    ) {
        CenteredSkeletonStatusPill(
            label = if (hasError) errorStatusLabel else pillStatusLabel,
            indicatorColor = statusColor
        )
        AeroNavigationHeaderSkeleton(
            backLabel = backLabel,
            eyebrow = eyebrow,
            title = title,
            statusLabel = if (hasError) errorStatusLabel else loadingStatusLabel,
            statusColor = statusColor,
            onBackClick = actions.onBack,
            backTestTag = backTag
        )
        HandoffErrorRecoveryBlock(
            state = state,
            errorTag = errorTag,
            retryTag = retryTag,
            actions = actions
        )
        bodyContent(shimmerBrush)
    }
}

private object ProfileSettingsHandoffStrategy : AeroHandoffStrategy {
    override fun supports(target: AeroHandoffTarget): Boolean = target is AeroHandoffTarget.ProfileSettings

    @Composable
    override fun Render(
        target: AeroHandoffTarget,
        state: AeroHandoffUiState,
        shimmerBrush: Brush,
        actions: AeroHandoffActions,
        modifier: Modifier
    ) {
        NavigationBackSkeletonScaffold(
            screenTag = target.testTag,
            eyebrow = "TRAVELER PASSPORT",
            title = "Profile & Settings",
            loadingStatusLabel = "SYNCING...",
            errorStatusLabel = "SYNC ERROR",
            pillStatusLabel = "SYNCING PROFILE...",
            backLabel = "← Trips",
            backTag = "profile_loading_back_button",
            errorTag = "profile_loading_error_banner",
            retryTag = "profile_loading_retry_button",
            state = state,
            shimmerBrush = shimmerBrush,
            actions = actions,
            modifier = modifier,
            bottomBar = { brush ->
                AeroSkeletonBox(
                    brush = brush,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_signout_skeleton"),
                    height = AeroTheme.spacing.primaryButtonHeight,
                    cornerRadius = 16.dp
                )
            }
        ) { brush ->
            AeroPassportHeroSkeletonCard(brush = brush)
            AeroSettingSectionSkeletonCard(brush = brush, rowCount = 2)
            AeroSettingSectionSkeletonCard(
                brush = brush,
                rowCount = 2,
                includeFooterSegmented = true,
                includeDualPills = true
            )
        }
    }
}

private object ByoAiWizardHandoffStrategy : AeroHandoffStrategy {
    override fun supports(target: AeroHandoffTarget): Boolean = target is AeroHandoffTarget.ByoAiWizard

    @Composable
    override fun Render(
        target: AeroHandoffTarget,
        state: AeroHandoffUiState,
        shimmerBrush: Brush,
        actions: AeroHandoffActions,
        modifier: Modifier
    ) {
        NavigationBackSkeletonScaffold(
            screenTag = target.testTag,
            eyebrow = "BYO-AI • $0 API COST",
            title = "Claude / ChatGPT Sync",
            loadingStatusLabel = "STEP 1/3",
            errorStatusLabel = "IMPORT FAILED",
            pillStatusLabel = "PREPARING IMPORTER...",
            backLabel = "← Back",
            backTag = "byo_ai_loading_back_button",
            errorTag = "byo_ai_loading_error_banner",
            retryTag = "byo_ai_loading_retry_button",
            state = state,
            shimmerBrush = shimmerBrush,
            actions = actions,
            modifier = modifier
        ) { brush ->
            AeroSegmentedBarSkeleton(brush = brush, segmentCount = 3)
            AeroByoFormWizardSkeletonCard(brush = brush)
            AeroSkeletonBox(
                brush = brush,
                modifier = Modifier.fillMaxWidth(),
                height = AeroTheme.spacing.primaryButtonHeight,
                cornerRadius = 16.dp
            )
        }
    }
}

private object FallbackHandoffStrategy : AeroHandoffStrategy {
    override fun supports(target: AeroHandoffTarget): Boolean = true

    @Composable
    override fun Render(
        target: AeroHandoffTarget,
        state: AeroHandoffUiState,
        shimmerBrush: Brush,
        actions: AeroHandoffActions,
        modifier: Modifier
    ) {
        val palette = AeroTheme.colors
        AeroScreenShell(modifier = modifier.testTag(target.testTag)) {
            AeroStatusTopBar(
                statusLabel = "LOADING...",
                statusColor = palette.accent,
                onToggleTheme = actions.onToggleTheme
            )
            AeroRowSkeletonCard(brush = shimmerBrush)
            AeroRowSkeletonCard(brush = shimmerBrush)
        }
    }
}
