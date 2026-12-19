package com.aero.travel.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
