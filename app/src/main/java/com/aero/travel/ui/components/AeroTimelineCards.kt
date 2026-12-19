package com.aero.travel.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.TransitStopMeta
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * Compact `⋮` ellipsis overflow menu shared by every timeline card to keep card surfaces
 * uncluttered while offering Edit (including Group Poll toggle) and Delete actions.
 */
@Composable
internal fun AeroStopOverflowMenuButton(
    enabled: Boolean,
    onEditClick: (() -> Unit)?,
    onDeleteClick: (() -> Unit)?,
    menuTestTag: String,
    editTestTag: String,
    deleteTestTag: String,
    editLabel: String = "Edit Stop",
    deleteLabel: String = "Delete Stop"
) {
    if (onEditClick == null && onDeleteClick == null) return
    val palette = AeroTheme.colors
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(
            onClick = { expanded = true },
            enabled = enabled,
            modifier = Modifier
                .size(34.dp)
                .testTag(menuTestTag)
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Stop actions",
                tint = palette.mutedText,
                modifier = Modifier.size(18.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = palette.cardSolid
        ) {
            if (onEditClick != null) {
                DropdownMenuItem(
                    text = { Text(editLabel, color = palette.primaryText) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        expanded = false
                        onEditClick()
                    },
                    modifier = Modifier.testTag(editTestTag)
                )
            }
            if (onDeleteClick != null) {
                DropdownMenuItem(
                    text = { Text(deleteLabel, color = palette.error) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = palette.error,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        expanded = false
                        onDeleteClick()
                    },
                    modifier = Modifier.testTag(deleteTestTag)
                )
            }
        }
    }
}

/**
 * Wraps any timeline stop card with the vertical gradient timeline rail & node marker on the left.
 */
@Composable
fun AeroTimelineSpineItem(
    nodeColor: Color,
    isLastItem: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = AeroTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(14.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            Canvas(
                modifier = Modifier
                    .width(14.dp)
                    .fillMaxHeight()
            ) {
                val centerX = size.width / 2f
                val nodeY = 24.dp.toPx()
                val bottomY = if (isLastItem) nodeY + 18.dp.toPx() else size.height + 12.dp.toPx()
                drawLine(
                    brush = Brush.verticalGradient(
                        listOf(nodeColor.copy(alpha = 0.7f), palette.border)
                    ),
                    start = Offset(centerX, 0f),
                    end = Offset(centerX, bottomY),
                    strokeWidth = 2.dp.toPx()
                )
                drawCircle(
                    color = palette.background,
                    radius = 5.5.dp.toPx(),
                    center = Offset(centerX, nodeY)
                )
                drawCircle(
                    color = nodeColor,
                    radius = 3.5.dp.toPx(),
                    center = Offset(centerX, nodeY)
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}

/**
 * Perforated ticket card rendered on the timeline for rail/flight/transit stops with a 1-tap Show QR action
 * and ellipsis menu / long-press editing.
 */
@Composable
fun AeroTimelineRailCard(
    timeLabel: String,
    transit: TransitStopMeta,
    confirmationCode: String?,
    isMutating: Boolean,
    onShowQrClick: () -> Unit,
    onEditClick: (() -> Unit)?,
    onDeleteClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    showQrTestTag: String = "show_qr_button",
    menuTestTag: String = "stop_menu_button",
    editTestTag: String = "edit_stop_button",
    deleteTestTag: String = "delete_stop_button"
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current

    AeroTicketCard(
        modifier = modifier,
        onLongClick = if (!isMutating) onEditClick else null,
        stubContent = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = transit.seatInfo.ifBlank { "Offline ticket cached" },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onShowQrClick()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.glow,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .testTag(showQrTestTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = palette.success,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (transit.offlineQrReady) "✓ Show QR" else "Show QR",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = palette.success
                        )
                    }
                }
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$timeLabel • ${transit.badgeLabel}",
                style = AeroTextStyles.telemetryMono,
                color = palette.accent,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!confirmationCode.isNullOrBlank()) {
                    AeroTelemetryTag(text = "#$confirmationCode")
                }
                AeroStopOverflowMenuButton(
                    enabled = !isMutating,
                    onEditClick = onEditClick,
                    onDeleteClick = onDeleteClick,
                    menuTestTag = menuTestTag,
                    editTestTag = editTestTag,
                    deleteTestTag = deleteTestTag
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(transit.originCode, style = AeroTextStyles.airportCodeMono, color = palette.primaryText)
                Text(transit.originLabel, style = MaterialTheme.typography.bodySmall, color = palette.mutedText)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Train,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                AeroDashedDivider()
                Text(
                    text = transit.carrierLine,
                    style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(transit.destinationCode, style = AeroTextStyles.airportCodeMono, color = palette.primaryText)
                Text(transit.destinationLabel, style = MaterialTheme.typography.bodySmall, color = palette.mutedText)
            }
        }
    }
}

/**
 * Activity / hotel / food timeline card with district weather, optional EXIF photo preview strip,
 * and ellipsis menu / long-press editing.
 */
@Composable
fun AeroTimelineStopCard(
    eyebrow: String,
    accentColor: Color,
    title: String,
    notes: String?,
    trailingBadge: String?,
    confirmationCode: String?,
    photoTimestamps: List<String>,
    exifExtraCount: Int,
    isMutating: Boolean,
    onEditClick: (() -> Unit)?,
    onPhotoStripClick: (() -> Unit)?,
    onDeleteClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    menuTestTag: String = "stop_menu_button",
    editTestTag: String = "edit_stop_button",
    deleteTestTag: String = "delete_stop_button"
) {
    val palette = AeroTheme.colors

    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = AeroTheme.shapes.hero,
        onLongClick = if (!isMutating) onEditClick else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = eyebrow,
                    style = AeroTextStyles.telemetryMono,
                    color = accentColor,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!trailingBadge.isNullOrBlank()) {
                        Text(
                            text = trailingBadge,
                            style = AeroTextStyles.telemetryMono.copy(fontSize = 11.sp),
                            color = palette.mutedText
                        )
                    }
                    if (!confirmationCode.isNullOrBlank()) {
                        AeroTelemetryTag(text = "#$confirmationCode")
                    }
                    AeroStopOverflowMenuButton(
                        enabled = !isMutating,
                        onEditClick = onEditClick,
                        onDeleteClick = onDeleteClick,
                        menuTestTag = menuTestTag,
                        editTestTag = editTestTag,
                        deleteTestTag = deleteTestTag
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = palette.primaryText
                )
                if (!notes.isNullOrBlank()) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText
                    )
                }
            }

            if (photoTimestamps.isNotEmpty() || exifExtraCount > 0) {
                ExifPhotoPreviewStrip(
                    photoTimestamps = photoTimestamps,
                    exifExtraCount = exifExtraCount,
                    onClick = onPhotoStripClick
                )
            }
        }
    }
}

@Composable
private fun ExifPhotoPreviewStrip(
    photoTimestamps: List<String>,
    exifExtraCount: Int,
    onClick: (() -> Unit)?
) {
    val palette = AeroTheme.colors
    val grads = listOf(
        listOf(Color(0xFF0F766E), Color(0xFF0E7490)),
        listOf(Color(0xFFB45309), Color(0xFF9F1239))
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        photoTimestamps.take(2).forEachIndexed { index, stamp ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(grads[index % grads.size]))
                    .clickable(enabled = onClick != null) { onClick?.invoke() }
                    .padding(8.dp),
                contentAlignment = Alignment.BottomStart
            ) {
                Text(
                    text = stamp,
                    style = AeroTextStyles.telemetryMono.copy(fontSize = 11.sp),
                    color = Color.White
                )
            }
        }

        if (exifExtraCount > 0) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = onClick != null) { onClick?.invoke() },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRoundRect(
                        color = palette.border,
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                        style = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    )
                }
                Text(
                    text = "+$exifExtraCount EXIF",
                    style = AeroTextStyles.telemetryMono.copy(fontSize = 11.sp),
                    color = palette.accent
                )
            }
        }
    }
}
