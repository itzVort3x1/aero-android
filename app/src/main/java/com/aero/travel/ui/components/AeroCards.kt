package com.aero.travel.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * Custom perforated ticket silhouette with continuous semicircular side notches for travel passes.
 */
class PerforatedTicketShape(
    private val cornerRadius: Dp = 22.dp,
    private val notchRadius: Dp = 7.dp,
    private val notchVerticalBias: Float = 0.68f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val r = with(density) { cornerRadius.toPx() }.coerceAtMost(size.minDimension / 2f)
        val nr = with(density) { notchRadius.toPx() }
        val minNotchY = r + nr + with(density) { 4.dp.toPx() }
        val maxNotchY = size.height - r - nr - with(density) { 4.dp.toPx() }

        if (maxNotchY <= minNotchY) {
            val fallback = RoundedCornerShape(cornerRadius)
            return fallback.createOutline(size, layoutDirection, density)
        }

        val notchY = (size.height * notchVerticalBias).coerceIn(minNotchY, maxNotchY)
        val w = size.width
        val h = size.height

        val path = Path().apply {
            moveTo(r, 0f)
            lineTo(w - r, 0f)
            arcTo(Rect(w - 2f * r, 0f, w, 2f * r), -90f, 90f, false)

            lineTo(w, notchY - nr)
            arcTo(Rect(w - nr, notchY - nr, w + nr, notchY + nr), -90f, -180f, false)

            lineTo(w, h - r)
            arcTo(Rect(w - 2f * r, h - 2f * r, w, h), 0f, 90f, false)

            lineTo(r, h)
            arcTo(Rect(0f, h - 2f * r, 2f * r, h), 90f, 90f, false)

            lineTo(0f, notchY + nr)
            arcTo(Rect(-nr, notchY - nr, nr, notchY + nr), 90f, -180f, false)

            lineTo(0f, r)
            arcTo(Rect(0f, 0f, 2f * r, 2f * r), 180f, 90f, false)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Reusable frosted-glass container card with optional click and long-press handling.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AeroGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = AeroTheme.shapes.card,
    borderColor: Color = AeroTheme.colors.border,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val haptics = LocalHapticFeedback.current
    if (onClick == null && onLongClick == null) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = AeroTheme.colors.cardSurface,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(content = content)
        }
    } else {
        Box(
            modifier = modifier
                .background(AeroTheme.colors.cardSurface, shape)
                .border(1.dp, borderColor, shape)
                .clip(shape)
                .combinedClickable(
                    onClick = {
                        if (onClick != null) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClick()
                        }
                    },
                    onLongClick = onLongClick?.let { callback ->
                        {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            callback()
                        }
                    }
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

/**
 * Reusable gradient expedition/onboarding hero card with optional flight-arc graphic and footer slot.
 */
@Composable
fun AeroHeroCard(
    badgeLabel: String,
    trailingTag: String,
    headline: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    showFlightArc: Boolean = true,
    footerContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    val palette = AeroTheme.colors
    val heroShape = AeroTheme.shapes.hero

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
    ) {
        if (showFlightArc) {
            FlightArcBackdrop(modifier = Modifier.matchParentSize())
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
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
                        text = badgeLabel,
                        style = AeroTextStyles.telemetryMono,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = trailingTag,
                    style = AeroTextStyles.telemetryMono,
                    color = Color.White.copy(alpha = 0.90f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    color = Color.White.copy(alpha = 0.94f)
                )
            }

            if (footerContent != null) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = footerContent
                )
            }
        }
    }
}

/**
 * Reusable icon-tile feature/action row card for onboarding pillars, sample routes, and vault rows.
 */
@Composable
fun AeroFeatureRowCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val palette = AeroTheme.colors
    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = AeroTheme.shapes.card,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AeroTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(AeroTheme.shapes.iconTile)
                    .background(palette.glow),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = palette.primaryText
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
            }

            if (trailing != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = trailing
                )
            }
        }
    }
}

/**
 * Reusable perforated boarding/rail/hotel pass card with semicircular side notches and dashed stub divider.
 */
@Composable
fun AeroTicketCard(
    modifier: Modifier = Modifier,
    notchVerticalBias: Float = 0.68f,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    stubContent: (@Composable ColumnScope.() -> Unit)? = null,
    bodyContent: @Composable ColumnScope.() -> Unit
) {
    val shape = PerforatedTicketShape(
        cornerRadius = AeroTheme.shapes.cardCornerRadius,
        notchRadius = AeroTheme.shapes.ticketNotchRadius,
        notchVerticalBias = notchVerticalBias
    )
    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        onClick = onClick,
        onLongClick = onLongClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            bodyContent()
            if (stubContent != null) {
                AeroDashedDivider()
                stubContent()
            }
        }
    }
}
