package com.aero.travel.ui.components

import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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

/**
 * Edge-to-edge workspace container whose primary content scrolls full-height underneath
 * floating thumb-zone glass capsules (day switcher / Add Stop bar and 5-tab navigation dock).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AeroPinnedWorkspaceShell(
    modifier: Modifier = Modifier,
    showTopographicBackdrop: Boolean = true,
    pinnedBottomBar: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = AeroTheme.colors
    val spacing = AeroTheme.spacing
    val density = LocalDensity.current
    var floatingDockHeightPx by remember { mutableIntStateOf(0) }
    val dockClearance = with(density) { floatingDockHeightPx.toDp() }
    val defaultBringIntoView = LocalBringIntoViewSpec.current
    val floatingBringIntoViewSpec = remember(floatingDockHeightPx, defaultBringIntoView) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(
                offset: Float,
                size: Float,
                containerSize: Float
            ): Float {
                val safeContainerSize = (containerSize - floatingDockHeightPx.toFloat())
                    .coerceAtLeast(size)
                return defaultBringIntoView.calculateScrollDistance(
                    offset = offset,
                    size = size,
                    containerSize = safeContainerSize
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        if (showTopographicBackdrop) {
            TopographicContourBackdrop()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            CompositionLocalProvider(LocalBringIntoViewSpec provides floatingBringIntoViewSpec) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("workspace_scroll_container")
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = spacing.screenHorizontal,
                            end = spacing.screenHorizontal,
                            top = spacing.md,
                            bottom = spacing.md + dockClearance
                        ),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                    content = content
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { floatingDockHeightPx = it.height }
                    .padding(
                        start = spacing.screenHorizontal,
                        end = spacing.screenHorizontal,
                        bottom = 6.dp
                    )
                    .testTag("workspace_bottom_dock"),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = pinnedBottomBar
            )
        }
    }
}
