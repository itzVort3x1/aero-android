package com.aero.travel.ui.trips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripStop
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroGroupPollCard
import com.aero.travel.ui.components.AeroPinnedWorkspaceShell
import com.aero.travel.ui.components.AeroWorkspaceBottomBar
import com.aero.travel.ui.components.accentColor
import com.aero.travel.ui.components.pollCardMetadataTag
import com.aero.travel.ui.components.visualSpec
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

private enum class VaultSegment(val label: String) {
    BOOKINGS("Bookings"),
    VOTES("Polls"),
    IMPORT("Import")
}

/**
 * 5. Trip Vault (`ui_5_smart_import_ai`) exposing Bookings QR passes, all active Group Polls, and AI Import.
 */
@Composable
fun TripVaultScreen(
    trip: TripDetail,
    isMutatingStop: Boolean,
    onVotePoll: (stopId: String, optionId: String) -> Unit,
    onShowQrPass: (TripStop) -> Unit,
    onOpenByoAi: () -> Unit,
    onOpenNewPoll: () -> Unit,
    onSelectWorkspaceTab: (AeroWorkspaceTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    var segment by remember { mutableStateOf(VaultSegment.BOOKINGS) }
    val bookings = trip.stops.filter { it.stopType == TripStopType.TRANSIT || it.stopType == TripStopType.HOTEL }
    val pollStops = trip.stops.filter { it.groupPoll != null }

    AeroPinnedWorkspaceShell(
        modifier = modifier.testTag("trip_vault_screen"),
        pinnedBottomBar = {
            AeroWorkspaceBottomBar(
                activeTab = AeroWorkspaceTab.VAULT,
                onSelectTab = onSelectWorkspaceTab
            )
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("TRIP VAULT", style = AeroTextStyles.telemetryMono, color = palette.accent)
                Text(
                    text = "Passes, Group Polls & Import",
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                    color = palette.primaryText
                )
            }
            Text("✓ OFFLINE", style = AeroTextStyles.telemetryMono, color = palette.success)
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                VaultSegment.entries.forEach { tab ->
                    val selected = tab == segment
                    Surface(
                        onClick = { segment = tab },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) palette.accent else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 42.dp)
                            .testTag("vault_tab_${tab.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                color = if (selected) palette.ctaText else palette.mutedText
                            )
                        }
                    }
                }
            }
        }

        when (segment) {
            VaultSegment.BOOKINGS -> VaultBookingsSection(bookings, onShowQrPass)
            VaultSegment.VOTES -> VaultPollsSection(trip, pollStops, isMutatingStop, onVotePoll, onOpenNewPoll)
            VaultSegment.IMPORT -> VaultImportSection(onOpenByoAi)
        }
    }
}

@Composable
private fun VaultBookingsSection(
    bookings: List<TripStop>,
    onShowQrPass: (TripStop) -> Unit
) {
    val palette = AeroTheme.colors
    if (bookings.isEmpty()) {
        AeroGlassCard(shape = AeroTheme.shapes.hero) {
            Text(
                text = "No rail, flight, or hotel bookings yet. Add a Transit or Hotel stop on Plan.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }
    bookings.forEach { stop ->
        AeroGlassCard(shape = AeroTheme.shapes.hero) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "${stop.stopType.displayLabel} • ${stop.confirmationCode ?: "OFFLINE"}",
                        style = AeroTextStyles.telemetryMono,
                        color = stop.stopType.accentColor()
                    )
                    Text(stop.title, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
                    if (!stop.notes.isNullOrBlank()) {
                        Text(stop.notes, style = MaterialTheme.typography.bodySmall, color = palette.mutedText)
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = { onShowQrPass(stop) },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.glow
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Text("QR Pass", color = palette.accent, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultPollsSection(
    trip: TripDetail,
    pollStops: List<TripStop>,
    isMutatingStop: Boolean,
    onVotePoll: (stopId: String, optionId: String) -> Unit,
    onOpenNewPoll: () -> Unit
) {
    val palette = AeroTheme.colors
    AeroGradientButton(
        onClick = onOpenNewPoll,
        modifier = Modifier.testTag("vault_new_poll_button")
    ) {
        Icon(Icons.Rounded.HowToVote, contentDescription = null, tint = palette.ctaText, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("+ Create Group Poll", color = palette.ctaText)
    }

    if (pollStops.isEmpty()) {
        AeroGlassCard(shape = AeroTheme.shapes.hero) {
            Text(
                text = "No active group polls yet. Tap above to vote on activities, meals, stays, or transit.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    pollStops.forEach { stop ->
        val poll = stop.groupPoll ?: return@forEach
        val spec = stop.stopType.visualSpec()
        val dayNum = trip.days.firstOrNull { it.id == stop.dayId }?.dayNumber ?: 1
        AeroGroupPollCard(
            eyebrow = "DAY $dayNum • ${spec.pollEyebrowTag}",
            accentColor = stop.stopType.accentColor(),
            categoryIcon = spec.icon,
            poll = poll,
            notes = stop.notes,
            metadataTag = stop.pollCardMetadataTag(),
            isMutating = isMutatingStop,
            onVoteOption = { optId -> onVotePoll(stop.id, optId) },
            onAddOptionClick = null,
            onDeleteClick = null,
            stopIdTagPrefix = "vault_poll_${stop.id}"
        )
    }
}

@Composable
private fun VaultImportSection(onOpenByoAi: () -> Unit) {
    val palette = AeroTheme.colors
    AeroGlassCard(shape = AeroTheme.shapes.hero) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Import with Your Claude / ChatGPT", style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
            Text(
                text = "Open the 3-step BYO-AI wizard or share directly from Claude/ChatGPT via Android Share Sheet.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText
            )
            AeroGradientButton(onClick = onOpenByoAi) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.ctaText, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("✦ Open BYO-AI Importer", color = palette.ctaText)
            }
        }
    }
    AeroGlassCard(shape = AeroTheme.shapes.hero) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Share Sheet Intake Active", style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = palette.primaryText)
                Text("Select Share -> AERO from any chat or email text.", style = MaterialTheme.typography.bodySmall, color = palette.mutedText)
            }
        }
    }
}
