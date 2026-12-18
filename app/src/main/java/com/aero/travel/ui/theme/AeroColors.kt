package com.aero.travel.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AeroThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

/**
 * Audited light/dark color tokens for AERO // Travel OS (Midnight Horizon & Solar Alabaster).
 */
@Immutable
data class AeroPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val cardSurface: Color,
    val cardSolid: Color,
    val border: Color,
    val primaryText: Color,
    val mutedText: Color,
    val accent: Color,
    val accentSecondary: Color,
    val ctaText: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val glow: Color,
    val heroGradientStops: List<Color>,
    val mapBackground: Color,
    val ticketDivider: Color
)

val MidnightHorizonPalette = AeroPalette(
    isDark = true,
    background = Color(0xFF060A12),       // OLED Obsidian
    surface = Color(0xFF0B1220),
    cardSurface = Color(0xE610192B),      // rgba(16, 25, 43, 0.90)
    cardSolid = Color(0xFF10192B),
    border = Color(0x3894A3B8),           // rgba(148, 163, 184, 0.22)
    primaryText = Color(0xFFE8EEF5),      // Soft Off-White
    mutedText = Color(0xFF9DB0C9),        // 7.9:1 AAA
    accent = Color(0xFF38BDF8),           // Aurora Sky
    accentSecondary = Color(0xFF2DD4BF),  // Seafoam Horizon Teal
    ctaText = Color(0xFF041524),          // 8.6:1+ AAA on Sky/Teal
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    error = Color(0xFFFDA4AF),
    glow = Color(0x2E38BDF8),             // rgba(56, 189, 248, 0.18)
    heroGradientStops = listOf(
        Color(0xFF0B1F3A),
        Color(0xFF0B3954),
        Color(0xFF0D4B4B)
    ),
    mapBackground = Color(0xFF09101D),
    ticketDivider = Color(0x4794A3B8)
)

val SolarAlabasterPalette = AeroPalette(
    isDark = false,
    background = Color(0xFFF6F4EF),       // Sunlit Travertine
    surface = Color(0xFFFFFFFF),
    cardSurface = Color(0xF0FFFFFF),      // rgba(255, 255, 255, 0.94)
    cardSolid = Color(0xFFFFFFFF),
    border = Color(0x240F172A),           // rgba(15, 23, 42, 0.14)
    primaryText = Color(0xFF0F172A),      // Deep Slate
    mutedText = Color(0xFF475569),        // 7.6:1 AAA
    accent = Color(0xFF0369A1),           // Deep Ocean Azure
    accentSecondary = Color(0xFF0F766E),  // Aegean Teal
    ctaText = Color(0xFFFFFFFF),          // 5.5:1+ AA on Ocean/Teal
    success = Color(0xFF047857),
    warning = Color(0xFFB45309),
    error = Color(0xFFB91C1C),
    glow = Color(0x1F0369A1),             // rgba(3, 105, 161, 0.12)
    heroGradientStops = listOf(
        Color(0xFF0369A1),
        Color(0xFF0284C7),
        Color(0xFF0F766E)
    ),
    mapBackground = Color(0xFFEAE5DA),
    ticketDivider = Color(0x2E0F172A)
)

val LocalAeroPalette = staticCompositionLocalOf { MidnightHorizonPalette }
