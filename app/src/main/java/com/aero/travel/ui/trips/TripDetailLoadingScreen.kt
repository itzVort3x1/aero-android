package com.aero.travel.ui.trips

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.aero.travel.domain.trips.TripSummary
import com.aero.travel.ui.components.AeroHandoffActions
import com.aero.travel.ui.components.AeroHandoffRegistry
import com.aero.travel.ui.components.AeroHandoffTarget
import com.aero.travel.ui.components.AeroHandoffUiState
import com.aero.travel.ui.components.AeroSkeletonHandoffHost
import com.aero.travel.ui.components.DefaultAeroHandoffRegistry
import com.aero.travel.ui.navigation.AeroWorkspaceTab

/**
 * Convenience entry point for Trip Detail skeleton handoffs (`Trips` -> specific trip across
 * `Plan`, `Map`, `Live`, or `Vault`), delegating to the extensible [AeroSkeletonHandoffHost].
 */
@Composable
fun TripDetailLoadingScreen(
    tripSummary: TripSummary?,
    workspaceTab: AeroWorkspaceTab,
    isLoading: Boolean,
    errorMessage: String?,
    onBackToTrips: () -> Unit,
    onRetry: () -> Unit,
    onSelectWorkspaceTab: (AeroWorkspaceTab) -> Unit,
    modifier: Modifier = Modifier,
    registry: AeroHandoffRegistry = DefaultAeroHandoffRegistry
) {
    AeroSkeletonHandoffHost(
        target = AeroHandoffTarget.TripWorkspace(
            tripSummary = tripSummary,
            workspaceTab = workspaceTab
        ),
        state = AeroHandoffUiState(
            isLoading = isLoading,
            errorMessage = errorMessage,
            retryLabel = "Retry Loading Trip"
        ),
        actions = AeroHandoffActions(
            onBack = onBackToTrips,
            onRetry = onRetry,
            onDismissError = onBackToTrips,
            onSelectWorkspaceTab = onSelectWorkspaceTab
        ),
        registry = registry,
        modifier = modifier
    )
}
