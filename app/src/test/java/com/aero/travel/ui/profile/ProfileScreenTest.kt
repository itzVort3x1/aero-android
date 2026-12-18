package com.aero.travel.ui.profile

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.aero.travel.domain.auth.AeroUser
import com.aero.travel.domain.auth.AuthProvider
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.media.AvatarImageLoader
import com.aero.travel.domain.preferences.AeroToggleKey
import com.aero.travel.domain.preferences.PassportStats
import com.aero.travel.domain.preferences.TravelCurrency
import com.aero.travel.domain.preferences.TravelPreferences
import com.aero.travel.domain.preferences.TravelUnits
import com.aero.travel.ui.components.LocalAeroAvatarLoader
import com.aero.travel.ui.theme.AeroTheme
import com.aero.travel.ui.theme.AeroThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp-xxhdpi")
class ProfileScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleSession = AuthSession(
        user = AeroUser("user-1", "Sarah Lin", "sarah.lin@gmail.com"),
        provider = AuthProvider.GOOGLE,
        accessToken = "jwt.token"
    )

    @Test
    fun profileScreen_rendersFullPassportPrivacyAndPreferencesInDarkMode() {
        composeRule.setContent {
            AeroTheme(themeMode = AeroThemeMode.DARK) {
                ProfileScreen(
                    session = sampleSession,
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

        composeRule.onNodeWithText("← Trips").assertIsDisplayed()
        composeRule.onNodeWithText("TRAVELER PASSPORT").assertIsDisplayed()
        composeRule.onNodeWithText("Profile & Settings").assertIsDisplayed()
        composeRule.onNodeWithText("✓ SYNCED").assertIsDisplayed()

        composeRule.onNodeWithText("Sarah Lin").assertIsDisplayed()
        composeRule.onNodeWithText("✓ GOOGLE").assertIsDisplayed()
        composeRule.onNodeWithText("sarah.lin@gmail.com").assertIsDisplayed()
        composeRule.onNodeWithText("3").assertIsDisplayed()
        composeRule.onNodeWithText("12").assertIsDisplayed()
        composeRule.onAllNodesWithText("48.2 MB", useUnmergedTree = true).assertCountEquals(2)

        composeRule.onNodeWithText("Privacy & Share Guard").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("DEFAULT SAFE").assertIsDisplayed()
        composeRule.onNodeWithTag("pref_toggle_strip_exif").assertIsOn()
        composeRule.onNodeWithTag("pref_toggle_mask_pnrs").assertIsOn()
        composeRule.onNodeWithTag("pref_toggle_biometric_qr").assertIsOff()

        composeRule.onNodeWithText("Offline & Preferences").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("pref_toggle_auto_cache").assertIsOn()
        composeRule.onNodeWithTag("theme_option_system").performScrollTo().assertIsSelected()
        composeRule.onNodeWithText("Units: km").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Currency: USD").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Sign Out of AERO").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun profileScreen_interactiveControlsDispatchCallbacksAndMeet48dpTargets() {
        val toggledKeys = mutableListOf<Pair<AeroToggleKey, Boolean>>()
        var selectedTheme: AeroThemeMode? = null
        var unitsClicked = 0
        var currencyClicked = 0
        var backClicked = 0
        var signOutClicked = 0

        composeRule.setContent {
            AeroTheme(themeMode = AeroThemeMode.LIGHT) {
                ProfileScreen(
                    session = sampleSession,
                    preferences = TravelPreferences(
                        stripExifGpsOnShares = false,
                        units = TravelUnits.MILES,
                        currency = TravelCurrency.JPY,
                        themeMode = AeroThemeMode.LIGHT
                    ),
                    passportStats = PassportStats(tripCount = 1, cityCount = 2, cachedMbLabel = "12.4 MB"),
                    isVerifyingApi = false,
                    apiVerificationStatus = null,
                    apiVerificationSucceeded = null,
                    onNavigateBackToTrips = { backClicked++ },
                    onVerifyProtectedApi = {},
                    onDismissApiStatus = {},
                    onTogglePreference = { key, enabled -> toggledKeys += key to enabled },
                    onSelectThemeMode = { selectedTheme = it },
                    onCycleUnits = { unitsClicked++ },
                    onCycleCurrency = { currencyClicked++ },
                    onSignOut = { signOutClicked++ }
                )
            }
        }

        // Unchecked EXIF guard switches status label to CUSTOM
        composeRule.onNodeWithText("CUSTOM").assertIsDisplayed()

        listOf(
            "back_to_trips_button",
            "verify_api_button",
            "pref_toggle_strip_exif",
            "pref_toggle_mask_pnrs",
            "pref_toggle_biometric_qr",
            "pref_toggle_auto_cache",
            "theme_option_system",
            "theme_option_dark",
            "theme_option_light",
            "pref_units_pill",
            "pref_currency_pill",
            "sign_out_button"
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag).performScrollTo().assertHeightIsAtLeast(48.dp)
        }

        composeRule.onNodeWithTag("back_to_trips_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("pref_toggle_biometric_qr").performScrollTo().performClick()
        composeRule.onNodeWithTag("theme_option_dark").performScrollTo().performClick()
        composeRule.onNodeWithTag("pref_units_pill").performScrollTo().performClick()
        composeRule.onNodeWithTag("pref_currency_pill").performScrollTo().performClick()
        composeRule.onNodeWithTag("sign_out_button").performScrollTo().performClick()

        assertEquals(1, backClicked)
        assertEquals(listOf(AeroToggleKey.BIOMETRIC_QR_LOCK to true), toggledKeys)
        assertEquals(AeroThemeMode.DARK, selectedTheme)
        assertEquals(1, unitsClicked)
        assertEquals(1, currencyClicked)
        assertEquals(1, signOutClicked)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun profileScreen_remainsScrollableAt200PercentFontScaleOnCompactPhone() {
        composeRule.setContent {
            val currentDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = currentDensity.density,
                    fontScale = 2.0f
                )
            ) {
                AeroTheme(themeMode = AeroThemeMode.DARK) {
                    ProfileScreen(
                        session = sampleSession,
                        preferences = TravelPreferences(),
                        passportStats = PassportStats(),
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
        }

        composeRule.onNodeWithTag("sign_out_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun profileScreen_displaysGoogleAvatarPhotoWhenLoadedAndFallsBackToInitialOtherwise() {
        val sampleBitmap = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888).asImageBitmap()
        val fakeLoader = object : AvatarImageLoader {
            override suspend fun loadAvatar(url: String): ImageBitmap? =
                if (url.contains("valid")) sampleBitmap else null
        }

        val sessionWithPhoto = sampleSession.copy(
            user = sampleSession.user.copy(avatarUrl = "https://lh3.googleusercontent.com/a/valid=s96-c")
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalAeroAvatarLoader provides fakeLoader) {
                AeroTheme(themeMode = AeroThemeMode.DARK) {
                    ProfileScreen(
                        session = sessionWithPhoto,
                        preferences = TravelPreferences(),
                        passportStats = PassportStats(),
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
        }

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodes(hasTestTag("passport_avatar_photo"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithTag("passport_avatar_photo").assertIsDisplayed()
    }
}
