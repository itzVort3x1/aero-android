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
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AeroSkeletonBox(brush = brush, modifier = Modifier.size(width = 58.dp, height = 26.dp))
                    AeroSkeletonBox(brush = brush, modifier = Modifier.size(width = 82.dp, height = 12.dp), cornerRadius = 6.dp)
                }
                AeroSkeletonBox(brush = brush, modifier = Modifier.size(width = 84.dp, height = 12.dp), cornerRadius = 6.dp)
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AeroSkeletonBox(brush = brush, modifier = Modifier.size(width = 58.dp, height = 26.dp))
                    AeroSkeletonBox(brush = brush, modifier = Modifier.size(width = 82.dp, height = 12.dp), cornerRadius = 6.dp)
                }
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
    modifier: Modifier = Modifier
) {
    AeroGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = AeroTheme.shapes.cardLarge
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AeroSkeletonBox(
                brush = brush,
                modifier = Modifier.size(44.dp),
                height = 44.dp,
                cornerRadius = 14.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.58f), height = 14.dp)
                AeroSkeletonBox(brush = brush, modifier = Modifier.fillMaxWidth(0.85f), height = 12.dp)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    repeat(2) {
                        AeroSkeletonBox(
                            brush = brush,
                            modifier = Modifier.weight(1f),
                            height = 46.dp,
                            cornerRadius = 14.dp
                        )
                    }
                }
            }
        }
    }
}
