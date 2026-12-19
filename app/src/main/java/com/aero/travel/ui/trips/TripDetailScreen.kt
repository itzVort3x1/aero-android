package com.aero.travel.ui.trips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.aero.travel.domain.trips.TripDay
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripStop
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.components.AeroFeedbackBanner
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroGradientButton
import com.aero.travel.ui.components.AeroNavigationHeader
import com.aero.travel.ui.components.AeroScreenShell
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroSelectableChip
import com.aero.travel.ui.components.AeroStatusPill
import com.aero.travel.ui.components.AeroTelemetryTag
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme

/**
 * 2. Plan Itinerary view for a created/selected Trip showing days, timeline stops, and + Stop sync.
 */
@Composable
fun TripDetailScreen(
    trip: TripDetail,
    selectedDayId: String?,
    isMutatingStop: Boolean,
    bannerMessage: String?,
    isBannerError: Boolean,
    onDismissBanner: () -> Unit,
    onBackToTrips: () -> Unit,
    onSelectDay: (String) -> Unit,
    onAddStop: (dayId: String, dayDateIso: String, input: AddStopInput) -> Unit,
    onDeleteStop: (stopId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = AeroTheme.colors
    var showAddStopSheet by remember { mutableStateOf(false) }

    val activeDay: TripDay? = trip.days.firstOrNull { it.id == selectedDayId } ?: trip.days.firstOrNull()
    val dayStops: List<TripStop> = if (activeDay != null) {
        trip.stops.filter { it.dayId == activeDay.id }.sortedBy { it.sortOrder }
    } else {
        trip.stops
    }

    AeroScreenShell(
        modifier = modifier.testTag("trip_detail_screen"),
        bottomBar = {
            if (activeDay != null) {
                AeroGradientButton(
                    onClick = { showAddStopSheet = true },
                    enabled = !isMutatingStop,
                    modifier = Modifier.testTag("add_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = palette.ctaText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+ Add Stop to Day ${activeDay.dayNumber}",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                        color = palette.ctaText
                    )
                }
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            AeroStatusPill(
                label = if (isMutatingStop) "SYNCING STOP..." else "SYNCED • ${trip.stops.size} STOPS",
                indicatorColor = if (isMutatingStop) palette.accent else palette.success
            )
        }

        AeroNavigationHeader(
            backLabel = "← Trips",
            eyebrow = "${trip.destination.uppercase()} • ${trip.viewerRole.name}",
            title = trip.title,
            statusLabel = "${trip.days.size} DAYS",
            statusColor = palette.accent,
            onBackClick = onBackToTrips,
            backTestTag = "detail_back_to_trips_button",
            statusTestTag = "detail_days_badge"
        )

        if (bannerMessage != null) {
            AeroFeedbackBanner(
                message = bannerMessage,
                isError = isBannerError,
                onDismiss = onDismissBanner,
                modifier = Modifier.testTag("trip_detail_banner")
            )
        }

        if (trip.days.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                trip.days.forEach { day ->
                    AeroSelectableChip(
                        label = "Day ${day.dayNumber} • ${day.label}",
                        isSelected = day.id == activeDay?.id,
                        onClick = { onSelectDay(day.id) },
                        modifier = Modifier.testTag("trip_day_chip_${day.dayNumber}")
                    )
                }
            }
        }

        if (dayStops.isEmpty()) {
            AeroGlassCard(shape = AeroTheme.shapes.hero) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "No stops planned on ${activeDay?.label ?: "this day"} yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText
                    )
                    Text(
                        text = "Tap + Add Stop below to schedule flights, stays, meals, or sights.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText
                    )
                }
            }
        } else {
            dayStops.forEach { stop ->
                val stopColor = when (stop.stopType) {
                    TripStopType.ACTIVITY -> palette.success
                    TripStopType.FOOD -> palette.warning
                    TripStopType.HOTEL -> palette.accentSecondary
                    TripStopType.TRANSIT -> palette.accent
                }
                val timeLabel = stop.startTimeIso?.substringAfter('T')?.take(5)?.let { "$it • " } ?: ""

                AeroGlassCard(
                    shape = AeroTheme.shapes.hero,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trip_stop_card_${stop.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$timeLabel${stop.stopType.displayLabel}",
                                    style = AeroTextStyles.telemetryMono,
                                    color = stopColor
                                )
                                if (!stop.confirmationCode.isNullOrBlank()) {
                                    AeroTelemetryTag(text = "#${stop.confirmationCode}")
                                }
                            }
                            Text(
                                text = stop.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                color = palette.primaryText
                            )
                            if (!stop.notes.isNullOrBlank()) {
                                Text(
                                    text = stop.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedText
                                )
                            }
                        }

                        IconButton(
                            onClick = { onDeleteStop(stop.id) },
                            enabled = !isMutatingStop,
                            modifier = Modifier.testTag("delete_stop_${stop.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove ${stop.title}",
                                tint = palette.mutedText
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddStopSheet && activeDay != null) {
        AddStopSheet(
            day = activeDay,
            isSubmitting = isMutatingStop,
            onDismiss = { showAddStopSheet = false },
            onSubmit = { input ->
                showAddStopSheet = false
                onAddStop(activeDay.id, activeDay.tripDate, input)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddStopSheet(
    day: TripDay,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (AddStopInput) -> Unit
) {
    val palette = AeroTheme.colors
    var selectedType by remember { mutableStateOf(TripStopType.ACTIVITY) }
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var timeHhMm by remember { mutableStateOf("09:30") }
    var confirmation by remember { mutableStateOf("") }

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
                text = "Add Stop",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                color = palette.primaryText
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TripStopType.entries.forEach { type ->
                    AeroSelectableChip(
                        label = type.displayLabel,
                        isSelected = selectedType == type,
                        onClick = { selectedType = type },
                        modifier = Modifier.testTag("stop_type_${type.code}")
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Stop Name") },
                placeholder = { Text("e.g. Kiyomizu-dera or NH109") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.primaryText,
                    unfocusedTextColor = palette.primaryText
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stop_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = timeHhMm,
                    onValueChange = { timeHhMm = it },
                    label = { Text("Time (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stop_time_input")
                )
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it },
                    label = { Text("Ref / PNR") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stop_pnr_input")
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes / Address / Tip") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stop_notes_input")
            )

            AeroGradientButton(
                onClick = {
                    onSubmit(
                        AddStopInput(
                            stopType = selectedType,
                            title = title,
                            notes = notes,
                            timeHhMm = timeHhMm,
                            confirmationCode = confirmation
                        )
                    )
                },
                enabled = title.trim().isNotEmpty() && !isSubmitting,
                isLoading = isSubmitting,
                loadingLabel = "Syncing stop..."
            ) {
                Text(
                    text = "Save Stop",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = palette.ctaText
                )
            }

            AeroSecondaryButton(onClick = onDismiss) {
                Text("Cancel", color = palette.primaryText)
            }
        }
    }
}
