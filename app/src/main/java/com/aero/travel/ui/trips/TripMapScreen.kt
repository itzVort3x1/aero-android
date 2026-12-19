package com.aero.travel.ui.trips

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.aero.travel.domain.trips.TripDay
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroPinnedWorkspaceShell
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroStatusPill
import com.aero.travel.ui.components.AeroWorkspaceBottomBar
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme
import java.util.Locale

private fun routePinFraction(index: Int, totalPins: Int): Pair<Float, Float> {
    val safeTotal = totalPins.coerceAtLeast(1)
    val xFrac = if (safeTotal == 1) 0.5f else 0.14f + (index.toFloat() / (safeTotal - 1)) * 0.72f
    val yFrac = if (index % 2 == 0) 0.28f + index * 0.08f else 0.60f - index * 0.04f
    return Pair(xFrac.coerceIn(0.10f, 0.88f), yFrac.coerceIn(0.18f, 0.82f))
}

/**
 * 3. Topographic Route Atlas tab (`ui_3_topographic_map`) plotting active day stops.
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            AeroStatusPill(label = "SYNCED • OFFLINE READY", indicatorColor = palette.success)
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
            Text("✓ OFFLINE CACHE", style = AeroTextStyles.telemetryMono, color = palette.success)
        }

        AeroGlassCard(shape = AeroTheme.shapes.hero) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
            ) {
                val plottedStops = dayStops.take(6)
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

                    if (plottedStops.size >= 2) {
                        val routePath = Path()
                        plottedStops.forEachIndexed { idx, _ ->
                            val (xf, yf) = routePinFraction(idx, plottedStops.size)
                            val px = size.width * xf
                            val py = size.height * yf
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

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
                ) {
                    val areaW = maxWidth - 44.dp
                    val areaH = maxHeight - 44.dp
                    plottedStops.forEachIndexed { idx, stop ->
                        val (xf, yf) = routePinFraction(idx, plottedStops.size)
                        val isSelected = idx == selectedPinIndex
                        val pinColor = when (stop.stopType) {
                            TripStopType.TRANSIT -> palette.accent
                            TripStopType.ACTIVITY -> palette.success
                            TripStopType.FOOD -> palette.warning
                            TripStopType.HOTEL -> palette.accentSecondary
                        }
                        Surface(
                            onClick = { selectedPinIndex = idx },
                            shape = CircleShape,
                            color = if (isSelected) pinColor else palette.cardSolid,
                            border = BorderStroke(2.dp, if (isSelected) Color.White else pinColor),
                            modifier = Modifier
                                .offset { IntOffset((areaW * xf).roundToPx(), (areaH * yf).roundToPx()) }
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
                            Text(coordText, style = MaterialTheme.typography.bodySmall, color = palette.mutedText)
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
