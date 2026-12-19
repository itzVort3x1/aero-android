package com.aero.travel.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aero.travel.BuildConfig
import com.aero.travel.data.trips.SampleRouteCatalog
import com.aero.travel.domain.trips.InMemoryTripRepository
import com.aero.travel.domain.trips.OnlineViewer
import kotlinx.coroutines.runBlocking
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroRowSkeletonCard
import com.aero.travel.ui.components.AeroScreenShell
import com.aero.travel.ui.components.AeroSectionHeader
import com.aero.travel.ui.components.AeroStatusTopBar
import com.aero.travel.ui.components.AeroTicketSkeletonCard
import com.aero.travel.ui.components.rememberAeroShimmerBrush
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTheme
import com.aero.travel.ui.trips.TripDetailScreen
import com.aero.travel.ui.trips.TripsViewModel

/**
 * 0c. Skeleton Handoff shown while exchanging the Google ID token with aero-backend.
 */
@Composable
fun SkeletonHandoffScreen(
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    val shimmerBrush = rememberAeroShimmerBrush()
    val host = BuildConfig.AERO_API_BASE_URL.removePrefix("https://").removePrefix("http://").trimEnd('/')

    AeroScreenShell(modifier = modifier.testTag("skeleton_handoff_screen")) {
        AeroStatusTopBar(
            statusLabel = "EXCHANGING TOKEN",
            statusColor = palette.accent,
            onToggleTheme = onToggleTheme
        )

        AeroSectionHeader(
            eyebrow = "CONNECTING TO $host",
            title = "Verifying Google session..."
        )

        AeroTicketSkeletonCard(brush = shimmerBrush)
        AeroRowSkeletonCard(brush = shimmerBrush)

        AeroGlassCard(shape = AeroTheme.shapes.card) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "AERO Backend Handshake",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryText
                )
                Text(
                    text = "Exchanging your Google ID token for a 7-day AERO JWT. Render cold-starts may take a few seconds on first request.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
            }
        }
    }
}

/**
 * Guest Kyoto Demo interactive Plan workspace reachable from "Explore Kyoto Demo (No Sign-In)".
 * Uses a local InMemoryTripRepository so group polls, QR passes, day switching, and + Stop work live offline.
 */
@Composable
fun KyotoDemoPreviewScreen(
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
    backButtonLabel: String = "Back to Sign In",
    statusLabel: String = "GUEST DEMO • READ-ONLY"
) {
    val demoViewModel = remember {
        val repo = InMemoryTripRepository()
        val seededDetail = runBlocking {
            repo.importDraft(SampleRouteCatalog.buildKyotoSampleDraft()).getOrThrow()
        }
        TripsViewModel(tripRepository = repo, initialActiveTrip = seededDetail)
    }
    var demoTab by remember { mutableStateOf(AeroWorkspaceTab.PLAN) }
    val state by demoViewModel.uiState.collectAsStateWithLifecycle()
    val trip = state.activeTripDetail ?: return

    Box(modifier = modifier.fillMaxSize().testTag("kyoto_demo_preview")) {
        TripDetailScreen(
            trip = trip,
            selectedDayId = state.selectedDetailDayId,
            isMutatingStop = state.isMutatingStop,
            bannerMessage = state.detailBannerMessage,
            isBannerError = state.isDetailBannerError,
            onDismissBanner = demoViewModel::onDismissDetailBanner,
            onBackToTrips = onBack,
            onSelectDay = demoViewModel::onSelectDetailDay,
            onAddStop = demoViewModel::onAddStop,
            onDeleteStop = demoViewModel::onDeleteStop,
            activeTab = demoTab,
            onSelectWorkspaceTab = { tab ->
                if (tab == AeroWorkspaceTab.TRIPS) {
                    onBack()
                } else {
                    demoTab = tab
                }
            },
            onlineViewers = listOf(
                OnlineViewer("ken", "Ken", "timeline"),
                OnlineViewer("maya", "Maya", "timeline")
            ),
            onVotePoll = demoViewModel::onVotePoll,
            onAddPollOption = demoViewModel::onAddPollOption,
            onEditStop = demoViewModel::onEditStop,
            onMoveStopInDay = demoViewModel::onMoveStopInDay,
            deletedStopUndo = state.deletedStopUndo,
            onUndoDeleteStop = demoViewModel::onUndoDeleteStop,
            onDismissUndoDelete = demoViewModel::onDismissUndoDelete,
            isGeneratingShareLink = state.isGeneratingShareLink,
            shareLinkInfo = state.shareLinkInfo,
            shareError = state.shareError,
            onCreateShareLink = demoViewModel::onCreateShareLink,
            onDismissShareState = demoViewModel::onDismissShareState,
            onOpenByoAi = onBack,
            backButtonLabel = backButtonLabel,
            backButtonTestTag = "back_to_login_button",
            fallbackOnlineText = statusLabel
        )
    }
}
