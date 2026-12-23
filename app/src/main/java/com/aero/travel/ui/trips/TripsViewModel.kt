package com.aero.travel.ui.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aero.travel.data.trips.AiDraftParser
import com.aero.travel.data.trips.DraftParseResult
import com.aero.travel.data.trips.SampleRouteCatalog
import com.aero.travel.domain.trips.AddStopInput
import com.aero.travel.domain.trips.GroupPoll
import com.aero.travel.domain.trips.PromptCatalog
import com.aero.travel.domain.trips.SampleRouteTemplate
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripRepository
import com.aero.travel.domain.trips.TripRole
import com.aero.travel.domain.trips.TripStop
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Coordinates Empty/Trips Deck loading, Blank Trip creation, 1-tap Sample Route cloning,
 * the 3-step BYO-AI (Claude/ChatGPT) wizard, and live Trip Detail stop mutations.
 */
class TripsViewModel(
    private val tripRepository: TripRepository,
    initialActiveTrip: TripDetail? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TripsUiState(
            trips = if (initialActiveTrip != null) listOf(initialActiveTrip.toSummary()) else emptyList(),
            activeTripDetail = initialActiveTrip,
            selectedDetailDayId = initialActiveTrip?.days?.firstOrNull()?.id
        )
    )
    val uiState: StateFlow<TripsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            tripRepository.trips.collect { list ->
                _uiState.update { it.copy(trips = list) }
            }
        }
    }

    fun onRefreshTrips() {
        if (_uiState.value.isRefreshingTrips) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingTrips = true, bannerMessage = null) }
            tripRepository.refreshTrips().fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            isRefreshingTrips = false,
                            trips = list
                        )
                    }
                    if (_uiState.value.activeTripDetail == null && list.isNotEmpty()) {
                        openTrip(list.first().id)
                    }
                    syncByoPromptCatalogIfOnline(refreshPromptAfter = false)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isRefreshingTrips = false,
                            bannerMessage = err.message ?: "Unable to sync trips offline.",
                            isBannerError = true
                        )
                    }
                }
            )
        }
    }

    fun onDismissTripsBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    // --- Blank Trip Sheet ---

    fun openBlankTripSheet() {
        val defaultStart = LocalDate.now().plusDays(14)
        _uiState.update {
            it.copy(
                showBlankTripSheet = true,
                blankTitle = "",
                blankDestination = "",
                blankStartDate = defaultStart.toString(),
                blankEndDate = defaultStart.plusDays(4).toString(),
                blankTripError = null
            )
        }
    }

    fun dismissBlankTripSheet() {
        if (_uiState.value.isCreatingBlankTrip) return
        _uiState.update { it.copy(showBlankTripSheet = false, blankTripError = null) }
    }

    fun onBlankTitleChange(value: String) {
        _uiState.update { it.copy(blankTitle = value, blankTripError = null) }
    }

    fun onBlankDestinationChange(value: String) {
        _uiState.update { it.copy(blankDestination = value, blankTripError = null) }
    }

    fun onBlankStartDateChange(value: String) {
        _uiState.update { state ->
            state.copy(
                blankStartDate = value,
                blankEndDate = coerceEndDateAfterStart(value, state.blankEndDate),
                blankTripError = null
            )
        }
    }

    fun onBlankEndDateChange(value: String) {
        _uiState.update { it.copy(blankEndDate = value, blankTripError = null) }
    }

    fun onDismissBlankTripError() {
        _uiState.update { it.copy(blankTripError = null) }
    }

    fun onSubmitBlankTrip(onTripCreated: (TripDetail) -> Unit) {
        val state = _uiState.value
        if (state.isCreatingBlankTrip) return

        val title = state.blankTitle.trim()
        val dest = state.blankDestination.trim()
        val start = runCatching { LocalDate.parse(state.blankStartDate) }.getOrNull()
        val end = runCatching { LocalDate.parse(state.blankEndDate) }.getOrNull()

        val validationError = when {
            title.isEmpty() -> "Enter a trip title (for example, Summer in Kyoto)."
            dest.isEmpty() -> "Enter a destination city or region."
            start == null || end == null -> "Select valid ISO start and end dates."
            end.isBefore(start) -> "End date must be on or after the start date."
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(blankTripError = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingBlankTrip = true, blankTripError = null) }
            tripRepository.createBlankTrip(title, dest, state.blankStartDate, state.blankEndDate).fold(
                onSuccess = { detail ->
                    _uiState.update {
                        it.copy(
                            isCreatingBlankTrip = false,
                            showBlankTripSheet = false,
                            activeTripDetail = detail,
                            selectedDetailDayId = detail.days.firstOrNull()?.id,
                            detailBannerMessage = null
                        )
                    }
                    refreshPresence(detail.id)
                    onTripCreated(detail)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isCreatingBlankTrip = false,
                            blankTripError = err.message ?: "Failed to create trip."
                        )
                    }
                }
            )
        }
    }

    // --- 1-Tap Sample Route Clone ---

    fun onCloneSampleRoute(template: SampleRouteTemplate, onTripCloned: (TripDetail) -> Unit) {
        if (_uiState.value.cloningTemplateId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(cloningTemplateId = template.id, bannerMessage = null) }
            tripRepository.importDraft(template.draftTrip).fold(
                onSuccess = { detail ->
                    _uiState.update {
                        it.copy(
                            cloningTemplateId = null,
                            activeTripDetail = detail,
                            selectedDetailDayId = detail.days.firstOrNull()?.id,
                            detailBannerMessage = "Cloned ${detail.title} (${detail.stops.size} stops)",
                            isDetailBannerError = false
                        )
                    }
                    refreshPresence(detail.id)
                    onTripCloned(detail)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            cloningTemplateId = null,
                            bannerMessage = err.message ?: "Unable to clone sample route right now.",
                            isBannerError = true
                        )
                    }
                }
            )
        }
    }

    // --- BYO-AI Wizard (Step 1 -> 2 -> 3) ---

    fun openByoAiWizard(initialStep: ByoAiStep = ByoAiStep.REDIRECT) {
        val state = _uiState.value
        val bundle = AiDraftParser.buildOfflinePrompt(
            destination = state.byoDestination,
            startDate = state.byoStartDate,
            endDate = state.byoEndDate,
            categories = state.byoCategories,
            selections = state.byoSelections
        )
        _uiState.update {
            it.copy(
                byoStep = initialStep,
                byoPromptBundle = bundle,
                byoError = null
            )
        }
        viewModelScope.launch {
            val cached = runCatching { tripRepository.loadCachedPromptCatalog() }.getOrNull()
            if (cached != null && cached.categories.isNotEmpty()) {
                applyPromptCatalog(cached)
            }
        }
        syncByoPromptCatalogIfOnline(refreshPromptAfter = true)
    }

    fun onSharedAiTextReceived(sharedText: String) {
        val parsed = AiDraftParser.parseDraft(sharedText)
        _uiState.update {
            it.copy(
                byoStep = ByoAiStep.SHARE,
                byoRawSharedText = sharedText,
                byoReceivedFromShare = true,
                byoParseResult = parsed,
                byoError = null
            )
        }
    }

    fun onSelectByoStep(step: ByoAiStep) {
        if (step == ByoAiStep.EDIT && _uiState.value.byoEditableDraft == null) {
            val currentParse = _uiState.value.byoParseResult
            if (currentParse is DraftParseResult.Success) {
                onHydrateAndOpenStep3()
                return
            }
        }
        _uiState.update { it.copy(byoStep = step, byoError = null) }
    }

    fun onByoDestinationChange(value: String) {
        updateByoPromptInputs { it.copy(byoDestination = value) }
    }

    fun onByoStartDateChange(value: String) {
        updateByoPromptInputs { state ->
            state.copy(
                byoStartDate = value,
                byoEndDate = coerceEndDateAfterStart(value, state.byoEndDate)
            )
        }
    }

    fun onByoEndDateChange(value: String) {
        updateByoPromptInputs { it.copy(byoEndDate = value) }
    }

    fun onSelectByoCategoryOption(categoryKey: String, optionId: String) {
        updateByoPromptInputs { state ->
            val category = state.byoCategories.firstOrNull { it.key == categoryKey }
                ?: return@updateByoPromptInputs state
            val nextSelected = category.toggleOption(
                currentSelectedIds = state.byoSelections[categoryKey].orEmpty(),
                optionId = optionId
            )
            state.copy(byoSelections = state.byoSelections + (categoryKey to nextSelected))
        }
    }

    fun onLaunchedExternalAi() {
        refreshPromptFromBackendIfOnline()
        _uiState.update { it.copy(byoStep = ByoAiStep.SHARE, byoReceivedFromShare = false) }
    }

    fun onByoRawTextChange(value: String) {
        val parsed = AiDraftParser.parseDraft(value)
        _uiState.update {
            it.copy(
                byoRawSharedText = value,
                byoParseResult = parsed,
                byoError = null
            )
        }
    }

    fun onLoadSampleAiReply() {
        val sample = SampleRouteCatalog.defaultClaudeSampleResponse()
        onByoRawTextChange(sample)
    }

    fun onSimulateForgotJson() {
        val proseOnly = "Day 1: Morning bamboo grove walk, afternoon Nishiki market crawl, evening Gion lanterns."
        onByoRawTextChange(proseOnly)
    }

    fun onHydrateAndOpenStep3() {
        val parsed = _uiState.value.byoParseResult
        if (parsed !is DraftParseResult.Success) {
            _uiState.update { it.copy(byoError = "Parse a valid ```json itinerary first.") }
            return
        }
        val firstDayNum = parsed.draft.days.firstOrNull()?.dayNumber ?: 1
        _uiState.update {
            it.copy(
                byoEditableDraft = parsed.draft,
                byoSelectedEditDay = firstDayNum,
                byoStep = ByoAiStep.EDIT,
                byoError = null
            )
        }
    }

    fun onSelectEditDay(dayNumber: Int) {
        _uiState.update { it.copy(byoSelectedEditDay = dayNumber) }
    }

    fun onDraftTitleChange(title: String) {
        _uiState.update { state ->
            state.copy(byoEditableDraft = state.byoEditableDraft?.copy(title = title))
        }
    }

    fun onMoveDraftStop(dayNumber: Int, index: Int, delta: Int) {
        _uiState.update { state ->
            state.copy(byoEditableDraft = state.byoEditableDraft?.withDayStopMoved(dayNumber, index, delta))
        }
    }

    fun onUpdateDraftStop(dayNumber: Int, localId: String, title: String, notes: String?) {
        _uiState.update { state ->
            state.copy(byoEditableDraft = state.byoEditableDraft?.withDayStopUpdated(dayNumber, localId, title, notes))
        }
    }

    fun onRemoveDraftStop(dayNumber: Int, localId: String) {
        _uiState.update { state ->
            state.copy(byoEditableDraft = state.byoEditableDraft?.withDayStopRemoved(dayNumber, localId))
        }
    }

    fun onSaveByoDraft(onTripSaved: (TripDetail) -> Unit) {
        val state = _uiState.value
        val draft = state.byoEditableDraft
        if (state.isSavingByoTrip || draft == null) return
        if (draft.title.trim().isEmpty()) {
            _uiState.update { it.copy(byoError = "Trip title cannot be blank.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingByoTrip = true, byoError = null) }
            tripRepository.importDraft(draft.copy(title = draft.title.trim())).fold(
                onSuccess = { saved ->
                    _uiState.update {
                        it.copy(
                            isSavingByoTrip = false,
                            activeTripDetail = saved,
                            selectedDetailDayId = saved.days.firstOrNull()?.id,
                            byoRawSharedText = "",
                            byoEditableDraft = null,
                            byoStep = ByoAiStep.REDIRECT,
                            detailBannerMessage = "Saved ${saved.title} (${saved.stops.size} stops)",
                            isDetailBannerError = false
                        )
                    }
                    refreshPresence(saved.id)
                    onTripSaved(saved)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSavingByoTrip = false,
                            byoError = err.message ?: "Failed to save AI draft to AERO backend."
                        )
                    }
                }
            )
        }
    }

    fun onDismissByoError() {
        _uiState.update { it.copy(byoError = null) }
    }

    // --- Active Trip Detail ---

    fun ensureTripLoaded(tripId: String) {
        if (_uiState.value.activeTripDetail?.id == tripId) return
        openTrip(tripId)
    }

    fun showNoTripsYetNotice(message: String) {
        _uiState.update {
            it.copy(
                bannerMessage = message,
                isBannerError = false
            )
        }
    }

    fun openTrip(tripId: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingDetail = true,
                    detailBannerMessage = null,
                    deletedStopUndo = null,
                    onlineViewers = emptyList()
                )
            }
            tripRepository.getTripDetail(tripId).fold(
                onSuccess = { detail ->
                    _uiState.update {
                        it.copy(
                            isLoadingDetail = false,
                            activeTripDetail = detail,
                            selectedDetailDayId = detail.days.firstOrNull()?.id
                        )
                    }
                    refreshPresence(detail.id)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingDetail = false,
                            detailBannerMessage = err.message ?: "Could not load trip stops.",
                            isDetailBannerError = true
                        )
                    }
                }
            )
        }
    }

    fun refreshActiveTripPresence() {
        val tripId = _uiState.value.activeTripDetail?.id ?: return
        refreshPresence(tripId)
    }

    private fun refreshPresence(tripId: String) {
        viewModelScope.launch {
            val viewers = tripRepository.pingPresence(tripId, "timeline")
            _uiState.update { it.copy(onlineViewers = viewers) }
        }
    }

    fun onVotePoll(stopId: String, optionId: String) {
        val currentTrip = _uiState.value.activeTripDetail ?: return
        _uiState.update { it.copy(activeTripDetail = currentTrip.withPollVote(stopId, optionId)) }

        viewModelScope.launch {
            tripRepository.voteGroupPoll(currentTrip.id, stopId, optionId).fold(
                onSuccess = { updated ->
                    _uiState.update { it.copy(activeTripDetail = updated) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            detailBannerMessage = err.message ?: "Saved vote locally; offline queue pending.",
                            isDetailBannerError = false
                        )
                    }
                }
            )
        }
    }

    fun onAddPollOption(stopId: String, optionLabel: String) {
        val currentTrip = _uiState.value.activeTripDetail ?: return
        val stop = currentTrip.stops.firstOrNull { it.id == stopId } ?: return
        val updatedPoll = stop.groupPoll?.withAddedOption(optionLabel) ?: return
        if (updatedPoll == stop.groupPoll) return

        upsertPollOnStop(
            trip = currentTrip,
            stop = stop,
            poll = updatedPoll,
            titleOverride = stop.title,
            districtOverride = stop.districtLabel,
            successMessage = "Added option \"$optionLabel\" to poll",
            failureFallback = "Could not add poll option."
        )
    }

    fun onEditStop(
        stop: TripStop,
        targetDayId: String,
        targetDayDateIso: String,
        input: AddStopInput
    ) {
        val currentTrip = _uiState.value.activeTripDetail ?: return
        if (input.title.trim().isEmpty()) return

        if (targetDayId != stop.dayId) {
            executeStopMutation(
                trip = currentTrip,
                selectedDayId = targetDayId,
                successMessage = "Moved \"${input.title.trim()}\" to new day",
                failureFallback = "Failed to move stop."
            ) {
                tripRepository.moveStopToDay(
                    tripId = currentTrip.id,
                    stop = stop,
                    targetDayId = targetDayId,
                    targetDayDateIso = targetDayDateIso,
                    input = input
                )
            }
            return
        }

        saveStopMutation(
            trip = currentTrip,
            dayId = stop.dayId,
            dayDateIso = targetDayDateIso,
            stopId = stop.id,
            sortOrder = stop.sortOrder,
            input = input,
            selectedDayId = null,
            successMessage = "Updated \"${input.title.trim()}\"",
            failureFallback = "Failed to update stop."
        )
    }

    fun onMoveStopInDay(stopId: String, delta: Int) {
        val currentTrip = _uiState.value.activeTripDetail ?: return
        val targetStop = currentTrip.stops.firstOrNull { it.id == stopId } ?: return
        val dayStops = currentTrip.stops.filter { it.dayId == targetStop.dayId }.sortedBy { it.sortOrder }
        val index = dayStops.indexOfFirst { it.id == stopId }
        val nextIndex = index + delta
        if (index !in dayStops.indices || nextIndex !in dayStops.indices) return

        val reordered = dayStops.toMutableList()
        val item = reordered.removeAt(index)
        reordered.add(nextIndex, item)
        val reorderedIds = reordered.map { it.id }
        val orderById = reorderedIds.withIndex().associate { it.value to it.index }
        val optimisticStops = currentTrip.stops.map { s ->
            if (s.dayId == targetStop.dayId) orderById[s.id]?.let { s.copy(sortOrder = it) } ?: s else s
        }
        _uiState.update { it.copy(activeTripDetail = currentTrip.copy(stops = optimisticStops)) }

        executeStopMutation(
            trip = currentTrip.copy(stops = optimisticStops),
            selectedDayId = null,
            successMessage = null,
            failureFallback = "Failed to reorder stops."
        ) {
            tripRepository.reorderDayStops(currentTrip.id, targetStop.dayId, reorderedIds)
        }
    }

    private fun upsertPollOnStop(
        trip: TripDetail,
        stop: TripStop,
        poll: GroupPoll,
        titleOverride: String,
        districtOverride: String?,
        successMessage: String,
        failureFallback: String
    ) {
        val day = trip.days.firstOrNull { it.id == stop.dayId } ?: return
        val input = stop.toUpsertInput(
            groupPollOverride = poll,
            titleOverride = titleOverride,
            districtOverride = districtOverride
        )
        saveStopMutation(
            trip = trip,
            dayId = day.id,
            dayDateIso = day.tripDate,
            stopId = stop.id,
            sortOrder = stop.sortOrder,
            input = input,
            selectedDayId = null,
            successMessage = successMessage,
            failureFallback = failureFallback
        )
    }

    fun onCreateShareLink(role: TripRole) {
        val currentTrip = _uiState.value.activeTripDetail ?: return
        if (_uiState.value.isGeneratingShareLink) return

        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingShareLink = true, shareError = null) }
            tripRepository.createShareLink(currentTrip.id, role).fold(
                onSuccess = { info ->
                    _uiState.update { it.copy(isGeneratingShareLink = false, shareLinkInfo = info) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isGeneratingShareLink = false,
                            shareError = err.message ?: "Unable to generate share link offline."
                        )
                    }
                }
            )
        }
    }

    fun onDismissShareState() {
        _uiState.update { it.copy(shareLinkInfo = null, shareError = null) }
    }

    fun onSelectDetailDay(dayId: String) {
        _uiState.update { it.copy(selectedDetailDayId = dayId) }
    }

    fun onAddStop(dayId: String, dayDateIso: String, input: AddStopInput) {
        val currentTrip = _uiState.value.activeTripDetail ?: return
        if (input.title.trim().isEmpty()) return
        val nextOrder = currentTrip.stops.count { it.dayId == dayId }

        saveStopMutation(
            trip = currentTrip,
            dayId = dayId,
            dayDateIso = dayDateIso,
            stopId = null,
            sortOrder = nextOrder,
            input = input,
            selectedDayId = dayId,
            successMessage = "Added \"${input.title.trim()}\" to schedule",
            failureFallback = "Failed to add stop."
        )
    }

    private fun saveStopMutation(
        trip: TripDetail,
        dayId: String,
        dayDateIso: String,
        stopId: String?,
        sortOrder: Int,
        input: AddStopInput,
        selectedDayId: String?,
        successMessage: String?,
        failureFallback: String
    ) {
        executeStopMutation(
            trip = trip,
            selectedDayId = selectedDayId,
            successMessage = successMessage,
            failureFallback = failureFallback
        ) {
            tripRepository.upsertStop(
                tripId = trip.id,
                dayId = dayId,
                dayDateIso = dayDateIso,
                stopId = stopId,
                input = input,
                sortOrder = sortOrder
            )
        }
    }

    fun onDeleteStop(stopId: String) {
        val currentTrip = _uiState.value.activeTripDetail ?: return
        val removed = currentTrip.stops.firstOrNull { it.id == stopId }
        val dayDate = removed?.let { stop -> currentTrip.days.firstOrNull { it.id == stop.dayId }?.tripDate }
        executeStopMutation(
            trip = currentTrip,
            selectedDayId = null,
            successMessage = null,
            failureFallback = "Failed to remove stop."
        ) {
            tripRepository.deleteStop(currentTrip.id, stopId)
        }
        if (removed != null && dayDate != null) {
            _uiState.update { it.copy(deletedStopUndo = DeletedStopSnapshot(removed, dayDate)) }
        }
    }

    fun onUndoDeleteStop() {
        val currentTrip = _uiState.value.activeTripDetail ?: return
        val snapshot = _uiState.value.deletedStopUndo ?: return
        _uiState.update { it.copy(deletedStopUndo = null) }
        saveStopMutation(
            trip = currentTrip,
            dayId = snapshot.stop.dayId,
            dayDateIso = snapshot.dayDateIso,
            stopId = snapshot.stop.id,
            sortOrder = snapshot.stop.sortOrder,
            input = snapshot.stop.toUpsertInput(),
            selectedDayId = snapshot.stop.dayId,
            successMessage = "Restored \"${snapshot.stop.title}\"",
            failureFallback = "Failed to restore stop."
        )
    }

    fun onDismissUndoDelete() {
        _uiState.update { it.copy(deletedStopUndo = null) }
    }

    private fun executeStopMutation(
        trip: TripDetail,
        selectedDayId: String?,
        successMessage: String?,
        failureFallback: String,
        mutation: suspend (TripDetail) -> Result<TripDetail>
    ) {
        if (_uiState.value.isMutatingStop) return
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingStop = true, detailBannerMessage = null) }
            mutation(trip).fold(
                onSuccess = { updated ->
                    _uiState.update { state ->
                        state.copy(
                            isMutatingStop = false,
                            activeTripDetail = updated,
                            selectedDetailDayId = selectedDayId ?: state.selectedDetailDayId,
                            detailBannerMessage = successMessage,
                            isDetailBannerError = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isMutatingStop = false,
                            detailBannerMessage = err.message ?: failureFallback,
                            isDetailBannerError = true
                        )
                    }
                }
            )
        }
    }

    private fun coerceEndDateAfterStart(startIso: String, currentEndIso: String): String {
        val start = runCatching { LocalDate.parse(startIso) }.getOrNull() ?: return currentEndIso
        val end = runCatching { LocalDate.parse(currentEndIso) }.getOrNull()
        return if (end == null || end.isBefore(start)) start.plusDays(4).toString() else currentEndIso
    }

    fun onDismissDetailBanner() {
        _uiState.update { it.copy(detailBannerMessage = null) }
    }

    fun resetForSignOut() {
        viewModelScope.launch {
            tripRepository.clearLocalCache()
        }
        _uiState.value = TripsUiState()
    }

    private fun updateByoPromptInputs(transform: (TripsUiState) -> TripsUiState) {
        _uiState.update { current ->
            val updated = transform(current)
            val bundle = AiDraftParser.buildOfflinePrompt(
                destination = updated.byoDestination,
                startDate = updated.byoStartDate,
                endDate = updated.byoEndDate,
                categories = updated.byoCategories,
                selections = updated.byoSelections
            )
            updated.copy(byoPromptBundle = bundle, byoError = null)
        }
    }

    private fun applyPromptCatalog(catalog: PromptCatalog) {
        if (catalog.categories.isEmpty()) return
        _uiState.update { current ->
            val mergedSelections = catalog.mergeSelections(current.byoSelections)
            val bundle = AiDraftParser.buildOfflinePrompt(
                destination = current.byoDestination,
                startDate = current.byoStartDate,
                endDate = current.byoEndDate,
                categories = catalog.categories,
                selections = mergedSelections
            )
            current.copy(
                byoCategories = catalog.categories,
                byoSelections = mergedSelections,
                byoPromptBundle = bundle
            )
        }
    }

    private fun syncByoPromptCatalogIfOnline(refreshPromptAfter: Boolean) {
        viewModelScope.launch {
            tripRepository.refreshPromptCatalog().onSuccess { catalog ->
                applyPromptCatalog(catalog)
            }
            if (refreshPromptAfter) {
                refreshPromptFromBackendIfOnline()
            }
        }
    }

    private fun refreshPromptFromBackendIfOnline() {
        val state = _uiState.value
        viewModelScope.launch {
            val remote = tripRepository.buildAiPrompt(
                destination = state.byoDestination,
                startDate = state.byoStartDate,
                endDate = state.byoEndDate,
                categories = state.byoCategories,
                selections = state.byoSelections
            )
            _uiState.update { it.copy(byoPromptBundle = remote) }
        }
    }

    companion object {
        fun provideFactory(tripRepository: TripRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(TripsViewModel::class.java)) {
                        return TripsViewModel(tripRepository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
