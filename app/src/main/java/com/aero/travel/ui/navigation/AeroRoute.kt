package com.aero.travel.ui.navigation

import com.aero.travel.domain.auth.AuthSession

/**
 * Planned top-level tabs for the 5-tab AERO Travel OS workspace.
 */
enum class AeroWorkspaceTab(val routeKey: String, val label: String) {
    TRIPS("trips", "Trips"),
    PLAN("plan", "Plan"),
    MAP("map", "Map"),
    LIVE("live", "Live"),
    VAULT("vault", "Vault")
}

/**
 * Typed app navigation routes covering onboarding/auth, Add Trip flows, Trips deck, Plan detail, and Profile.
 */
sealed interface AeroRoute {
    data object Login : AeroRoute
    data object AuthHandoff : AeroRoute
    data class EmptyTrips(val session: AuthSession) : AeroRoute
    data class TripsDeck(val session: AuthSession) : AeroRoute
    data class AddTripByoAi(val session: AuthSession) : AeroRoute
    data class TripDetail(
        val session: AuthSession,
        val tripId: String,
        val workspaceTab: AeroWorkspaceTab = AeroWorkspaceTab.PLAN
    ) : AeroRoute
    data class Profile(val session: AuthSession) : AeroRoute
    data class KyotoDemoPreview(val returnToProfileSession: AuthSession? = null) : AeroRoute
}
