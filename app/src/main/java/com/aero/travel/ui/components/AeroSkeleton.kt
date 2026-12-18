package com.aero.travel.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
