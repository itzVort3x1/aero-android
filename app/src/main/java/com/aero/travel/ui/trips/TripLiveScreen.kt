package com.aero.travel.ui.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.OnlineViewer
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroHeroCard
import com.aero.travel.ui.components.AeroPinnedWorkspaceShell
import com.aero.travel.ui.components.AeroStatusPill
import com.aero.travel.ui.components.AeroTelemetryTag
import com.aero.travel.ui.components.AeroWorkspaceBottomBar
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * 4. Live Today Cockpit (`ui_4_live_offline_cockpit`).
 */
@Composable
fun TripLiveScreen(
    trip: TripDetail,
    onlineViewers: List<OnlineViewer>,
    onSelectWorkspaceTab: (AeroWorkspaceTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val nextStop = trip.stops.firstOrNull { it.stopType != TripStopType.TRANSIT } ?: trip.stops.firstOrNull()
    val pollCount = trip.stops.count { it.groupPoll != null }

    AeroPinnedWorkspaceShell(
        modifier = modifier.testTag("trip_live_screen"),
        pinnedBottomBar = {
            AeroWorkspaceBottomBar(
                activeTab = AeroWorkspaceTab.LIVE,
                onSelectTab = onSelectWorkspaceTab
            )
        }
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            AeroStatusPill(label = "LIVE COCKPIT • OFFLINE READY", indicatorColor = palette.success)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("● LIVE COCKPIT", style = AeroTextStyles.telemetryMono, color = palette.success)
                Text(
                    text = trip.title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AeroTelemetryTag(
                text = if (onlineViewers.isNotEmpty()) "${onlineViewers.size} LIVE" else "SOLO READY"
            )
        }

        AeroHeroCard(
            badgeLabel = "CURRENT STOP",
            trailingTag = nextStop?.startTimeIso?.substringAfter('T')?.take(5) ?: "READY",
            headline = nextStop?.title ?: "Ready to plan stops",
            subtitle = nextStop?.notes ?: "Switch to Plan to schedule stops or launch food polls."
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { onSelectWorkspaceTab(AeroWorkspaceTab.MAP) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Open Map", style = MaterialTheme.typography.labelLarge, color = Color(0xFF041524))
                    }
                }
                Surface(
                    onClick = { onSelectWorkspaceTab(AeroWorkspaceTab.PLAN) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Open Timeline", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }
        }

        AeroGlassCard(shape = AeroTheme.shapes.hero) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Offline Cache & Sync", style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
                    Text("✓ READY", style = AeroTextStyles.telemetryMono, color = palette.success)
                }
                Text(
                    text = "✓ ${trip.days.size} Days  •  ${trip.stops.size} Stops  •  $pollCount Group Poll${if (pollCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
            }
        }
    }
}
