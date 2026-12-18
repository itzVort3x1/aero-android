package com.aero.travel.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.BuildConfig
import com.aero.travel.ui.components.AeroDashedDivider
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroRowSkeletonCard
import com.aero.travel.ui.components.AeroScreenShell
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroSectionHeader
import com.aero.travel.ui.components.AeroStatusTopBar
import com.aero.travel.ui.components.AeroTelemetryTag
import com.aero.travel.ui.components.AeroTicketCard
import com.aero.travel.ui.components.AeroTicketSkeletonCard
import com.aero.travel.ui.components.rememberAeroShimmerBrush
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * 0c. Skeleton Handoff shown while exchanging the Google ID token with aero-backend.
 */
@Composable
fun SkeletonHandoffScreen(
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val shimmerBrush = rememberAeroShimmerBrush()
    val host = BuildConfig.AERO_API_BASE_URL.removePrefix("https://").removePrefix("http://").trimEnd('/')

    AeroScreenShell(modifier = modifier.testTag("skeleton_handoff_screen")) {
        AeroStatusTopBar(
            statusLabel = "EXCHANGING TOKEN",
            statusColor = palette.accent,
            onToggleTheme = onToggleTheme
        )

        AeroSectionHeader(
            eyebrow = "CONNECTING TO $host",
            title = "Verifying Google session..."
        )

        AeroTicketSkeletonCard(brush = shimmerBrush)
        AeroRowSkeletonCard(brush = shimmerBrush)

        AeroGlassCard(shape = AeroTheme.shapes.card) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "AERO Backend Handshake",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryText
                )
                Text(
                    text = "Exchanging your Google ID token for a 7-day AERO JWT. Render cold-starts may take a few seconds on first request.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
            }
        }
    }
}

/**
 * Guest Kyoto Demo preview reachable from "Explore Kyoto Demo (No Sign-In)".
 */
@Composable
fun KyotoDemoPreviewScreen(
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
    backButtonLabel: String = "Back to Sign In",
    statusLabel: String = "GUEST DEMO • READ-ONLY"
) {
    val palette = AeroTheme.colors

    AeroScreenShell(
        modifier = modifier.testTag("kyoto_demo_preview"),
        bottomBar = {
            AeroSecondaryButton(
                onClick = onBack,
                modifier = Modifier.testTag("back_to_login_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = backButtonLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = palette.primaryText
                )
            }
        }
    ) {
        AeroStatusTopBar(
            statusLabel = statusLabel,
            statusColor = palette.accent,
            onToggleTheme = onToggleTheme
        )

        AeroSectionHeader(
            eyebrow = "35.01° N, 135.76° E • KYOTO",
            title = "Autumn in Kyoto & Osaka"
        )

        AeroTicketCard(
            stubContent = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Car 4 • Seats 12A–D",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText
                    )
                    Text(
                        text = "✓ OFFLINE QR READY",
                        style = AeroTextStyles.telemetryMono,
                        color = palette.success
                    )
                }
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "08:45 • RAIL PASS",
                    style = AeroTextStyles.telemetryMono,
                    color = palette.accent
                )
                AeroTelemetryTag(text = "#JR-9482")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("KIX", style = AeroTextStyles.airportCodeMono, color = palette.primaryText)
                    Text("Kansai T1", style = MaterialTheme.typography.bodySmall, color = palette.mutedText)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Train,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    AeroDashedDivider()
                    Text(
                        text = "HARUKA #18 • 75M",
                        style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                        color = palette.mutedText
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("KYT", style = AeroTextStyles.airportCodeMono, color = palette.primaryText)
                    Text("Kyoto Stn", style = MaterialTheme.typography.bodySmall, color = palette.mutedText)
                }
            }
        }

        AeroGlassCard(shape = AeroTheme.shapes.cardLarge) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "10:30 • ARASHIYAMA",
                        style = AeroTextStyles.telemetryMono,
                        color = palette.success
                    )
                    Text(
                        text = "21°C ☀",
                        style = AeroTextStyles.telemetryMono,
                        color = palette.mutedText
                    )
                }
                Text(
                    text = "Sagano Bamboo Sanctuary",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryText
                )
                Text(
                    text = "North Gate entrance • Demo stop preview before full 5-tab workspace.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
            }
        }
    }
}
