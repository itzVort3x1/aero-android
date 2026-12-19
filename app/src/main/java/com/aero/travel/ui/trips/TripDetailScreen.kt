package com.aero.travel.ui.trips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.AddStopInput
import com.aero.travel.domain.trips.FoodPoll
import com.aero.travel.domain.trips.OnlineViewer
import com.aero.travel.domain.trips.ShareLinkInfo
import com.aero.travel.domain.trips.TransitStopMeta
import com.aero.travel.domain.trips.TripAirportLookup
import com.aero.travel.domain.trips.TripDay
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripRole
import com.aero.travel.domain.trips.TripStop
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.components.AeroFeedbackBanner
import com.aero.travel.ui.components.AeroFoodPollCard
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroPinnedWorkspaceShell
import com.aero.travel.ui.components.AeroPresencePillBar
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroStatusPill
import com.aero.travel.ui.components.AeroThumbDaySwitcherBar
import com.aero.travel.ui.components.AeroTimelineRailCard
import com.aero.travel.ui.components.AeroTimelineSpineItem
import com.aero.travel.ui.components.AeroTimelineStopCard
import com.aero.travel.ui.components.AeroWorkspaceBottomBar
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 2. Plan Spatial Timeline (and routed workspace container for Map / Live / Vault) matching
 * ui_2_spatial_timeline with presence bar, perforated transit passes, EXIF photo cards,
 * interactive Group Food Polls, thumb-zone day switcher, and 5-tab bottom dock.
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
    modifier: Modifier = Modifier,
    activeTab: AeroWorkspaceTab = AeroWorkspaceTab.PLAN,
    onSelectWorkspaceTab: (AeroWorkspaceTab) -> Unit = { tab ->
        if (tab == AeroWorkspaceTab.TRIPS) onBackToTrips()
    },
    onlineViewers: List<OnlineViewer> = emptyList(),
    onVoteFoodPoll: (stopId: String, optionId: String) -> Unit = { _, _ -> },
    onAddFoodPollOption: (stopId: String, optionLabel: String) -> Unit = { _, _ -> },
    onCreateFoodPollForStop: (stopId: String, poll: FoodPoll) -> Unit = { _, _ -> },
    isGeneratingShareLink: Boolean = false,
    shareLinkInfo: ShareLinkInfo? = null,
    shareError: String? = null,
    onCreateShareLink: (TripRole) -> Unit = {},
    onDismissShareState: () -> Unit = {},
    onOpenByoAi: () -> Unit = {},
    backButtonLabel: String = "← Trips",
    backButtonTestTag: String = "detail_back_to_trips_button",
    fallbackOnlineText: String = "Synced • Offline Ready"
) {
    val palette = AeroTheme.colors
    var showAddStopSheet by remember { mutableStateOf(false) }
    var addStopInitialFoodPoll by remember { mutableStateOf(false) }
    var qrPreviewStop by remember { mutableStateOf<TripStop?>(null) }
    var showShareSheet by remember { mutableStateOf(false) }
    var pollTargetToConvert by remember { mutableStateOf<TripStop?>(null) }
    var pollForAddOption by remember { mutableStateOf<TripStop?>(null) }

    val activeDayIndex = remember(trip.days, selectedDayId) {
        val idx = trip.days.indexOfFirst { it.id == selectedDayId }
        if (idx >= 0) idx else 0
    }
    val activeDay: TripDay? = trip.days.getOrNull(activeDayIndex)
    val dayStops: List<TripStop> = if (activeDay != null) {
        trip.stops.filter { it.dayId == activeDay.id }.sortedBy { it.sortOrder }
    } else {
        trip.stops
    }

    when (activeTab) {
        AeroWorkspaceTab.MAP -> {
            TripMapScreen(
                trip = trip,
                selectedDayId = activeDay?.id,
                onSelectWorkspaceTab = onSelectWorkspaceTab,
                modifier = modifier
            )
            return
        }

        AeroWorkspaceTab.LIVE -> {
            TripLiveScreen(
                trip = trip,
                onlineViewers = onlineViewers,
                onSelectWorkspaceTab = onSelectWorkspaceTab,
                modifier = modifier
            )
            return
        }

        AeroWorkspaceTab.VAULT -> {
            TripVaultScreen(
                trip = trip,
                isMutatingStop = isMutatingStop,
                onVoteFoodPoll = onVoteFoodPoll,
                onShowQrPass = { qrPreviewStop = it },
                onOpenByoAi = onOpenByoAi,
                onOpenNewFoodPoll = {
                    addStopInitialFoodPoll = true
                    showAddStopSheet = true
                },
                onSelectWorkspaceTab = onSelectWorkspaceTab,
                modifier = modifier
            )
            qrPreviewStop?.let { stop ->
                QrPassSheet(stop = stop, onDismiss = { qrPreviewStop = null })
            }
            if (showAddStopSheet && activeDay != null) {
                AddStopSheet(
                    tripDestination = trip.destination,
                    day = activeDay,
                    initialFoodPollMode = addStopInitialFoodPoll,
                    isSubmitting = isMutatingStop,
                    onDismiss = { showAddStopSheet = false },
                    onSubmit = { input ->
                        showAddStopSheet = false
                        onAddStop(activeDay.id, activeDay.tripDate, input)
                    }
                )
            }
            return
        }

        AeroWorkspaceTab.TRIPS, AeroWorkspaceTab.PLAN -> Unit
    }

    val dayWeather = dayStops.firstNotNullOfOrNull { it.weatherLabel }
    val dayDateShort = remember(activeDay?.tripDate) {
        activeDay?.tripDate?.let { raw ->
            runCatching {
                LocalDate.parse(raw).format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
            }.getOrDefault(raw)
        } ?: "Schedule"
    }

    AeroPinnedWorkspaceShell(
        modifier = modifier.testTag("trip_detail_screen"),
        pinnedBottomBar = {
            if (activeDay != null) {
                AeroThumbDaySwitcherBar(
                    dayNumber = activeDay.dayNumber,
                    dayLabel = activeDay.label,
                    dayDateLabel = dayDateShort,
                    canGoPrev = activeDayIndex > 0,
                    canGoNext = activeDayIndex < trip.days.lastIndex,
                    isBusy = isMutatingStop,
                    onPrevDay = {
                        trip.days.getOrNull(activeDayIndex - 1)?.let { onSelectDay(it.id) }
                    },
                    onNextDay = {
                        trip.days.getOrNull(activeDayIndex + 1)?.let { onSelectDay(it.id) }
                    },
                    onAddStopClick = {
                        addStopInitialFoodPoll = false
                        showAddStopSheet = true
                    }
                )
            }

            AeroWorkspaceBottomBar(
                activeTab = AeroWorkspaceTab.PLAN,
                onSelectTab = onSelectWorkspaceTab
            )
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBackToTrips,
                shape = RoundedCornerShape(14.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .testTag(backButtonTestTag)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = backButtonLabel.removePrefix("← "),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = palette.primaryText
                    )
                }
            }

            AeroStatusPill(
                label = if (isMutatingStop) "SYNCING..." else "SYNCED • OFFLINE READY",
                indicatorColor = if (isMutatingStop) palette.accent else palette.success
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = trip.headerCoordinatesEyebrow(),
                    style = AeroTextStyles.telemetryMono,
                    color = palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = trip.title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = palette.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                onClick = {
                    onDismissShareState()
                    showShareSheet = true
                },
                shape = RoundedCornerShape(16.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .defaultMinSize(minHeight = AeroTheme.spacing.minTouchTarget)
                    .testTag("share_trip_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Share",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = palette.primaryText
                    )
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = palette.warning,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        AeroPresencePillBar(
            onlineViewers = onlineViewers,
            stopCount = dayStops.size,
            weatherSummary = dayWeather,
            fallbackOnlineText = fallbackOnlineText,
            modifier = Modifier.testTag("presence_pill_bar")
        )

        if (bannerMessage != null) {
            AeroFeedbackBanner(
                message = bannerMessage,
                isError = isBannerError,
                onDismiss = onDismissBanner,
                modifier = Modifier.testTag("trip_detail_banner")
            )
        }

        if (dayStops.isEmpty()) {
            AeroGlassCard(shape = AeroTheme.shapes.hero) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "No stops planned on ${activeDay?.label ?: "this day"} yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText
                    )
                    Text(
                        text = "Add a boarding pass, sight, hotel, or launch a Group Food Poll for your travel crew.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText
                    )
                    AeroSecondaryButton(
                        onClick = {
                            addStopInitialFoodPoll = true
                            showAddStopSheet = true
                        },
                        modifier = Modifier.testTag("empty_day_food_poll_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = palette.warning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "+ Add Food Poll",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.primaryText
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                dayStops.forEachIndexed { index, stop ->
                    val isLast = index == dayStops.lastIndex
                    val timePart = stop.startTimeIso?.substringAfter('T')?.take(5) ?: "09:00"
                    val nodeColor = when {
                        stop.foodPoll != null || stop.stopType == TripStopType.FOOD -> palette.warning
                        stop.stopType == TripStopType.TRANSIT -> palette.accent
                        stop.stopType == TripStopType.HOTEL -> palette.accentSecondary
                        else -> palette.success
                    }

                    AeroTimelineSpineItem(
                        nodeColor = nodeColor,
                        isLastItem = isLast
                    ) {
                        when {
                            stop.foodPoll != null -> {
                                AeroFoodPollCard(
                                    eyebrow = "$timePart • GROUP POLL",
                                    poll = stop.foodPoll,
                                    isMutating = isMutatingStop,
                                    onVoteOption = { optionId -> onVoteFoodPoll(stop.id, optionId) },
                                    onAddOptionClick = { pollForAddOption = stop },
                                    onDeleteClick = { onDeleteStop(stop.id) },
                                    stopIdTagPrefix = "food_poll_${stop.id}",
                                    deleteTestTag = "delete_stop_${stop.id}",
                                    modifier = Modifier.testTag("trip_stop_card_${stop.id}")
                                )
                            }

                            stop.stopType == TripStopType.TRANSIT -> {
                                val transit = stop.transitMeta ?: TransitStopMeta(
                                    badgeLabel = "TRANSIT PASS",
                                    originCode = "AERO",
                                    originLabel = "Origin",
                                    destinationCode = TripAirportLookup.codeFor(trip.destination),
                                    destinationLabel = trip.destination.substringBefore(','),
                                    carrierLine = stop.title.take(18).uppercase(Locale.US),
                                    seatInfo = stop.notes ?: "Offline QR Ready"
                                )
                                AeroTimelineRailCard(
                                    timeLabel = timePart,
                                    transit = transit,
                                    confirmationCode = stop.confirmationCode,
                                    isMutating = isMutatingStop,
                                    onShowQrClick = { qrPreviewStop = stop },
                                    onDeleteClick = { onDeleteStop(stop.id) },
                                    showQrTestTag = "show_qr_${stop.id}",
                                    deleteTestTag = "delete_stop_${stop.id}",
                                    modifier = Modifier.testTag("trip_stop_card_${stop.id}")
                                )
                            }

                            else -> {
                                val eyebrowRight = stop.districtLabel?.ifBlank { null }
                                    ?: if (stop.stopType == TripStopType.HOTEL) "HOTEL" else stop.stopType.displayLabel
                                AeroTimelineStopCard(
                                    eyebrow = "$timePart • $eyebrowRight",
                                    accentColor = nodeColor,
                                    title = stop.title,
                                    notes = stop.notes,
                                    trailingBadge = stop.weatherLabel,
                                    confirmationCode = stop.confirmationCode,
                                    photoTimestamps = stop.photoTimestamps,
                                    exifExtraCount = stop.exifExtraCount,
                                    canStartFoodPoll = stop.stopType == TripStopType.FOOD,
                                    isMutating = isMutatingStop,
                                    onStartFoodPoll = { pollTargetToConvert = stop },
                                    onPhotoStripClick = { onSelectWorkspaceTab(AeroWorkspaceTab.LIVE) },
                                    onDeleteClick = { onDeleteStop(stop.id) },
                                    deleteTestTag = "delete_stop_${stop.id}",
                                    startPollTestTag = "start_food_poll_${stop.id}",
                                    modifier = Modifier.testTag("trip_stop_card_${stop.id}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddStopSheet && activeDay != null) {
        AddStopSheet(
            tripDestination = trip.destination,
            day = activeDay,
            initialFoodPollMode = addStopInitialFoodPoll,
            isSubmitting = isMutatingStop,
            onDismiss = { showAddStopSheet = false },
            onSubmit = { input ->
                showAddStopSheet = false
                onAddStop(activeDay.id, activeDay.tripDate, input)
            }
        )
    }

    pollTargetToConvert?.let { targetStop ->
        StartFoodPollSheet(
            stop = targetStop,
            isSubmitting = isMutatingStop,
            onDismiss = { pollTargetToConvert = null },
            onLaunchPoll = { poll ->
                pollTargetToConvert = null
                onCreateFoodPollForStop(targetStop.id, poll)
            }
        )
    }

    pollForAddOption?.let { targetStop ->
        targetStop.foodPoll?.let { poll ->
            AddPollOptionDialog(
                pollQuestion = poll.question,
                onDismiss = { pollForAddOption = null },
                onConfirm = { newOptionLabel ->
                    pollForAddOption = null
                    onAddFoodPollOption(targetStop.id, newOptionLabel)
                }
            )
        }
    }

    qrPreviewStop?.let { stop ->
        QrPassSheet(
            stop = stop,
            onDismiss = { qrPreviewStop = null }
        )
    }

    if (showShareSheet) {
        ShareTripSheet(
            trip = trip,
            isGenerating = isGeneratingShareLink,
            shareLinkInfo = shareLinkInfo,
            shareError = shareError,
            onGenerateLink = onCreateShareLink,
            onDismiss = { showShareSheet = false }
        )
    }
}
