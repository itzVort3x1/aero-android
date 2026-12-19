package com.aero.travel.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aero.travel.ui.theme.AeroTheme

/**
 * Primary AERO gradient CTA button enforcing >= 48dp touch height, haptic feedback, and loading lock.
 */
@Composable
fun AeroGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    loadingLabel: String = "Signing in...",
    fillMaxWidth: Boolean = true,
    minHeight: Dp = AeroTheme.spacing.primaryButtonHeight,
    shape: Shape = AeroTheme.shapes.button,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current
    val gradient = Brush.linearGradient(
        colors = listOf(palette.accent, palette.accentSecondary)
    )
    val widthMod = if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier

    Surface(
        modifier = modifier
            .then(widthMod)
            .defaultMinSize(minHeight = minHeight)
            .shadow(
                elevation = if (enabled && !isLoading) 10.dp else 0.dp,
                shape = shape,
                ambientColor = palette.accent.copy(alpha = 0.35f),
                spotColor = palette.accent.copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(brush = gradient, alpha = if (enabled) 1f else 0.65f)
            .clickable(enabled = enabled && !isLoading, role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = shape,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .then(widthMod)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = palette.ctaText,
                    strokeWidth = 2.2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = loadingLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.ctaText
                )
            } else {
                content()
            }
        }
    }
}

/**
 * Secondary frosted-glass button enforcing >= 48dp touch height and Material ripple.
 */
@Composable
fun AeroSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fillMaxWidth: Boolean = true,
    minHeight: Dp = AeroTheme.spacing.minTouchTarget,
    shape: Shape = AeroTheme.shapes.button,
    content: @Composable RowScope.() -> Unit
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current
    val widthMod = if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        modifier = modifier
            .then(widthMod)
            .defaultMinSize(minHeight = minHeight),
        shape = shape,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier
                .then(widthMod)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Circular glass icon button with an accessible >= 48dp hit area wrapping a 40dp visual badge.
 */
@Composable
fun AeroIconPillButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = AeroTheme.colors.primaryText
) {
    val palette = AeroTheme.colors
    val haptics = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .defaultMinSize(
                minWidth = AeroTheme.spacing.minTouchTarget,
                minHeight = AeroTheme.spacing.minTouchTarget
            )
            .clip(CircleShape)
            .clickable(role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
