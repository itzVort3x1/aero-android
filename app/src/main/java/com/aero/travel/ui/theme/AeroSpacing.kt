package com.aero.travel.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 8dp baseline spacing and accessibility target tokens for mobile layouts.
 */
@Immutable
data class AeroSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 10.dp,
    val md: Dp = 14.dp,
    val lg: Dp = 18.dp,
    val xl: Dp = 20.dp,
    val xxl: Dp = 24.dp,
    val screenHorizontal: Dp = 20.dp,
    val screenVertical: Dp = 12.dp,
    val minTouchTarget: Dp = 48.dp,
    val primaryButtonHeight: Dp = 52.dp
)

val DefaultAeroSpacing = AeroSpacing()

val LocalAeroSpacing = staticCompositionLocalOf { DefaultAeroSpacing }
