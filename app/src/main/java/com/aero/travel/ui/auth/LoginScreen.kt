package com.aero.travel.ui.auth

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
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.ui.components.AeroFeatureRowCard
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroHeroCard
import com.aero.travel.ui.components.AeroScreenShell
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroStatusTopBar
import com.aero.travel.ui.theme.AeroTheme
import com.aero.travel.ui.theme.AeroThemeMode

/**
 * 0. First-Time Login screen composed from reusable AERO Travel OS primitives.
 */
@Composable
fun LoginScreen(
    isSubmittingGoogle: Boolean,
    onContinueWithGoogle: () -> Unit,
    onExploreKyotoDemo: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
    pillars: List<AeroValuePillar> = DefaultAeroLoginPillars
) {
    val palette = AeroTheme.colors
    val spacing = AeroTheme.spacing

    AeroScreenShell(
        modifier = modifier.testTag("login_screen"),
        bottomBar = {
            LoginActionDock(
                isSubmittingGoogle = isSubmittingGoogle,
                errorMessage = errorMessage,
                onDismissError = onDismissError,
                onContinueWithGoogle = onContinueWithGoogle,
                onExploreKyotoDemo = onExploreKyotoDemo
            )
        }
    ) {
        AeroStatusTopBar(
            statusLabel = "SYNCED • OFFLINE READY",
            statusColor = palette.success,
            onToggleTheme = onToggleTheme
        )

        AeroHeroCard(
            badgeLabel = "AERO // TRAVEL OS",
            trailingTag = "v1.0 NATIVE",
            headline = "Plan in 30s.\nTravel offline.",
            subtitle = "Bring your own Claude or ChatGPT, carry maps & passes offline, and keep the story."
        )

        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            pillars.forEach { pillar ->
                val iconTint = when (pillar.tintRole) {
                    PillarTintRole.ACCENT -> palette.accent
                    PillarTintRole.SUCCESS -> palette.success
                    PillarTintRole.WARNING -> palette.warning
                }
                AeroFeatureRowCard(
                    icon = pillar.icon,
                    iconTint = iconTint,
                    title = pillar.title,
                    subtitle = pillar.subtitle
                )
            }
        }
    }
}

@Composable
private fun LoginActionDock(
    isSubmittingGoogle: Boolean,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onContinueWithGoogle: () -> Unit,
    onExploreKyotoDemo: () -> Unit
) {
    val palette = AeroTheme.colors

    if (errorMessage != null) {
        AeroGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_error_banner"),
            borderColor = palette.error.copy(alpha = 0.70f),
            onClick = onDismissError
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = palette.error,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.error,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    AeroGradientButton(
        onClick = onContinueWithGoogle,
        isLoading = isSubmittingGoogle,
        modifier = Modifier.testTag("google_login_button")
    ) {
        GoogleBadge(contentColor = Color(0xFF0F172A))
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Continue with Google",
            style = MaterialTheme.typography.labelLarge,
            color = palette.ctaText
        )
    }

    AeroSecondaryButton(
        onClick = onExploreKyotoDemo,
        enabled = !isSubmittingGoogle,
        modifier = Modifier.testTag("kyoto_demo_button")
    ) {
        Text(
            text = "Explore Kyoto Demo (No Sign-In)",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            color = palette.primaryText
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "→",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
            color = palette.accent
        )
    }

    Text(
        text = "Only your name & email are used • Syncs across devices",
        style = MaterialTheme.typography.labelSmall,
        color = palette.mutedText,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun GoogleBadge(
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(22.dp),
        shape = CircleShape,
        color = Color.White
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "G",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                color = contentColor
            )
        }
    }
}

@Preview(showBackground = true, name = "Login - Midnight Horizon (Dark)")
@Composable
private fun LoginScreenDarkPreview() {
    AeroTheme(themeMode = AeroThemeMode.DARK) {
        LoginScreen(
            isSubmittingGoogle = false,
            onContinueWithGoogle = {},
            onExploreKyotoDemo = {},
            onToggleTheme = {}
        )
    }
}

@Preview(showBackground = true, name = "Login - Solar Alabaster (Light)")
@Composable
private fun LoginScreenLightPreview() {
    AeroTheme(themeMode = AeroThemeMode.LIGHT) {
        LoginScreen(
            isSubmittingGoogle = false,
            onContinueWithGoogle = {},
            onExploreKyotoDemo = {},
            onToggleTheme = {}
        )
    }
}
