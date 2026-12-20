package com.aero.travel.ui.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.TripSummary
import com.aero.travel.ui.components.AeroFeedbackBanner
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroMapAtlasSkeletonCard
import com.aero.travel.ui.components.AeroPinnedWorkspaceShell
import com.aero.travel.ui.components.AeroPresenceBarSkeleton
import com.aero.travel.ui.components.AeroRowSkeletonCard
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroSegmentedBarSkeleton
import com.aero.travel.ui.components.AeroSkeletonBox
import com.aero.travel.ui.components.AeroStatusPill
import com.aero.travel.ui.components.AeroThumbDaySwitcherSkeletonBar
import com.aero.travel.ui.components.AeroTicketSkeletonCard
import com.aero.travel.ui.components.AeroTimelineActivitySkeletonCard
import com.aero.travel.ui.components.AeroTimelinePollSkeletonCard
import com.aero.travel.ui.components.AeroTimelineSpineItem
import com.aero.travel.ui.components.AeroWorkspaceBottomBar
import com.aero.travel.ui.components.rememberAeroShimmerBrush
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTheme
import java.util.Locale

/**
 * Content-matched loading skeleton (and retry/error recovery state) rendered when opening a
 * specific trip from Trips Deck (`TripsDeck` -> `TripDetail`) so each workspace tab mirrors its
 * destination chrome instead of displaying an auth handoff screen.
 */
@Composable
fun TripDetailLoadingScreen(
    tripSummary: TripSummary?,
    workspaceTab: AeroWorkspaceTab,
    isLoading: Boolean,
    errorMessage: String?,
    onBackToTrips: () -> Unit,
    onRetry: () -> Unit,
    onSelectWorkspaceTab: (AeroWorkspaceTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val shimmerBrush = rememberAeroShimmerBrush()
    val destinationBadge = tripSummary?.destination?.substringBefore(',')?.trim()
        ?.takeIf { it.isNotEmpty() }?.uppercase(Locale.US)
    val tabLabel = workspaceTab.label.uppercase(Locale.US)
    val eyebrow = if (destinationBadge != null) {
        "${tripSummary.destinationCode} • $destinationBadge • $tabLabel"
    } else {
        "TRIP WORKSPACE • $tabLabel"
    }
    val statusLabel = when {
        !isLoading && errorMessage != null -> "LOAD FAILED"
        else -> "LOADING $tabLabel..."
    }
    val statusColor = if (!isLoading && errorMessage != null) palette.error else palette.accent

    AeroPinnedWorkspaceShell(
        modifier = modifier.testTag("trip_detail_loading_screen"),
        pinnedBottomBar = {
            if (workspaceTab == AeroWorkspaceTab.PLAN && (isLoading || errorMessage == null)) {
                AeroThumbDaySwitcherSkeletonBar(brush = shimmerBrush)
            }
            AeroWorkspaceBottomBar(
                activeTab = workspaceTab,
                onSelectTab = onSelectWorkspaceTab
            )
        }
    ) {
        AeroTripHeaderChrome(
            eyebrow = eyebrow,
            title = tripSummary?.title,
            statusLabel = statusLabel,
            statusColor = statusColor,
            backButtonLabel = "← Trips",
            backButtonTestTag = "trip_detail_loading_back_button",
            onBackToTrips = onBackToTrips,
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

        if (!isLoading && errorMessage != null) {
            AeroFeedbackBanner(
                message = errorMessage,
                isError = true,
                onDismiss = onBackToTrips,
                modifier = Modifier.testTag("trip_detail_loading_error_banner")
            )
            AeroSecondaryButton(
                onClick = onRetry,
                modifier = Modifier.testTag("trip_detail_retry_button")
            ) {
                Text(
                    text = "Retry Loading Trip",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = palette.primaryText
                )
            }
        }

        when (workspaceTab) {
            AeroWorkspaceTab.TRIPS,
            AeroWorkspaceTab.PLAN -> PlanTimelineSkeletonContent(brush = shimmerBrush)

            AeroWorkspaceTab.MAP -> MapTabSkeletonContent(brush = shimmerBrush)

            AeroWorkspaceTab.LIVE -> LiveTabSkeletonContent(brush = shimmerBrush)

            AeroWorkspaceTab.VAULT -> VaultTabSkeletonContent(brush = shimmerBrush)
        }
    }
}

@Composable
private fun PlanTimelineSkeletonContent(brush: Brush) {
    val palette = AeroTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trip_detail_plan_skeleton"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
    }
}

@Composable
private fun MapTabSkeletonContent(brush: Brush) {
    val palette = AeroTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trip_detail_map_skeleton"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AeroStatusPill(label = "LOADING MAP ATLAS...", indicatorColor = palette.accent)
            AeroSkeletonBox(brush = brush, modifier = Modifier.width(88.dp), height = 12.dp, cornerRadius = 6.dp)
        }
        AeroMapAtlasSkeletonCard(brush = brush)
        AeroRowSkeletonCard(brush = brush)
        AeroRowSkeletonCard(brush = brush)
    }
}

@Composable
private fun LiveTabSkeletonContent(brush: Brush) {
    val palette = AeroTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trip_detail_live_skeleton"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AeroStatusPill(label = "LIVE COCKPIT • SYNCING", indicatorColor = palette.success)
        AeroGlassCard(shape = AeroTheme.shapes.hero) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AeroSkeletonBox(brush = brush, modifier = Modifier.width(104.dp), height = 12.dp, cornerRadius = 6.dp)
                    AeroSkeletonBox(brush = brush, modifier = Modifier.width(58.dp), height = 12.dp, cornerRadius = 6.dp)
                }
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.68f), height = 20.dp)
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.86f), height = 13.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    repeat(2) {
                        AeroSkeletonBox(
                            brush = brush,
                            modifier = Modifier.weight(1f),
                            height = 46.dp,
                            cornerRadius = 14.dp
                        )
                    }
                }
            }
        }
        AeroRowSkeletonCard(brush = brush)
    }
}

@Composable
private fun VaultTabSkeletonContent(brush: Brush) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trip_detail_vault_skeleton"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AeroSegmentedBarSkeleton(brush = brush)
        AeroTicketSkeletonCard(brush = brush)
        AeroRowSkeletonCard(brush = brush)
    }
}
