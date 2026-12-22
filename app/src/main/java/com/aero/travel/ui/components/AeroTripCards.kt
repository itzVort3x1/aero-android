package com.aero.travel.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * Reusable top header for Empty Trips and Voyager Deck featuring optional primary pill + tappable Avatar.
 */
@Composable
fun AeroWorkspaceTopHeader(
    eyebrow: String,
    title: String,
    displayName: String,
    avatarUrl: String?,
    onAvatarClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    actionTestTag: String = "header_action_button",
    avatarTestTag: String = "open_profile_button"
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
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
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black
                ),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
        }

        if (actionLabel != null && onActionClick != null) {
            val ctaBrush = Brush.linearGradient(listOf(palette.accent, palette.accentSecondary))
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ctaBrush)
                    .clickable(role = Role.Button) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onActionClick()
                    }
                    .testTag(actionTestTag),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    color = palette.ctaText,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .defaultMinSize(
                    minWidth = AeroTheme.spacing.minTouchTarget,
                    minHeight = AeroTheme.spacing.minTouchTarget
                )
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Button) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAvatarClick()
                }
                .semantics { contentDescription = "Open Profile & Settings" }
                .testTag(avatarTestTag),
            contentAlignment = Alignment.Center
        ) {
            AeroAvatarBadge(
                displayName = displayName,
                avatarUrl = avatarUrl,
                size = 44.dp,
                shape = CircleShape
            )
        }
    }
}

/**
 * Dashed-border frosted-glass card used for empty onboarding/import callouts.
 */
@Composable
fun AeroDashedGlassCard(
    modifier: Modifier = Modifier,
    dashColor: Color = AeroTheme.colors.border,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = AeroTheme.colors
    val shape = AeroTheme.shapes.hero

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val stroke = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
                val radius = 24.dp.toPx()
                drawRoundRect(
                    color = dashColor,
                    cornerRadius = CornerRadius(radius, radius),
                    style = stroke
                )
            },
        shape = shape,
        color = palette.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

/**
 * Reusable 1-tap sample route or compact expedition card with 3-letter airport code tile.
 */
@Composable
fun AeroRouteSummaryRowCard(
    airportCode: String,
    title: String,
    subtitle: String,
    trailingActionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    usesWarmGradient: Boolean = false,
    isLoading: Boolean = false
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current
    val badgeColors = if (usesWarmGradient) {
        listOf(Color(0xFFB45309), Color(0xFFC2410C))
    } else {
        palette.heroGradientStops
    }

    AeroGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp),
        shape = AeroTheme.shapes.hero,
        onClick = {
            if (!isLoading) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.linearGradient(badgeColors)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = airportCode,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    ),
                    color = Color.White,
                    maxLines = 1
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.glow
            ) {
                Text(
                    text = if (isLoading) "..." else trailingActionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    color = palette.accent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/**
 * Signature gradient boarding-pass hero card for the traveler's featured expedition.
 */
@Composable
fun AeroExpeditionHeroCard(
    statusBadge: String,
    cacheBadge: String,
    originCode: String,
    originSubtitle: String,
    destinationCode: String,
    destinationSubtitle: String,
    dateRangeLabel: String,
    durationDaysLabel: String,
    tripTitle: String,
    trailingPrompt: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val heroShape = AeroTheme.shapes.hero
    val haptics = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = heroShape,
                ambientColor = palette.heroGradientStops.first().copy(alpha = 0.45f),
                spotColor = palette.heroGradientStops.last().copy(alpha = 0.45f)
            )
            .clip(heroShape)
            .background(
                brush = Brush.linearGradient(
                    colors = palette.heroGradientStops,
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .clickable(role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        FlightArcBackdrop(modifier = Modifier.matchParentSize())

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = statusBadge,
                        style = AeroTextStyles.telemetryMono,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0x4034D399)
                ) {
                    Text(
                        text = cacheBadge,
                        style = AeroTextStyles.telemetryMono,
                        color = Color(0xFFD1FAE5),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = originCode,
                        style = AeroTextStyles.airportCodeMono.copy(fontSize = 24.sp),
                        color = Color.White
                    )
                    Text(
                        text = originSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier.weight(1.2f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = durationDaysLabel,
                        style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 1
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(Color.White.copy(alpha = 0.40f))
                        )
                        Icon(
                            imageVector = Icons.Rounded.Flight,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(Color.White.copy(alpha = 0.40f))
                        )
                    }
                    Text(
                        text = dateRangeLabel,
                        style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = destinationCode,
                        style = AeroTextStyles.airportCodeMono.copy(fontSize = 24.sp),
                        color = Color.White
                    )
                    Text(
                        text = destinationSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.22f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tripTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = trailingPrompt,
                    style = AeroTextStyles.telemetryMono,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Selectable preference / vibe / stop-type chip with >= 48dp accessible touch height.
 */
@Composable
fun AeroSelectableChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = modifier
            .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget)
            .semantics {
                this.selected = isSelected
                contentDescription = label
            },
        shape = CircleShape,
        color = if (isSelected) palette.glow else Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) palette.accent.copy(alpha = 0.60f) else palette.border
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp
                ),
                color = if (isSelected) palette.accent else palette.mutedText,
                maxLines = 1
            )
        }
    }
}

/**
 * Reusable labeled chip category container with eyebrow header, selection hint, and wrapped [AeroSelectableChip] flow.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> AeroChipCategoryGroup(
    title: String,
    items: List<T>,
    labelFor: (T) -> String,
    isSelected: (T) -> Boolean,
    onItemClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    trailingHint: String? = null,
    itemTestTag: (T) -> String = { "chip_${labelFor(it)}" },
    accentColor: Color = AeroTheme.colors.accent
) {
    val palette = AeroTheme.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = AeroTextStyles.telemetryMono,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (trailingHint != null) {
                Text(
                    text = trailingHint,
                    style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                    color = palette.mutedText,
                    maxLines = 1
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                AeroSelectableChip(
                    label = labelFor(item),
                    isSelected = isSelected(item),
                    onClick = { onItemClick(item) },
                    modifier = Modifier.testTag(itemTestTag(item))
                )
            }
        }
    }
}

/**
 * Editable itinerary stop row with 48dp up/down reorder controls matching BYO-AI Step 3 and Timeline.
 */
@Composable
fun AeroEditableStopRow(
    eyebrow: String,
    stopType: TripStopType,
    title: String,
    subtitle: String?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    modifier: Modifier = Modifier,
    onEditClick: (() -> Unit)? = null,
    moveUpTestTag: String? = null,
    moveDownTestTag: String? = null
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current
    val typeColor = when (stopType) {
        TripStopType.ACTIVITY -> palette.success
        TripStopType.FOOD -> palette.warning
        TripStopType.HOTEL -> palette.accentSecondary
        TripStopType.TRANSIT -> palette.accent
    }

    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = AeroTheme.shapes.hero,
        onClick = onEditClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = eyebrow,
                    style = AeroTextStyles.telemetryMono,
                    color = typeColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = palette.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMoveUp()
                    },
                    enabled = canMoveUp,
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(
                        1.dp,
                        palette.border.copy(alpha = if (canMoveUp) 1f else 0.35f)
                    ),
                    modifier = Modifier
                        .size(AeroTheme.spacing.minTouchTarget)
                        .then(moveUpTestTag?.let { Modifier.testTag(it) } ?: Modifier)
                        .semantics { contentDescription = "Move $title up" }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = if (canMoveUp) palette.primaryText else palette.mutedText.copy(alpha = 0.4f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMoveDown()
                    },
                    enabled = canMoveDown,
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(
                        1.dp,
                        palette.border.copy(alpha = if (canMoveDown) 1f else 0.35f)
                    ),
                    modifier = Modifier
                        .size(AeroTheme.spacing.minTouchTarget)
                        .then(moveDownTestTag?.let { Modifier.testTag(it) } ?: Modifier)
                        .semantics { contentDescription = "Move $title down" }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = if (canMoveDown) palette.primaryText else palette.mutedText.copy(alpha = 0.4f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Reusable dismissible feedback banner for errors, sync status, and offline notices.
 */
@Composable
fun AeroFeedbackBanner(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val tint = if (isError) palette.error else palette.success

    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = AeroTheme.shapes.card,
        borderColor = tint.copy(alpha = 0.65f),
        onClick = onDismiss
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = tint,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
