package com.aero.travel.ui.trips

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.aero.travel.data.trips.DraftParseResult
import com.aero.travel.domain.trips.AiDraftStop
import com.aero.travel.domain.trips.AiDraftTrip
import com.aero.travel.domain.trips.AiPromptBundle
import com.aero.travel.domain.trips.BudgetTier
import com.aero.travel.ui.components.AeroChipCategoryGroup
import com.aero.travel.ui.components.AeroEditableStopRow
import com.aero.travel.ui.components.AeroFeedbackBanner
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroNavigationHeader
import com.aero.travel.ui.components.AeroScreenShell
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroSegmentedSelector
import com.aero.travel.ui.components.AeroSelectableChip
import com.aero.travel.ui.components.AeroStatusPill
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

enum class ByoAiStep(val stepNumber: Int, val tabLabel: String) {
    REDIRECT(1, "1. Redirect"),
    SHARE(2, "2. Share"),
    EDIT(3, "3. Edit")
}

enum class ByoPromptCategoryKey(
    val title: String,
    val hintLabel: String,
    val testTag: String
) {
    INTERESTS_AND_VIBES(
        title = "INTERESTS & VIBES",
        hintLabel = "MULTI-SELECT",
        testTag = "byo_category_vibes"
    ),
    BUDGET(
        title = "BUDGET",
        hintLabel = "SINGLE CHOICE",
        testTag = "byo_category_budget"
    )
}

object ByoAiCatalog {
    val vibeChips: List<String> = listOf(
        "Food",
        "Temples",
        "Museums",
        "Nature",
        "Hidden Cafes"
    )
}

/**
 * 6a / 6b / 6c. 3-Step BYO-AI (Claude / ChatGPT — $0 API cost) Add Trip wizard.
 */
@Composable
fun ByoAiWizardScreen(
    step: ByoAiStep,
    destination: String,
    startDate: String,
    endDate: String,
    selectedVibes: List<String>,
    budgetTier: BudgetTier,
    promptBundle: AiPromptBundle,
    rawSharedText: String,
    receivedFromAndroidShare: Boolean,
    parseResult: DraftParseResult,
    editableDraft: AiDraftTrip?,
    selectedEditDayNumber: Int,
    isSavingTrip: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onSelectStep: (ByoAiStep) -> Unit,
    onDestinationChange: (String) -> Unit,
    onStartDateChange: (String) -> Unit,
    onEndDateChange: (String) -> Unit,
    onToggleVibe: (String) -> Unit,
    onSelectBudget: (BudgetTier) -> Unit,
    onLaunchedExternalAi: () -> Unit,
    onRawTextChange: (String) -> Unit,
    onHydrateAndOpenStep3: () -> Unit,
    onLoadSampleAiReply: () -> Unit,
    onSimulateForgotJson: () -> Unit,
    onSelectEditDay: (Int) -> Unit,
    onMoveStop: (Int, Int, Int) -> Unit,
    onEditStop: (Int, String, String, String?) -> Unit,
    onRemoveStop: (Int, String) -> Unit,
    onDraftTitleChange: (String) -> Unit,
    onSaveDraftAndOpenPlan: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors

    AeroScreenShell(modifier = modifier.testTag("byo_ai_wizard_screen")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            AeroStatusPill(
                label = "SYNCED • OFFLINE READY",
                indicatorColor = palette.success
            )
        }

        AeroNavigationHeader(
            backLabel = "← Back",
            eyebrow = "BYO-AI • $0 API COST",
            title = "Claude / ChatGPT Sync",
            statusLabel = "STEP ${step.stepNumber}/3",
            statusColor = palette.primaryText,
            onBackClick = onBack,
            backTestTag = "byo_back_button",
            statusTestTag = "byo_step_badge"
        )

        AeroSegmentedSelector(
            options = ByoAiStep.entries,
            selectedOption = step,
            labelFor = { it.tabLabel },
            onSelect = onSelectStep,
            testTagFor = { "byo_tab_${it.stepNumber}" }
        )

        if (errorMessage != null) {
            AeroFeedbackBanner(
                message = errorMessage,
                isError = true,
                onDismiss = onDismissError,
                modifier = Modifier.testTag("byo_error_banner")
            )
        }

        when (step) {
            ByoAiStep.REDIRECT -> ByoStep1Redirect(
                destination = destination,
                startDate = startDate,
                endDate = endDate,
                selectedVibes = selectedVibes,
                budgetTier = budgetTier,
                promptBundle = promptBundle,
                onDestinationChange = onDestinationChange,
                onStartDateChange = onStartDateChange,
                onEndDateChange = onEndDateChange,
                onToggleVibe = onToggleVibe,
                onSelectBudget = onSelectBudget,
                onLaunchedExternalAi = onLaunchedExternalAi,
                onGoToStep2 = { onSelectStep(ByoAiStep.SHARE) }
            )

            ByoAiStep.SHARE -> ByoStep2Share(
                rawSharedText = rawSharedText,
                receivedFromAndroidShare = receivedFromAndroidShare,
                parseResult = parseResult,
                fixerTargetDestination = destination.ifBlank { "Kyoto, Japan" },
                onRawTextChange = onRawTextChange,
                onHydrateAndOpenStep3 = onHydrateAndOpenStep3,
                onLoadSampleAiReply = onLoadSampleAiReply,
                onSimulateForgotJson = onSimulateForgotJson
            )

            ByoAiStep.EDIT -> ByoStep3Edit(
                editableDraft = editableDraft,
                selectedEditDayNumber = selectedEditDayNumber,
                isSavingTrip = isSavingTrip,
                onSelectEditDay = onSelectEditDay,
                onMoveStop = onMoveStop,
                onEditStop = onEditStop,
                onRemoveStop = onRemoveStop,
                onDraftTitleChange = onDraftTitleChange,
                onSaveDraftAndOpenPlan = onSaveDraftAndOpenPlan,
                onBackToShare = { onSelectStep(ByoAiStep.SHARE) }
            )
        }
    }
}

@Composable
private fun ByoStep1Redirect(
    destination: String,
    startDate: String,
    endDate: String,
    selectedVibes: List<String>,
    budgetTier: BudgetTier,
    promptBundle: AiPromptBundle,
    onDestinationChange: (String) -> Unit,
    onStartDateChange: (String) -> Unit,
    onEndDateChange: (String) -> Unit,
    onToggleVibe: (String) -> Unit,
    onSelectBudget: (BudgetTier) -> Unit,
    onLaunchedExternalAi: () -> Unit,
    onGoToStep2: () -> Unit
) {
    val palette = AeroTheme.colors
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    AeroGlassCard(shape = AeroTheme.shapes.hero) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = destination,
                onValueChange = onDestinationChange,
                label = { Text("DESTINATION") },
                placeholder = { Text("e.g. Kyoto, Japan") },
                singleLine = true,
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
                    .testTag("byo_destination_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DatePickerFieldButton(
                    label = "START",
                    value = startDate,
                    enabled = true,
                    onClick = { openIsoDatePicker(context, startDate, onStartDateChange) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("byo_start_date_button")
                )
                DatePickerFieldButton(
                    label = "END",
                    value = endDate,
                    enabled = true,
                    onClick = { openIsoDatePicker(context, endDate, onEndDateChange) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("byo_end_date_button")
                )
            }

            AeroChipCategoryGroup(
                title = ByoPromptCategoryKey.INTERESTS_AND_VIBES.title,
                trailingHint = if (selectedVibes.isEmpty()) {
                    ByoPromptCategoryKey.INTERESTS_AND_VIBES.hintLabel
                } else {
                    "${selectedVibes.size} SELECTED"
                },
                items = ByoAiCatalog.vibeChips,
                labelFor = { it },
                isSelected = { it in selectedVibes },
                onItemClick = onToggleVibe,
                itemTestTag = { "byo_vibe_$it" },
                modifier = Modifier.testTag(ByoPromptCategoryKey.INTERESTS_AND_VIBES.testTag)
            )

            HorizontalDivider(color = palette.border)

            AeroChipCategoryGroup(
                title = ByoPromptCategoryKey.BUDGET.title,
                trailingHint = ByoPromptCategoryKey.BUDGET.hintLabel,
                items = BudgetTier.entries,
                labelFor = { it.chipLabel },
                isSelected = { it == budgetTier },
                onItemClick = onSelectBudget,
                itemTestTag = { "byo_budget_${it.name}" },
                modifier = Modifier.testTag(ByoPromptCategoryKey.BUDGET.testTag)
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.mapBackground,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Prefilled prompt + AERO JSON schema copied as backup & attached to URL.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    ),
                    color = palette.mutedText,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }

    // Claude terracotta gradient action button matching ui_7
    val claudeBrush = Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFFC2410C)))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = AeroTheme.spacing.primaryButtonHeight)
            .clip(AeroTheme.shapes.button)
            .background(claudeBrush)
            .clickable(role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                copyAndLaunchUrl(context, promptBundle.promptText, promptBundle.claudeUrl)
                onLaunchedExternalAi()
            }
            .testTag("open_in_claude_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "✦ Open in Claude App",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = Color.White
                )
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.25f)
            ) {
                Text(
                    text = "claude.ai/new",
                    style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }

    AeroSecondaryButton(
        onClick = {
            copyAndLaunchUrl(context, promptBundle.promptText, promptBundle.chatgptUrl)
            onLaunchedExternalAi()
        },
        modifier = Modifier.testTag("open_in_chatgpt_button")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "◎ Open in ChatGPT",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                color = palette.primaryText
            )
            Text(
                text = "chatgpt.com",
                style = AeroTextStyles.telemetryMono.copy(fontSize = 10.sp),
                color = palette.mutedText
            )
        }
    }

    AeroSecondaryButton(
        onClick = onGoToStep2,
        modifier = Modifier.testTag("already_have_reply_button")
    ) {
        Text(
            text = "Already copied AI reply? Paste in Step 2 →",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            color = palette.accent
        )
    }
}

@Composable
private fun ByoStep2Share(
    rawSharedText: String,
    receivedFromAndroidShare: Boolean,
    parseResult: DraftParseResult,
    fixerTargetDestination: String,
    onRawTextChange: (String) -> Unit,
    onHydrateAndOpenStep3: () -> Unit,
    onLoadSampleAiReply: () -> Unit,
    onSimulateForgotJson: () -> Unit
) {
    val palette = AeroTheme.colors
    val context = LocalContext.current

    AeroGlassCard(shape = AeroTheme.shapes.hero) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (receivedFromAndroidShare) {
                        "From Claude / ChatGPT Share"
                    } else {
                        "Paste or Share AI Reply"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = palette.primaryText
                )

                Surface(
                    shape = CircleShape,
                    color = palette.glow
                ) {
                    Text(
                        text = if (receivedFromAndroidShare) "✓ ACTION_SEND" else "JSON PARSER",
                        style = AeroTextStyles.telemetryMono,
                        color = palette.success,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            OutlinedTextField(
                value = rawSharedText,
                onValueChange = onRawTextChange,
                placeholder = { Text("Paste the AI response (including ```json ... ```) here") },
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.primaryText,
                    unfocusedTextColor = palette.primaryText
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 220.dp)
                    .testTag("byo_raw_json_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AeroSecondaryButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val pasted = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        if (pasted.isNotBlank()) {
                            onRawTextChange(pasted)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("paste_clipboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Paste Clipboard",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = palette.primaryText
                    )
                }

                AeroSecondaryButton(
                    onClick = onLoadSampleAiReply,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("load_sample_reply_button")
                ) {
                    Text(
                        text = "Sample JSON",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = palette.accent
                    )
                }
            }

            when (parseResult) {
                is DraftParseResult.Success -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.glow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "✓ Extracted ${parseResult.draft.days.size} Days • ${parseResult.draft.totalStopsCount} Stops",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.success
                            )
                            Text(
                                text = if (parseResult.gpsStopsCount > 0) "GPS READY" else "PARSED",
                                style = AeroTextStyles.telemetryMono,
                                color = palette.primaryText
                            )
                        }
                    }
                }

                is DraftParseResult.Failure -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.mapBackground,
                        border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("byo_recovery_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = parseResult.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.warning
                            )
                            Text(
                                text = "Fixer prompt ready — tap below to copy & ask Claude/ChatGPT to format as JSON.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = palette.mutedText
                            )
                            AeroSecondaryButton(
                                onClick = {
                                    val prompt = parseResult.fixerPrompt.ifBlank {
                                        "Convert itinerary for $fixerTargetDestination to valid ```json code block."
                                    }
                                    copyAndLaunchUrl(context, prompt, "https://claude.ai/new")
                                },
                                modifier = Modifier.testTag("byo_fixer_prompt_button")
                            ) {
                                Text(
                                    text = "Copy Fixer Prompt & Open Claude",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                    color = palette.warning
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    AeroGradientButton(
        onClick = onHydrateAndOpenStep3,
        enabled = parseResult is DraftParseResult.Success,
        modifier = Modifier.testTag("hydrate_edit_stops_button")
    ) {
        Text(
            text = "Hydrate & Edit Stops →",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
            color = palette.ctaText
        )
    }

    AeroSecondaryButton(
        onClick = onSimulateForgotJson,
        modifier = Modifier.testTag("test_forgot_json_button")
    ) {
        Text(
            text = "Test Edge Case: Claude forgot JSON?",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.mutedText
        )
    }
}

@Composable
private fun ByoStep3Edit(
    editableDraft: AiDraftTrip?,
    selectedEditDayNumber: Int,
    isSavingTrip: Boolean,
    onSelectEditDay: (Int) -> Unit,
    onMoveStop: (Int, Int, Int) -> Unit,
    onEditStop: (Int, String, String, String?) -> Unit,
    onRemoveStop: (Int, String) -> Unit,
    onDraftTitleChange: (String) -> Unit,
    onSaveDraftAndOpenPlan: () -> Unit,
    onBackToShare: () -> Unit
) {
    val palette = AeroTheme.colors

    if (editableDraft == null) {
        AeroGlassCard(shape = AeroTheme.shapes.hero) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "No parsed itinerary yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryText
                )
                Text(
                    text = "Paste or share a ```json reply in Step 2 first so you can reorder and save stops.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText
                )
                AeroSecondaryButton(onClick = onBackToShare) {
                    Text(
                        text = "← Go to Step 2: Share",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = palette.accent
                    )
                }
            }
        }
        return
    }

    var editingStop by remember { mutableStateOf<Pair<Int, AiDraftStop>?>(null) }

    OutlinedTextField(
        value = editableDraft.title,
        onValueChange = onDraftTitleChange,
        label = { Text("TRIP TITLE") },
        singleLine = true,
        enabled = !isSavingTrip,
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
            .testTag("byo_draft_title_input")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            editableDraft.days.forEach { day ->
                AeroSelectableChip(
                    label = "Day ${day.dayNumber}",
                    isSelected = day.dayNumber == selectedEditDayNumber,
                    onClick = { onSelectEditDay(day.dayNumber) },
                    modifier = Modifier.testTag("edit_day_chip_${day.dayNumber}")
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "REORDER OR EDIT",
            style = AeroTextStyles.telemetryMono,
            color = palette.accent
        )
    }

    val activeDay = editableDraft.days.firstOrNull { it.dayNumber == selectedEditDayNumber }
        ?: editableDraft.days.firstOrNull()

    if (activeDay != null) {
        activeDay.stops.forEachIndexed { index, stop ->
            val timePrefix = stop.startTime?.let { "$it • " } ?: ""
            AeroEditableStopRow(
                eyebrow = "DAY ${activeDay.dayNumber} • $timePrefix${stop.stopType.displayLabel}",
                stopType = stop.stopType,
                title = stop.title,
                subtitle = stop.notes,
                canMoveUp = index > 0 && !isSavingTrip,
                canMoveDown = index < activeDay.stops.lastIndex && !isSavingTrip,
                onMoveUp = { onMoveStop(activeDay.dayNumber, index, -1) },
                onMoveDown = { onMoveStop(activeDay.dayNumber, index, +1) },
                onEditClick = { if (!isSavingTrip) editingStop = activeDay.dayNumber to stop },
                moveUpTestTag = "move_up_${activeDay.dayNumber}_$index",
                moveDownTestTag = "move_down_${activeDay.dayNumber}_$index"
            )
        }

        val otherStopsCount = (editableDraft.totalStopsCount - activeDay.stops.size).coerceAtLeast(0)
        if (otherStopsCount > 0) {
            AeroGlassCard(shape = AeroTheme.shapes.card) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "+ $otherStopsCount more stop(s) across ${editableDraft.days.size} day(s)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "READY",
                        style = AeroTextStyles.telemetryMono,
                        color = palette.accent
                    )
                }
            }
        }
    }

    AeroGradientButton(
        onClick = onSaveDraftAndOpenPlan,
        isLoading = isSavingTrip,
        loadingLabel = "Saving itinerary to cloud...",
        modifier = Modifier.testTag("save_trip_button")
    ) {
        Text(
            text = "Save Trip & Open Plan →",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
            color = palette.ctaText
        )
    }

    editingStop?.let { (dayNumber, stop) ->
        EditDraftStopDialog(
            stop = stop,
            onDismiss = { editingStop = null },
            onSave = { updatedTitle, updatedNotes ->
                onEditStop(dayNumber, stop.localId, updatedTitle, updatedNotes)
                editingStop = null
            },
            onDelete = {
                onRemoveStop(dayNumber, stop.localId)
                editingStop = null
            }
        )
    }
}

@Composable
private fun EditDraftStopDialog(
    stop: AiDraftStop,
    onDismiss: () -> Unit,
    onSave: (String, String?) -> Unit,
    onDelete: () -> Unit
) {
    var title by remember(stop.localId) { mutableStateOf(stop.title) }
    var notes by remember(stop.localId) { mutableStateOf(stop.notes.orEmpty()) }
    val palette = AeroTheme.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSolid,
        title = {
            Text(
                text = "Edit Stop",
                style = MaterialTheme.typography.titleMedium,
                color = palette.primaryText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Stop Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Practical Tip") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, notes) },
                enabled = title.trim().isNotEmpty()
            ) {
                Text("Save", color = palette.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) {
                    Text("Remove", color = palette.error)
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = palette.mutedText)
                }
            }
        }
    )
}

private fun copyAndLaunchUrl(context: Context, textToCopy: String, url: String) {
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("AERO AI Prompt", textToCopy))
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
