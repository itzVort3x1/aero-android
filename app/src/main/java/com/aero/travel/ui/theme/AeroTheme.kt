package com.aero.travel.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

private fun AeroPalette.toMaterialColorScheme() = if (isDark) {
    darkColorScheme(
        primary = accent,
        onPrimary = ctaText,
        secondary = accentSecondary,
        onSecondary = ctaText,
        background = background,
        onBackground = primaryText,
        surface = surface,
        onSurface = primaryText,
        surfaceVariant = cardSolid,
        onSurfaceVariant = mutedText,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = cardSolid,
        surfaceContainerHigh = cardSolid,
        surfaceContainerHighest = cardSolid,
        outline = border,
        error = error,
        onError = ctaText
    )
} else {
    lightColorScheme(
        primary = accent,
        onPrimary = ctaText,
        secondary = accentSecondary,
        onSecondary = ctaText,
        background = background,
        onBackground = primaryText,
        surface = surface,
        onSurface = primaryText,
        surfaceVariant = cardSolid,
        onSurfaceVariant = mutedText,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = cardSolid,
        surfaceContainerHigh = cardSolid,
        surfaceContainerHighest = cardSolid,
        outline = border,
        error = error,
        onError = ctaText
    )
}

/**
 * Central access point for AERO // Travel OS design tokens (colors, spacing, shapes).
 */
object AeroTheme {
    val colors: AeroPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalAeroPalette.current

    val spacing: AeroSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalAeroSpacing.current

    val shapes: AeroShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalAeroShapes.current
}

@Composable
fun AeroTheme(
    themeMode: AeroThemeMode = AeroThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AeroThemeMode.SYSTEM -> isSystemInDarkTheme()
        AeroThemeMode.DARK -> true
        AeroThemeMode.LIGHT -> false
    }
    val palette = if (isDark) MidnightHorizonPalette else SolarAlabasterPalette

    CompositionLocalProvider(
        LocalAeroPalette provides palette,
        LocalAeroSpacing provides DefaultAeroSpacing,
        LocalAeroShapes provides DefaultAeroShapes
    ) {
        MaterialTheme(
            colorScheme = palette.toMaterialColorScheme(),
            typography = AeroTypography,
            content = content
        )
    }
}
