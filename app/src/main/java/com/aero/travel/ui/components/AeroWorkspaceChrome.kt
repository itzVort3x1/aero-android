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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.FoodPoll
import com.aero.travel.domain.trips.FoodPollOption
import com.aero.travel.domain.trips.OnlineViewer
import com.aero.travel.domain.trips.TransitStopMeta
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * Floating 5-tab thumb dock (`Trips`, `Plan`, `Map`, `Live`, `Vault`) matching AERO Travel OS specs.
 */
@Composable
fun AeroWorkspaceBottomBar(
    activeTab: AeroWorkspaceTab,
    onSelectTab: (AeroWorkspaceTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("workspace_bottom_bar"),
        shape = RoundedCornerShape(24.dp),
        color = palette.cardSolid,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AeroWorkspaceTab.entries.forEach { tab ->
                val isSelected = tab == activeTab
                val icon = when (tab) {
                    AeroWorkspaceTab.TRIPS -> Icons.Rounded.AutoAwesome
                    AeroWorkspaceTab.PLAN -> Icons.Rounded.Explore
                    AeroWorkspaceTab.MAP -> Icons.Rounded.Map
                    AeroWorkspaceTab.LIVE -> Icons.Rounded.Bolt
                    AeroWorkspaceTab.VAULT -> Icons.Rounded.ConfirmationNumber
                }
                val contentTint = if (isSelected) palette.accent else palette.mutedText

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isSelected) palette.glow else Color.Transparent)
                        .clickable(role = Role.Tab) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(tab)
                        }
                        .semantics {
                            selected = isSelected
                            contentDescription = tab.label
                        }
                        .testTag("bottom_tab_${tab.routeKey}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (tab == AeroWorkspaceTab.LIVE && !isSelected) palette.warning else contentTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = contentTint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Thumb-zone Day Switcher bar docked above the 5-tab bar: [<] Day N • Label [>] [+ Stop].
 */
@Composable
fun AeroThumbDaySwitcherBar(
    dayNumber: Int,
    dayLabel: String,
    dayDateLabel: String,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    isBusy: Boolean,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onAddStopClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("thumb_day_switcher"),
        shape = RoundedCornerShape(22.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPrevDay()
                },
                enabled = canGoPrev && !isBusy,
                shape = RoundedCornerShape(14.dp),
                color = palette.cardSolid,
                border = BorderStroke(1.dp, palette.border.copy(alpha = if (canGoPrev) 1f else 0.35f)),
                modifier = Modifier
                    .size(AeroTheme.spacing.minTouchTarget)
                    .testTag("day_prev_button")
                    .semantics { contentDescription = "Previous day" }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = if (canGoPrev) palette.primaryText else palette.mutedText.copy(alpha = 0.45f)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Day $dayNumber • $dayLabel",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$dayDateLabel • Tap ‹ ›",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onNextDay()
                },
                enabled = canGoNext && !isBusy,
                shape = RoundedCornerShape(14.dp),
                color = palette.cardSolid,
                border = BorderStroke(1.dp, palette.border.copy(alpha = if (canGoNext) 1f else 0.35f)),
                modifier = Modifier
                    .size(AeroTheme.spacing.minTouchTarget)
                    .testTag("day_next_button")
                    .semantics { contentDescription = "Next day" }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = if (canGoNext) palette.primaryText else palette.mutedText.copy(alpha = 0.45f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(palette.accent, palette.accentSecondary)))
                    .clickable(enabled = !isBusy, role = Role.Button) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAddStopClick()
                    }
                    .testTag("add_stop_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = palette.ctaText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Stop",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = palette.ctaText
                    )
                }
            }
        }
    }
}

/**
 * Presence & day stop summary pill shown under the Plan header.
 */
@Composable
fun AeroPresencePillBar(
    onlineViewers: List<OnlineViewer>,
    stopCount: Int,
    weatherSummary: String?,
    fallbackOnlineText: String,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val presenceLabel = when {
        onlineViewers.size > 1 -> "${onlineViewers.size} Online: ${onlineViewers.joinToString(", ") { it.displayName }}"
        onlineViewers.size == 1 -> "1 Online: ${onlineViewers.first().displayName}"
        else -> fallbackOnlineText
    }
    val rightSummary = buildString {
        append("$stopCount stop${if (stopCount == 1) "" else "s"}")
        if (!weatherSummary.isNullOrBlank()) {
            append(" • $weatherSummary")
        }
    }

    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(palette.success)
                )
                Text(
                    text = presenceLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = rightSummary,
                style = AeroTextStyles.telemetryMono.copy(fontSize = 11.sp),
                color = palette.mutedText,
                maxLines = 1
            )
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
 * Perforated ticket card rendered on the timeline for rail/flight/transit stops with a 1-tap Show QR action.
 */
@Composable
fun AeroTimelineRailCard(
    timeLabel: String,
    transit: TransitStopMeta,
    confirmationCode: String?,
    isMutating: Boolean,
    onShowQrClick: () -> Unit,
    onDeleteClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    showQrTestTag: String = "show_qr_button",
    deleteTestTag: String = "delete_stop_button"
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current

    AeroTicketCard(
        modifier = modifier,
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
                text = "${timeLabel} • ${transit.badgeLabel}",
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
                if (onDeleteClick != null) {
                    IconButton(
                        onClick = onDeleteClick,
                        enabled = !isMutating,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag(deleteTestTag)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove transit pass",
                            tint = palette.mutedText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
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
 * Interactive Group Food Poll Card matching AERO Spatial Timeline specs (`12:30 • GROUP POLL`,
 * `TAP TO VOTE`, proportional option vote bars >= 48dp target height, and option addition).
 */
@Composable
fun AeroFoodPollCard(
    eyebrow: String,
    poll: FoodPoll,
    isMutating: Boolean,
    onVoteOption: (String) -> Unit,
    onAddOptionClick: (() -> Unit)?,
    onDeleteClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    stopIdTagPrefix: String = "poll",
    deleteTestTag: String = "delete_poll_stop"
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current
    val winner = poll.leadingOption()

    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = AeroTheme.shapes.hero,
        borderColor = palette.warning.copy(alpha = 0.78f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = eyebrow,
                    style = AeroTextStyles.telemetryMono,
                    color = palette.warning,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "TAP TO VOTE",
                        style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                        color = palette.mutedText
                    )
                    if (onDeleteClick != null) {
                        IconButton(
                            onClick = onDeleteClick,
                            enabled = !isMutating,
                            modifier = Modifier
                                .size(30.dp)
                                .testTag(deleteTestTag)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove poll",
                                tint = palette.mutedText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.HowToVote,
                    contentDescription = null,
                    tint = palette.warning,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = poll.question,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = palette.primaryText
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                poll.options.forEach { option ->
                    FoodPollOptionButton(
                        option = option,
                        percentage = poll.percentageFor(option),
                        isSelected = poll.selectedOptionId == option.id,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onVoteOption(option.id)
                        },
                        modifier = Modifier.testTag("${stopIdTagPrefix}_option_${option.id}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tallyText = buildString {
                    append("${poll.totalVotes} vote${if (poll.totalVotes == 1) "" else "s"}")
                    if (winner != null && poll.totalVotes > 0) {
                        append(" • Leading: ${winner.label}")
                    }
                }
                Text(
                    text = tallyText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (onAddOptionClick != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = onAddOptionClick,
                        shape = RoundedCornerShape(10.dp),
                        color = palette.glow,
                        modifier = Modifier.testTag("${stopIdTagPrefix}_add_option")
                    ) {
                        Text(
                            text = "+ Option",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodPollOptionButton(
    option: FoodPollOption,
    percentage: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val fillFraction = (percentage / 100f).coerceIn(0f, 1f)

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget)
            .semantics {
                selected = isSelected
                contentDescription = "${option.id}. ${option.label}, $percentage%"
            },
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) palette.glow else palette.cardSolid.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) palette.accent else palette.border
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (fillFraction > 0f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillFraction)
                            .fillMaxHeight()
                            .background(
                                if (isSelected) palette.accent.copy(alpha = 0.14f)
                                else palette.mutedText.copy(alpha = 0.08f)
                            )
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${option.id}. ${option.label}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 13.sp
                    ),
                    color = palette.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "$percentage%",
                    style = AeroTextStyles.telemetryMono.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isSelected) palette.accent else palette.mutedText
                )
            }
        }
    }
}

/**
 * Activity / hotel / plain-food timeline card with district weather & optional EXIF photo preview strip.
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
    canStartFoodPoll: Boolean,
    isMutating: Boolean,
    onStartFoodPoll: (() -> Unit)?,
    onPhotoStripClick: (() -> Unit)?,
    onDeleteClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    deleteTestTag: String = "delete_stop_button",
    startPollTestTag: String = "start_food_poll_button"
) {
    val palette = AeroTheme.colors

    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = AeroTheme.shapes.hero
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
                    if (onDeleteClick != null) {
                        IconButton(
                            onClick = onDeleteClick,
                            enabled = !isMutating,
                            modifier = Modifier
                                .size(30.dp)
                                .testTag(deleteTestTag)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove $title",
                                tint = palette.mutedText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val grads = listOf(
                        listOf(Color(0xFF0F766E), Color(0xFF0E7490)),
                        listOf(Color(0xFFB45309), Color(0xFF9F1239))
                    )
                    photoTimestamps.take(2).forEachIndexed { index, stamp ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(grads[index % grads.size]))
                                .clickable(enabled = onPhotoStripClick != null) { onPhotoStripClick?.invoke() }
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
                                .clickable(enabled = onPhotoStripClick != null) { onPhotoStripClick?.invoke() },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawRoundRect(
                                    color = palette.border,
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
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

            if (canStartFoodPoll && onStartFoodPoll != null) {
                Surface(
                    onClick = onStartFoodPoll,
                    shape = RoundedCornerShape(12.dp),
                    color = palette.warning.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.50f)),
                    modifier = Modifier.testTag(startPollTestTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = palette.warning,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Start Group Food Poll",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = palette.warning
                        )
                    }
                }
            }
        }
    }
}
