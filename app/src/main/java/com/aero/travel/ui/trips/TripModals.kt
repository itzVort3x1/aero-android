package com.aero.travel.ui.trips

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.AddStopInput
import com.aero.travel.domain.trips.FoodPoll
import com.aero.travel.domain.trips.FoodPollOption
import com.aero.travel.domain.trips.ShareLinkInfo
import com.aero.travel.domain.trips.TransitStopMeta
import com.aero.travel.domain.trips.TripAirportLookup
import com.aero.travel.domain.trips.TripDay
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripRole
import com.aero.travel.domain.trips.TripStop
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.components.AeroFeedbackBanner
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroSelectableChip
import com.aero.travel.ui.components.AeroTelemetryTag
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme
import kotlin.math.abs

@Composable
internal fun tripFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AeroTheme.colors.accent,
    unfocusedBorderColor = AeroTheme.colors.border,
    focusedLabelColor = AeroTheme.colors.accent,
    unfocusedLabelColor = AeroTheme.colors.mutedText,
    focusedTextColor = AeroTheme.colors.primaryText,
    unfocusedTextColor = AeroTheme.colors.primaryText
)

/**
 * Scrollable sheet for adding an itinerary stop OR launching a Group Food Poll on a selected day.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = palette.cardSolid,
        contentColor = palette.primaryText,
        modifier = Modifier.testTag("add_stop_sheet")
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
                text = "DAY ${day.dayNumber} • ${day.tripDate}",
                style = AeroTextStyles.telemetryMono,
                color = palette.accent
            )
            Text(
                text = if (createFoodPoll && selectedType == TripStopType.FOOD) "Add Food Poll" else "Add Stop",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                color = palette.primaryText
            )

            if (localError != null) {
                AeroFeedbackBanner(
                    message = localError!!,
                    isError = true,
                    onDismiss = { localError = null }
                )
            }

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
                            if (type != TripStopType.FOOD) {
                                createFoodPoll = false
                            }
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
                    colors = tripFieldColors(),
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
                    colors = tripFieldColors(),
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
                    colors = tripFieldColors(),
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
                    colors = tripFieldColors(),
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
                    colors = tripFieldColors(),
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
                    colors = tripFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it },
                    label = { Text("Confirmation #") },
                    placeholder = { Text("JR-9482") },
                    singleLine = true,
                    colors = tripFieldColors(),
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
                        colors = tripFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = transitDestCode,
                        onValueChange = { transitDestCode = it.uppercase().take(4) },
                        label = { Text("To Code") },
                        singleLine = true,
                        colors = tripFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = transitCarrier,
                    onValueChange = { transitCarrier = it },
                    label = { Text("Carrier / Duration") },
                    singleLine = true,
                    colors = tripFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes / Seat / Entrance Tip") },
                colors = tripFieldColors(),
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
                        if (createFoodPoll && selectedType == TripStopType.FOOD) {
                            val q = pollQuestion.trim()
                            val a = optionALabel.trim()
                            val b = optionBLabel.trim()
                            val c = optionCLabel.trim()
                            when {
                                q.isEmpty() -> localError = "Enter a food poll question."
                                a.isEmpty() || b.isEmpty() -> localError = "Enter at least Option A and Option B."
                                else -> {
                                    val opts = buildList {
                                        add(FoodPollOption("A", a, baseVotes = 0))
                                        add(FoodPollOption("B", b, baseVotes = 0))
                                        if (c.isNotEmpty()) add(FoodPollOption("C", c, baseVotes = 0))
                                    }
                                    onSubmit(
                                        AddStopInput(
                                            stopType = TripStopType.FOOD,
                                            title = q,
                                            notes = notes.trim().ifBlank { null },
                                            timeHhMm = timeHhMm,
                                            confirmationCode = confirmation,
                                            foodPoll = FoodPoll(question = q, options = opts, selectedOptionId = "A"),
                                            districtLabel = "GROUP POLL"
                                        )
                                    )
                                }
                            }
                        } else {
                            val cleanTitle = title.trim()
                            if (cleanTitle.isEmpty()) {
                                localError = "Enter a stop name."
                            } else {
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
                                onSubmit(
                                    AddStopInput(
                                        stopType = selectedType,
                                        title = cleanTitle,
                                        notes = notes,
                                        timeHhMm = timeHhMm,
                                        confirmationCode = confirmation,
                                        transitMeta = transit,
                                        districtLabel = day.label.uppercase()
                                    )
                                )
                            }
                        }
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
}

/**
 * Converts an existing plain FOOD stop into an interactive A/B Food Poll in 1 step.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartFoodPollSheet(
    stop: TripStop,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onLaunchPoll: (FoodPoll) -> Unit
) {
    val palette = AeroTheme.colors
    var question by remember(stop.id) { mutableStateOf("Meal Vote: ${stop.title} or Alternative?") }
    var optionA by remember(stop.id) { mutableStateOf(stop.title) }
    var optionB by remember(stop.id) { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = palette.cardSolid,
        contentColor = palette.primaryText,
        modifier = Modifier.testTag("start_food_poll_sheet")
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
                text = "GROUP FOOD POLL",
                style = AeroTextStyles.telemetryMono,
                color = palette.warning
            )
            Text(
                text = "Vote With Travel Group",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                color = palette.primaryText
            )
            if (errorMsg != null) {
                AeroFeedbackBanner(message = errorMsg!!, isError = true, onDismiss = { errorMsg = null })
            }
            OutlinedTextField(
                value = question,
                onValueChange = { question = it; errorMsg = null },
                label = { Text("Poll Question") },
                colors = tripFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = optionA,
                onValueChange = { optionA = it; errorMsg = null },
                label = { Text("Option A") },
                colors = tripFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = optionB,
                onValueChange = { optionB = it; errorMsg = null },
                label = { Text("Option B") },
                placeholder = { Text("Alternative restaurant or cuisine") },
                colors = tripFieldColors(),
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
                                FoodPoll(
                                    question = q,
                                    options = listOf(
                                        FoodPollOption("A", a, baseVotes = 0),
                                        FoodPollOption("B", b, baseVotes = 0)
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
}

@Composable
fun AddPollOptionDialog(
    pollQuestion: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var optionText by remember { mutableStateOf("") }
    val palette = AeroTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSolid,
        titleContentColor = palette.primaryText,
        textContentColor = palette.mutedText,
        title = { Text("Add Food Option") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(pollQuestion, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = optionText,
                    onValueChange = { optionText = it },
                    label = { Text("Restaurant or Dish") },
                    singleLine = true,
                    colors = tripFieldColors(),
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

/**
 * Offline QR / Boarding & Rail Pass modal opened from `✓ Show QR`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrPassSheet(
    stop: TripStop,
    onDismiss: () -> Unit
) {
    val palette = AeroTheme.colors
    val code = stop.confirmationCode ?: "AERO-PASS"
    val transit = stop.transitMeta

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSolid,
        contentColor = palette.primaryText,
        modifier = Modifier.testTag("qr_pass_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "OFFLINE BOARDING / RAIL PASS",
                style = AeroTextStyles.telemetryMono,
                color = palette.success
            )
            Text(
                text = stop.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                color = palette.primaryText
            )
            if (transit != null) {
                Text(
                    text = "${transit.originCode} → ${transit.destinationCode} • ${transit.carrierLine}",
                    style = AeroTextStyles.telemetryMono,
                    color = palette.accent
                )
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.dp, palette.border)
            ) {
                DeterministicQrMatrix(
                    seed = code + stop.title,
                    modifier = Modifier
                        .padding(16.dp)
                        .size(164.dp)
                )
            }
            AeroTelemetryTag(text = "#$code")
            if (!stop.notes.isNullOrBlank() || !transit?.seatInfo.isNullOrBlank()) {
                Text(
                    text = transit?.seatInfo?.ifBlank { null } ?: stop.notes.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
            }
            AeroGradientButton(onClick = onDismiss) {
                Text("Done", color = palette.ctaText, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DeterministicQrMatrix(seed: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val grid = 15
        val cell = size.width / grid
        val hash = abs(seed.hashCode())
        fun isFinder(r: Int, c: Int): Boolean {
            val inTopLeft = r in 0..4 && c in 0..4
            val inTopRight = r in 0..4 && c in (grid - 5) until grid
            val inBottomLeft = r in (grid - 5) until grid && c in 0..4
            return inTopLeft || inTopRight || inBottomLeft
        }
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val filled = if (isFinder(r, c)) {
                    val lr = if (r >= grid - 5) r - (grid - 5) else r
                    val lc = if (c >= grid - 5) c - (grid - 5) else c
                    lr == 0 || lr == 4 || lc == 0 || lc == 4 || (lr == 2 && lc == 2)
                } else {
                    ((hash + r * 31 + c * 17) % 3) != 0
                }
                if (filled) {
                    drawRect(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell * 0.92f, cell * 0.92f)
                    )
                }
            }
        }
    }
}

/**
 * Signed HMAC Share sheet matching PRD §3.6 (`Share 🔒`).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShareTripSheet(
    trip: TripDetail,
    isGenerating: Boolean,
    shareLinkInfo: ShareLinkInfo?,
    shareError: String?,
    onGenerateLink: (TripRole) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = AeroTheme.colors
    val context = LocalContext.current
    var selectedRole by remember { mutableStateOf(TripRole.VIEWER) }
    var copiedNotice by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = { if (!isGenerating) onDismiss() },
        containerColor = palette.cardSolid,
        contentColor = palette.primaryText,
        modifier = Modifier.testTag("share_trip_sheet")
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
                text = "RBAC COLLABORATION • HMAC LINK",
                style = AeroTextStyles.telemetryMono,
                color = palette.accent
            )
            Text(
                text = "Share ${trip.title}",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                color = palette.primaryText
            )
            Text(
                text = "Viewers see schedules & polls cleanly with private PNR confirmation codes automatically masked.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(TripRole.VIEWER, TripRole.COMMENTER, TripRole.EDITOR).forEach { role ->
                    AeroSelectableChip(
                        label = role.name,
                        isSelected = selectedRole == role,
                        onClick = { selectedRole = role; copiedNotice = false }
                    )
                }
            }

            if (shareError != null) {
                AeroFeedbackBanner(message = shareError, isError = true, onDismiss = {})
            }

            if (copiedNotice) {
                AeroFeedbackBanner(
                    message = "Share link copied to clipboard",
                    isError = false,
                    onDismiss = { copiedNotice = false }
                )
            }

            if (shareLinkInfo != null) {
                AeroGlassCard(shape = AeroTheme.shapes.card) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${shareLinkInfo.role.name} SIGNED LINK",
                            style = AeroTextStyles.telemetryMono,
                            color = palette.success
                        )
                        Text(
                            text = shareLinkInfo.fullShareUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.primaryText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AeroSecondaryButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("AERO Share Link", shareLinkInfo.fullShareUrl))
                                    copiedNotice = true
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy", color = palette.primaryText)
                            }
                            AeroGradientButton(
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Join my AERO trip \"${trip.title}\": ${shareLinkInfo.fullShareUrl}")
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share trip link"))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.ctaText, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share", color = palette.ctaText)
                            }
                        }
                    }
                }
            }

            AeroGradientButton(
                onClick = { onGenerateLink(selectedRole) },
                isLoading = isGenerating,
                modifier = Modifier.testTag("generate_share_link_button")
            ) {
                Text(
                    text = "Generate Signed Share Link",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ctaText
                )
            }
        }
    }
}
