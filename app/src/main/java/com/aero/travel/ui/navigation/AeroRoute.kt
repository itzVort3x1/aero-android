package com.aero.travel.ui.navigation

import com.aero.travel.domain.auth.AuthSession

/**
 * Planned top-level tabs for the 5-tab AERO Travel OS workspace (Phase 2).
 */
enum class AeroWorkspaceTab(val routeKey: String, val label: String) {
    TRIPS("trips", "Trips"),
    PLAN("plan", "Plan"),
    MAP("map", "Map"),
    LIVE("live", "Live"),
    VAULT("vault", "Vault")
}

/**
 * Typed app routes separating onboarding/auth from Profile and future workspace destinations.
 */
sealed interface AeroRoute {
    data object Login : AeroRoute
    data object AuthHandoff : AeroRoute
    data class Profile(val session: AuthSession) : AeroRoute
    data class KyotoDemoPreview(val returnToProfileSession: AuthSession? = null) : AeroRoute
}
