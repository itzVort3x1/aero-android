package com.aero.travel.ui.components

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.aero.travel.ui.theme.AeroTheme

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Standard top status bar featuring connectivity/mode pill and >= 48dp Light/Dark switcher.
 */
@Composable
fun AeroStatusTopBar(
    statusLabel: String,
    statusColor: Color,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
    themeToggleTestTag: String = "theme_toggle_button"
) {
    val palette = AeroTheme.colors
    val nextThemeLabel = if (palette.isDark) "Switch to Light Mode" else "Switch to Dark Mode"

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        AeroStatusPill(
            label = statusLabel,
            indicatorColor = statusColor
        )

        AeroIconPillButton(
            icon = if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
            contentDescription = nextThemeLabel,
            onClick = onToggleTheme,
            modifier = Modifier.testTag(themeToggleTestTag)
        )
    }
}

/**
 * Edge-to-edge screen container providing AERO backdrop, safe insets, responsive scroll, and docked bottom slot.
 */
@Composable
fun AeroScreenShell(
    modifier: Modifier = Modifier,
    showTopographicBackdrop: Boolean = true,
    bottomBar: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = AeroTheme.colors
    val spacing = AeroTheme.spacing

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        if (showTopographicBackdrop) {
            TopographicContourBackdrop()
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val minViewportHeight = maxHeight

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minViewportHeight)
                    .padding(
                        horizontal = spacing.screenHorizontal,
                        vertical = spacing.screenVertical
                    ),
                verticalArrangement = if (bottomBar != null) Arrangement.SpaceBetween else Arrangement.Top
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                    content = content
                )

                if (bottomBar != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = spacing.xl, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        content = bottomBar
                    )
                }
            }
        }
    }
}
