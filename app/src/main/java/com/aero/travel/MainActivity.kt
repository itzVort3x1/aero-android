package com.aero.travel

import android.content.Intent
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aero.travel.ui.auth.AuthViewModel
import com.aero.travel.ui.auth.KyotoDemoPreviewScreen
import com.aero.travel.ui.auth.LoginScreen
import com.aero.travel.ui.auth.SkeletonHandoffScreen
import com.aero.travel.ui.components.LocalAeroAvatarLoader
import com.aero.travel.ui.navigation.AeroRoute
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.profile.ProfileScreen
import com.aero.travel.ui.theme.AeroTheme
import com.aero.travel.ui.theme.AeroThemeMode
import com.aero.travel.ui.trips.ByoAiStep
import com.aero.travel.ui.trips.ByoAiWizardScreen
import com.aero.travel.ui.trips.CreateBlankTripSheet
import com.aero.travel.ui.trips.EmptyTripsScreen
import com.aero.travel.ui.trips.TripDetailLoadingScreen
import com.aero.travel.ui.trips.TripDetailScreen
import com.aero.travel.ui.trips.TripsDeckScreen
import com.aero.travel.ui.trips.TripsViewModel

class MainActivity : ComponentActivity() {

    private var pendingSharedAiText by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        extractSharedTextFromIntent(intent)?.let { pendingSharedAiText = it }

        val appContainer = (application as AeroApplication).container

        setContent {
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.provideFactory(
                    authRepository = appContainer.authRepository,
                    googleIdTokenClient = appContainer.googleIdTokenClient,
                    userPreferencesRepository = appContainer.userPreferencesRepository,
                    offlineCacheStatsProvider = appContainer.offlineCacheStatsProvider,
                    avatarImageLoader = appContainer.avatarImageLoader,
                    tripRepository = appContainer.tripRepository,
                    serverAvailabilityChecker = appContainer.serverAvailabilityChecker,
                    warmUpServer = appContainer.warmUpServer
                )
            )
            val tripsViewModel: TripsViewModel = viewModel(
                factory = TripsViewModel.provideFactory(appContainer.tripRepository)
            )

            val uiState by authViewModel.uiState.collectAsStateWithLifecycle()
            val isDark = when (uiState.themeMode) {
                AeroThemeMode.SYSTEM -> isSystemInDarkTheme()
                AeroThemeMode.DARK -> true
                AeroThemeMode.LIGHT -> false
            }

            LaunchedEffect(pendingSharedAiText, uiState.route) {
                val sharedText = pendingSharedAiText ?: return@LaunchedEffect
                val isAuthenticated = when (uiState.route) {
                    is AeroRoute.EmptyTrips,
                    is AeroRoute.TripsDeck,
                    is AeroRoute.AddTripByoAi,
                    is AeroRoute.TripDetail,
                    is AeroRoute.Profile -> true
                    else -> false
                }
                if (isAuthenticated) {
                    pendingSharedAiText = null
                    tripsViewModel.onSharedAiTextReceived(sharedText)
                    authViewModel.openAddTripByoAi()
                }
            }

            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            CompositionLocalProvider(LocalAeroAvatarLoader provides appContainer.avatarImageLoader) {
                AeroTheme(themeMode = uiState.themeMode) {
                    AeroAppRoot(
                        authViewModel = authViewModel,
                        tripsViewModel = tripsViewModel,
                        isDark = isDark
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedTextFromIntent(intent)?.let { pendingSharedAiText = it }
    }

    private fun extractSharedTextFromIntent(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        intent.removeExtra(Intent.EXTRA_TEXT)
        return text
    }
}

@Composable
fun AeroAppRoot(
    authViewModel: AuthViewModel,
    tripsViewModel: TripsViewModel? = null,
    isDark: Boolean
) {
    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val tripsState = tripsViewModel?.uiState?.collectAsStateWithLifecycle()?.value
    val context = LocalContext.current

    val enableCustomBack = uiState.route !is AeroRoute.Login &&
        uiState.route !is AeroRoute.EmptyTrips &&
        uiState.route !is AeroRoute.TripsDeck

    BackHandler(enabled = enableCustomBack) {
        when (val activeRoute = uiState.route) {
            is AeroRoute.TripDetail -> {
                if (activeRoute.workspaceTab != AeroWorkspaceTab.PLAN) {
                    authViewModel.switchTripWorkspaceTab(AeroWorkspaceTab.PLAN, activeRoute.tripId)
                } else {
                    authViewModel.navigateToTripsHome()
                }
            }
            is AeroRoute.AddTripByoAi -> {
                val step = tripsState?.byoStep
                when (step) {
                    ByoAiStep.EDIT -> tripsViewModel?.onSelectByoStep(ByoAiStep.SHARE)
                    ByoAiStep.SHARE -> tripsViewModel?.onSelectByoStep(ByoAiStep.REDIRECT)
                    else -> authViewModel.navigateToTripsHome()
                }
            }
            is AeroRoute.Profile -> authViewModel.navigateToTripsHome()
            is AeroRoute.KyotoDemoPreview -> authViewModel.onBackFromKyotoPreview()
            AeroRoute.AuthHandoff -> authViewModel.onReturnToLogin()
            AeroRoute.Login, is AeroRoute.EmptyTrips, is AeroRoute.TripsDeck -> Unit
        }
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
                target = com.aero.travel.ui.components.DefaultAeroRouteHandoffResolver.resolveTarget(route, null),
                onToggleTheme = { authViewModel.onToggleTheme(isDark) }
            )

            is AeroRoute.EmptyTrips -> if (tripsViewModel != null && tripsState != null) {
                EmptyTripsScreen(
                    session = route.session,
                    sampleRoutes = tripsState.sampleRoutes,
                    isCloningTemplateId = tripsState.cloningTemplateId,
                    bannerMessage = tripsState.bannerMessage,
                    isBannerError = tripsState.isBannerError,
                    onDismissBanner = tripsViewModel::onDismissTripsBanner,
                    onOpenByoAi = {
                        tripsViewModel.openByoAiWizard(ByoAiStep.REDIRECT)
                        authViewModel.openAddTripByoAi()
                    },
                    onOpenBlankTrip = tripsViewModel::openBlankTripSheet,
                    onOpenScanOrPastePass = {
                        tripsViewModel.openByoAiWizard(ByoAiStep.SHARE)
                        authViewModel.openAddTripByoAi()
                    },
                    onCloneSampleRoute = { template ->
                        tripsViewModel.onCloneSampleRoute(template) { created ->
                            authViewModel.openTripDetail(created.id)
                        }
                    },
                    onOpenProfile = authViewModel::openProfile,
                    onSelectWorkspaceTab = { tab ->
                        if (tab != AeroWorkspaceTab.TRIPS) {
                            tripsViewModel.showNoTripsYetNotice(
                                "Start a trip, clone a sample route, or Draft with AI to open ${tab.label}."
                            )
                        }
                    }
                )
            }

            is AeroRoute.TripsDeck -> if (tripsViewModel != null && tripsState != null) {
                TripsDeckScreen(
                    session = route.session,
                    trips = tripsState.trips,
                    isRefreshing = tripsState.isRefreshingTrips,
                    bannerMessage = tripsState.bannerMessage,
                    isBannerError = tripsState.isBannerError,
                    onDismissBanner = tripsViewModel::onDismissTripsBanner,
                    onOpenTrip = { summary ->
                        tripsViewModel.openTrip(summary.id)
                        authViewModel.openTripDetail(summary.id)
                    },
                    onOpenByoAi = {
                        tripsViewModel.openByoAiWizard(ByoAiStep.REDIRECT)
                        authViewModel.openAddTripByoAi()
                    },
                    onOpenBlankTrip = tripsViewModel::openBlankTripSheet,
                    onRefreshTrips = tripsViewModel::onRefreshTrips,
                    onOpenProfile = authViewModel::openProfile,
                    onSelectWorkspaceTab = { tab ->
                        if (tab != AeroWorkspaceTab.TRIPS) {
                            val targetId = tripsState.activeTripDetail?.id ?: tripsState.trips.firstOrNull()?.id
                            if (targetId != null) {
                                tripsViewModel.ensureTripLoaded(targetId)
                                authViewModel.switchTripWorkspaceTab(tab, targetId)
                            }
                        }
                    }
                )
            }

            is AeroRoute.AddTripByoAi -> if (tripsViewModel != null && tripsState != null) {
                ByoAiWizardScreen(
                    step = tripsState.byoStep,
                    destination = tripsState.byoDestination,
                    startDate = tripsState.byoStartDate,
                    endDate = tripsState.byoEndDate,
                    categories = tripsState.byoCategories,
                    selectedOptionsByCategory = tripsState.byoSelections,
                    promptBundle = tripsState.byoPromptBundle,
                    rawSharedText = tripsState.byoRawSharedText,
                    receivedFromAndroidShare = tripsState.byoReceivedFromShare,
                    parseResult = tripsState.byoParseResult,
                    editableDraft = tripsState.byoEditableDraft,
                    selectedEditDayNumber = tripsState.byoSelectedEditDay,
                    isSavingTrip = tripsState.isSavingByoTrip,
                    errorMessage = tripsState.byoError,
                    onBack = authViewModel::navigateToTripsHome,
                    onSelectStep = tripsViewModel::onSelectByoStep,
                    onDestinationChange = tripsViewModel::onByoDestinationChange,
                    onStartDateChange = tripsViewModel::onByoStartDateChange,
                    onEndDateChange = tripsViewModel::onByoEndDateChange,
                    onSelectCategoryOption = tripsViewModel::onSelectByoCategoryOption,
                    onLaunchedExternalAi = tripsViewModel::onLaunchedExternalAi,
                    onRawTextChange = tripsViewModel::onByoRawTextChange,
                    onHydrateAndOpenStep3 = tripsViewModel::onHydrateAndOpenStep3,
                    onLoadSampleAiReply = tripsViewModel::onLoadSampleAiReply,
                    onSimulateForgotJson = tripsViewModel::onSimulateForgotJson,
                    onSelectEditDay = tripsViewModel::onSelectEditDay,
                    onMoveStop = tripsViewModel::onMoveDraftStop,
                    onEditStop = tripsViewModel::onUpdateDraftStop,
                    onRemoveStop = tripsViewModel::onRemoveDraftStop,
                    onDraftTitleChange = tripsViewModel::onDraftTitleChange,
                    onSaveDraftAndOpenPlan = {
                        tripsViewModel.onSaveByoDraft { saved ->
                            authViewModel.openTripDetail(saved.id)
                        }
                    },
                    onDismissError = tripsViewModel::onDismissByoError
                )
            }

            is AeroRoute.TripDetail -> {
                val activeTrip = tripsState?.activeTripDetail?.takeIf { it.id == route.tripId }
                if (tripsViewModel != null && activeTrip != null) {
                    TripDetailScreen(
                        trip = activeTrip,
                        selectedDayId = tripsState.selectedDetailDayId,
                        isMutatingStop = tripsState.isMutatingStop,
                        bannerMessage = tripsState.detailBannerMessage,
                        isBannerError = tripsState.isDetailBannerError,
                        onDismissBanner = tripsViewModel::onDismissDetailBanner,
                        onBackToTrips = authViewModel::navigateToTripsHome,
                        onSelectDay = tripsViewModel::onSelectDetailDay,
                        onAddStop = tripsViewModel::onAddStop,
                        onDeleteStop = tripsViewModel::onDeleteStop,
                        activeTab = route.workspaceTab,
                        onSelectWorkspaceTab = { tab ->
                            authViewModel.switchTripWorkspaceTab(tab, route.tripId)
                        },
                        onlineViewers = tripsState.onlineViewers,
                        onVotePoll = tripsViewModel::onVotePoll,
                        onAddPollOption = tripsViewModel::onAddPollOption,
                        onEditStop = tripsViewModel::onEditStop,
                        onMoveStopInDay = tripsViewModel::onMoveStopInDay,
                        deletedStopUndo = tripsState.deletedStopUndo,
                        onUndoDeleteStop = tripsViewModel::onUndoDeleteStop,
                        onDismissUndoDelete = tripsViewModel::onDismissUndoDelete,
                        isGeneratingShareLink = tripsState.isGeneratingShareLink,
                        shareLinkInfo = tripsState.shareLinkInfo,
                        shareError = tripsState.shareError,
                        onCreateShareLink = tripsViewModel::onCreateShareLink,
                        onDismissShareState = tripsViewModel::onDismissShareState,
                        onOpenByoAi = {
                            tripsViewModel.openByoAiWizard(ByoAiStep.REDIRECT)
                            authViewModel.openAddTripByoAi()
                        }
                    )
                } else {
                    val summary = tripsState?.trips?.firstOrNull { it.id == route.tripId }
                    TripDetailLoadingScreen(
                        tripSummary = summary,
                        workspaceTab = route.workspaceTab,
                        isLoading = tripsState?.isLoadingDetail ?: true,
                        errorMessage = tripsState?.detailBannerMessage?.takeIf { tripsState.isDetailBannerError },
                        onBackToTrips = authViewModel::navigateToTripsHome,
                        onRetry = { tripsViewModel?.openTrip(route.tripId) },
                        onSelectWorkspaceTab = { tab ->
                            if (tab == AeroWorkspaceTab.TRIPS) {
                                authViewModel.navigateToTripsHome()
                            } else {
                                authViewModel.switchTripWorkspaceTab(tab, route.tripId)
                            }
                        }
                    )
                }
            }

            is AeroRoute.Profile -> ProfileScreen(
                session = route.session,
                preferences = uiState.preferences,
                passportStats = uiState.passportStats,
                isVerifyingApi = uiState.isVerifyingApi,
                apiVerificationStatus = uiState.apiVerificationStatus,
                apiVerificationSucceeded = uiState.apiVerificationSucceeded,
                onNavigateBackToTrips = authViewModel::onNavigateBackToTrips,
                onVerifyProtectedApi = authViewModel::onVerifyProtectedApi,
                onDismissApiStatus = authViewModel::onDismissApiStatus,
                onTogglePreference = authViewModel::onTogglePreference,
                onSelectThemeMode = authViewModel::onSelectThemeMode,
                onCycleUnits = authViewModel::onCycleUnits,
                onCycleCurrency = authViewModel::onCycleCurrency,
                onSignOut = {
                    tripsViewModel?.resetForSignOut()
                    authViewModel.onReturnToLogin()
                }
            )

            is AeroRoute.KyotoDemoPreview -> KyotoDemoPreviewScreen(
                onBack = authViewModel::onBackFromKyotoPreview,
                onToggleTheme = { authViewModel.onToggleTheme(isDark) },
                backButtonLabel = if (route.returnToProfileSession != null) {
                    "Back to Profile"
                } else {
                    "Back to Sign In"
                },
                statusLabel = if (route.returnToProfileSession != null) {
                    "SAMPLE ROUTE • KYOTO"
                } else {
                    "GUEST DEMO • READ-ONLY"
                }
            )
        }
    }

    if (tripsViewModel != null && tripsState != null && tripsState.showBlankTripSheet) {
        CreateBlankTripSheet(
            title = tripsState.blankTitle,
            destination = tripsState.blankDestination,
            startDate = tripsState.blankStartDate,
            endDate = tripsState.blankEndDate,
            isSubmitting = tripsState.isCreatingBlankTrip,
            errorMessage = tripsState.blankTripError,
            onTitleChange = tripsViewModel::onBlankTitleChange,
            onDestinationChange = tripsViewModel::onBlankDestinationChange,
            onStartDateChange = tripsViewModel::onBlankStartDateChange,
            onEndDateChange = tripsViewModel::onBlankEndDateChange,
            onDismissError = tripsViewModel::onDismissBlankTripError,
            onSubmit = {
                tripsViewModel.onSubmitBlankTrip { created ->
                    authViewModel.openTripDetail(created.id)
                }
            },
            onDismiss = tripsViewModel::dismissBlankTripSheet
        )
    }
}
