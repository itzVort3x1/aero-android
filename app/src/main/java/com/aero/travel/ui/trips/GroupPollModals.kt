package com.aero.travel.ui.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.components.aeroOutlinedTextFieldColors
import com.aero.travel.ui.components.visualSpec
import com.aero.travel.ui.theme.AeroTheme

/**
 * Dialog for appending an additional option to any category's active Group Poll.
 */
@Composable
fun AddPollOptionDialog(
    stopType: TripStopType,
    pollQuestion: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var optionText by remember { mutableStateOf("") }
    val palette = AeroTheme.colors
    val spec = stopType.visualSpec()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSolid,
        titleContentColor = palette.primaryText,
        textContentColor = palette.mutedText,
        title = { Text("Add ${spec.pollNoun} Option") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(pollQuestion, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = optionText,
                    onValueChange = { optionText = it },
                    label = { Text("${spec.pollNoun} Choice") },
                    singleLine = true,
                    colors = aeroOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_poll_option_dialog_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (optionText.isNotBlank()) onConfirm(optionText.trim())
                },
                modifier = Modifier.testTag("confirm_add_poll_option_button")
            ) {
                Text("Add Option", color = palette.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.mutedText)
            }
        }
    )
}
