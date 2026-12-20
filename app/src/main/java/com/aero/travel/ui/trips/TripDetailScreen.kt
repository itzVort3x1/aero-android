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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aero.travel.domain.trips.AddStopInput
import com.aero.travel.domain.trips.OnlineViewer
import com.aero.travel.domain.trips.ShareLinkInfo
import com.aero.travel.domain.trips.TransitStopMeta
import com.aero.travel.domain.trips.TripAirportLookup
import com.aero.travel.domain.trips.TripDay
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripRole
import com.aero.travel.domain.trips.TripStop
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.components.AeroCardReorderStrip
import com.aero.travel.ui.components.AeroFeedbackBanner
import com.aero.travel.ui.components.AeroGlassCard
import com.aero.travel.ui.components.AeroGroupPollCard
import com.aero.travel.ui.components.AeroPinnedWorkspaceShell
import com.aero.travel.ui.components.AeroPresencePillBar
import com.aero.travel.ui.components.AeroReorderDockBar
import com.aero.travel.ui.components.AeroSecondaryButton
import com.aero.travel.ui.components.AeroStatusPill
import com.aero.travel.ui.components.AeroThumbDaySwitcherBar
import com.aero.travel.ui.components.AeroTimelineRailCard
import com.aero.travel.ui.components.AeroTimelineSpineItem
import com.aero.travel.ui.components.AeroTimelineStopCard
import com.aero.travel.ui.components.AeroWorkspaceBottomBar
import com.aero.travel.ui.components.accentColor
import com.aero.travel.ui.components.pollCardMetadataTag
import com.aero.travel.ui.components.visualSpec
import com.aero.travel.ui.navigation.AeroWorkspaceTab
import com.aero.travel.ui.theme.AeroTextStyles
import com.aero.travel.ui.theme.AeroTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class StopSheetMode {
    DETAIL,
    EDIT
}

/**
 * 2. Plan Spatial Timeline (and workspace router for Map / Live / Vault) matching ui_2_spatial_timeline.
 * Rest cards stay serene; tapping any stop opens progressive-disclosure Stop Detail -> Edit (`2b` -> `2c`),
 * while long-pressing enters Calm Reorder Mode (`2d`).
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
    onVotePoll: (stopId: String, optionId: String) -> Unit = { _, _ -> },
    onAddPollOption: (stopId: String, optionLabel: String) -> Unit = { _, _ -> },
    onEditStop: (stop: TripStop, targetDayId: String, targetDayDateIso: String, input: AddStopInput) -> Unit = { _, _, _, _ -> },
    onMoveStopInDay: (stopId: String, delta: Int) -> Unit = { _, _ -> },
    deletedStopUndo: DeletedStopSnapshot? = null,
    onUndoDeleteStop: () -> Unit = {},
    onDismissUndoDelete: () -> Unit = {},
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
    var showAddStopSheet by remember { mutableStateOf(false) }
    var addStopInitialPollMode by remember { mutableStateOf(false) }
    var inspectedStopId by remember { mutableStateOf<String?>(null) }
    var sheetMode by remember { mutableStateOf(StopSheetMode.DETAIL) }
    var isReorderMode by remember { mutableStateOf(false) }
    var qrPreviewStop by remember { mutableStateOf<TripStop?>(null) }
    var showShareSheet by remember { mutableStateOf(false) }
    var pollForAddOption by remember { mutableStateOf<TripStop?>(null) }

    val inspectedStop = inspectedStopId?.let { id -> trip.stops.firstOrNull { it.id == id } }
    val activeDayIndex = remember(trip.days, selectedDayId) {
        trip.days.indexOfFirst { it.id == selectedDayId }.coerceAtLeast(0)
    }
    val activeDay: TripDay? = trip.days.getOrNull(activeDayIndex)
    val dayStops: List<TripStop> = remember(trip.stops, activeDay?.id) {
        if (activeDay != null) trip.stops.filter { it.dayId == activeDay.id }.sortedBy { it.sortOrder }
        else trip.stops
    }

    when (activeTab) {
        AeroWorkspaceTab.MAP -> TripMapScreen(
            trip = trip,
            selectedDayId = activeDay?.id,
            onSelectWorkspaceTab = onSelectWorkspaceTab,
            modifier = modifier
        )

        AeroWorkspaceTab.LIVE -> TripLiveScreen(
            trip = trip,
            onlineViewers = onlineViewers,
            onSelectWorkspaceTab = onSelectWorkspaceTab,
            modifier = modifier
        )

        AeroWorkspaceTab.VAULT -> TripVaultScreen(
            trip = trip,
            isMutatingStop = isMutatingStop,
            onVotePoll = onVotePoll,
            onShowQrPass = { qrPreviewStop = it },
            onOpenByoAi = onOpenByoAi,
            onOpenNewPoll = {
                inspectedStopId = null
                addStopInitialPollMode = true
                showAddStopSheet = true
            },
            onSelectWorkspaceTab = onSelectWorkspaceTab,
            modifier = modifier
        )

        AeroWorkspaceTab.TRIPS, AeroWorkspaceTab.PLAN -> PlanTimelineScaffold(
            trip = trip,
            activeDay = activeDay,
            activeDayIndex = activeDayIndex,
            dayStops = dayStops,
            isReorderMode = isReorderMode,
            isMutatingStop = isMutatingStop,
            bannerMessage = bannerMessage,
            isBannerError = isBannerError,
            deletedStopUndo = deletedStopUndo,
            onlineViewers = onlineViewers,
            backButtonLabel = backButtonLabel,
            backButtonTestTag = backButtonTestTag,
            fallbackOnlineText = fallbackOnlineText,
            onDismissBanner = onDismissBanner,
            onBackToTrips = onBackToTrips,
            onSelectDay = { dayId ->
                isReorderMode = false
                onSelectDay(dayId)
            },
            onVotePoll = onVotePoll,
            onMoveStopInDay = onMoveStopInDay,
            onSetReorderMode = { isReorderMode = it },
            onUndoDeleteStop = onUndoDeleteStop,
            onDismissUndoDelete = onDismissUndoDelete,
            onSelectWorkspaceTab = { tab ->
                isReorderMode = false
                onSelectWorkspaceTab(tab)
            },
            onOpenShareSheet = {
                onDismissShareState()
                showShareSheet = true
            },
            onOpenAddStopSheet = { pollMode ->
                inspectedStopId = null
                addStopInitialPollMode = pollMode
                showAddStopSheet = true
            },
            onShowQrPass = { qrPreviewStop = it },
            onRequestAddPollOption = { pollForAddOption = it },
            onInspectStop = { stop ->
                sheetMode = StopSheetMode.DETAIL
                inspectedStopId = stop.id
            },
            modifier = modifier
        )
    }

    if (inspectedStop != null) {
        val stopDay = trip.days.firstOrNull { it.id == inspectedStop.dayId } ?: activeDay
        if (stopDay != null) {
            val stopDayIdx = trip.days.indexOfFirst { it.id == stopDay.id }
            val moveTargetDay = trip.days.getOrNull(stopDayIdx + 1) ?: trip.days.getOrNull(stopDayIdx - 1)
            StopDetailSheet(
                stop = inspectedStop,
                day = stopDay,
                days = trip.days,
                tripDestination = trip.destination,
                moveTargetDay = moveTargetDay,
                isEditMode = sheetMode == StopSheetMode.EDIT,
                isMutating = isMutatingStop,
                onDismiss = {
                    inspectedStopId = null
                    sheetMode = StopSheetMode.DETAIL
                },
                onEditClick = { sheetMode = StopSheetMode.EDIT },
                onBackToDetail = { sheetMode = StopSheetMode.DETAIL },
                onStartReorder = {
                    inspectedStopId = null
                    sheetMode = StopSheetMode.DETAIL
                    isReorderMode = true
                },
                onMoveToDay = { nextDay ->
                    inspectedStopId = null
                    sheetMode = StopSheetMode.DETAIL
                    onEditStop(
                        inspectedStop,
                        nextDay.id,
                        nextDay.tripDate,
                        inspectedStop.toUpsertInput(districtOverride = nextDay.label.uppercase())
                    )
                },
                onDeleteClick = {
                    inspectedStopId = null
                    sheetMode = StopSheetMode.DETAIL
                    onDeleteStop(inspectedStop.id)
                },
                onSaveEdit = { targetDayId, targetDayDateIso, input ->
                    val target = inspectedStop
                    inspectedStopId = null
                    sheetMode = StopSheetMode.DETAIL
                    onEditStop(target, targetDayId, targetDayDateIso, input)
                },
                onOpenMap = {
                    inspectedStopId = null
                    sheetMode = StopSheetMode.DETAIL
                    onSelectWorkspaceTab(AeroWorkspaceTab.MAP)
                },
                onShowQr = {
                    inspectedStopId = null
                    sheetMode = StopSheetMode.DETAIL
                    qrPreviewStop = inspectedStop
                },
                onOpenPhotos = {
                    inspectedStopId = null
                    sheetMode = StopSheetMode.DETAIL
                    onSelectWorkspaceTab(AeroWorkspaceTab.LIVE)
                }
            )
        }
    }

    if (showAddStopSheet && activeDay != null) {
        AddStopSheet(
            tripDestination = trip.destination,
            day = activeDay,
            days = trip.days,
            initialPollMode = addStopInitialPollMode,
            isSubmitting = isMutatingStop,
            onDismiss = { showAddStopSheet = false },
            onSubmit = { targetDayId, targetDayDateIso, input ->
                showAddStopSheet = false
                onAddStop(targetDayId, targetDayDateIso, input)
            }
        )
    }

    pollForAddOption?.let { targetStop ->
        targetStop.groupPoll?.let { poll ->
            AddPollOptionDialog(
                stopType = targetStop.stopType,
                pollQuestion = poll.question,
                onDismiss = { pollForAddOption = null },
                onConfirm = { newOptionLabel ->
                    pollForAddOption = null
                    onAddPollOption(targetStop.id, newOptionLabel)
                }
            )
        }
    }

    qrPreviewStop?.let { stop ->
        QrPassSheet(stop = stop, onDismiss = { qrPreviewStop = null })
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

@Composable
private fun PlanTimelineScaffold(
    trip: TripDetail,
    activeDay: TripDay?,
    activeDayIndex: Int,
    dayStops: List<TripStop>,
    isReorderMode: Boolean,
    isMutatingStop: Boolean,
    bannerMessage: String?,
    isBannerError: Boolean,
    deletedStopUndo: DeletedStopSnapshot?,
    onlineViewers: List<OnlineViewer>,
    backButtonLabel: String,
    backButtonTestTag: String,
    fallbackOnlineText: String,
    onDismissBanner: () -> Unit,
    onBackToTrips: () -> Unit,
    onSelectDay: (String) -> Unit,
    onVotePoll: (String, String) -> Unit,
    onMoveStopInDay: (String, Int) -> Unit,
    onSetReorderMode: (Boolean) -> Unit,
    onUndoDeleteStop: () -> Unit,
    onDismissUndoDelete: () -> Unit,
    onSelectWorkspaceTab: (AeroWorkspaceTab) -> Unit,
    onOpenShareSheet: () -> Unit,
    onOpenAddStopSheet: (pollMode: Boolean) -> Unit,
    onShowQrPass: (TripStop) -> Unit,
    onRequestAddPollOption: (TripStop) -> Unit,
    onInspectStop: (TripStop) -> Unit,
    modifier: Modifier = Modifier
) {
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
            if (deletedStopUndo != null) {
                UndoDeleteBanner(
                    stopTitle = deletedStopUndo.stop.title,
                    onUndo = onUndoDeleteStop,
                    onDismiss = onDismissUndoDelete
                )
            }
            if (isReorderMode) {
                AeroReorderDockBar(
                    isBusy = isMutatingStop,
                    onAddStopClick = { onOpenAddStopSheet(false) },
                    onDoneClick = { onSetReorderMode(false) }
                )
            } else if (activeDay != null) {
                AeroThumbDaySwitcherBar(
                    dayNumber = activeDay.dayNumber,
                    dayLabel = activeDay.label,
                    dayDateLabel = dayDateShort,
                    canGoPrev = activeDayIndex > 0,
                    canGoNext = activeDayIndex < trip.days.lastIndex,
                    isBusy = isMutatingStop,
                    onPrevDay = { trip.days.getOrNull(activeDayIndex - 1)?.let { onSelectDay(it.id) } },
                    onNextDay = { trip.days.getOrNull(activeDayIndex + 1)?.let { onSelectDay(it.id) } },
                    onAddStopClick = { onOpenAddStopSheet(false) }
                )
            }
            AeroWorkspaceBottomBar(
                activeTab = AeroWorkspaceTab.PLAN,
                onSelectTab = onSelectWorkspaceTab
            )
        }
    ) {
        PlanHeaderBar(
            trip = trip,
            isMutatingStop = isMutatingStop,
            backButtonLabel = backButtonLabel,
            backButtonTestTag = backButtonTestTag,
            onBackToTrips = onBackToTrips,
            onOpenShareSheet = onOpenShareSheet
        )

        AeroPresencePillBar(
            onlineViewers = onlineViewers,
            stopCount = dayStops.size,
            weatherSummary = dayWeather,
            fallbackOnlineText = fallbackOnlineText,
            reorderDayNumber = if (isReorderMode) activeDay?.dayNumber else null,
            onDoneReorder = { onSetReorderMode(false) },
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
            EmptyDayPlanCard(
                dayLabel = activeDay?.label ?: "this day",
                onAddGroupPoll = { onOpenAddStopSheet(true) }
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                dayStops.forEachIndexed { index, stop ->
                    TimelineStopRow(
                        trip = trip,
                        stop = stop,
                        isFirst = index == 0,
                        isLast = index == dayStops.lastIndex,
                        isReorderMode = isReorderMode,
                        isMutating = isMutatingStop,
                        nodeColor = stop.stopType.accentColor(),
                        onVotePoll = onVotePoll,
                        onShowQrPass = onShowQrPass,
                        onAddPollOption = onRequestAddPollOption,
                        onInspectStop = onInspectStop,
                        onStartReorder = { onSetReorderMode(true) },
                        onMoveStop = { delta -> onMoveStopInDay(stop.id, delta) }
                    )
                }
            }
        }
    }
}

@Composable
private fun UndoDeleteBanner(
    stopTitle: String,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = AeroTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSolid,
        tonalElevation = 0.dp,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, palette.warning),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("undo_delete_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Removed $stopTitle",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onUndo,
                    shape = RoundedCornerShape(10.dp),
                    color = palette.glow,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .testTag("undo_delete_button")
                ) {
                    Text(
                        text = "UNDO",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Transparent,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = palette.mutedText, modifier = Modifier.padding(6.dp))
                }
            }
        }
    }
}

@Composable
private fun PlanHeaderBar(
    trip: TripDetail,
    isMutatingStop: Boolean,
    backButtonLabel: String,
    backButtonTestTag: String,
    onBackToTrips: () -> Unit,
    onOpenShareSheet: () -> Unit
) {
    val palette = AeroTheme.colors
    AeroTripHeaderChrome(
        eyebrow = trip.headerCoordinatesEyebrow(),
        title = trip.title,
        statusLabel = if (isMutatingStop) "SYNCING..." else "SYNCED • OFFLINE READY",
        statusColor = if (isMutatingStop) palette.accent else palette.success,
        backButtonLabel = backButtonLabel,
        backButtonTestTag = backButtonTestTag,
        onBackToTrips = onBackToTrips,
        onOpenShareSheet = onOpenShareSheet
    )
}

/**
 * Shared top navigation bar + destination/title header chrome reused between
 * loaded [TripDetailScreen] and its content-matched [TripDetailLoadingScreen] skeleton.
 */
@Composable
internal fun AeroTripHeaderChrome(
    eyebrow: String,
    title: String?,
    statusLabel: String,
    statusColor: Color,
    backButtonLabel: String,
    backButtonTestTag: String,
    onBackToTrips: () -> Unit,
    onOpenShareSheet: (() -> Unit)?,
    titleSkeletonContent: (@Composable () -> Unit)? = null,
    shareSkeletonContent: (@Composable () -> Unit)? = null
) {
    val palette = AeroTheme.colors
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
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                Text(backButtonLabel.removePrefix("← "), style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = palette.primaryText)
            }
        }

        AeroStatusPill(
            label = statusLabel,
            indicatorColor = statusColor
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = eyebrow,
                style = AeroTextStyles.telemetryMono,
                color = palette.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Black),
                    color = palette.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                titleSkeletonContent?.invoke()
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (onOpenShareSheet != null) {
            Surface(
                onClick = onOpenShareSheet,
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
                    Text("Share", style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), color = palette.primaryText)
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.warning, modifier = Modifier.size(14.dp))
                }
            }
        } else {
            shareSkeletonContent?.invoke()
        }
    }
}

@Composable
private fun EmptyDayPlanCard(dayLabel: String, onAddGroupPoll: () -> Unit) {
    val palette = AeroTheme.colors
    AeroGlassCard(shape = AeroTheme.shapes.hero) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("No stops planned on $dayLabel yet", style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
            Text(
                text = "Add a stop for any category, or flip on Group Poll to vote with your travel crew.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText
            )
            AeroSecondaryButton(
                onClick = onAddGroupPoll,
                modifier = Modifier.testTag("empty_day_poll_button")
            ) {
                Icon(Icons.Rounded.HowToVote, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("+ Add Group Poll", style = MaterialTheme.typography.labelLarge, color = palette.primaryText)
            }
        }
    }
}

@Composable
private fun TimelineStopRow(
    trip: TripDetail,
    stop: TripStop,
    isFirst: Boolean,
    isLast: Boolean,
    isReorderMode: Boolean,
    isMutating: Boolean,
    nodeColor: Color,
    onVotePoll: (String, String) -> Unit,
    onShowQrPass: (TripStop) -> Unit,
    onAddPollOption: (TripStop) -> Unit,
    onInspectStop: (TripStop) -> Unit,
    onStartReorder: () -> Unit,
    onMoveStop: (Int) -> Unit
) {
    val timePart = stop.formattedTimeHhMm()
    val spec = stop.stopType.visualSpec()
    val reorderControls: (@Composable () -> Unit)? = if (isReorderMode) {
        {
            AeroCardReorderStrip(
                canMoveUp = !isFirst,
                canMoveDown = !isLast,
                isBusy = isMutating,
                onMoveUp = { onMoveStop(-1) },
                onMoveDown = { onMoveStop(1) },
                moveUpTestTag = "reorder_up_${stop.id}",
                moveDownTestTag = "reorder_down_${stop.id}"
            )
        }
    } else {
        null
    }
    val onTapCard = if (!isMutating && !isReorderMode) { { onInspectStop(stop) } } else null
    val onLongPressCard = if (!isMutating && !isReorderMode) onStartReorder else null

    AeroTimelineSpineItem(nodeColor = nodeColor, isLastItem = isLast) {
        when {
            stop.groupPoll != null -> {
                AeroGroupPollCard(
                    eyebrow = "$timePart • ${spec.pollEyebrowTag}",
                    accentColor = nodeColor,
                    categoryIcon = spec.icon,
                    poll = stop.groupPoll,
                    notes = stop.notes,
                    metadataTag = stop.pollCardMetadataTag(),
                    onVoteOption = { optionId -> onVotePoll(stop.id, optionId) },
                    onAddOptionClick = { onAddPollOption(stop) },
                    onCardClick = onTapCard,
                    onLongClick = onLongPressCard,
                    reorderControls = reorderControls,
                    stopIdTagPrefix = "poll_${stop.id}",
                    modifier = Modifier.testTag("trip_stop_card_${stop.id}")
                )
            }

            stop.stopType == TripStopType.TRANSIT -> {
                val transit = stop.transitMeta ?: TransitStopMeta(
                    badgeLabel = "RAIL PASS",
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
                    onShowQrClick = { onShowQrPass(stop) },
                    onCardClick = onTapCard,
                    onLongClick = onLongPressCard,
                    reorderControls = reorderControls,
                    showQrTestTag = "show_qr_${stop.id}",
                    modifier = Modifier.testTag("trip_stop_card_${stop.id}")
                )
            }

            else -> {
                AeroTimelineStopCard(
                    eyebrow = "$timePart • ${stop.stopType.displayLabel}",
                    accentColor = nodeColor,
                    title = stop.title,
                    notes = stop.notes,
                    trailingBadge = stop.weatherLabel,
                    confirmationCode = stop.confirmationCode,
                    photoTimestamps = stop.photoTimestamps,
                    exifExtraCount = stop.exifExtraCount,
                    onCardClick = onTapCard,
                    onLongClick = onLongPressCard,
                    reorderControls = reorderControls,
                    modifier = Modifier.testTag("trip_stop_card_${stop.id}")
                )
            }
        }
    }
}
