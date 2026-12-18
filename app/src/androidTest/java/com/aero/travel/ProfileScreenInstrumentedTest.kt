package com.aero.travel

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aero.travel.domain.auth.AeroUser
import com.aero.travel.domain.auth.AuthProvider
import com.aero.travel.domain.auth.AuthSession
import com.aero.travel.domain.media.AvatarImageLoader
import com.aero.travel.domain.preferences.PassportStats
import com.aero.travel.domain.preferences.TravelPreferences
import com.aero.travel.ui.components.LocalAeroAvatarLoader
import com.aero.travel.ui.profile.ProfileScreen
import com.aero.travel.ui.theme.AeroTheme
import com.aero.travel.ui.theme.AeroThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileScreenInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun profileScreen_interactiveTogglesThemeUnitsAndCurrencyWorkOnDevice() {
        val session = AuthSession(
            user = AeroUser("user-1", "Sarah Lin", "sarah.lin@gmail.com"),
            provider = AuthProvider.GOOGLE,
            accessToken = "jwt"
        )

        composeRule.setContent {
            var prefs by remember { mutableStateOf(TravelPreferences()) }
            AeroTheme(themeMode = prefs.themeMode) {
                ProfileScreen(
                    session = session,
                    preferences = prefs,
                    passportStats = PassportStats(3, 12, "48.2 MB"),
                    isVerifyingApi = false,
                    apiVerificationStatus = null,
                    apiVerificationSucceeded = null,
                    onNavigateBackToTrips = {},
                    onVerifyProtectedApi = {},
                    onDismissApiStatus = {},
                    onTogglePreference = { key, enabled -> prefs = prefs.withToggle(key, enabled) },
                    onSelectThemeMode = { mode -> prefs = prefs.copy(themeMode = mode) },
                    onCycleUnits = { prefs = prefs.copy(units = prefs.units.next()) },
                    onCycleCurrency = { prefs = prefs.copy(currency = prefs.currency.next()) },
                    onSignOut = {}
                )
            }
        }

        composeRule.onNodeWithText("Profile & Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Sarah Lin").assertIsDisplayed()
        composeRule.onNodeWithText("DEFAULT SAFE").assertIsDisplayed()

        // Toggle Strip EXIF GPS off -> updates to CUSTOM
        composeRule.onNodeWithTag("pref_toggle_strip_exif").performScrollTo().performClick()
        composeRule.onNodeWithTag("pref_toggle_strip_exif").assertIsOff()
        composeRule.onNodeWithText("CUSTOM").assertIsDisplayed()

        // Toggle Biometric QR Pass Lock on
        composeRule.onNodeWithTag("pref_toggle_biometric_qr").performScrollTo().performClick()
        composeRule.onNodeWithTag("pref_toggle_biometric_qr").assertIsOn()

        // Switch theme to Light
        composeRule.onNodeWithTag("theme_option_light").performScrollTo().performClick()
        composeRule.onNodeWithTag("theme_option_light").assertIsSelected()

        // Cycle Units & Currency
        composeRule.onNodeWithTag("pref_units_pill").performScrollTo().performClick()
        composeRule.onNodeWithText("Units: mi").assertIsDisplayed()

        composeRule.onNodeWithTag("pref_currency_pill").performScrollTo().performClick()
        composeRule.onNodeWithText("Currency: JPY").assertIsDisplayed()
    }

    @Test
    fun profileScreen_rendersGoogleProfileAvatarOnDevice() {
        val session = AuthSession(
            user = AeroUser(
                id = "user-1",
                displayName = "Sarah Lin",
                email = "sarah.lin@gmail.com",
                avatarUrl = "https://lh3.googleusercontent.com/a/sarah=s96-c"
            ),
            provider = AuthProvider.GOOGLE,
            accessToken = "jwt"
        )
        val deviceFakeLoader = object : AvatarImageLoader {
            override suspend fun loadAvatar(url: String): ImageBitmap = ImageBitmap(48, 48)
        }

        composeRule.setContent {
            CompositionLocalProvider(LocalAeroAvatarLoader provides deviceFakeLoader) {
                AeroTheme(themeMode = AeroThemeMode.DARK) {
                    ProfileScreen(
                        session = session,
                        preferences = TravelPreferences(),
                        passportStats = PassportStats(3, 12, "48.2 MB"),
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
