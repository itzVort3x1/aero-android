package com.aero.travel.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Consistent corner radii across AERO // Travel OS surfaces and controls.
 */
@Immutable
data class AeroShapes(
    val hero: Shape = RoundedCornerShape(24.dp),
    val cardLarge: Shape = RoundedCornerShape(22.dp),
    val card: Shape = RoundedCornerShape(18.dp),
    val button: Shape = RoundedCornerShape(16.dp),
    val iconTile: Shape = RoundedCornerShape(12.dp),
    val tag: Shape = RoundedCornerShape(8.dp),
    val pill: Shape = CircleShape,
    val cardCornerRadius: Dp = 22.dp,
    val ticketNotchRadius: Dp = 7.dp
)

val DefaultAeroShapes = AeroShapes()

val LocalAeroShapes = staticCompositionLocalOf { DefaultAeroShapes }
