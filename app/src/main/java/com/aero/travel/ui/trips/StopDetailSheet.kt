package com.aero.travel.ui.trips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.AddStopInput
import com.aero.travel.domain.trips.TripDay
import com.aero.travel.domain.trips.TripStop
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.components.AeroFeedbackBanner
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroTelemetryTag
import com.aero.travel.ui.components.accentColor
import com.aero.travel.ui.components.visualSpec
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme
import java.time.Duration
import java.time.Instant
import java.util.Locale

/**
 * Unified progressive-disclosure modal bottom sheet hosting Stop Detail (`ui_2b_stop_detail_sheet`)
 * and inline Stop Editor (`ui_2c_stop_edit_sheet`) in one single Dialog container to avoid
 * window flicker when toggling between inspecting and editing a stop.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StopDetailSheet(
    stop: TripStop,
    day: TripDay,
    days: List<TripDay>,
    tripDestination: String,
    moveTargetDay: TripDay?,
    isEditMode: Boolean,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onEditClick: () -> Unit,
    onBackToDetail: () -> Unit,
    onStartReorder: () -> Unit,
    onMoveToDay: (TripDay) -> Unit,
    onDeleteClick: () -> Unit,
    onSaveEdit: (targetDayId: String, targetDayDateIso: String, input: AddStopInput) -> Unit,
    onOpenMap: () -> Unit,
    onShowQr: () -> Unit,
    onOpenPhotos: () -> Unit
) {
    val palette = AeroTheme.colors
    val spec = stop.stopType.visualSpec()
    val accent = stop.stopType.accentColor()
    var editError by remember(stop.id, isEditMode) { mutableStateOf<String?>(null) }
    var editEyebrow by remember(stop.id) { mutableStateOf("EDIT STOP") }
    var editAccent by remember(stop.id) { mutableStateOf(accent) }
    var editTitle by remember(stop.id) { mutableStateOf(stop.title) }

    val durationLabel = remember(stop.startTimeIso, stop.endTimeIso) {
        computeDurationMinutesLabel(stop.startTimeIso, stop.endTimeIso)
    }
    val categoryLabel = if (stop.groupPoll != null) spec.pollEyebrowTag else stop.stopType.displayLabel
    val headerEyebrow = buildString {
        append(stop.formattedTimeHhMm())
        if (durationLabel != null) append(" • $durationLabel")
        append(" • $categoryLabel")
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isMutating) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.cardSolid,
        contentColor = palette.primaryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(if (isEditMode) "add_stop_sheet" else "stop_detail_sheet")
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isEditMode) {
                EditStopSheetHeader(
                    eyebrow = editEyebrow,
                    eyebrowColor = editAccent,
                    title = editTitle,
                    isBusy = isMutating,
                    onBack = onBackToDetail,
                    onClose = onDismiss
                )
                if (editError != null) {
                    AeroFeedbackBanner(
                        message = editError!!,
                        isError = true,
                        onDismiss = { editError = null }
                    )
                }
                AddStopFormBody(
                    tripDestination = tripDestination,
                    day = day,
                    days = days,
                    initialPollMode = stop.groupPoll != null,
                    initialCategory = stop.stopType,
                    editingStop = stop,
                    isSubmitting = isMutating,
                    onError = { editError = it },
                    onHeaderStateChanged = { eyebrow, color, title ->
                        editEyebrow = eyebrow
                        editAccent = color
                        editTitle = title
                    },
                    onDismiss = onDismiss,
                    onDeleteStop = onDeleteClick,
                    onSubmit = onSaveEdit
                )
            } else {
                StopDetailHeader(
                    eyebrow = headerEyebrow,
                    accentColor = accent,
                    title = stop.title,
                    dayNumber = day.dayNumber,
                    moveTargetDay = moveTargetDay,
                    isMutating = isMutating,
                    onEditClick = onEditClick,
                    onStartReorder = onStartReorder,
                    onMoveToDay = onMoveToDay,
                    onDeleteClick = onDeleteClick,
                    onClose = onDismiss
                )

                LocationSummaryCard(
                    dayNumber = day.dayNumber,
                    locationLine = buildLocationSummary(stop, day, tripDestination),
                    onMapClick = onOpenMap
                )

                NotesAndDetailsCard(stop = stop, onEditClick = onEditClick)

                if (stop.photoTimestamps.isNotEmpty() || stop.exifExtraCount > 0) {
                    DetailExifPhotosSection(
                        photoTimestamps = stop.photoTimestamps,
                        exifExtraCount = stop.exifExtraCount,
                        onOpenPhotos = onOpenPhotos
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AeroGradientButton(
                        onClick = onEditClick,
                        enabled = !isMutating,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stop_detail_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = palette.ctaText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Edit Stop",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.ctaText
                        )
                    }

                    val showsQr = stop.stopType == TripStopType.TRANSIT || !stop.confirmationCode.isNullOrBlank()
                    AeroSecondaryButton(
                        onClick = if (showsQr) onShowQr else onOpenMap,
                        enabled = !isMutating,
                        fillMaxWidth = false,
                        minHeight = AeroTheme.spacing.primaryButtonHeight,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 96.dp)
                            .testTag("stop_detail_secondary_button")
                    ) {
                        Text(
                            text = if (showsQr) "Show QR" else "Route",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.primaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StopDetailHeader(
    eyebrow: String,
    accentColor: Color,
    title: String,
    dayNumber: Int,
    moveTargetDay: TripDay?,
    isMutating: Boolean,
    onEditClick: () -> Unit,
    onStartReorder: () -> Unit,
    onMoveToDay: (TripDay) -> Unit,
    onDeleteClick: () -> Unit,
    onClose: () -> Unit
) {
    val palette = AeroTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = eyebrow,
                style = AeroTextStyles.telemetryMono,
                color = accentColor
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                color = palette.primaryText
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box {
                HeaderActionTile(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = "Stop Actions",
                    enabled = !isMutating,
                    onClick = { menuExpanded = true },
                    testTag = "stop_detail_ellipsis_button"
                )
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = palette.cardSurface
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit Stop Details", color = palette.accent, fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp)) },
                        onClick = { menuExpanded = false; onEditClick() },
                        modifier = Modifier.testTag("sheet_menu_edit_details")
                    )
                    DropdownMenuItem(
                        text = { Text("Reorder in Day $dayNumber", color = palette.primaryText) },
                        leadingIcon = { Icon(Icons.Rounded.SwapVert, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(18.dp)) },
                        onClick = { menuExpanded = false; onStartReorder() },
                        modifier = Modifier.testTag("sheet_menu_reorder")
                    )
                    if (moveTargetDay != null) {
                        DropdownMenuItem(
                            text = { Text("→ Move to Day ${moveTargetDay.dayNumber}", color = palette.primaryText) },
                            onClick = { menuExpanded = false; onMoveToDay(moveTargetDay) },
                            modifier = Modifier.testTag("sheet_menu_move_day")
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Delete Stop", color = palette.error, fontWeight = FontWeight.SemiBold) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.error, modifier = Modifier.size(18.dp)) },
                        onClick = { menuExpanded = false; onDeleteClick() },
                        modifier = Modifier.testTag("sheet_menu_delete")
                    )
                }
            }

            HeaderActionTile(
                icon = Icons.Rounded.Close,
                contentDescription = "Close",
                enabled = !isMutating,
                onClick = onClose,
                testTag = "stop_detail_close_button"
            )
        }
    }
}

@Composable
private fun HeaderActionTile(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = AeroTheme.colors
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier
            .size(44.dp)
            .testTag(testTag)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun LocationSummaryCard(
    dayNumber: Int,
    locationLine: String,
    onMapClick: () -> Unit
) {
    val palette = AeroTheme.colors
    AeroGlassCard(shape = AeroTheme.shapes.card) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "DAY $dayNumber • LOCATION",
                    style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                    color = palette.mutedText
                )
                Text(
                    text = locationLine,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                onClick = onMapClick,
                shape = RoundedCornerShape(12.dp),
                color = palette.glow,
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .testTag("stop_detail_map_button")
            ) {
                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Map →",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = palette.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun NotesAndDetailsCard(stop: TripStop, onEditClick: () -> Unit) {
    val palette = AeroTheme.colors
    val detailCopy = buildString {
        stop.transitMeta?.let { tm ->
            append("${tm.originCode} (${tm.originLabel}) → ${tm.destinationCode} (${tm.destinationLabel}) • ${tm.carrierLine}")
            if (!stop.notes.isNullOrBlank()) append("\n")
        }
        if (!stop.notes.isNullOrBlank()) {
            append(stop.notes)
        } else if (stop.transitMeta == null && stop.groupPoll == null) {
            append("Tap Edit Stop below to add notes, booking confirmation, or turn this stop into a Group Poll.")
        }
        stop.groupPoll?.let { poll ->
            if (isNotEmpty()) append("\n")
            append("Poll (${poll.totalVotes} votes): ")
            append(poll.options.joinToString(" • ") { "${it.id}. ${it.label} (${poll.percentageFor(it)}%)" })
        }
    }

    AeroGlassCard(shape = AeroTheme.shapes.card, onClick = onEditClick) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NOTES & DETAILS",
                    style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                    color = palette.mutedText
                )
                if (!stop.confirmationCode.isNullOrBlank()) {
                    AeroTelemetryTag(text = "#${stop.confirmationCode}")
                }
            }
            Text(
                text = detailCopy,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp),
                color = palette.primaryText
            )
        }
    }
}

@Composable
private fun DetailExifPhotosSection(
    photoTimestamps: List<String>,
    exifExtraCount: Int,
    onOpenPhotos: () -> Unit
) {
    val palette = AeroTheme.colors
    val totalCount = photoTimestamps.size + exifExtraCount
    val grads = listOf(
        listOf(Color(0xFF0F766E), Color(0xFF0E7490)),
        listOf(Color(0xFFB45309), Color(0xFF9F1239))
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "EXIF MATCHED PHOTOS ($totalCount)",
                style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                color = palette.mutedText
            )
            Text(
                text = "AUTO-GROUPED",
                style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                color = palette.success
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            photoTimestamps.take(2).forEachIndexed { idx, stamp ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(grads[idx % grads.size]))
                        .padding(8.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Text(stamp, style = AeroTextStyles.telemetryMono.copy(fontSize = 11.sp), color = Color.White)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenPhotos)
                    .drawBehind {
                        drawRoundRect(
                            color = palette.border,
                            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                            style = Stroke(width = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f))
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "All $totalCount →",
                    style = AeroTextStyles.telemetryMono.copy(fontSize = 11.sp),
                    color = palette.accent
                )
            }
        }
    }
}

private fun computeDurationMinutesLabel(startIso: String?, endIso: String?): String? {
    if (startIso.isNullOrBlank() || endIso.isNullOrBlank()) return null
    val mins = runCatching {
        Duration.between(Instant.parse(startIso), Instant.parse(endIso)).toMinutes()
    }.getOrNull() ?: return null
    return if (mins > 0L) "${mins}M" else null
}

private fun buildLocationSummary(stop: TripStop, day: TripDay, tripDestination: String): String {
    val labelPart = stop.districtLabel?.takeIf { it.isNotBlank() && it != "GROUP POLL" }
        ?: day.label.ifBlank { tripDestination }
    return if (stop.latitude != null && stop.longitude != null) {
        String.format(Locale.US, "%s • %.4f°, %.4f°", labelPart, stop.latitude, stop.longitude)
    } else {
        "$labelPart • ${tripDestination.substringBefore(',')}"
    }
}
