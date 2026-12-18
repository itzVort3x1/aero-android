package com.aero.travel.domain.preferences

import com.aero.travel.ui.theme.AeroThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class TravelUnits(val code: String, val pillLabel: String) {
    KM("km", "Units: km"),
    MILES("mi", "Units: mi");

    fun next(): TravelUnits = when (this) {
        KM -> MILES
        MILES -> KM
    }
}

enum class TravelCurrency(val code: String, val pillLabel: String) {
    USD("USD", "Currency: USD"),
    JPY("JPY", "Currency: JPY"),
    EUR("EUR", "Currency: EUR"),
    GBP("GBP", "Currency: GBP");

    fun next(): TravelCurrency {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }
}

/**
 * Strongly typed toggle identifiers for extensible preference sections.
 */
enum class AeroToggleKey {
    STRIP_EXIF_GPS,
    MASK_PNRS,
    BIOMETRIC_QR_LOCK,
    AUTO_CACHE_WIFI
}

/**
 * Local privacy, offline vault, and display preferences matching AERO Travel OS defaults.
 */
data class TravelPreferences(
    val stripExifGpsOnShares: Boolean = true,
    val maskPnrsForViewers: Boolean = true,
    val biometricQrPassLock: Boolean = false,
    val autoCacheMapsOnWifi: Boolean = true,
    val themeMode: AeroThemeMode = AeroThemeMode.SYSTEM,
    val units: TravelUnits = TravelUnits.KM,
    val currency: TravelCurrency = TravelCurrency.USD
) {
    val isDefaultSafe: Boolean
        get() = stripExifGpsOnShares && maskPnrsForViewers

    fun isEnabled(key: AeroToggleKey): Boolean = when (key) {
        AeroToggleKey.STRIP_EXIF_GPS -> stripExifGpsOnShares
        AeroToggleKey.MASK_PNRS -> maskPnrsForViewers
        AeroToggleKey.BIOMETRIC_QR_LOCK -> biometricQrPassLock
        AeroToggleKey.AUTO_CACHE_WIFI -> autoCacheMapsOnWifi
    }

    fun withToggle(key: AeroToggleKey, enabled: Boolean): TravelPreferences = when (key) {
        AeroToggleKey.STRIP_EXIF_GPS -> copy(stripExifGpsOnShares = enabled)
        AeroToggleKey.MASK_PNRS -> copy(maskPnrsForViewers = enabled)
        AeroToggleKey.BIOMETRIC_QR_LOCK -> copy(biometricQrPassLock = enabled)
        AeroToggleKey.AUTO_CACHE_WIFI -> copy(autoCacheMapsOnWifi = enabled)
    }
}

/**
 * Live travel and storage metrics shown inside the Traveler Passport summary card.
 */
data class PassportStats(
    val tripCount: Int? = null,
    val cityCount: Int? = null,
    val cachedMbLabel: String = "0.0 MB"
)

interface UserPreferencesRepository {
    val preferences: StateFlow<TravelPreferences>
    fun update(transform: (TravelPreferences) -> TravelPreferences)
}

interface OfflineCacheStatsProvider {
    fun currentCachedMbLabel(): String
}

class FixedOfflineCacheStatsProvider(
    private val label: String = "0.0 MB"
) : OfflineCacheStatsProvider {
    override fun currentCachedMbLabel(): String = label
}

class InMemoryUserPreferencesRepository(
    initial: TravelPreferences = TravelPreferences()
) : UserPreferencesRepository {
    private val _preferences = MutableStateFlow(initial)
    override val preferences: StateFlow<TravelPreferences> = _preferences.asStateFlow()

    override fun update(transform: (TravelPreferences) -> TravelPreferences) {
        _preferences.update(transform)
    }
}
