package com.aero.travel.ui.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.trips.TripSummary
import com.aero.travel.ui.components.AeroExpeditionHeroCard
import com.aero.travel.ui.components.AeroFeedbackBanner
import com.aero.travel.ui.components.AeroPinnedWorkspaceShell
import com.aero.travel.ui.components.AeroRouteSummaryRowCard
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroStatusPill
import com.aero.travel.ui.components.AeroWorkspaceBottomBar
import com.aero.travel.ui.components.AeroWorkspaceTopHeader
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTheme

/**
 * 1. Trips Passport Deck matching ui_1_passport_deck with featured hero card + quick Add Trip actions.
 */
@Composable
fun TripsDeckScreen(
    session: AuthSession,
    trips: List<TripSummary>,
    isRefreshing: Boolean,
    bannerMessage: String?,
    isBannerError: Boolean,
    onDismissBanner: () -> Unit,
    onOpenTrip: (TripSummary) -> Unit,
    onOpenByoAi: () -> Unit,
    onOpenBlankTrip: () -> Unit,
    onRefreshTrips: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectWorkspaceTab: (AeroWorkspaceTab) -> Unit = {}
) {
    val palette = AeroTheme.colors
    val featured = trips.firstOrNull()
    val secondaryTrips = if (trips.size > 1) trips.drop(1) else emptyList()

    AeroPinnedWorkspaceShell(
        modifier = modifier.testTag("trips_deck_screen"),
        pinnedBottomBar = {
            AeroWorkspaceBottomBar(
                activeTab = AeroWorkspaceTab.TRIPS,
                onSelectTab = onSelectWorkspaceTab
            )
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            AeroStatusPill(
                label = if (isRefreshing) "SYNCING TRIPS..." else "SYNCED • OFFLINE READY",
                indicatorColor = if (isRefreshing) palette.accent else palette.success
            )
        }

        AeroWorkspaceTopHeader(
            eyebrow = "VOYAGER DECK",
            title = "Your Expeditions",
            displayName = session.user.displayName,
            avatarUrl = session.user.avatarUrl,
            onAvatarClick = onOpenProfile,
            actionLabel = "✦ Claude",
            onActionClick = onOpenByoAi,
            actionTestTag = "deck_claude_button",
            avatarTestTag = "open_profile_button"
        )

        if (bannerMessage != null) {
            AeroFeedbackBanner(
                message = bannerMessage,
                isError = isBannerError,
                onDismiss = onDismissBanner,
                modifier = Modifier.testTag("trips_feedback_banner")
            )
        }

        if (featured != null) {
            AeroExpeditionHeroCard(
                statusBadge = "UPCOMING • ACTIVE",
                cacheBadge = "✓ ${featured.cachedMbLabel.uppercase()}",
                originCode = "AERO",
                originSubtitle = "Origin",
                destinationCode = featured.destinationCode,
                destinationSubtitle = featured.destination,
                dateRangeLabel = featured.dateRangeLabel,
                durationDaysLabel = "${featured.dayCount} DAY${if (featured.dayCount == 1) "" else "S"}",
                tripTitle = featured.title,
                trailingPrompt = "OPEN PLAN →",
                onClick = { onOpenTrip(featured) },
                modifier = Modifier.testTag("featured_trip_card")
            )
        }

        secondaryTrips.forEach { trip ->
            AeroRouteSummaryRowCard(
                airportCode = trip.destinationCode,
                title = trip.title,
                subtitle = "${trip.destination} • ${trip.dateRangeLabel}",
                trailingActionLabel = "Open",
                onClick = { onOpenTrip(trip) },
                modifier = Modifier.testTag("trip_card_${trip.id}")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AeroSecondaryButton(
                onClick = onOpenBlankTrip,
                modifier = Modifier
                    .weight(1f)
                    .testTag("deck_add_blank_trip_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "+ New Trip",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    color = palette.primaryText
                )
            }

            AeroSecondaryButton(
                onClick = onRefreshTrips,
                enabled = !isRefreshing,
                modifier = Modifier
                    .weight(1f)
                    .testTag("deck_refresh_trips_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isRefreshing) "Syncing..." else "Sync Trips",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    color = palette.primaryText
                )
            }
        }
    }
}
