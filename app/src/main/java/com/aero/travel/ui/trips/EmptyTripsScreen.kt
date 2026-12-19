package com.aero.travel.ui.trips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.trips.SampleRouteTemplate
import com.aero.travel.ui.components.AeroDashedGlassCard
import com.aero.travel.ui.components.AeroFeedbackBanner
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroPinnedWorkspaceShell
import com.aero.travel.ui.components.AeroRouteSummaryRowCard
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroStatusPill
import com.aero.travel.ui.components.AeroWorkspaceBottomBar
import com.aero.travel.ui.components.AeroWorkspaceTopHeader
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * 0b. Zero-Trip Empty State matching ui_0b_empty_zero_trips with 3 clear Add Trip paths.
 */
@Composable
fun EmptyTripsScreen(
    session: AuthSession,
    sampleRoutes: List<SampleRouteTemplate>,
    isCloningTemplateId: String?,
    bannerMessage: String?,
    isBannerError: Boolean,
    onDismissBanner: () -> Unit,
    onOpenByoAi: () -> Unit,
    onOpenBlankTrip: () -> Unit,
    onOpenScanOrPastePass: () -> Unit,
    onCloneSampleRoute: (SampleRouteTemplate) -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectWorkspaceTab: (AeroWorkspaceTab) -> Unit = {}
) {
    val palette = AeroTheme.colors
    val firstName = session.user.displayName.trim()
        .substringBefore(' ')
        .ifBlank { "Traveler" }

    AeroPinnedWorkspaceShell(
        modifier = modifier.testTag("empty_trips_screen"),
        pinnedBottomBar = {
            AeroWorkspaceBottomBar(
                activeTab = AeroWorkspaceTab.TRIPS,
                onSelectTab = onSelectWorkspaceTab
            )
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            AeroStatusPill(
                label = "SYNCED • OFFLINE READY",
                indicatorColor = palette.success
            )
        }

        AeroWorkspaceTopHeader(
            eyebrow = "PASSPORT READY • 0 STAMPED",
            title = "Ready for takeoff, $firstName?",
            displayName = session.user.displayName,
            avatarUrl = session.user.avatarUrl,
            onAvatarClick = onOpenProfile,
            avatarTestTag = "open_profile_button"
        )

        if (bannerMessage != null) {
            AeroFeedbackBanner(
                message = bannerMessage,
                isError = isBannerError,
                onDismiss = onDismissBanner,
                modifier = Modifier.testTag("trips_feedback_banner")
            )
        }

        AeroDashedGlassCard {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(palette.glow)
                    .drawBehind {
                        drawCircle(
                            color = palette.accent,
                            style = Stroke(
                                width = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flight,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "No upcoming trips yet",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    color = palette.primaryText,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Start in 30 seconds with Claude/ChatGPT, scan a boarding pass, or clone a ready route.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                    textAlign = TextAlign.Center
                )
            }

            AeroGradientButton(
                onClick = onOpenByoAi,
                enabled = isCloningTemplateId == null,
                modifier = Modifier.testTag("draft_with_ai_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = palette.ctaText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "✦ Draft with Claude / ChatGPT",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = palette.ctaText
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AeroSecondaryButton(
                    onClick = onOpenBlankTrip,
                    enabled = isCloningTemplateId == null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("blank_trip_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+ Blank Trip",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = palette.primaryText
                    )
                }

                AeroSecondaryButton(
                    onClick = onOpenScanOrPastePass,
                    enabled = isCloningTemplateId == null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("scan_pass_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Scan / Paste",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = palette.primaryText
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Try a Complete Sample Route",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = palette.primaryText
                )
                Text(
                    text = "1-TAP CLONE",
                    style = AeroTextStyles.telemetryMono,
                    color = palette.accent
                )
            }

            sampleRoutes.forEach { template ->
                AeroRouteSummaryRowCard(
                    airportCode = template.airportCode,
                    title = template.title,
                    subtitle = template.subtitle,
                    trailingActionLabel = "Try",
                    usesWarmGradient = template.usesWarmGradient,
                    isLoading = isCloningTemplateId == template.id,
                    onClick = { onCloneSampleRoute(template) },
                    modifier = Modifier.testTag("sample_route_${template.id}")
                )
            }
        }
    }
}
