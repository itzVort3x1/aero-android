package com.aero.travel.ui.auth

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.ui.graphics.vector.ImageVector
import com.aero.travel.domain.preferences.PassportStats
import com.aero.travel.domain.preferences.TravelPreferences
import com.aero.travel.ui.navigation.AeroRoute
import com.aero.travel.ui.theme.AeroThemeMode

enum class PillarTintRole {
    ACCENT,
    SUCCESS,
    WARNING
}

/**
 * Data-driven value proposition card descriptor for onboarding/login customization.
 */
data class AeroValuePillar(
    val icon: ImageVector,
    val tintRole: PillarTintRole,
    val title: String,
    val subtitle: String
)

val DefaultAeroLoginPillars = listOf(
    AeroValuePillar(
        icon = Icons.Rounded.AutoAwesome,
        tintRole = PillarTintRole.ACCENT,
        title = "Use Claude or ChatGPT on your phone",
        subtitle = "Draft a plan and tap Share → AERO to edit."
    ),
    AeroValuePillar(
        icon = Icons.Rounded.Bolt,
        tintRole = PillarTintRole.SUCCESS,
        title = "100% usable in Airplane Mode",
        subtitle = "Maps, QR passes & edits sync automatically."
    ),
    AeroValuePillar(
        icon = Icons.Rounded.Lock,
        tintRole = PillarTintRole.WARNING,
        title = "Private by default",
        subtitle = "Zero Gmail snooping; EXIF GPS stripped on shares."
    )
)

data class AuthUiState(
    val route: AeroRoute = AeroRoute.Login,
    val themeMode: AeroThemeMode = AeroThemeMode.SYSTEM,
    val preferences: TravelPreferences = TravelPreferences(),
    val passportStats: PassportStats = PassportStats(),
    val isSubmittingGoogle: Boolean = false,
    val errorMessage: String? = null,
    val isVerifyingApi: Boolean = false,
    val apiVerificationStatus: String? = null,
    val apiVerificationSucceeded: Boolean? = null
)
