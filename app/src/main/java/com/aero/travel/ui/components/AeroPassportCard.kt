package com.aero.travel.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * Key-value telemetry stat item displayed along the bottom strip of passport/recap hero cards.
 */
data class AeroPassportMetric(
    val value: String,
    val label: String,
    val testTag: String? = null
)

/**
 * Signature gradient Traveler Passport card displaying identity, verification pill, and metrics strip.
 */
@Composable
fun AeroPassportHeroCard(
    avatarInitial: String,
    displayName: String,
    email: String,
    providerBadge: String,
    metrics: List<AeroPassportMetric>,
    modifier: Modifier = Modifier,
    avatarUrl: String? = null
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
        FlightArcBackdrop(modifier = Modifier.matchParentSize())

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
                AeroAvatarBadge(
                    displayName = displayName.ifBlank { avatarInitial },
                    avatarUrl = avatarUrl,
                    size = 48.dp,
                    shape = RoundedCornerShape(15.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        Surface(
                            shape = CircleShape,
                            color = Color(0x4034D399)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (providerBadge.contains("GOOGLE", ignoreCase = true)) {
                                    AeroGoogleLogoBadge(size = 14.dp, iconSize = 10.dp)
                                }
                                Text(
                                    text = providerBadge,
                                    style = AeroTextStyles.telemetryMono,
                                    color = Color(0xFFD1FAE5),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (metrics.isNotEmpty()) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.20f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    metrics.forEach { metric ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .then(metric.testTag?.let { Modifier.testTag(it) } ?: Modifier),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = metric.value,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.sp
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = metric.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    letterSpacing = 0.5.sp
                                ),
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
