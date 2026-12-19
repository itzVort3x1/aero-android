package com.aero.travel.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.aero.travel.domain.trips.OnlineViewer
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * Translucent glass surface color for floating thumb-zone dock capsules.
 */
@Composable
internal fun aeroFloatingDockColor(): Color {
    val palette = AeroTheme.colors
    // High-opacity frosted fill prevents sharp card text behind the dock from ghosting through without backdrop blur.
    return palette.cardSolid.copy(alpha = if (palette.isDark) 0.95f else 0.97f)
}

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
        color = aeroFloatingDockColor(),
        tonalElevation = 0.dp,
        shadowElevation = 16.dp,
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
                val icon = workspaceTabIcon(tab)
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

private fun workspaceTabIcon(tab: AeroWorkspaceTab): ImageVector = when (tab) {
    AeroWorkspaceTab.TRIPS -> Icons.Rounded.AutoAwesome
    AeroWorkspaceTab.PLAN -> Icons.Rounded.Explore
    AeroWorkspaceTab.MAP -> Icons.Rounded.Map
    AeroWorkspaceTab.LIVE -> Icons.Rounded.Bolt
    AeroWorkspaceTab.VAULT -> Icons.Rounded.ConfirmationNumber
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
        color = aeroFloatingDockColor(),
        tonalElevation = 0.dp,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThumbDayArrowButton(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = "Previous day",
                enabled = canGoPrev && !isBusy,
                onClick = onPrevDay,
                testTag = "day_prev_button"
            )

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
                    text = "$dayDateLabel • Tap any stop",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            ThumbDayArrowButton(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = "Next day",
                enabled = canGoNext && !isBusy,
                onClick = onNextDay,
                testTag = "day_next_button"
            )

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

@Composable
private fun ThumbDayArrowButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = palette.cardSolid,
        border = BorderStroke(1.dp, palette.border.copy(alpha = if (enabled) 1f else 0.35f)),
        modifier = Modifier
            .size(AeroTheme.spacing.minTouchTarget)
            .testTag(testTag)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) palette.primaryText else palette.mutedText.copy(alpha = 0.45f)
            )
        }
    }
}

/**
 * Calm Reorder Mode bottom bar replacing the day switcher: [+ Add Stop] [✓ Done].
 */
@Composable
fun AeroReorderDockBar(
    isBusy: Boolean,
    onAddStopClick: () -> Unit,
    onDoneClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("reorder_dock_bar"),
        shape = RoundedCornerShape(22.dp),
        color = aeroFloatingDockColor(),
        tonalElevation = 0.dp,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onAddStopClick,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                color = palette.cardSolid,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget)
                    .testTag("reorder_add_stop_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "+ Add Stop",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = palette.primaryText
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(palette.accent, palette.accentSecondary)))
                    .clickable(enabled = !isBusy, role = Role.Button, onClick = onDoneClick)
                    .testTag("reorder_done_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = palette.ctaText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = palette.ctaText
                    )
                }
            }
        }
    }
}

/**
 * Presence & day stop summary pill shown under the Plan header (and amber Reordering Day banner in reorder mode).
 */
@Composable
fun AeroPresencePillBar(
    onlineViewers: List<OnlineViewer>,
    stopCount: Int,
    weatherSummary: String?,
    fallbackOnlineText: String,
    modifier: Modifier = Modifier,
    reorderDayNumber: Int? = null,
    onDoneReorder: (() -> Unit)? = null
) {
    val palette = AeroTheme.colors
    val isReordering = reorderDayNumber != null
    val presenceLabel = when {
        isReordering -> "Reordering Day $reorderDayNumber"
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
                        .background(if (isReordering) palette.warning else palette.success)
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

            if (isReordering && onDoneReorder != null) {
                Surface(
                    onClick = onDoneReorder,
                    shape = RoundedCornerShape(10.dp),
                    color = palette.glow,
                    modifier = Modifier.testTag("presence_reorder_done_button")
                ) {
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else {
                Text(
                    text = rightSummary,
                    style = AeroTextStyles.telemetryMono.copy(fontSize = 11.sp),
                    color = palette.mutedText,
                    maxLines = 1
                )
            }
        }
    }
}
