package com.aero.travel.ui.profile

import androidx.compose.runtime.Immutable
import com.aero.travel.domain.auth.AuthProvider
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.preferences.AeroToggleKey
import com.aero.travel.domain.preferences.PassportStats
import com.aero.travel.domain.preferences.TravelPreferences
import com.aero.travel.ui.components.AeroPassportMetric
import com.aero.travel.ui.theme.AeroThemeMode

/**
 * Immutable toggle row descriptor driving reusable settings lists.
 */
@Immutable
data class AeroToggleDescriptor(
    val key: AeroToggleKey,
    val title: String,
    val subtitle: String,
    val testTag: String
)

/**
 * Declarative UI configuration for Traveler Profile & Settings derived from domain state.
 */
@Immutable
data class ProfileUiModel(
    val avatarInitial: String,
    val avatarUrl: String?,
    val displayName: String,
    val email: String,
    val providerBadge: String,
    val metrics: List<AeroPassportMetric>,
    val privacyBadge: String,
    val isDefaultSafe: Boolean,
    val preferences: TravelPreferences,
    val cachedMbLabel: String,
    val syncLabel: String,
    val isSyncing: Boolean,
    val syncSucceeded: Boolean?,
    val syncBannerMessage: String?
)

object ProfileConfigCatalog {
    val privacyGuardToggles: List<AeroToggleDescriptor> = listOf(
        AeroToggleDescriptor(
            key = AeroToggleKey.STRIP_EXIF_GPS,
            title = "Strip EXIF GPS on Shares",
            subtitle = "Removes coordinates from public albums",
            testTag = "pref_toggle_strip_exif"
        ),
        AeroToggleDescriptor(
            key = AeroToggleKey.MASK_PNRS,
            title = "Mask PNRs for Viewers",
            subtitle = "Hides ticket confirmation codes",
            testTag = "pref_toggle_mask_pnrs"
        ),
        AeroToggleDescriptor(
            key = AeroToggleKey.BIOMETRIC_QR_LOCK,
            title = "Biometric QR Pass Lock",
            subtitle = "Protect offline boarding passes",
            testTag = "pref_toggle_biometric_qr"
        )
    )

    val offlineToggles: List<AeroToggleDescriptor> = listOf(
        AeroToggleDescriptor(
            key = AeroToggleKey.AUTO_CACHE_WIFI,
            title = "Auto-Cache Maps on Wi-Fi",
            subtitle = "Preload PMTiles & QR passes",
            testTag = "pref_toggle_auto_cache"
        )
    )

    val themeOptions: List<AeroThemeMode> = listOf(
        AeroThemeMode.SYSTEM,
        AeroThemeMode.DARK,
        AeroThemeMode.LIGHT
    )

    fun themeOptionLabel(mode: AeroThemeMode): String = when (mode) {
        AeroThemeMode.SYSTEM -> "System"
        AeroThemeMode.DARK -> "Dark"
        AeroThemeMode.LIGHT -> "Light"
    }

    fun themeOptionTestTag(mode: AeroThemeMode): String = when (mode) {
        AeroThemeMode.SYSTEM -> "theme_option_system"
        AeroThemeMode.DARK -> "theme_option_dark"
        AeroThemeMode.LIGHT -> "theme_option_light"
    }
}

fun buildProfileUiModel(
    session: AuthSession,
    preferences: TravelPreferences,
    passportStats: PassportStats,
    isSyncing: Boolean,
    syncSucceeded: Boolean?,
    syncBannerMessage: String?
): ProfileUiModel {
    val initial = session.user.displayName.trim().take(1).ifBlank { "A" }.uppercase()
    val providerBadge = when (session.provider) {
        AuthProvider.GOOGLE -> "✓ GOOGLE"
        AuthProvider.DEV -> "✓ DEV"
        AuthProvider.GUEST_DEMO -> "GUEST DEMO"
    }
    val syncLabel = when {
        isSyncing -> "SYNCING..."
        syncSucceeded == false -> "RETRY SYNC"
        session.isGuestDemo -> "GUEST"
        else -> "✓ SYNCED"
    }

    val metrics = listOf(
        AeroPassportMetric(
            value = passportStats.tripCount?.toString() ?: "—",
            label = "TRIPS",
            testTag = "passport_metric_trips"
        ),
        AeroPassportMetric(
            value = passportStats.cityCount?.toString() ?: "—",
            label = "CITIES",
            testTag = "passport_metric_cities"
        ),
        AeroPassportMetric(
            value = passportStats.cachedMbLabel,
            label = "CACHED",
            testTag = "passport_metric_cached"
        )
    )

    return ProfileUiModel(
        avatarInitial = initial,
        avatarUrl = session.user.avatarUrl,
        displayName = session.user.displayName,
        email = session.user.email,
        providerBadge = providerBadge,
        metrics = metrics,
        privacyBadge = if (preferences.isDefaultSafe) "DEFAULT SAFE" else "CUSTOM",
        isDefaultSafe = preferences.isDefaultSafe,
        preferences = preferences,
        cachedMbLabel = passportStats.cachedMbLabel,
        syncLabel = syncLabel,
        isSyncing = isSyncing,
        syncSucceeded = syncSucceeded,
        syncBannerMessage = syncBannerMessage
    )
}
