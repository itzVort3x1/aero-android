package com.aero.travel.ui.auth

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aero.travel.AeroAppRoot
import com.aero.travel.data.auth.AeroAuthApi
import com.aero.travel.data.auth.GoogleCredentialResult
import com.aero.travel.data.auth.GoogleIdTokenClient
import com.aero.travel.data.auth.GuestDemoAuthStrategy
import com.aero.travel.data.auth.RemoteAuthRepository
import com.aero.travel.data.auth.RemoteGoogleAuthStrategy
import com.aero.travel.data.network.AeroNetworkFactory
import com.aero.travel.data.network.ApiErrorParser
import com.aero.travel.domain.auth.InMemorySessionStore
import com.aero.travel.ui.theme.AeroTheme
import com.aero.travel.ui.theme.AeroThemeMode
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Base64

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp-xxhdpi")
class LoginScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun createViewModel(
        googleResult: GoogleCredentialResult = GoogleCredentialResult.Success("google-id-token")
    ): AuthViewModel {
        var repoRef: RemoteAuthRepository? = null
        val client = AeroNetworkFactory.createOkHttpClient(
            appVersion = "1.0.0-test",
            tokenProvider = { repoRef?.session?.value?.accessToken }
        )
        val retrofit = AeroNetworkFactory.createRetrofit(
            baseUrl = server.url("/").toString(),
            okHttpClient = client
        )
        val api = retrofit.create(AeroAuthApi::class.java)
        val repository = RemoteAuthRepository(
            strategies = listOf(
                RemoteGoogleAuthStrategy(api),
                GuestDemoAuthStrategy()
            ),
            sessionStore = InMemorySessionStore(),
            authApi = api,
            errorParser = ApiErrorParser()
        )
        repoRef = repository

        val fakeGoogleClient = object : GoogleIdTokenClient {
            override suspend fun requestGoogleIdToken(activityContext: Context): GoogleCredentialResult =
                googleResult
        }
        return AuthViewModel(repository, fakeGoogleClient)
    }

    @Test
    fun loginScreen_rendersAllRequiredCopyInDarkMode() {
        composeRule.setContent {
            AeroTheme(themeMode = AeroThemeMode.DARK) {
                LoginScreen(
                    isSubmittingGoogle = false,
                    onContinueWithGoogle = {},
                    onExploreKyotoDemo = {},
                    onToggleTheme = {}
                )
            }
        }

        composeRule.onNodeWithText("SYNCED • OFFLINE READY").assertIsDisplayed()
        composeRule.onNodeWithText("AERO // TRAVEL OS").assertIsDisplayed()
        composeRule.onNodeWithText("v1.0 NATIVE").assertIsDisplayed()
        composeRule.onNodeWithText("Plan in 30s.\nTravel offline.").assertIsDisplayed()
        composeRule.onNodeWithText("Use Claude or ChatGPT on your phone").assertIsDisplayed()
        composeRule.onNodeWithText("100% usable in Airplane Mode").assertIsDisplayed()
        composeRule.onNodeWithText("Private by default").assertIsDisplayed()
        composeRule.onNodeWithTag("google_logo_icon", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Continue with Google").assertIsDisplayed()
        composeRule.onNodeWithText("Explore Kyoto Demo (No Sign-In)").assertIsDisplayed()
        composeRule.onNodeWithText("Only your name & email are used • Syncs across devices").assertIsDisplayed()
    }

    @Test
    fun loginScreen_displaysInlineErrorBannerWhenErrorProvided() {
        composeRule.setContent {
            AeroTheme(themeMode = AeroThemeMode.LIGHT) {
                LoginScreen(
                    isSubmittingGoogle = false,
                    errorMessage = "Sign-in paused offline. Tap to dismiss.",
                    onContinueWithGoogle = {},
                    onExploreKyotoDemo = {},
                    onToggleTheme = {}
                )
            }
        }

        composeRule.onNodeWithTag("login_error_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Sign-in paused offline. Tap to dismiss.").assertIsDisplayed()
    }

    @Test
    fun loginScreen_touchTargetsMeetMinimum48dp() {
        composeRule.setContent {
            AeroTheme(themeMode = AeroThemeMode.LIGHT) {
                LoginScreen(
                    isSubmittingGoogle = false,
                    onContinueWithGoogle = {},
                    onExploreKyotoDemo = {},
                    onToggleTheme = {}
                )
            }
        }

        composeRule.onNodeWithTag("google_login_button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("kyoto_demo_button").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("theme_toggle_button").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun authFlow_googleSignInExchangesTokenOpensProfileVerifiesApiAndSignsOut() {
        val futureExp = (System.currentTimeMillis() / 1000L) + 3600L
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val jwt = encoder.encodeToString("""{"alg":"HS256"}""".toByteArray()) + "." +
            encoder.encodeToString("""{"sub":"user-1","exp":$futureExp}""".toByteArray()) + ".sig"

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "accessToken": "$jwt",
                      "userId": "8f2b0d30-2c44-4fa9-9f7e-48a8e3828200",
                      "email": "sarah.chen@aero.app",
                      "displayName": "Sarah Chen"
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""[{"id":"trip-1","title":"Kyoto","destination":"Kyoto"}]""")
        )

        val viewModel = createViewModel()
        composeRule.setContent {
            val state = viewModel.uiState.collectAsStateWithLifecycle().value
            val isDark = state.themeMode != AeroThemeMode.LIGHT
            AeroTheme(themeMode = if (isDark) AeroThemeMode.DARK else AeroThemeMode.LIGHT) {
                AeroAppRoot(authViewModel = viewModel, isDark = isDark)
            }
        }

        composeRule.onNodeWithTag("login_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("google_login_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("profile_screen"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onNodeWithText("Profile & Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Sarah Chen").assertIsDisplayed()
        composeRule.onNodeWithText("sarah.chen@aero.app").assertIsDisplayed()
        composeRule.onNodeWithText("Privacy & Share Guard").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("verify_api_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("api_verification_banner"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText("GET /api/trips 200 OK • 1 trip(s) returned").assertIsDisplayed()

        composeRule.onNodeWithTag("sign_out_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("login_screen").assertIsDisplayed()
    }

    @Test
    fun authFlow_401FromProtectedApi_autoSignsOutBackToLoginWithMessage() {
        val futureExp = (System.currentTimeMillis() / 1000L) + 3600L
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val jwt = encoder.encodeToString("""{"alg":"HS256"}""".toByteArray()) + "." +
            encoder.encodeToString("""{"sub":"user-1","exp":$futureExp}""".toByteArray()) + ".sig"

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "accessToken": "$jwt",
                      "userId": "8f2b0d30-2c44-4fa9-9f7e-48a8e3828200",
                      "email": "sarah.chen@aero.app",
                      "displayName": "Sarah Chen"
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(MockResponse().setResponseCode(401))

        val viewModel = createViewModel()
        composeRule.setContent {
            val state = viewModel.uiState.collectAsStateWithLifecycle().value
            val isDark = state.themeMode != AeroThemeMode.LIGHT
            AeroTheme(themeMode = if (isDark) AeroThemeMode.DARK else AeroThemeMode.LIGHT) {
                AeroAppRoot(authViewModel = viewModel, isDark = isDark)
            }
        }

        composeRule.onNodeWithTag("google_login_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("profile_screen"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onNodeWithTag("verify_api_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("login_screen"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onNodeWithTag("login_error_banner").assertIsDisplayed()
        composeRule.onNodeWithText(RemoteAuthRepository.SESSION_EXPIRED_MESSAGE).assertIsDisplayed()
    }

    @Test
    fun authFlow_exploreKyotoDemo_opensDemoAndNavigatesBack() {
        val viewModel = createViewModel()

        composeRule.setContent {
            AeroTheme(themeMode = AeroThemeMode.DARK) {
                AeroAppRoot(authViewModel = viewModel, isDark = true)
            }
        }

        composeRule.onNodeWithTag("kyoto_demo_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kyoto_demo_preview").assertIsDisplayed()
        composeRule.onNodeWithText("Autumn in Kyoto & Osaka").assertIsDisplayed()
        composeRule.onNodeWithText("KIX").assertIsDisplayed()
        composeRule.onNodeWithText("KYT").assertIsDisplayed()

        composeRule.onNodeWithTag("back_to_login_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("login_screen").assertIsDisplayed()
    }

    @Test
    fun authFlow_themeToggleSwitchesBetweenDarkAndLightModes() {
        val viewModel = createViewModel()

        composeRule.setContent {
            val state = viewModel.uiState.collectAsStateWithLifecycle().value
            val isDark = state.themeMode != AeroThemeMode.LIGHT
            AeroTheme(themeMode = if (isDark) AeroThemeMode.DARK else AeroThemeMode.LIGHT) {
                AeroAppRoot(authViewModel = viewModel, isDark = isDark)
            }
        }

        composeRule.onNodeWithContentDescription("Switch to Light Mode").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_toggle_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Switch to Dark Mode").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun loginScreen_remainsScrollableAndUsableAt200PercentFontScaleOnCompactPhone() {
        composeRule.setContent {
            val currentDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = currentDensity.density,
                    fontScale = 2.0f
                )
            ) {
                AeroTheme(themeMode = AeroThemeMode.DARK) {
                    LoginScreen(
                        isSubmittingGoogle = false,
                        onContinueWithGoogle = {},
                        onExploreKyotoDemo = {},
                        onToggleTheme = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("google_login_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("kyoto_demo_button").performScrollTo().assertIsDisplayed()
    }
}
