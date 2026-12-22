package com.aero.travel.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * Shared shimmer brush respecting system ANIMATOR_DURATION_SCALE reduced-motion preferences.
 */
@Composable
fun rememberAeroShimmerBrush(): Brush {
    val palette = AeroTheme.colors
    val reduceMotion = rememberReduceMotion()
    val shimmerAlpha = if (reduceMotion) {
        0.55f
    } else {
        val transition = rememberInfiniteTransition(label = "aero_skeleton")
        val animated by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shimmer_alpha"
        )
        animated
    }

    return Brush.horizontalGradient(
        colors = listOf(
            palette.border.copy(alpha = shimmerAlpha * 0.6f),
            palette.glow.copy(alpha = shimmerAlpha),
            palette.border.copy(alpha = shimmerAlpha * 0.6f)
        )
    )
}

@Composable
fun AeroSkeletonBox(
    brush: Brush,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    cornerRadius: Dp = 8.dp
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

@Composable
private fun AeroRouteEndpointSkeleton(
    brush: Brush,
    alignment: Alignment.Horizontal,
    subtitleWidth: Dp
) {
    Column(horizontalAlignment = alignment, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AeroSkeletonBox(brush = brush, modifier = Modifier.size(width = 58.dp, height = 26.dp))
        AeroSkeletonBox(brush = brush, modifier = Modifier.size(width = subtitleWidth, height = 12.dp), cornerRadius = 6.dp)
    }
}

/**
 * Header placeholder matching [AeroWorkspaceTopHeader] with eyebrow/title and optional CTA + avatar shimmers.
 */
@Composable
fun AeroWorkspaceTopHeaderSkeleton(
    brush: Brush,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    title: String? = null,
    showActionButtonSkeleton: Boolean = true
) {
    val palette = AeroTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (eyebrow != null) {
                Text(
                    text = eyebrow,
                    style = AeroTextStyles.telemetryMono,
                    color = palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(108.dp), height = 11.dp, cornerRadius = 5.dp)
            }
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                AeroSkeletonBox(
                    brush = brush,
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .padding(top = 2.dp),
                    height = 22.dp,
                    cornerRadius = 8.dp
                )
            }
        }
        if (showActionButtonSkeleton) {
            AeroSkeletonBox(
                brush = brush,
                modifier = Modifier
                    .width(92.dp)
                    .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget),
                height = AeroTheme.spacing.minTouchTarget,
                cornerRadius = 16.dp
            )
        }
        Box(
            modifier = Modifier.size(AeroTheme.spacing.minTouchTarget),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(brush)
            )
        }
    }
}

/**
 * Boarding-pass expedition hero skeleton matching [AeroExpeditionHeroCard] layout and proportions.
 */
@Composable
fun AeroExpeditionHeroSkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    AeroGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("expedition_hero_skeleton"),
        shape = AeroTheme.shapes.hero
    ) {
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
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(96.dp), height = 22.dp, cornerRadius = 11.dp)
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(108.dp), height = 22.dp, cornerRadius = 11.dp)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    AeroRouteEndpointSkeleton(brush = brush, alignment = Alignment.Start, subtitleWidth = 76.dp)
                }
                Column(
                    modifier = Modifier.weight(1.2f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AeroSkeletonBox(brush = brush, modifier = Modifier.width(52.dp), height = 10.dp, cornerRadius = 5.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AeroSkeletonBox(brush = brush, modifier = Modifier.weight(1f), height = 2.dp, cornerRadius = 1.dp)
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(brush)
                        )
                        AeroSkeletonBox(brush = brush, modifier = Modifier.weight(1f), height = 2.dp, cornerRadius = 1.dp)
                    }
                    AeroSkeletonBox(brush = brush, modifier = Modifier.width(84.dp), height = 10.dp, cornerRadius = 5.dp)
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    AeroRouteEndpointSkeleton(brush = brush, alignment = Alignment.End, subtitleWidth = 76.dp)
                }
            }
            HorizontalDivider(color = palette.border)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.54f), height = 15.dp)
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(82.dp), height = 12.dp, cornerRadius = 6.dp)
            }
        }
    }
}

/**
 * Header matching [AeroNavigationHeader] for sub-page handoffs (`ProfileScreen`, `ByoAiWizardScreen`).
 */
@Composable
fun AeroNavigationHeaderSkeleton(
    backLabel: String,
    eyebrow: String,
    title: String,
    statusLabel: String,
    statusColor: androidx.compose.ui.graphics.Color,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    backTestTag: String = "nav_back_button"
) {
    val palette = AeroTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = onBackClick,
            shape = RoundedCornerShape(16.dp),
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

        Surface(
            shape = AeroTheme.shapes.pill,
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = statusLabel,
                    style = AeroTextStyles.telemetryMono,
                    color = statusColor,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Dashed onboarding skeleton matching [AeroDashedGlassCard] on `EmptyTripsScreen`.
 */
@Composable
fun AeroEmptyOnboardingSkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("empty_onboarding_skeleton")
            .drawBehind {
                val stroke = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
                val radius = 24.dp.toPx()
                drawRoundRect(
                    color = palette.border,
                    cornerRadius = CornerRadius(radius, radius),
                    style = stroke
                )
            },
        shape = AeroTheme.shapes.hero,
        color = palette.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(brush)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.56f), height = 18.dp)
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.84f), height = 12.dp, cornerRadius = 6.dp)
            }
            AeroSkeletonBox(
                brush = brush,
                modifier = Modifier.fillMaxWidth(),
                height = AeroTheme.spacing.primaryButtonHeight,
                cornerRadius = 16.dp
            )
            AeroDualActionRowSkeleton(brush = brush)
        }
    }
}

/**
 * Traveler Passport skeleton matching [AeroPassportHeroCard] avatar, verified badge, and 3 metrics.
 */
@Composable
fun AeroPassportHeroSkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    AeroGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("passport_hero_skeleton"),
        shape = AeroTheme.shapes.hero
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AeroSkeletonBox(
                    brush = brush,
                    modifier = Modifier.size(48.dp),
                    height = 48.dp,
                    cornerRadius = 15.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AeroSkeletonBox(brush = brush, modifier = Modifier.width(114.dp), height = 16.dp)
                        AeroSkeletonBox(brush = brush, modifier = Modifier.width(68.dp), height = 18.dp, cornerRadius = 9.dp)
                    }
                    AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.72f), height = 12.dp, cornerRadius = 6.dp)
                }
            }
            HorizontalDivider(color = palette.border)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(3) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AeroSkeletonBox(brush = brush, modifier = Modifier.width(34.dp), height = 15.dp, cornerRadius = 6.dp)
                        AeroSkeletonBox(brush = brush, modifier = Modifier.width(48.dp), height = 10.dp, cornerRadius = 5.dp)
                    }
                }
            }
        }
    }
}

/**
 * Settings section skeleton matching [AeroSettingSectionCard] with toggles, theme selector, and unit pills.
 */
@Composable
fun AeroSettingSectionSkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier,
    rowCount: Int = 2,
    includeFooterSegmented: Boolean = false,
    includeDualPills: Boolean = false
) {
    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = AeroTheme.shapes.hero
    ) {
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
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(148.dp), height = 16.dp)
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(72.dp), height = 22.dp, cornerRadius = 11.dp)
            }
            repeat(rowCount.coerceAtLeast(0)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.56f), height = 14.dp)
                        AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.78f), height = 11.dp, cornerRadius = 6.dp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    AeroSkeletonBox(brush = brush, modifier = Modifier.width(44.dp), height = 26.dp, cornerRadius = 13.dp)
                }
            }
            if (includeFooterSegmented) {
                AeroSegmentedBarSkeleton(brush = brush, segmentCount = 3)
            }
            if (includeDualPills) {
                AeroDualActionRowSkeleton(brush = brush, buttonHeight = 44.dp, cornerRadius = 14.dp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AeroChipCategorySkeletonSection(
    brush: Brush,
    headerWidth: Dp,
    chipWidths: List<Dp>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AeroSkeletonBox(brush = brush, modifier = Modifier.width(headerWidth), height = 11.dp, cornerRadius = 5.dp)
            AeroSkeletonBox(brush = brush, modifier = Modifier.width(72.dp), height = 10.dp, cornerRadius = 5.dp)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            chipWidths.forEach { chipWidth ->
                AeroSkeletonBox(
                    brush = brush,
                    modifier = Modifier.width(chipWidth),
                    height = 48.dp,
                    cornerRadius = 24.dp
                )
            }
        }
    }
}

/**
 * BYO-AI Step 1 form skeleton matching destination input, date pickers, categorized vibe/budget chips, and schema note.
 */
@Composable
fun AeroByoFormWizardSkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    AeroGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("byo_form_skeleton"),
        shape = AeroTheme.shapes.hero
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(), height = 54.dp, cornerRadius = 14.dp)
            AeroDualActionRowSkeleton(brush = brush, buttonHeight = 52.dp, cornerRadius = 14.dp)
            AeroChipCategorySkeletonSection(
                brush = brush,
                headerWidth = 122.dp,
                chipWidths = listOf(68.dp, 84.dp, 92.dp, 76.dp, 106.dp)
            )
            HorizontalDivider(color = palette.border)
            AeroChipCategorySkeletonSection(
                brush = brush,
                headerWidth = 64.dp,
                chipWidths = listOf(88.dp, 102.dp, 96.dp)
            )
            AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(), height = 44.dp, cornerRadius = 14.dp)
        }
    }
}

/**
 * Selected-stop route preview card skeleton matching the lower card + Prev/Next buttons on [TripMapScreen].
 */
@Composable
fun AeroSelectedStopPreviewSkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier
) {
    AeroGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("map_stop_preview_skeleton"),
        shape = AeroTheme.shapes.hero
    ) {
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
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AeroSkeletonBox(brush = brush, modifier = Modifier.width(96.dp), height = 11.dp, cornerRadius = 5.dp)
                    AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.68f), height = 16.dp)
                    AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.56f), height = 12.dp, cornerRadius = 6.dp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                AeroSkeletonBox(
                    brush = brush,
                    modifier = Modifier.width(108.dp),
                    height = AeroTheme.spacing.minTouchTarget,
                    cornerRadius = 16.dp
                )
            }
            AeroDualActionRowSkeleton(brush = brush)
        }
    }
}

/**
 * Dual horizontal action button skeleton matching footer action pairs (`+ New Trip` / `Sync Trips`).
 */
@Composable
fun AeroDualActionRowSkeleton(
    brush: Brush,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 48.dp,
    cornerRadius: Dp = 16.dp
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(2) {
            AeroSkeletonBox(
                brush = brush,
                modifier = Modifier.weight(1f),
                height = buttonHeight,
                cornerRadius = cornerRadius
            )
        }
    }
}

/**
 * Content-matched ticket skeleton preserving boarding-pass geometry to eliminate layout jump.
 */
@Composable
fun AeroTicketSkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = AeroTheme.shapes.hero
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.34f))
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.28f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AeroRouteEndpointSkeleton(brush = brush, alignment = Alignment.Start, subtitleWidth = 82.dp)
                AeroSkeletonBox(brush = brush, modifier = Modifier.size(width = 84.dp, height = 12.dp), cornerRadius = 6.dp)
                AeroRouteEndpointSkeleton(brush = brush, alignment = Alignment.End, subtitleWidth = 82.dp)
            }
            HorizontalDivider(color = palette.border)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.44f), height = 12.dp)
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.20f), height = 12.dp)
            }
        }
    }
}

/**
 * Content-matched compact row skeleton for timeline stops and sample route previews.
 */
@Composable
fun AeroRowSkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier,
    showTrailingPill: Boolean = false
) {
    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = if (showTrailingPill) AeroTheme.shapes.hero else AeroTheme.shapes.cardLarge
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (showTrailingPill) 14.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AeroSkeletonBox(
                brush = brush,
                modifier = Modifier.size(if (showTrailingPill) 46.dp else 44.dp),
                height = if (showTrailingPill) 46.dp else 44.dp,
                cornerRadius = if (showTrailingPill) 15.dp else 14.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.58f), height = 14.dp)
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.85f), height = 12.dp)
            }
            if (showTrailingPill) {
                AeroSkeletonBox(
                    brush = brush,
                    modifier = Modifier.width(56.dp),
                    height = 32.dp,
                    cornerRadius = 12.dp
                )
            }
        }
    }
}

/**
 * Presence & stop summary pill skeleton matching [AeroPresencePillBar] proportions.
 */
@Composable
fun AeroPresenceBarSkeleton(
    brush: Brush,
    modifier: Modifier = Modifier
) {
    AeroGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("presence_bar_skeleton"),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(brush)
                )
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(124.dp), height = 12.dp, cornerRadius = 6.dp)
            }
            AeroSkeletonBox(brush = brush, modifier = Modifier.width(86.dp), height = 11.dp, cornerRadius = 6.dp)
        }
    }
}

/**
 * Activity + EXIF photo-strip skeleton matching [AeroTimelineStopCard] geometry.
 */
@Composable
fun AeroTimelineActivitySkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier
) {
    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = AeroTheme.shapes.hero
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
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.38f), height = 11.dp, cornerRadius = 6.dp)
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(46.dp), height = 11.dp, cornerRadius = 6.dp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.68f), height = 16.dp)
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.82f), height = 12.dp, cornerRadius = 6.dp)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(3) {
                    AeroSkeletonBox(
                        brush = brush,
                        modifier = Modifier.weight(1f),
                        height = 54.dp,
                        cornerRadius = 14.dp
                    )
                }
            }
        }
    }
}

/**
 * Group Poll skeleton card matching [AeroGroupPollCard] voting option bars.
 */
@Composable
fun AeroTimelinePollSkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = AeroTheme.shapes.hero,
        borderColor = palette.warning.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.36f), height = 11.dp, cornerRadius = 6.dp)
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(68.dp), height = 11.dp, cornerRadius = 6.dp)
            }
            AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.76f), height = 16.dp)
            repeat(2) {
                AeroSkeletonBox(
                    brush = brush,
                    modifier = Modifier.fillMaxWidth(),
                    height = 48.dp,
                    cornerRadius = 14.dp
                )
            }
        }
    }
}

/**
 * Floating day-switcher + `+ Stop` skeleton pill matching [AeroThumbDaySwitcherBar].
 */
@Composable
fun AeroThumbDaySwitcherSkeletonBar(
    brush: Brush,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("day_switcher_skeleton"),
        shape = RoundedCornerShape(22.dp),
        color = palette.cardSolid,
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
            AeroSkeletonBox(
                brush = brush,
                modifier = Modifier.size(AeroTheme.spacing.minTouchTarget),
                height = AeroTheme.spacing.minTouchTarget,
                cornerRadius = 14.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(120.dp), height = 13.dp, cornerRadius = 6.dp)
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(88.dp), height = 10.dp, cornerRadius = 5.dp)
            }
            AeroSkeletonBox(
                brush = brush,
                modifier = Modifier.size(AeroTheme.spacing.minTouchTarget),
                height = AeroTheme.spacing.minTouchTarget,
                cornerRadius = 14.dp
            )
            AeroSkeletonBox(
                brush = brush,
                modifier = Modifier.width(78.dp).defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget),
                height = AeroTheme.spacing.minTouchTarget,
                cornerRadius = 16.dp
            )
        }
    }
}

/**
 * Spatial atlas canvas placeholder matching [TripMapScreen] height and geometry.
 */
@Composable
fun AeroMapAtlasSkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier
) {
    AeroGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("map_atlas_skeleton"),
        shape = AeroTheme.shapes.hero
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .padding(16.dp)
        ) {
            AeroSkeletonBox(
                brush = brush,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(238.dp),
                height = 238.dp,
                cornerRadius = 18.dp
            )
        }
    }
}

/**
 * Segmented filter pill bar placeholder matching [TripVaultScreen].
 */
@Composable
fun AeroSegmentedBarSkeleton(
    brush: Brush,
    modifier: Modifier = Modifier,
    segmentCount: Int = 3
) {
    val palette = AeroTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(segmentCount) {
                AeroSkeletonBox(
                    brush = brush,
                    modifier = Modifier.weight(1f),
                    height = 42.dp,
                    cornerRadius = 14.dp
                )
            }
        }
    }
}

/**
 * Shared expedition/cockpit/passport hero skeleton placeholder matching [AeroHeroCard] proportions.
 */
@Composable
fun AeroHeroSkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier,
    includeActionRow: Boolean = false
) {
    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = AeroTheme.shapes.hero
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(104.dp), height = 12.dp, cornerRadius = 6.dp)
                AeroSkeletonBox(brush = brush, modifier = Modifier.width(64.dp), height = 12.dp, cornerRadius = 6.dp)
            }
            AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.70f), height = 20.dp)
            AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.88f), height = 13.dp)
            if (includeActionRow) {
                AeroDualActionRowSkeleton(brush = brush, buttonHeight = 46.dp, cornerRadius = 14.dp)
            }
        }
    }
}
