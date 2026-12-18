package com.aero.travel.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.aero.travel.domain.auth.AeroUser
import com.aero.travel.domain.auth.AuthProvider
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.preferences.AeroToggleKey
import com.aero.travel.domain.preferences.PassportStats
import com.aero.travel.domain.preferences.TravelPreferences
import com.aero.travel.ui.components.AeroCompactPreferencePill
import com.aero.travel.ui.components.AeroDestructiveOutlinedButton
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroNavigationHeader
import com.aero.travel.ui.components.AeroPassportHeroCard
import com.aero.travel.ui.components.AeroScreenShell
import com.aero.travel.ui.components.AeroSegmentedSelector
import com.aero.travel.ui.components.AeroSettingSectionCard
import com.aero.travel.ui.components.AeroStatusPill
import com.aero.travel.ui.components.AeroTogglePreferenceRow
import com.aero.travel.ui.theme.AeroTheme
import com.aero.travel.ui.theme.AeroThemeMode

/**
 * 8. Traveler Passport & Settings screen rendered from reusable AERO components and data descriptors.
 */
@Composable
fun ProfileScreen(
    session: AuthSession,
    preferences: TravelPreferences,
    passportStats: PassportStats,
    isVerifyingApi: Boolean,
    apiVerificationStatus: String?,
    apiVerificationSucceeded: Boolean?,
    onNavigateBackToTrips: () -> Unit,
    onVerifyProtectedApi: () -> Unit,
    onDismissApiStatus: () -> Unit,
    onTogglePreference: (AeroToggleKey, Boolean) -> Unit,
    onSelectThemeMode: (AeroThemeMode) -> Unit,
    onCycleUnits: () -> Unit,
    onCycleCurrency: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val model = buildProfileUiModel(
        session = session,
        preferences = preferences,
        passportStats = passportStats,
        isSyncing = isVerifyingApi,
        syncSucceeded = apiVerificationSucceeded,
        syncBannerMessage = apiVerificationStatus
    )
    val syncColor = when {
        model.isSyncing -> palette.accent
        model.syncSucceeded == false -> palette.error
        else -> palette.success
    }

    AeroScreenShell(
        modifier = modifier.testTag("profile_screen"),
        bottomBar = {
            AeroDestructiveOutlinedButton(
                label = "Sign Out of AERO",
                onClick = onSignOut,
                enabled = !model.isSyncing,
                modifier = Modifier.testTag("sign_out_button")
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

        AeroNavigationHeader(
            backLabel = "← Trips",
            eyebrow = "TRAVELER PASSPORT",
            title = "Profile & Settings",
            statusLabel = model.syncLabel,
            statusColor = syncColor,
            onBackClick = onNavigateBackToTrips,
            onStatusClick = onVerifyProtectedApi,
            backTestTag = "back_to_trips_button",
            statusTestTag = "verify_api_button"
        )

        AeroPassportHeroCard(
            avatarInitial = model.avatarInitial,
            avatarUrl = model.avatarUrl,
            displayName = model.displayName,
            email = model.email,
            providerBadge = model.providerBadge,
            metrics = model.metrics,
            modifier = Modifier.testTag("passport_hero_card")
        )

        if (model.syncBannerMessage != null) {
            val statusColor = when (model.syncSucceeded) {
                true -> palette.success
                false -> palette.error
                null -> palette.mutedText
            }
            AeroGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("api_verification_banner"),
                shape = AeroTheme.shapes.card,
                borderColor = statusColor.copy(alpha = 0.60f),
                onClick = onDismissApiStatus
            ) {
                Text(
                    text = model.syncBannerMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }

        AeroSettingSectionCard(
            title = "Privacy & Share Guard",
            trailingLabel = model.privacyBadge,
            trailingColor = if (model.isDefaultSafe) palette.accent else palette.warning
        ) {
            ProfileConfigCatalog.privacyGuardToggles.forEach { toggle ->
                AeroTogglePreferenceRow(
                    title = toggle.title,
                    subtitle = toggle.subtitle,
                    checked = model.preferences.isEnabled(toggle.key),
                    onCheckedChange = { checked -> onTogglePreference(toggle.key, checked) },
                    modifier = Modifier.testTag(toggle.testTag)
                )
            }
        }

        AeroSettingSectionCard(
            title = "Offline & Preferences",
            trailingLabel = model.cachedMbLabel,
            trailingColor = palette.success
        ) {
            ProfileConfigCatalog.offlineToggles.forEach { toggle ->
                AeroTogglePreferenceRow(
                    title = toggle.title,
                    subtitle = toggle.subtitle,
                    checked = model.preferences.isEnabled(toggle.key),
                    onCheckedChange = { checked -> onTogglePreference(toggle.key, checked) },
                    modifier = Modifier.testTag(toggle.testTag)
                )
            }

            AeroSegmentedSelector(
                options = ProfileConfigCatalog.themeOptions,
                selectedOption = model.preferences.themeMode,
                labelFor = ProfileConfigCatalog::themeOptionLabel,
                onSelect = onSelectThemeMode,
                testTagFor = ProfileConfigCatalog::themeOptionTestTag,
                modifier = Modifier.testTag("theme_segmented_selector")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AeroCompactPreferencePill(
                    label = model.preferences.units.pillLabel,
                    onClick = onCycleUnits,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pref_units_pill")
                )
                AeroCompactPreferencePill(
                    label = model.preferences.currency.pillLabel,
                    onClick = onCycleCurrency,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pref_currency_pill")
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenDarkPreview() {
    AeroTheme(themeMode = AeroThemeMode.DARK) {
        ProfileScreen(
            session = AuthSession(
                user = AeroUser("u1", "Sarah Lin", "sarah.lin@gmail.com"),
                provider = AuthProvider.GOOGLE,
                accessToken = "jwt"
            ),
            preferences = TravelPreferences(),
            passportStats = PassportStats(tripCount = 3, cityCount = 12, cachedMbLabel = "48.2 MB"),
            isVerifyingApi = false,
            apiVerificationStatus = null,
            apiVerificationSucceeded = null,
            onNavigateBackToTrips = {},
            onVerifyProtectedApi = {},
            onDismissApiStatus = {},
            onTogglePreference = { _, _ -> },
            onSelectThemeMode = {},
            onCycleUnits = {},
            onCycleCurrency = {},
            onSignOut = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenLightPreview() {
    AeroTheme(themeMode = AeroThemeMode.LIGHT) {
        ProfileScreen(
            session = AuthSession(
                user = AeroUser("u1", "Sarah Lin", "sarah.lin@gmail.com"),
                provider = AuthProvider.GOOGLE,
                accessToken = "jwt"
            ),
            preferences = TravelPreferences(),
            passportStats = PassportStats(tripCount = 3, cityCount = 12, cachedMbLabel = "48.2 MB"),
            isVerifyingApi = false,
            apiVerificationStatus = null,
            apiVerificationSucceeded = null,
            onNavigateBackToTrips = {},
            onVerifyProtectedApi = {},
            onDismissApiStatus = {},
            onTogglePreference = { _, _ -> },
            onSelectThemeMode = {},
            onCycleUnits = {},
            onCycleCurrency = {},
            onSignOut = {}
        )
    }
}
