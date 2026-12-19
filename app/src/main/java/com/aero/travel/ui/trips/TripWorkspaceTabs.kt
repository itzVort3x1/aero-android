package com.aero.travel.ui.trips

import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.OnlineViewer
import com.aero.travel.domain.trips.TripDay
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripStop
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.components.AeroFoodPollCard
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroHeroCard
import com.aero.travel.ui.components.AeroPinnedWorkspaceShell
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroStatusPill
import com.aero.travel.ui.components.AeroTelemetryTag
import com.aero.travel.ui.components.AeroWorkspaceBottomBar
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 3. Topographic Route Atlas tab (`ui_3_topographic_map`) using active trip stops.
 */
@Composable
fun TripMapScreen(
    trip: TripDetail,
    selectedDayId: String?,
    onSelectWorkspaceTab: (AeroWorkspaceTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val context = LocalContext.current
    val activeDay: TripDay? = trip.days.firstOrNull { it.id == selectedDayId } ?: trip.days.firstOrNull()
    val dayStops = remember(trip, activeDay) {
        if (activeDay != null) {
            trip.stops.filter { it.dayId == activeDay.id }.sortedBy { it.sortOrder }
        } else {
            trip.stops
        }.ifEmpty { trip.stops }
    }
    var selectedPinIndex by remember(activeDay?.id, dayStops.size) { mutableIntStateOf(0) }
    val activeStop = dayStops.getOrNull(selectedPinIndex.coerceIn(0, (dayStops.size - 1).coerceAtLeast(0)))

    AeroPinnedWorkspaceShell(
        modifier = modifier.testTag("trip_map_screen"),
        pinnedBottomBar = {
            AeroWorkspaceBottomBar(
                activeTab = AeroWorkspaceTab.MAP,
                onSelectTab = onSelectWorkspaceTab
            )
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            AeroStatusPill(
                label = "SYNCED • OFFLINE READY",
                indicatorColor = palette.success
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AeroStatusPill(
                label = "DAY ${activeDay?.dayNumber ?: 1} ATLAS • ${dayStops.size} PINS",
                indicatorColor = palette.accent
            )
            Text(
                text = "✓ OFFLINE CACHE",
                style = AeroTextStyles.telemetryMono,
                color = palette.success
            )
        }

        AeroGlassCard(shape = AeroTheme.shapes.hero) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridStepX = size.width / 4f
                    val gridStepY = size.height / 4f
                    for (i in 1..3) {
                        drawLine(palette.border.copy(alpha = 0.45f), Offset(0f, gridStepY * i), Offset(size.width, gridStepY * i))
                        drawLine(palette.border.copy(alpha = 0.45f), Offset(gridStepX * i, 0f), Offset(gridStepX * i, size.height))
                    }
                    val contour = Path().apply {
                        moveTo(0f, size.height * 0.35f)
                        quadraticTo(size.width * 0.45f, size.height * 0.15f, size.width, size.height * 0.42f)
                    }
                    drawPath(contour, color = palette.accent.copy(alpha = 0.22f), style = Stroke(width = 2.dp.toPx()))

                    if (dayStops.size >= 2) {
                        val routePath = Path()
                        dayStops.forEachIndexed { idx, _ ->
                            val xFrac = 0.18f + (idx.toFloat() / (dayStops.size - 1).coerceAtLeast(1)) * 0.64f
                            val yFrac = if (idx % 2 == 0) 0.30f + idx * 0.08f else 0.62f - idx * 0.04f
                            val px = size.width * xFrac.coerceIn(0.15f, 0.85f)
                            val py = size.height * yFrac.coerceIn(0.22f, 0.82f)
                            if (idx == 0) routePath.moveTo(px, py) else routePath.lineTo(px, py)
                        }
                        drawPath(
                            path = routePath,
                            color = palette.accent,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                            )
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                    dayStops.take(6).forEachIndexed { idx, stop ->
                        val xFrac = if (dayStops.size == 1) 0.5f else 0.12f + (idx.toFloat() / (dayStops.take(6).size - 1)) * 0.72f
                        val yFrac = if (idx % 2 == 0) 0.26f + idx * 0.08f else 0.58f - idx * 0.04f
                        val isSelected = idx == selectedPinIndex
                        val pinColor = when (stop.stopType) {
                            TripStopType.TRANSIT -> palette.accent
                            TripStopType.ACTIVITY -> palette.success
                            TripStopType.FOOD -> palette.warning
                            TripStopType.HOTEL -> palette.accentSecondary
                        }
                        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val px = (maxWidth - 44.dp) * xFrac.coerceIn(0f, 1f)
                            val py = (maxHeight - 44.dp) * yFrac.coerceIn(0f, 1f)
                            Surface(
                                onClick = { selectedPinIndex = idx },
                                shape = CircleShape,
                                color = if (isSelected) pinColor else palette.cardSolid,
                                border = BorderStroke(2.dp, if (isSelected) Color.White else pinColor),
                                modifier = Modifier
                                    .offset { IntOffset(px.roundToPx(), py.roundToPx()) }
                                    .size(44.dp)
                                    .testTag("map_pin_${idx + 1}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) Color.White else pinColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeStop != null) {
            AeroGlassCard(shape = AeroTheme.shapes.hero) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            val timeStr = activeStop.startTimeIso?.substringAfter('T')?.take(5) ?: "--:--"
                            Text(
                                text = "STOP ${selectedPinIndex + 1} • $timeStr",
                                style = AeroTextStyles.telemetryMono,
                                color = palette.success
                            )
                            Text(
                                text = activeStop.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.primaryText
                            )
                            val coordText = if (activeStop.latitude != null && activeStop.longitude != null) {
                                String.format(Locale.US, "%.4f°, %.4f°", activeStop.latitude, activeStop.longitude)
                            } else {
                                activeStop.notes ?: trip.destination
                            }
                            Text(
                                text = coordText,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        AeroGradientButton(
                            onClick = {
                                val query = if (activeStop.latitude != null && activeStop.longitude != null) {
                                    "geo:${activeStop.latitude},${activeStop.longitude}?q=${Uri.encode(activeStop.title)}"
                                } else {
                                    "geo:0,0?q=${Uri.encode("${activeStop.title}, ${trip.destination}")}"
                                }
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, query.toUri()))
                                }
                            },
                            modifier = Modifier.width(108.dp)
                        ) {
                            Icon(Icons.Rounded.Directions, contentDescription = null, tint = palette.ctaText, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Route", color = palette.ctaText, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AeroSecondaryButton(
                            onClick = { if (selectedPinIndex > 0) selectedPinIndex-- },
                            enabled = selectedPinIndex > 0,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            Text("Prev Stop", color = palette.primaryText)
                        }
                        AeroSecondaryButton(
                            onClick = { if (selectedPinIndex < dayStops.lastIndex) selectedPinIndex++ },
                            enabled = selectedPinIndex < dayStops.lastIndex,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Next Stop", color = palette.primaryText)
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        } else {
            AeroGlassCard(shape = AeroTheme.shapes.hero) {
                Text(
                    text = "Add stops on the Plan tab to see route pins here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }
    }
}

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
    val pollCount = trip.stops.count { it.foodPoll != null }

    AeroPinnedWorkspaceShell(
        modifier = modifier.testTag("trip_live_screen"),
        pinnedBottomBar = {
            AeroWorkspaceBottomBar(
                activeTab = AeroWorkspaceTab.LIVE,
                onSelectTab = onSelectWorkspaceTab
            )
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            AeroStatusPill(
                label = "LIVE COCKPIT • OFFLINE READY",
                indicatorColor = palette.success
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "● LIVE COCKPIT",
                    style = AeroTextStyles.telemetryMono,
                    color = palette.success
                )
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
                        Text(
                            text = "Open Map",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF041524)
                        )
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
                        Text(
                            text = "Open Timeline",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Offline Cache & Sync", style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
                    Text("✓ READY", style = AeroTextStyles.telemetryMono, color = palette.success)
                }
                Text(
                    text = "✓ ${trip.days.size} Days  •  ${trip.stops.size} Stops  •  $pollCount Food Poll${if (pollCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
            }
        }
    }
}

private enum class VaultSegment(val label: String) {
    BOOKINGS("Bookings"),
    VOTES("Food Votes"),
    IMPORT("Import")
}

/**
 * 5. Trip Vault (`ui_5_smart_import_ai`) exposing Bookings QR passes, all active Food Polls, and AI Import.
 */
@Composable
fun TripVaultScreen(
    trip: TripDetail,
    isMutatingStop: Boolean,
    onVoteFoodPoll: (stopId: String, optionId: String) -> Unit,
    onShowQrPass: (TripStop) -> Unit,
    onOpenByoAi: () -> Unit,
    onOpenNewFoodPoll: () -> Unit,
    onSelectWorkspaceTab: (AeroWorkspaceTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    var segment by remember { mutableStateOf(VaultSegment.BOOKINGS) }
    val bookings = trip.stops.filter { it.stopType == TripStopType.TRANSIT || it.stopType == TripStopType.HOTEL }
    val pollStops = trip.stops.filter { it.foodPoll != null }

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
                Text("Passes, Food Votes & Import", style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp), color = palette.primaryText)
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
            VaultSegment.BOOKINGS -> {
                if (bookings.isEmpty()) {
                    AeroGlassCard(shape = AeroTheme.shapes.hero) {
                        Text(
                            text = "No rail, flight, or hotel bookings yet. Add a Transit or Hotel stop on Plan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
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
                                        color = if (stop.stopType == TripStopType.TRANSIT) palette.accent else palette.success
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
            }

            VaultSegment.VOTES -> {
                AeroGradientButton(
                    onClick = onOpenNewFoodPoll,
                    modifier = Modifier.testTag("vault_new_food_poll_button")
                ) {
                    Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = palette.ctaText, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+ Create Group Food Poll", color = palette.ctaText)
                }

                if (pollStops.isEmpty()) {
                    AeroGlassCard(shape = AeroTheme.shapes.hero) {
                        Text(
                            text = "No active meal polls yet. Tap above to let your group vote on lunch or dinner spots.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    pollStops.forEach { stop ->
                        val poll = stop.foodPoll ?: return@forEach
                        val dayNum = trip.days.firstOrNull { it.id == stop.dayId }?.dayNumber ?: 1
                        AeroFoodPollCard(
                            eyebrow = "DAY $dayNum • GROUP POLL",
                            poll = poll,
                            isMutating = isMutatingStop,
                            onVoteOption = { optId -> onVoteFoodPoll(stop.id, optId) },
                            onAddOptionClick = null,
                            onDeleteClick = null,
                            stopIdTagPrefix = "vault_poll_${stop.id}"
                        )
                    }
                }
            }

            VaultSegment.IMPORT -> {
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
        }
    }
}
