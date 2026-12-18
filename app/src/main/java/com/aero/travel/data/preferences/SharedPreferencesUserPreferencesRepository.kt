package com.aero.travel.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.aero.travel.domain.preferences.OfflineCacheStatsProvider
import com.aero.travel.domain.preferences.TravelCurrency
import com.aero.travel.domain.preferences.TravelPreferences
import com.aero.travel.domain.preferences.TravelUnits
import com.aero.travel.domain.preferences.UserPreferencesRepository
import com.aero.travel.ui.theme.AeroThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.util.Locale

/**
 * Persists non-sensitive UX, offline vault, and Share Guard settings in dedicated SharedPreferences.
 * Auth tokens never enter this store; they remain isolated inside AndroidKeystoreSessionStore.
 */
class SharedPreferencesUserPreferencesRepository(
    context: Context,
    prefsName: String = PREFS_NAME
) : UserPreferencesRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(readFromPrefs())
    override val preferences: StateFlow<TravelPreferences> = _preferences.asStateFlow()

    override fun update(transform: (TravelPreferences) -> TravelPreferences) {
        var updatedSnapshot: TravelPreferences? = null
        _preferences.update { current ->
            transform(current).also { updatedSnapshot = it }
        }
        updatedSnapshot?.let(::writeToPrefs)
    }

    private fun readFromPrefs(): TravelPreferences {
        val defaults = TravelPreferences()
        val themeName = prefs.getString(KEY_THEME_MODE, defaults.themeMode.name)
        val unitsName = prefs.getString(KEY_UNITS, defaults.units.name)
        val currencyName = prefs.getString(KEY_CURRENCY, defaults.currency.name)

        return TravelPreferences(
            stripExifGpsOnShares = prefs.getBoolean(KEY_STRIP_EXIF, defaults.stripExifGpsOnShares),
            maskPnrsForViewers = prefs.getBoolean(KEY_MASK_PNRS, defaults.maskPnrsForViewers),
            biometricQrPassLock = prefs.getBoolean(KEY_BIOMETRIC_QR_LOCK, defaults.biometricQrPassLock),
            autoCacheMapsOnWifi = prefs.getBoolean(KEY_AUTO_CACHE_WIFI, defaults.autoCacheMapsOnWifi),
            themeMode = AeroThemeMode.entries.firstOrNull { it.name == themeName } ?: defaults.themeMode,
            units = TravelUnits.entries.firstOrNull { it.name == unitsName } ?: defaults.units,
            currency = TravelCurrency.entries.firstOrNull { it.name == currencyName } ?: defaults.currency
        )
    }

    private fun writeToPrefs(value: TravelPreferences) {
        prefs.edit {
            putBoolean(KEY_STRIP_EXIF, value.stripExifGpsOnShares)
            putBoolean(KEY_MASK_PNRS, value.maskPnrsForViewers)
            putBoolean(KEY_BIOMETRIC_QR_LOCK, value.biometricQrPassLock)
            putBoolean(KEY_AUTO_CACHE_WIFI, value.autoCacheMapsOnWifi)
            putString(KEY_THEME_MODE, value.themeMode.name)
            putString(KEY_UNITS, value.units.name)
            putString(KEY_CURRENCY, value.currency.name)
        }
    }

    companion object {
        private const val PREFS_NAME = "aero_travel_preferences"
        private const val KEY_STRIP_EXIF = "strip_exif_gps_on_shares"
        private const val KEY_MASK_PNRS = "mask_pnrs_for_viewers"
        private const val KEY_BIOMETRIC_QR_LOCK = "biometric_qr_pass_lock"
        private const val KEY_AUTO_CACHE_WIFI = "auto_cache_maps_on_wifi"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_UNITS = "units"
        private const val KEY_CURRENCY = "currency"
    }
}

/**
 * Measures locally cached offline bundle/map storage inside the app sandbox.
 */
class AndroidOfflineCacheStatsProvider(
    context: Context
) : OfflineCacheStatsProvider {

    private val appContext = context.applicationContext

    override fun currentCachedMbLabel(): String {
        val offlineDir = File(appContext.filesDir, OFFLINE_BUNDLES_DIR)
        val totalBytes = folderSize(offlineDir) + folderSize(appContext.cacheDir)
        val mb = totalBytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    private fun folderSize(root: File?): Long {
        if (root == null || !root.exists()) return 0L
        if (root.isFile) return root.length()
        return root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    companion object {
        private const val OFFLINE_BUNDLES_DIR = "aero_offline"
    }
}
