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
import com.aero.travel.domain.trips.FoodPoll
import com.aero.travel.domain.trips.FoodPollOption
import com.aero.travel.domain.trips.TransitStopMeta
import com.aero.travel.domain.trips.TripAirportLookup
import com.aero.travel.domain.trips.TripDay
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroModalSheetScaffold
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroSelectableChip
import com.aero.travel.ui.components.aeroOutlinedTextFieldColors
import com.aero.travel.ui.theme.AeroTheme

/**
 * Pure validation & domain-input construction for [AddStopSheet] so form rules are unit-testable.
 */
internal fun validateAndBuildAddStopInput(
    dayLabel: String,
    selectedType: TripStopType,
    createFoodPoll: Boolean,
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
    if (createFoodPoll && selectedType == TripStopType.FOOD) {
        val cleanQuestion = pollQuestion.trim()
        val optA = optionALabel.trim()
        val optB = optionBLabel.trim()
        val optC = optionCLabel.trim()
        return when {
            cleanQuestion.isEmpty() -> Result.failure(IllegalArgumentException("Enter a food poll question."))
            optA.isEmpty() || optB.isEmpty() ->
                Result.failure(IllegalArgumentException("Enter at least Option A and Option B."))
            else -> {
                val options = buildList {
                    add(FoodPollOption("A", optA, baseVotes = 0))
                    add(FoodPollOption("B", optB, baseVotes = 0))
                    if (optC.isNotEmpty()) add(FoodPollOption("C", optC, baseVotes = 0))
                }
                Result.success(
                    AddStopInput(
                        stopType = TripStopType.FOOD,
                        title = cleanQuestion,
                        notes = notes.trim().ifBlank { null },
                        timeHhMm = timeHhMm,
                        confirmationCode = confirmation,
                        foodPoll = FoodPoll(question = cleanQuestion, options = options, selectedOptionId = "A"),
                        districtLabel = "GROUP POLL"
                    )
                )
            }
        }
    }

    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) {
        return Result.failure(IllegalArgumentException("Enter a stop name."))
    }

    val transit = if (selectedType == TripStopType.TRANSIT) {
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

    return Result.success(
        AddStopInput(
            stopType = selectedType,
            title = cleanTitle,
            notes = notes,
            timeHhMm = timeHhMm,
            confirmationCode = confirmation,
            transitMeta = transit,
            districtLabel = dayLabel.uppercase()
        )
    )
}

/**
 * Scrollable sheet for adding an itinerary stop OR launching a Group Food Poll on a selected day.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddStopSheet(
    tripDestination: String,
    day: TripDay,
    initialFoodPollMode: Boolean = false,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (AddStopInput) -> Unit
) {
    val palette = AeroTheme.colors
    val fieldColors = aeroOutlinedTextFieldColors()
    var selectedType by remember(initialFoodPollMode) {
        mutableStateOf(if (initialFoodPollMode) TripStopType.FOOD else TripStopType.ACTIVITY)
    }
    var createFoodPoll by remember(initialFoodPollMode) { mutableStateOf(initialFoodPollMode) }
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var timeHhMm by remember { mutableStateOf(if (initialFoodPollMode) "12:30" else "09:30") }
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
        eyebrow = "DAY ${day.dayNumber} • ${day.tripDate}",
        title = if (createFoodPoll && selectedType == TripStopType.FOOD) "Add Food Poll" else "Add Stop",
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
                    isSelected = selectedType == type && !createFoodPoll,
                    onClick = {
                        selectedType = type
                        if (type != TripStopType.FOOD) createFoodPoll = false
                        localError = null
                    },
                    modifier = Modifier.testTag("stop_type_${type.code}")
                )
            }
            AeroSelectableChip(
                label = "FOOD POLL",
                isSelected = createFoodPoll,
                onClick = {
                    selectedType = TripStopType.FOOD
                    createFoodPoll = true
                    timeHhMm = "12:30"
                    localError = null
                },
                modifier = Modifier.testTag("stop_type_FOOD_POLL")
            )
        }

        if (selectedType == TripStopType.FOOD) {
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
                            text = "Group Food Poll",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = palette.primaryText
                        )
                        Text(
                            text = "Let trip members vote on A vs B restaurants",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText
                        )
                    }
                    Switch(
                        checked = createFoodPoll,
                        onCheckedChange = { createFoodPoll = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.ctaText,
                            checkedTrackColor = palette.warning
                        ),
                        modifier = Modifier.testTag("toggle_food_poll_switch")
                    )
                }
            }
        }

        if (createFoodPoll && selectedType == TripStopType.FOOD) {
            OutlinedTextField(
                value = pollQuestion,
                onValueChange = { pollQuestion = it; localError = null },
                label = { Text("Food Poll Question") },
                placeholder = { Text("Lunch Consensus: Soba or Kaiseki?") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("food_poll_question_input")
            )
            OutlinedTextField(
                value = optionALabel,
                onValueChange = { optionALabel = it; localError = null },
                label = { Text("Option A") },
                placeholder = { Text("Yoshimura River Soba") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("food_poll_option_a_input")
            )
            OutlinedTextField(
                value = optionBLabel,
                onValueChange = { optionBLabel = it; localError = null },
                label = { Text("Option B") },
                placeholder = { Text("Shoraian Tofu Kaiseki") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("food_poll_option_b_input")
            )
            OutlinedTextField(
                value = optionCLabel,
                onValueChange = { optionCLabel = it },
                label = { Text("Option C (Optional)") },
                placeholder = { Text("Nishiki Market Bowls") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("food_poll_option_c_input")
            )
        } else {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; localError = null },
                label = { Text("Stop Name") },
                placeholder = { Text("e.g., Sagano Bamboo Sanctuary") },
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
                onValueChange = { timeHhMm = it },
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
                        createFoodPoll = createFoodPoll,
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
                    text = if (createFoodPoll && selectedType == TripStopType.FOOD) "Launch Food Poll" else "Save Stop",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ctaText
                )
            }
        }
    }
}
