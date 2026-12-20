package com.aero.travel.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aero.travel.R
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * Compact status pill showing live connectivity, sync state, or mode indicator.
 */
@Composable
fun AeroStatusPill(
    label: String,
    indicatorColor: Color,
    modifier: Modifier = Modifier,
    accessibilityLabel: String = "Status: $label"
) {
    val palette = AeroTheme.colors
    Surface(
        shape = AeroTheme.shapes.pill,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = accessibilityLabel
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(indicatorColor)
            )
            Text(
                text = label,
                style = AeroTextStyles.telemetryMono,
                color = indicatorColor
            )
        }
    }
}

/**
 * Monospace tag pill for confirmation numbers, coordinates, and hero metadata.
 */
@Composable
fun AeroTelemetryTag(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = AeroTheme.colors.glow,
    contentColor: Color = AeroTheme.colors.accent
) {
    Surface(
        modifier = modifier,
        shape = AeroTheme.shapes.tag,
        color = containerColor
    ) {
        Text(
            text = text,
            style = AeroTextStyles.telemetryMono,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/**
 * Standard AERO header with monospace eyebrow label, prominent title, and optional trailing slot.
 */
@Composable
fun AeroSectionHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    eyebrowColor: Color = AeroTheme.colors.accent,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val palette = AeroTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = eyebrow,
                style = AeroTextStyles.telemetryMono,
                color = eyebrowColor
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = palette.primaryText,
                modifier = Modifier.semantics { heading() }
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

/**
 * Aligned telemetry key-value metadata row for cards and detail sheets.
 */
@Composable
fun AeroKeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AeroTheme.colors.primaryText
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = AeroTextStyles.telemetryMono,
            color = AeroTheme.colors.mutedText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor
        )
    }
}

/**
 * Full-color official Google 'G' mark framed inside a crisp white circle pill for contrast across gradients.
 */
@Composable
fun AeroGoogleLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    iconSize: Dp = 15.dp
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = Color.White
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(id = R.drawable.ic_google_logo),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(iconSize)
                    .testTag("google_logo_icon")
            )
        }
    }
}
