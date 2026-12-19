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
import androidx.compose.ui.graphics.Color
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
import com.aero.travel.ui.components.TripStopCategoryVisualSpec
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
        val poll = buildValidatedGroupPoll(
            question = pollQuestion,
            optionALabel = optionALabel,
            optionBLabel = optionBLabel,
            optionCLabel = optionCLabel
        ).getOrElse { return Result.failure(it) }

        return Result.success(
            AddStopInput(
                stopType = selectedType,
                title = poll.question,
                notes = notes.trim().ifBlank { null },
                timeHhMm = timeHhMm,
                confirmationCode = confirmation,
                groupPoll = poll,
                transitMeta = transitMeta,
                districtLabel = dayLabel.uppercase()
            )
        )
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

private fun buildValidatedGroupPoll(
    question: String,
    optionALabel: String,
    optionBLabel: String,
    optionCLabel: String
): Result<GroupPoll> {
    val cleanQuestion = question.trim()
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
            Result.success(GroupPoll(question = cleanQuestion, options = options, selectedOptionId = "A"))
        }
    }
}

/**
 * Scrollable sheet for adding any itinerary stop category, with a universal Group Poll toggle
 * that works across Activity, Food, Hotel, and Transit stops.
 */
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
        eyebrowColor = if (enableGroupPoll) categoryAccent else AeroTheme.colors.accent,
        title = if (enableGroupPoll) "Create ${categorySpec.pollNoun} Poll" else "Add Stop",
        isDismissLocked = isSubmitting,
        onDismiss = onDismiss,
        sheetTestTag = "add_stop_sheet",
        errorMessage = localError,
        onDismissError = { localError = null }
    ) {
        StopCategorySelectorRow(
            selectedType = selectedType,
            onSelectType = { type ->
                selectedType = type
                if (!timeEditedByUser) timeHhMm = type.visualSpec().defaultTimeHhMm
                localError = null
            }
        )

        GroupPollToggleCard(
            categorySpec = categorySpec,
            accentColor = categoryAccent,
            checked = enableGroupPoll,
            onCheckedChange = { enableGroupPoll = it; localError = null }
        )

        if (enableGroupPoll) {
            GroupPollFieldsSection(
                categorySpec = categorySpec,
                question = pollQuestion,
                optionA = optionALabel,
                optionB = optionBLabel,
                optionC = optionCLabel,
                onQuestionChange = { pollQuestion = it; localError = null },
                onOptionAChange = { optionALabel = it; localError = null },
                onOptionBChange = { optionBLabel = it; localError = null },
                onOptionCChange = { optionCLabel = it }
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
            TransitMetadataFields(
                originCode = transitOriginCode,
                destCode = transitDestCode,
                carrier = transitCarrier,
                onOriginChange = { transitOriginCode = it.uppercase().take(4) },
                onDestChange = { transitDestCode = it.uppercase().take(4) },
                onCarrierChange = { transitCarrier = it }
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

        AddStopSheetActions(
            primaryLabel = if (enableGroupPoll) "Launch ${categorySpec.pollNoun} Poll" else "Save Stop",
            isSubmitting = isSubmitting,
            onDismiss = onDismiss,
            onSubmit = {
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
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StopCategorySelectorRow(
    selectedType: TripStopType,
    onSelectType: (TripStopType) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TripStopType.entries.forEach { type ->
            AeroSelectableChip(
                label = type.displayLabel,
                isSelected = selectedType == type,
                onClick = { onSelectType(type) },
                modifier = Modifier.testTag("stop_type_${type.code}")
            )
        }
    }
}

@Composable
private fun GroupPollToggleCard(
    categorySpec: TripStopCategoryVisualSpec,
    accentColor: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = AeroTheme.colors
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
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.ctaText,
                    checkedTrackColor = accentColor
                ),
                modifier = Modifier.testTag("toggle_group_poll_switch")
            )
        }
    }
}

private data class PollOptionInputSpec(
    val label: String,
    val placeholder: String,
    val value: String,
    val testTag: String,
    val onValueChange: (String) -> Unit
)

@Composable
private fun GroupPollFieldsSection(
    categorySpec: TripStopCategoryVisualSpec,
    question: String,
    optionA: String,
    optionB: String,
    optionC: String,
    onQuestionChange: (String) -> Unit,
    onOptionAChange: (String) -> Unit,
    onOptionBChange: (String) -> Unit,
    onOptionCChange: (String) -> Unit
) {
    val fieldColors = aeroOutlinedTextFieldColors()
    OutlinedTextField(
        value = question,
        onValueChange = onQuestionChange,
        label = { Text("${categorySpec.pollNoun} Poll Question") },
        placeholder = { Text(categorySpec.pollQuestionPlaceholder) },
        singleLine = true,
        colors = fieldColors,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("group_poll_question_input")
    )
    val optionFields = listOf(
        PollOptionInputSpec("Option A", categorySpec.pollOptionAPlaceholder, optionA, "group_poll_option_a_input", onOptionAChange),
        PollOptionInputSpec("Option B", categorySpec.pollOptionBPlaceholder, optionB, "group_poll_option_b_input", onOptionBChange),
        PollOptionInputSpec("Option C (Optional)", categorySpec.pollOptionCPlaceholder, optionC, "group_poll_option_c_input", onOptionCChange)
    )
    optionFields.forEach { spec ->
        OutlinedTextField(
            value = spec.value,
            onValueChange = spec.onValueChange,
            label = { Text(spec.label) },
            placeholder = { Text(spec.placeholder) },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(spec.testTag)
        )
    }
}

@Composable
private fun TransitMetadataFields(
    originCode: String,
    destCode: String,
    carrier: String,
    onOriginChange: (String) -> Unit,
    onDestChange: (String) -> Unit,
    onCarrierChange: (String) -> Unit
) {
    val fieldColors = aeroOutlinedTextFieldColors()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = originCode,
            onValueChange = onOriginChange,
            label = { Text("From Code") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = destCode,
            onValueChange = onDestChange,
            label = { Text("To Code") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.weight(1f)
        )
    }
    OutlinedTextField(
        value = carrier,
        onValueChange = onCarrierChange,
        label = { Text("Carrier / Duration") },
        singleLine = true,
        colors = fieldColors,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AddStopSheetActions(
    primaryLabel: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit
) {
    val palette = AeroTheme.colors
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
            onClick = onSubmit,
            isLoading = isSubmitting,
            modifier = Modifier
                .weight(1.3f)
                .testTag("submit_add_stop_button")
        ) {
            Text(
                text = primaryLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.ctaText
            )
        }
    }
}
