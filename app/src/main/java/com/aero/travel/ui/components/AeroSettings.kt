package com.aero.travel.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * Top sub-page navigation header with back pill, eyebrow/title center column, and right action badge.
 */
@Composable
fun AeroNavigationHeader(
    backLabel: String,
    eyebrow: String,
    title: String,
    statusLabel: String,
    statusColor: Color,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    onStatusClick: (() -> Unit)? = null,
    backTestTag: String = "nav_back_button",
    statusTestTag: String = "nav_status_badge"
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current
    val pillShape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onBackClick()
            },
            shape = pillShape,
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget)
                .testTag(backTestTag)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = backLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    color = palette.primaryText,
                    maxLines = 1
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = eyebrow,
                style = AeroTextStyles.telemetryMono,
                color = palette.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
        }

        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget)
                .clip(AeroTheme.shapes.pill)
                .then(
                    if (onStatusClick != null) {
                        Modifier.clickable(role = Role.Button) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStatusClick()
                        }
                    } else {
                        Modifier
                    }
                )
                .semantics(mergeDescendants = true) {
                    contentDescription = statusLabel
                }
                .testTag(statusTestTag),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = AeroTheme.shapes.pill,
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Text(
                    text = statusLabel,
                    style = AeroTextStyles.telemetryMono,
                    color = statusColor,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                )
            }
        }
    }
}

/**
 * Reusable frosted-glass section container for grouped settings, permissions, or preferences.
 */
@Composable
fun AeroSettingSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    trailingLabel: String? = null,
    trailingColor: Color = AeroTheme.colors.accent,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = AeroTheme.colors

    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = AeroTheme.shapes.hero
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = palette.primaryText,
                    modifier = Modifier.semantics { heading() }
                )
                if (trailingLabel != null) {
                    Text(
                        text = trailingLabel,
                        style = AeroTextStyles.telemetryMono,
                        color = trailingColor
                    )
                }
            }

            content()
        }
    }
}

/**
 * Bordered, accessible >= 48dp toggle preference row with AERO status chip indicator.
 */
@Composable
fun AeroTogglePreferenceRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current
    val rowShape = RoundedCornerShape(16.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget)
            .clip(rowShape)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { nextValue ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(nextValue)
                }
            ),
        shape = rowShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = AeroTheme.shapes.pill,
                color = if (checked) palette.glow else Color.Transparent,
                border = if (checked) null else BorderStroke(1.dp, palette.border)
            ) {
                Text(
                    text = if (checked) "✓ ON" else "OFF",
                    style = AeroTextStyles.telemetryMono,
                    color = if (checked) palette.success else palette.mutedText,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
        }
    }
}

/**
 * Reusable equal-width segmented option strip supporting theme mode, Vault sub-tabs, and layer selectors.
 */
@Composable
fun <T> AeroSegmentedSelector(
    options: List<T>,
    selectedOption: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagFor: ((T) -> String)? = null,
    shape: Shape = RoundedCornerShape(16.dp)
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current
    val activeBrush = Brush.linearGradient(listOf(palette.accent, palette.accentSecondary))

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selectedOption
            val label = labelFor(option)
            val tagModifier = testTagFor?.invoke(option)?.let { Modifier.testTag(it) } ?: Modifier

            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget)
                    .then(tagModifier)
                    .clip(shape)
                    .then(
                        if (isSelected) {
                            Modifier.background(brush = activeBrush)
                        } else {
                            Modifier
                                .background(palette.cardSurface)
                                .then(Modifier)
                        }
                    )
                    .clickable(role = Role.Tab) {
                        if (!isSelected) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(option)
                        }
                    }
                    .semantics {
                        this.selected = isSelected
                        role = Role.Tab
                    },
                contentAlignment = Alignment.Center
            ) {
                if (!isSelected) {
                    Surface(
                        modifier = Modifier
                            .matchParentSize(),
                        shape = shape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, palette.border)
                    ) {}
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (isSelected) palette.ctaText else palette.mutedText,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Compact >= 48dp frosted-glass action pill for cycling or picking preferences (e.g. Units, Currency).
 */
@Composable
fun AeroCompactPreferencePill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = AeroTheme.spacing.minTouchTarget
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(16.dp)

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = modifier.defaultMinSize(minHeight = minHeight),
        shape = shape,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Full-width outlined destructive button matching AERO error stroke styling and >= 48dp height.
 */
@Composable
fun AeroDestructiveOutlinedButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(16.dp)

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget),
        shape = shape,
        color = palette.cardSurface,
        border = BorderStroke(1.2.dp, palette.error.copy(alpha = if (enabled) 1f else 0.45f))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                color = palette.error.copy(alpha = if (enabled) 1f else 0.55f),
                maxLines = 1
            )
        }
    }
}
