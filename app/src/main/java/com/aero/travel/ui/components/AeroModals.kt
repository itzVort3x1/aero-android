package com.aero.travel.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * Shared AERO palette colors for OutlinedTextField across forms and modal sheets.
 */
@Composable
fun aeroOutlinedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AeroTheme.colors.accent,
    unfocusedBorderColor = AeroTheme.colors.border,
    focusedLabelColor = AeroTheme.colors.accent,
    unfocusedLabelColor = AeroTheme.colors.mutedText,
    focusedTextColor = AeroTheme.colors.primaryText,
    unfocusedTextColor = AeroTheme.colors.primaryText
)

/**
 * Reusable scrollable modal bottom sheet container with consistent AERO eyebrow, heading,
 * optional dismissible error banner, and inset padding.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AeroModalSheetScaffold(
    eyebrow: String,
    title: String,
    isDismissLocked: Boolean,
    onDismiss: () -> Unit,
    sheetTestTag: String,
    modifier: Modifier = Modifier,
    eyebrowColor: Color = AeroTheme.colors.accent,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
    errorBannerTestTag: String? = null,
    headerContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = AeroTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { if (!isDismissLocked) onDismiss() },
        sheetState = sheetState,
        containerColor = palette.cardSolid,
        contentColor = palette.primaryText,
        modifier = modifier.testTag(sheetTestTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (headerContent != null) {
                headerContent()
            } else {
                Text(
                    text = eyebrow,
                    style = AeroTextStyles.telemetryMono,
                    color = eyebrowColor
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                    color = palette.primaryText
                )
            }

            if (errorMessage != null) {
                AeroFeedbackBanner(
                    message = errorMessage,
                    isError = true,
                    onDismiss = onDismissError,
                    modifier = if (errorBannerTestTag != null) Modifier.testTag(errorBannerTestTag) else Modifier
                )
            }

            content()
        }
    }
}

/**
 * Declarative item descriptor for [AeroActionPopoverMenu].
 */
@Immutable
data class AeroActionMenuItem(
    val label: String,
    val testTag: String,
    val onClick: () -> Unit,
    val icon: ImageVector? = null,
    val isHighlighted: Boolean = false,
    val isDestructive: Boolean = false
)

/**
 * Theme-aware rounded popover action menu styled after AERO's Stop Detail (`⋯`) overflow card:
 * bordered solid theme surface, highlighted primary action pill, >= 44dp rows, and semantic error ink.
 */
@Composable
fun AeroActionPopoverMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<AeroActionMenuItem>,
    modifier: Modifier = Modifier,
    verticalOffset: Dp = 50.dp
) {
    if (!expanded) return
    val palette = AeroTheme.colors
    val offsetYPx = with(LocalDensity.current) { verticalOffset.roundToPx() }

    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, offsetYPx),
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            modifier = modifier
                .widthIn(min = 196.dp, max = 240.dp)
                .testTag("aero_action_popover_menu"),
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items.forEach { item ->
                    val contentColor = when {
                        item.isDestructive -> palette.error
                        item.isHighlighted -> palette.accent
                        else -> palette.primaryText
                    }
                    val containerColor = if (item.isHighlighted) palette.glow else Color.Transparent
                    val weight = if (item.isHighlighted || item.isDestructive) {
                        FontWeight.Bold
                    } else {
                        FontWeight.SemiBold
                    }

                    Surface(
                        onClick = {
                            onDismissRequest()
                            item.onClick()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = containerColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag(item.testTag)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (item.icon != null) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.sp,
                                    fontWeight = weight
                                ),
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
