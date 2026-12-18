package com.aero.travel.data.preferences

import androidx.test.core.app.ApplicationProvider
import com.aero.travel.domain.preferences.AeroToggleKey
import com.aero.travel.domain.preferences.TravelCurrency
import com.aero.travel.domain.preferences.TravelUnits
import com.aero.travel.ui.theme.AeroThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SharedPreferencesUserPreferencesRepositoryTest {

    @Test
    fun defaultsAndUpdates_persistAcrossInstances() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefsName = "test_prefs_${System.nanoTime()}"

        val first = SharedPreferencesUserPreferencesRepository(context, prefsName)
        assertTrue(first.preferences.value.stripExifGpsOnShares)
        assertTrue(first.preferences.value.maskPnrsForViewers)
        assertFalse(first.preferences.value.biometricQrPassLock)
        assertTrue(first.preferences.value.autoCacheMapsOnWifi)
        assertTrue(first.preferences.value.isDefaultSafe)
        assertEquals(AeroThemeMode.SYSTEM, first.preferences.value.themeMode)
        assertEquals(TravelUnits.KM, first.preferences.value.units)
        assertEquals(TravelCurrency.USD, first.preferences.value.currency)

        first.update { prefs ->
            prefs
                .withToggle(AeroToggleKey.STRIP_EXIF_GPS, false)
                .withToggle(AeroToggleKey.BIOMETRIC_QR_LOCK, true)
                .copy(
                    themeMode = AeroThemeMode.DARK,
                    units = TravelUnits.MILES,
                    currency = TravelCurrency.JPY
                )
        }

        val reloaded = SharedPreferencesUserPreferencesRepository(context, prefsName)
        val loaded = reloaded.preferences.value
        assertFalse(loaded.stripExifGpsOnShares)
        assertTrue(loaded.biometricQrPassLock)
        assertFalse(loaded.isDefaultSafe)
        assertEquals(AeroThemeMode.DARK, loaded.themeMode)
        assertEquals(TravelUnits.MILES, loaded.units)
        assertEquals(TravelCurrency.JPY, loaded.currency)
    }
}
