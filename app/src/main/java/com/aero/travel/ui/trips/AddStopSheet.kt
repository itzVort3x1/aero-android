package com.aero.travel.ui.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.AddStopInput
import com.aero.travel.domain.trips.GroupPoll
import com.aero.travel.domain.trips.PollOption
import com.aero.travel.domain.trips.TransitStopMeta
import com.aero.travel.domain.trips.TripAirportLookup
import com.aero.travel.domain.trips.TripDay
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroModalSheetScaffold
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroSelectableChip
import com.aero.travel.ui.components.accentColor
import com.aero.travel.ui.components.aeroOutlinedTextFieldColors
import com.aero.travel.ui.components.visualSpec
import com.aero.travel.ui.theme.AeroTheme

/**
 * Pure validation & domain-input construction for [AddStopSheet] supporting both standard stops
 * and Group Polls across all stop categories (Activity, Food, Hotel, Transit).
 */
internal fun validateAndBuildAddStopInput(
    dayLabel: String,
    selectedType: TripStopType,
    enableGroupPoll: Boolean,
    title: String,
    notes: String,
    timeHhMm: String,
    confirmation: String,
    transitOriginCode: String,
    transitDestCode: String,
    transitCarrier: String,
    pollQuestion: String,
    optionALabel: String,
    optionBLabel: String,
    optionCLabel: String
): Result<AddStopInput> {
    val transitMeta = if (selectedType == TripStopType.TRANSIT) {
        TransitStopMeta(
            badgeLabel = "RAIL PASS",
            originCode = transitOriginCode.ifBlank { "DEP" },
            originLabel = "Origin",
            destinationCode = transitDestCode.ifBlank { "ARR" },
            destinationLabel = "Arrival",
            carrierLine = transitCarrier.ifBlank { "TRANSIT" },
            seatInfo = notes.trim().ifBlank { "Offline QR Ready" },
            offlineQrReady = true
        )
    } else {
        null
    }

    if (enableGroupPoll) {
        val cleanQuestion = pollQuestion.trim()
        val optA = optionALabel.trim()
        val optB = optionBLabel.trim()
        val optC = optionCLabel.trim()
        return when {
            cleanQuestion.isEmpty() -> Result.failure(IllegalArgumentException("Enter a poll question."))
            optA.isEmpty() || optB.isEmpty() ->
                Result.failure(IllegalArgumentException("Enter at least Option A and Option B."))
            else -> {
                val options = buildList {
                    add(PollOption("A", optA, baseVotes = 0))
                    add(PollOption("B", optB, baseVotes = 0))
                    if (optC.isNotEmpty()) add(PollOption("C", optC, baseVotes = 0))
                }
                Result.success(
                    AddStopInput(
                        stopType = selectedType,
                        title = cleanQuestion,
                        notes = notes.trim().ifBlank { null },
                        timeHhMm = timeHhMm,
                        confirmationCode = confirmation,
                        groupPoll = GroupPoll(question = cleanQuestion, options = options, selectedOptionId = "A"),
                        transitMeta = transitMeta,
                        districtLabel = dayLabel.uppercase()
                    )
                )
            }
        }
    }

    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) {
        return Result.failure(IllegalArgumentException("Enter a stop name."))
    }

    return Result.success(
        AddStopInput(
            stopType = selectedType,
            title = cleanTitle,
            notes = notes,
            timeHhMm = timeHhMm,
            confirmationCode = confirmation,
            transitMeta = transitMeta,
            districtLabel = dayLabel.uppercase()
        )
    )
}

/**
 * Scrollable sheet for adding any itinerary stop category, with a universal Group Poll toggle
 * that works across Activity, Food, Hotel, and Transit stops.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddStopSheet(
    tripDestination: String,
    day: TripDay,
    initialPollMode: Boolean = false,
    initialCategory: TripStopType = TripStopType.ACTIVITY,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (AddStopInput) -> Unit
) {
    val palette = AeroTheme.colors
    val fieldColors = aeroOutlinedTextFieldColors()
    var selectedType by remember(initialCategory) { mutableStateOf(initialCategory) }
    var enableGroupPoll by remember(initialPollMode) { mutableStateOf(initialPollMode) }
    val categorySpec = selectedType.visualSpec()
    val categoryAccent = selectedType.accentColor()

    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var timeHhMm by remember(initialCategory) { mutableStateOf(categorySpec.defaultTimeHhMm) }
    var timeEditedByUser by remember { mutableStateOf(false) }
    var confirmation by remember { mutableStateOf("") }
    var transitOriginCode by remember { mutableStateOf(TripAirportLookup.codeFor(tripDestination)) }
    var transitDestCode by remember { mutableStateOf("KYT") }
    var transitCarrier by remember { mutableStateOf("EXPRESS • 45M") }

    var pollQuestion by remember { mutableStateOf("") }
    var optionALabel by remember { mutableStateOf("") }
    var optionBLabel by remember { mutableStateOf("") }
    var optionCLabel by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AeroModalSheetScaffold(
        eyebrow = if (enableGroupPoll) {
            "DAY ${day.dayNumber} • ${categorySpec.pollEyebrowTag}"
        } else {
            "DAY ${day.dayNumber} • ${day.tripDate}"
        },
        eyebrowColor = if (enableGroupPoll) categoryAccent else palette.accent,
        title = if (enableGroupPoll) "Create ${categorySpec.pollNoun} Poll" else "Add Stop",
        isDismissLocked = isSubmitting,
        onDismiss = onDismiss,
        sheetTestTag = "add_stop_sheet",
        errorMessage = localError,
        onDismissError = { localError = null }
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TripStopType.entries.forEach { type ->
                AeroSelectableChip(
                    label = type.displayLabel,
                    isSelected = selectedType == type,
                    onClick = {
                        selectedType = type
                        if (!timeEditedByUser) {
                            timeHhMm = type.visualSpec().defaultTimeHhMm
                        }
                        localError = null
                    },
                    modifier = Modifier.testTag("stop_type_${type.code}")
                )
            }
        }

        AeroGlassCard(shape = AeroTheme.shapes.card) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Group Poll",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = palette.primaryText
                    )
                    Text(
                        text = "Let trip members vote on ${categorySpec.pollNoun.lowercase()} options",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText
                    )
                }
                Switch(
                    checked = enableGroupPoll,
                    onCheckedChange = { enableGroupPoll = it; localError = null },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.ctaText,
                        checkedTrackColor = categoryAccent
                    ),
                    modifier = Modifier.testTag("toggle_group_poll_switch")
                )
            }
        }

        if (enableGroupPoll) {
            OutlinedTextField(
                value = pollQuestion,
                onValueChange = { pollQuestion = it; localError = null },
                label = { Text("${categorySpec.pollNoun} Poll Question") },
                placeholder = { Text(categorySpec.pollQuestionPlaceholder) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("group_poll_question_input")
            )
            OutlinedTextField(
                value = optionALabel,
                onValueChange = { optionALabel = it; localError = null },
                label = { Text("Option A") },
                placeholder = { Text(categorySpec.pollOptionAPlaceholder) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("group_poll_option_a_input")
            )
            OutlinedTextField(
                value = optionBLabel,
                onValueChange = { optionBLabel = it; localError = null },
                label = { Text("Option B") },
                placeholder = { Text(categorySpec.pollOptionBPlaceholder) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("group_poll_option_b_input")
            )
            OutlinedTextField(
                value = optionCLabel,
                onValueChange = { optionCLabel = it },
                label = { Text("Option C (Optional)") },
                placeholder = { Text(categorySpec.pollOptionCPlaceholder) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("group_poll_option_c_input")
            )
        } else {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; localError = null },
                label = { Text("Stop Name") },
                placeholder = { Text(categorySpec.stopTitlePlaceholder) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_stop_title_input")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = timeHhMm,
                onValueChange = { timeHhMm = it; timeEditedByUser = true },
                label = { Text("Time (HH:mm)") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = confirmation,
                onValueChange = { confirmation = it },
                label = { Text("Confirmation #") },
                placeholder = { Text("JR-9482") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.weight(1f)
            )
        }

        if (selectedType == TripStopType.TRANSIT) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = transitOriginCode,
                    onValueChange = { transitOriginCode = it.uppercase().take(4) },
                    label = { Text("From Code") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = transitDestCode,
                    onValueChange = { transitDestCode = it.uppercase().take(4) },
                    label = { Text("To Code") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = transitCarrier,
                onValueChange = { transitCarrier = it },
                label = { Text("Carrier / Duration") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes / Seat / Entrance Tip") },
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_stop_notes_input")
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
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primaryText
                )
            }

            AeroGradientButton(
                onClick = {
                    validateAndBuildAddStopInput(
                        dayLabel = day.label,
                        selectedType = selectedType,
                        enableGroupPoll = enableGroupPoll,
                        title = title,
                        notes = notes,
                        timeHhMm = timeHhMm,
                        confirmation = confirmation,
                        transitOriginCode = transitOriginCode,
                        transitDestCode = transitDestCode,
                        transitCarrier = transitCarrier,
                        pollQuestion = pollQuestion,
                        optionALabel = optionALabel,
                        optionBLabel = optionBLabel,
                        optionCLabel = optionCLabel
                    ).fold(
                        onSuccess = onSubmit,
                        onFailure = { localError = it.message }
                    )
                },
                isLoading = isSubmitting,
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("submit_add_stop_button")
            ) {
                Text(
                    text = if (enableGroupPoll) "Launch ${categorySpec.pollNoun} Poll" else "Save Stop",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ctaText
                )
            }
        }
    }
}
