package com.aero.travel.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.BuildConfig
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroKeyValueRow
import com.aero.travel.ui.components.AeroScreenShell
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroSectionHeader
import com.aero.travel.ui.components.AeroStatusTopBar
import com.aero.travel.ui.components.AeroTelemetryTag
import com.aero.travel.ui.theme.AeroTheme

/**
 * Authenticated Traveler Profile page showing the user's name, email, and live backend JWT verification.
 */
@Composable
fun ProfileScreen(
    session: AuthSession,
    isVerifyingApi: Boolean,
    apiVerificationStatus: String?,
    apiVerificationSucceeded: Boolean?,
    onVerifyProtectedApi: () -> Unit,
    onSignOut: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val initial = session.user.displayName.trim().take(1).ifBlank { "A" }.uppercase()
    val backendHost = BuildConfig.AERO_API_BASE_URL
        .removePrefix("https://")
        .removePrefix("http://")
        .trimEnd('/')

    AeroScreenShell(
        modifier = modifier.testTag("profile_screen"),
        bottomBar = {
            AeroGradientButton(
                onClick = onVerifyProtectedApi,
                isLoading = isVerifyingApi,
                loadingLabel = "Checking GET /api/trips...",
                modifier = Modifier.testTag("verify_api_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = palette.ctaText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Verify Backend API (GET /api/trips)",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = palette.ctaText
                )
            }

            AeroSecondaryButton(
                onClick = onSignOut,
                enabled = !isVerifyingApi,
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Sign Out",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = palette.primaryText
                )
            }
        }
    ) {
        AeroStatusTopBar(
            statusLabel = "SIGNED IN • JWT ACTIVE",
            statusColor = palette.success,
            onToggleTheme = onToggleTheme
        )

        AeroSectionHeader(
            eyebrow = "AERO PASSPORT • PROFILE",
            title = "Traveler Profile"
        )

        // Prominent identity card displaying user name and email from aero-backend
        AeroGlassCard(shape = AeroTheme.shapes.hero) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    modifier = Modifier.size(60.dp),
                    shape = CircleShape,
                    color = palette.glow,
                    border = BorderStroke(1.5.dp, palette.accent.copy(alpha = 0.55f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.accent
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = session.user.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = palette.primaryText
                    )
                    Text(
                        text = session.user.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText
                    )
                    AeroTelemetryTag(
                        text = "✓ VERIFIED VIA GOOGLE",
                        containerColor = palette.success.copy(alpha = 0.14f),
                        contentColor = palette.success
                    )
                }
            }
        }

        AeroGlassCard(shape = AeroTheme.shapes.cardLarge) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = palette.success,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Auth Session Details",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText
                    )
                }

                HorizontalDivider(color = palette.border)

                AeroKeyValueRow(label = "USER ID", value = session.user.id.take(18) + "…")
                AeroKeyValueRow(label = "PROVIDER", value = session.provider.displayLabel)
                AeroKeyValueRow(label = "BACKEND", value = backendHost)
                AeroKeyValueRow(
                    label = "TOKEN STORE",
                    value = if (!session.accessToken.isNullOrBlank()) {
                        "AES-GCM Encrypted JWT"
                    } else {
                        "Not issued"
                    }
                )
            }
        }

        if (apiVerificationStatus != null) {
            val statusColor = when (apiVerificationSucceeded) {
                true -> palette.success
                false -> palette.error
                null -> palette.mutedText
            }
            AeroGlassCard(
                modifier = Modifier.testTag("api_verification_banner"),
                shape = AeroTheme.shapes.card,
                borderColor = statusColor.copy(alpha = 0.6f)
            ) {
                Text(
                    text = apiVerificationStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}
