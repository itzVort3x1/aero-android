package com.aero.travel.ui.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.aero.travel.domain.trips.GroupPoll
import com.aero.travel.domain.trips.PollOption
import com.aero.travel.domain.trips.TripStop
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroModalSheetScaffold
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.accentColor
import com.aero.travel.ui.components.aeroOutlinedTextFieldColors
import com.aero.travel.ui.components.visualSpec
import com.aero.travel.ui.theme.AeroTheme

/**
 * Converts any existing non-poll stop (Activity, Food, Hotel, Transit) into an interactive Group Poll.
 */
@Composable
fun StartGroupPollSheet(
    stop: TripStop,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onLaunchPoll: (GroupPoll) -> Unit
) {
    val palette = AeroTheme.colors
    val fieldColors = aeroOutlinedTextFieldColors()
    val spec = stop.stopType.visualSpec()
    val accent = stop.stopType.accentColor()
    var question by remember(stop.id) { mutableStateOf("${spec.pollNoun} Vote: ${stop.title} or Alternative?") }
    var optionA by remember(stop.id) { mutableStateOf(stop.title) }
    var optionB by remember(stop.id) { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AeroModalSheetScaffold(
        eyebrow = spec.pollEyebrowTag,
        eyebrowColor = accent,
        title = "Vote With Travel Group",
        isDismissLocked = isSubmitting,
        onDismiss = onDismiss,
        sheetTestTag = "start_group_poll_sheet",
        errorMessage = errorMsg,
        onDismissError = { errorMsg = null }
    ) {
        OutlinedTextField(
            value = question,
            onValueChange = { question = it; errorMsg = null },
            label = { Text("Poll Question") },
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = optionA,
            onValueChange = { optionA = it; errorMsg = null },
            label = { Text("Option A") },
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = optionB,
            onValueChange = { optionB = it; errorMsg = null },
            label = { Text("Option B") },
            placeholder = { Text(spec.pollOptionBPlaceholder) },
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("convert_poll_option_b_input")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AeroSecondaryButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel", color = palette.primaryText)
            }
            AeroGradientButton(
                onClick = {
                    val q = question.trim()
                    val a = optionA.trim()
                    val b = optionB.trim()
                    if (q.isEmpty() || a.isEmpty() || b.isEmpty()) {
                        errorMsg = "Fill out the question, Option A, and Option B."
                    } else {
                        onLaunchPoll(
                            GroupPoll(
                                question = q,
                                options = listOf(
                                    PollOption("A", a, baseVotes = 0),
                                    PollOption("B", b, baseVotes = 0)
                                ),
                                selectedOptionId = "A"
                            )
                        )
                    }
                },
                isLoading = isSubmitting,
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("launch_converted_poll_button")
            ) {
                Text("Create Poll", color = palette.ctaText, fontWeight = FontWeight.Bold)
            }
        }
    }
}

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
