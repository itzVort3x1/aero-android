package com.aero.travel

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aero.travel.ui.auth.AuthViewModel
import com.aero.travel.ui.auth.KyotoDemoPreviewScreen
import com.aero.travel.ui.auth.LoginScreen
import com.aero.travel.ui.auth.SkeletonHandoffScreen
import com.aero.travel.ui.navigation.AeroRoute
import com.aero.travel.ui.profile.ProfileScreen
import com.aero.travel.ui.theme.AeroTheme
import com.aero.travel.ui.theme.AeroThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val appContainer = (application as AeroApplication).container

        setContent {
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.provideFactory(
                    authRepository = appContainer.authRepository,
                    googleIdTokenClient = appContainer.googleIdTokenClient
                )
            )
            val uiState by authViewModel.uiState.collectAsStateWithLifecycle()
            val isDark = when (uiState.themeMode) {
                AeroThemeMode.SYSTEM -> isSystemInDarkTheme()
                AeroThemeMode.DARK -> true
                AeroThemeMode.LIGHT -> false
            }

            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            AeroTheme(themeMode = uiState.themeMode) {
                AeroAppRoot(
                    authViewModel = authViewModel,
                    isDark = isDark
                )
            }
        }
    }
}

@Composable
fun AeroAppRoot(
    authViewModel: AuthViewModel,
    isDark: Boolean
) {
    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    BackHandler(enabled = uiState.route !is AeroRoute.Login) {
        authViewModel.onReturnToLogin()
    }

    AnimatedContent(
        targetState = uiState.route,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "aero_route_transition"
    ) { route ->
        when (route) {
            AeroRoute.Login -> LoginScreen(
                isSubmittingGoogle = uiState.isSubmittingGoogle,
                errorMessage = uiState.errorMessage,
                onDismissError = authViewModel::onDismissError,
                onContinueWithGoogle = { authViewModel.onContinueWithGoogle(context) },
                onExploreKyotoDemo = authViewModel::onExploreKyotoDemo,
                onToggleTheme = { authViewModel.onToggleTheme(isDark) }
            )

            AeroRoute.AuthHandoff -> SkeletonHandoffScreen(
                onToggleTheme = { authViewModel.onToggleTheme(isDark) }
            )

            is AeroRoute.Profile -> ProfileScreen(
                session = route.session,
                isVerifyingApi = uiState.isVerifyingApi,
                apiVerificationStatus = uiState.apiVerificationStatus,
                apiVerificationSucceeded = uiState.apiVerificationSucceeded,
                onVerifyProtectedApi = authViewModel::onVerifyProtectedApi,
                onSignOut = authViewModel::onReturnToLogin,
                onToggleTheme = { authViewModel.onToggleTheme(isDark) }
            )

            AeroRoute.KyotoDemoPreview -> KyotoDemoPreviewScreen(
                onBackToLogin = authViewModel::onReturnToLogin,
                onToggleTheme = { authViewModel.onToggleTheme(isDark) }
            )
        }
    }
}
