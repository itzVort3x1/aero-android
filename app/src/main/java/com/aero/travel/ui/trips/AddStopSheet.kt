package com.aero.travel.ui.trips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.AddStopInput
import com.aero.travel.domain.trips.GroupPoll
import com.aero.travel.domain.trips.PollOption
import com.aero.travel.domain.trips.TransitStopMeta
import com.aero.travel.domain.trips.TripAirportLookup
import com.aero.travel.domain.trips.TripDay
import com.aero.travel.domain.trips.TripStop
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
import com.aero.travel.ui.theme.AeroTextStyles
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
    optionCLabel: String,
    existingPoll: GroupPoll? = null,
    existingDistrictLabel: String? = null,
    weatherLabel: String? = null
): Result<AddStopInput> {
    val resolvedDistrict = existingDistrictLabel?.ifBlank { null } ?: dayLabel.uppercase()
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
            optionCLabel = optionCLabel,
            existingPoll = existingPoll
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
                districtLabel = resolvedDistrict,
                weatherLabel = weatherLabel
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
            districtLabel = resolvedDistrict,
            weatherLabel = weatherLabel
        )
    )
}

private fun buildValidatedGroupPoll(
    question: String,
    optionALabel: String,
    optionBLabel: String,
    optionCLabel: String,
    existingPoll: GroupPoll? = null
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
            val baseVotesById = existingPoll?.options?.associate { it.id to it.baseVotes }.orEmpty()
            val options = buildList {
                add(PollOption("A", optA, baseVotes = baseVotesById["A"] ?: 0))
                add(PollOption("B", optB, baseVotes = baseVotesById["B"] ?: 0))
                if (optC.isNotEmpty()) {
                    add(PollOption("C", optC, baseVotes = baseVotesById["C"] ?: 0))
                }
                // Preserve any extra options (>3) added inline via + Option when editing
                existingPoll?.options?.drop(3)?.let { addAll(it) }
            }
            val selectedId = existingPoll?.selectedOptionId?.takeIf { id -> options.any { it.id == id } } ?: "A"
            Result.success(GroupPoll(question = cleanQuestion, options = options, selectedOptionId = selectedId))
        }
    }
}

/**
 * Scrollable sheet for adding a new itinerary stop or group poll (`+ Stop` / Vault Poll).
 */
@Composable
fun AddStopSheet(
    tripDestination: String,
    day: TripDay,
    days: List<TripDay> = listOf(day),
    initialPollMode: Boolean = false,
    initialCategory: TripStopType = TripStopType.ACTIVITY,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (targetDayId: String, targetDayDateIso: String, input: AddStopInput) -> Unit
) {
    var localError by remember { mutableStateOf<String?>(null) }
    var headerEyebrow by remember { mutableStateOf("DAY ${day.dayNumber} • ${day.tripDate}") }
    var headerAccent by remember { mutableStateOf(Color.Unspecified) }
    var headerTitle by remember { mutableStateOf("Add Stop") }
    val resolvedAccent = if (headerAccent == Color.Unspecified) AeroTheme.colors.accent else headerAccent

    AeroModalSheetScaffold(
        eyebrow = headerEyebrow,
        eyebrowColor = resolvedAccent,
        title = headerTitle,
        isDismissLocked = isSubmitting,
        onDismiss = onDismiss,
        sheetTestTag = "add_stop_sheet",
        errorMessage = localError,
        onDismissError = { localError = null }
    ) {
        AddStopFormBody(
            tripDestination = tripDestination,
            day = day,
            days = days,
            initialPollMode = initialPollMode,
            initialCategory = initialCategory,
            editingStop = null,
            isSubmitting = isSubmitting,
            onError = { localError = it },
            onHeaderStateChanged = { eyebrow, color, title ->
                headerEyebrow = eyebrow
                headerAccent = color
                headerTitle = title
            },
            onDismiss = onDismiss,
            onDeleteStop = null,
            onSubmit = onSubmit
        )
    }
}

/**
 * Reusable form body shared cleanly between standalone [AddStopSheet] and the inline Edit state
 * of [StopDetailSheet] (`ui_2c_stop_edit_sheet`) so switching Detail <-> Edit never
 * flickers or tears down the bottom sheet window.
 */
@Composable
internal fun AddStopFormBody(
    tripDestination: String,
    day: TripDay,
    days: List<TripDay>,
    initialPollMode: Boolean,
    initialCategory: TripStopType,
    editingStop: TripStop?,
    isSubmitting: Boolean,
    onError: (String?) -> Unit,
    onHeaderStateChanged: (eyebrow: String, accentColor: Color, title: String) -> Unit,
    onDismiss: () -> Unit,
    onDeleteStop: (() -> Unit)?,
    onSubmit: (targetDayId: String, targetDayDateIso: String, input: AddStopInput) -> Unit
) {
    val fieldColors = aeroOutlinedTextFieldColors()
    val palette = AeroTheme.colors
    val isEditMode = editingStop != null
    val stateKey = editingStop?.id ?: "new"
    val existingPoll = editingStop?.groupPoll
    val sortedDays = remember(days, day) {
        if (days.isNotEmpty()) days.sortedBy { it.dayNumber } else listOf(day)
    }

    var selectedDayIndex by remember(stateKey, day.id) {
        val initialId = editingStop?.dayId ?: day.id
        mutableIntStateOf(sortedDays.indexOfFirst { it.id == initialId }.coerceAtLeast(0))
    }
    val targetDay = sortedDays.getOrNull(selectedDayIndex) ?: day

    var selectedType by remember(stateKey, initialCategory) {
        mutableStateOf(editingStop?.stopType ?: initialCategory)
    }
    var enableGroupPoll by remember(stateKey, initialPollMode) {
        mutableStateOf(existingPoll != null || initialPollMode)
    }
    val categorySpec = selectedType.visualSpec()
    val categoryAccent = selectedType.accentColor()

    var title by remember(stateKey) {
        mutableStateOf(
            if (editingStop != null && existingPoll == null) editingStop.title
            else existingPoll?.options?.firstOrNull()?.label.orEmpty()
        )
    }
    var notes by remember(stateKey) { mutableStateOf(editingStop?.notes.orEmpty()) }
    var timeHhMm by remember(stateKey, initialCategory) {
        mutableStateOf(
            editingStop?.formattedTimeHhMm(selectedType.visualSpec().defaultTimeHhMm)
                ?: categorySpec.defaultTimeHhMm
        )
    }
    var timeEditedByUser by remember(stateKey) { mutableStateOf(isEditMode) }
    var confirmation by remember(stateKey) { mutableStateOf(editingStop?.confirmationCode.orEmpty()) }
    var transitOriginCode by remember(stateKey) {
        mutableStateOf(editingStop?.transitMeta?.originCode ?: TripAirportLookup.codeFor(tripDestination))
    }
    var transitDestCode by remember(stateKey) {
        mutableStateOf(editingStop?.transitMeta?.destinationCode ?: "KYT")
    }
    var transitCarrier by remember(stateKey) {
        mutableStateOf(editingStop?.transitMeta?.carrierLine ?: "EXPRESS • 45M")
    }

    var pollQuestion by remember(stateKey) { mutableStateOf(existingPoll?.question.orEmpty()) }
    var optionALabel by remember(stateKey) { mutableStateOf(existingPoll?.options?.getOrNull(0)?.label.orEmpty()) }
    var optionBLabel by remember(stateKey) { mutableStateOf(existingPoll?.options?.getOrNull(1)?.label.orEmpty()) }
    var optionCLabel by remember(stateKey) { mutableStateOf(existingPoll?.options?.getOrNull(2)?.label.orEmpty()) }

    val eyebrowTag = if (enableGroupPoll) categorySpec.pollEyebrowTag else if (isEditMode) "EDIT STOP" else day.tripDate
    val sheetEyebrow = if (isEditMode) eyebrowTag else "DAY ${targetDay.dayNumber} • $eyebrowTag"
    val sheetTitle = when {
        isEditMode -> editingStop?.title ?: "Edit Stop"
        enableGroupPoll -> "Create ${categorySpec.pollNoun} Poll"
        else -> "Add Stop"
    }
    val resolvedHeaderAccent = if (enableGroupPoll) categoryAccent else palette.accent
    LaunchedEffect(sheetEyebrow, resolvedHeaderAccent, sheetTitle) {
        onHeaderStateChanged(sheetEyebrow, resolvedHeaderAccent, sheetTitle)
    }

    val submitLabel = when {
        isEditMode -> "Save Changes"
        enableGroupPoll -> "Launch ${categorySpec.pollNoun} Poll"
        else -> "Save Stop"
    }

    StopCategorySelectorRow(
        selectedType = selectedType,
        onSelectType = { type ->
            selectedType = type
            if (!timeEditedByUser) timeHhMm = type.visualSpec().defaultTimeHhMm
            onError(null)
        }
    )

    GroupPollToggleCard(
        categorySpec = categorySpec,
        accentColor = categoryAccent,
        checked = enableGroupPoll,
        onCheckedChange = { enabled ->
            enableGroupPoll = enabled
            if (enabled && optionALabel.isBlank() && title.isNotBlank()) {
                optionALabel = title
            }
            if (!enabled && title.isBlank() && optionALabel.isNotBlank()) {
                title = optionALabel
            }
            onError(null)
        }
    )

    if (enableGroupPoll) {
        GroupPollFieldsSection(
            categorySpec = categorySpec,
            question = pollQuestion,
            optionA = optionALabel,
            optionB = optionBLabel,
            optionC = optionCLabel,
            onQuestionChange = { pollQuestion = it; onError(null) },
            onOptionAChange = { optionALabel = it; onError(null) },
            onOptionBChange = { optionBLabel = it; onError(null) },
            onOptionCChange = { optionCLabel = it }
        )
    } else {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it; onError(null) },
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
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = timeHhMm,
            onValueChange = { timeHhMm = it; timeEditedByUser = true },
            label = { Text("Time (HH:mm)") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.weight(1f)
        )
        if (isEditMode && sortedDays.size > 1) {
            MoveToDayStepperCard(
                dayNumber = targetDay.dayNumber,
                canMovePrev = selectedDayIndex > 0,
                canMoveNext = selectedDayIndex < sortedDays.lastIndex,
                onPrev = { selectedDayIndex = (selectedDayIndex - 1).coerceAtLeast(0) },
                onNext = { selectedDayIndex = (selectedDayIndex + 1).coerceAtMost(sortedDays.lastIndex) },
                modifier = Modifier.weight(1f)
            )
        } else {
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
    }

    if (isEditMode && sortedDays.size > 1) {
        OutlinedTextField(
            value = confirmation,
            onValueChange = { confirmation = it },
            label = { Text("Confirmation #") },
            placeholder = { Text("JR-9482") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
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
        label = { Text("Notes / Booking Details") },
        colors = fieldColors,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("add_stop_notes_input")
    )

    AddStopSheetActions(
        primaryLabel = submitLabel,
        isEditMode = isEditMode,
        isSubmitting = isSubmitting,
        onDismiss = onDismiss,
        onDeleteStop = onDeleteStop,
        onSubmit = {
            validateAndBuildAddStopInput(
                dayLabel = targetDay.label,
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
                optionCLabel = optionCLabel,
                existingPoll = existingPoll,
                existingDistrictLabel = if (targetDay.id == editingStop?.dayId) editingStop.districtLabel else targetDay.label.uppercase(),
                weatherLabel = editingStop?.weatherLabel
            ).fold(
                onSuccess = { built -> onSubmit(targetDay.id, targetDay.tripDate, built) },
                onFailure = { onError(it.message) }
            )
        }
    )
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
internal fun EditStopSheetHeader(
    eyebrow: String,
    eyebrowColor: Color,
    title: String,
    isBusy: Boolean,
    onBack: (() -> Unit)?,
    onClose: () -> Unit
) {
    val palette = AeroTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Surface(
                onClick = onBack,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                    .testTag("edit_stop_back_button")
            ) {
                Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "← Back",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = palette.primaryText
                    )
                }
            }
        } else {
            Box(modifier = Modifier.size(44.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = eyebrow,
                style = AeroTextStyles.telemetryMono,
                color = eyebrowColor
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            onClick = onClose,
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            color = palette.cardSurface,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .size(44.dp)
                .testTag("edit_stop_close_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, contentDescription = "Close Editor", tint = palette.primaryText, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun MoveToDayStepperCard(
    dayNumber: Int,
    canMovePrev: Boolean,
    canMoveNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    AeroGlassCard(modifier = modifier, shape = AeroTheme.shapes.card) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "MOVE TO DAY",
                style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                color = palette.mutedText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onPrev,
                    enabled = canMovePrev,
                    shape = RoundedCornerShape(8.dp),
                    color = palette.cardSolid,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("move_day_prev_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous day",
                            tint = if (canMovePrev) palette.primaryText else palette.mutedText.copy(alpha = 0.35f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = "Day $dayNumber",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = palette.primaryText
                )
                Surface(
                    onClick = onNext,
                    enabled = canMoveNext,
                    shape = RoundedCornerShape(8.dp),
                    color = palette.cardSolid,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("move_day_next_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "Next day",
                            tint = if (canMoveNext) palette.primaryText else palette.mutedText.copy(alpha = 0.35f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddStopSheetActions(
    primaryLabel: String,
    isEditMode: Boolean,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onDeleteStop: (() -> Unit)?,
    onSubmit: () -> Unit
) {
    val palette = AeroTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isEditMode && onDeleteStop != null) {
            Surface(
                onClick = onDeleteStop,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(16.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.error),
                modifier = Modifier
                    .defaultMinSize(minWidth = 88.dp, minHeight = AeroTheme.spacing.minTouchTarget)
                    .testTag("edit_sheet_delete_button")
            ) {
                Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.error
                    )
                }
            }
        } else {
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
