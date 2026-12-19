package com.aero.travel.ui.trips

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.ui.components.AeroFeedbackBanner
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme
import java.time.LocalDate

internal fun openIsoDatePicker(
    context: Context,
    initialIso: String,
    onDateSelected: (String) -> Unit
) {
    val parsed = runCatching { LocalDate.parse(initialIso) }.getOrElse { LocalDate.now().plusDays(7) }
    DatePickerDialog(
        context,
        { _, year, monthZeroIndexed, dayOfMonth ->
            onDateSelected(LocalDate.of(year, monthZeroIndexed + 1, dayOfMonth).toString())
        },
        parsed.year,
        parsed.monthValue - 1,
        parsed.dayOfMonth
    ).show()
}

/**
 * Reusable modal sheet for creating a Blank Trip directly via POST /api/trips.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBlankTripSheet(
    title: String,
    destination: String,
    startDate: String,
    endDate: String,
    isSubmitting: Boolean,
    errorMessage: String?,
    onTitleChange: (String) -> Unit,
    onDestinationChange: (String) -> Unit,
    onStartDateChange: (String) -> Unit,
    onEndDateChange: (String) -> Unit,
    onDismissError: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = AeroTheme.colors
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = palette.cardSolid,
        contentColor = palette.primaryText,
        modifier = Modifier.testTag("create_blank_trip_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "NEW EXPEDITION • BLANK TRIP",
                style = AeroTextStyles.telemetryMono,
                color = palette.accent
            )
            Text(
                text = "Create Blank Trip",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                color = palette.primaryText
            )

            if (errorMessage != null) {
                AeroFeedbackBanner(
                    message = errorMessage,
                    isError = true,
                    onDismiss = onDismissError,
                    modifier = Modifier.testTag("blank_trip_error_banner")
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                label = { Text("Trip Title") },
                placeholder = { Text("e.g. Summer in Kyoto") },
                singleLine = true,
                enabled = !isSubmitting,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedLabelColor = palette.accent,
                    unfocusedLabelColor = palette.mutedText,
                    focusedTextColor = palette.primaryText,
                    unfocusedTextColor = palette.primaryText
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("blank_trip_title_input")
            )

            OutlinedTextField(
                value = destination,
                onValueChange = onDestinationChange,
                label = { Text("Destination City / Region") },
                placeholder = { Text("e.g. Kyoto, Japan") },
                singleLine = true,
                enabled = !isSubmitting,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedLabelColor = palette.accent,
                    unfocusedLabelColor = palette.mutedText,
                    focusedTextColor = palette.primaryText,
                    unfocusedTextColor = palette.primaryText
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("blank_trip_destination_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DatePickerFieldButton(
                    label = "START DATE",
                    value = startDate,
                    enabled = !isSubmitting,
                    onClick = { openIsoDatePicker(context, startDate, onStartDateChange) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("blank_trip_start_date_button")
                )
                DatePickerFieldButton(
                    label = "END DATE",
                    value = endDate,
                    enabled = !isSubmitting,
                    onClick = { openIsoDatePicker(context, endDate, onEndDateChange) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("blank_trip_end_date_button")
                )
            }

            AeroGradientButton(
                onClick = onSubmit,
                isLoading = isSubmitting,
                loadingLabel = "Creating trip...",
                modifier = Modifier.testTag("submit_blank_trip_button")
            ) {
                Text(
                    text = "Create Trip & Open Plan →",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = palette.ctaText
                )
            }

            AeroSecondaryButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                modifier = Modifier.testTag("cancel_blank_trip_button")
            ) {
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = palette.primaryText
                )
            }
        }
    }
}

@Composable
internal fun DatePickerFieldButton(
    label: String,
    value: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget),
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                color = palette.mutedText
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryText
            )
        }
    }
}
