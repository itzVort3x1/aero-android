package com.aero.travel.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aero.travel.ui.theme.AeroTheme

/**
 * Subtle topographic elevation curves anchored behind screen headers.
 */
@Composable
fun TopographicContourBackdrop(modifier: Modifier = Modifier) {
    val lineColor = AeroTheme.colors.accent.copy(alpha = if (AeroTheme.colors.isDark) 0.22f else 0.16f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .semantics { hideFromAccessibility() }
    ) {
        val w = size.width
        val h = size.height
        val curve1 = Path().apply {
            moveTo(-w * 0.05f, h * 0.20f)
            quadraticTo(w * 0.24f, h * 0.04f, w * 0.50f, h * 0.26f)
            quadraticTo(w * 0.78f, h * 0.45f, w * 1.06f, h * 0.14f)
        }
        val curve2 = Path().apply {
            moveTo(-w * 0.05f, h * 0.38f)
            quadraticTo(w * 0.28f, h * 0.18f, w * 0.56f, h * 0.42f)
            quadraticTo(w * 0.82f, h * 0.60f, w * 1.06f, h * 0.31f)
        }
        drawPath(curve1, color = lineColor, style = Stroke(width = 1.2.dp.toPx()))
        drawPath(
            curve2,
            color = lineColor.copy(alpha = lineColor.alpha * 0.75f),
            style = Stroke(width = 1.0.dp.toPx())
        )
    }
}

/**
 * Dashed orbital ring and flight-path arc overlay for hero expedition/login cards.
 */
@Composable
fun FlightArcBackdrop(
    modifier: Modifier = Modifier,
    endpointTint: Color = Color(0xFF38BDF8)
) {
    Canvas(
        modifier = modifier.semantics { hideFromAccessibility() }
    ) {
        val w = size.width
        val h = size.height
        val dashRing = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()), 0f)
        val dashArc = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)

        drawCircle(
            color = Color.White.copy(alpha = 0.25f),
            radius = h * 0.44f,
            center = Offset(w * 0.80f, h * 0.53f),
            style = Stroke(width = 0.9.dp.toPx(), pathEffect = dashRing)
        )

        val arcPath = Path().apply {
            moveTo(w * 0.11f, h * 0.72f)
            quadraticTo(w * 0.48f, h * 0.12f, w * 0.84f, h * 0.53f)
        }
        drawPath(
            path = arcPath,
            color = Color.White.copy(alpha = 0.34f),
            style = Stroke(width = 1.6.dp.toPx(), pathEffect = dashArc)
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = 3.5.dp.toPx(),
            center = Offset(w * 0.11f, h * 0.72f)
        )
        drawCircle(
            color = endpointTint.copy(alpha = 0.85f),
            radius = 4.dp.toPx(),
            center = Offset(w * 0.84f, h * 0.53f)
        )
    }
}

/**
 * Dashed horizontal separator matching perforated boarding passes and timeline stubs.
 */
@Composable
fun AeroDashedDivider(
    modifier: Modifier = Modifier,
    color: Color = AeroTheme.colors.ticketDivider
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .semantics { hideFromAccessibility() }
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
        )
    }
}
