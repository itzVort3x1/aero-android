package com.aero.travel.ui.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aero.travel.data.trips.AiDraftParser
import com.aero.travel.data.trips.DraftParseResult
import com.aero.travel.data.trips.SampleRouteCatalog
import com.aero.travel.domain.trips.AddStopInput
import com.aero.travel.domain.trips.BudgetTier
import com.aero.travel.domain.trips.FoodPoll
import com.aero.travel.domain.trips.SampleRouteTemplate
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripRepository
import com.aero.travel.domain.trips.TripRole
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
            val start = runCatching { LocalDate.parse(value) }.getOrNull()
            val end = runCatching { LocalDate.parse(state.blankEndDate) }.getOrNull()
            val nextEnd = if (start != null && (end == null || end.isBefore(start))) {
                start.plusDays(4).toString()
            } else {
                state.blankEndDate
            }
            state.copy(blankStartDate = value, blankEndDate = nextEnd, blankTripError = null)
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
            interests = state.byoSelectedVibes,
            budget = state.byoBudgetTier
        )
        _uiState.update {
            it.copy(
                byoStep = initialStep,
                byoPromptBundle = bundle,
                byoError = null
            )
        }
        refreshPromptFromBackendIfOnline()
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
            val start = runCatching { LocalDate.parse(value) }.getOrNull()
            val end = runCatching { LocalDate.parse(state.byoEndDate) }.getOrNull()
            val nextEnd = if (start != null && (end == null || end.isBefore(start))) {
                start.plusDays(4).toString()
            } else {
                state.byoEndDate
            }
            state.copy(byoStartDate = value, byoEndDate = nextEnd)
        }
    }

    fun onByoEndDateChange(value: String) {
        updateByoPromptInputs { it.copy(byoEndDate = value) }
    }

    fun onToggleByoVibe(vibe: String) {
        updateByoPromptInputs { state ->
            val next = if (vibe in state.byoSelectedVibes) {
                state.byoSelectedVibes - vibe
            } else {
                state.byoSelectedVibes + vibe
            }
            state.copy(byoSelectedVibes = next)
        }
    }

    fun onSelectByoBudget(tier: BudgetTier) {
        updateByoPromptInputs { it.copy(byoBudgetTier = tier) }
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
            _uiState.update { it.copy(isLoadingDetail = true, detailBannerMessage = null, onlineViewers = emptyList()) }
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

    fun onVoteFoodPoll(stopId: String, optionId: String) {
        val currentTrip = _uiState.value.activeTripDetail ?: return
        val optimisticStops = currentTrip.stops.map { stop ->
            if (stop.id == stopId && stop.foodPoll != null) {
                stop.copy(foodPoll = stop.foodPoll.withVote(optionId))
            } else {
                stop
            }
        }
        _uiState.update { it.copy(activeTripDetail = currentTrip.copy(stops = optimisticStops)) }

        viewModelScope.launch {
            tripRepository.voteFoodPoll(currentTrip.id, stopId, optionId).fold(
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

    fun onAddFoodPollOption(stopId: String, optionLabel: String) {
        val currentTrip = _uiState.value.activeTripDetail ?: return
        val stop = currentTrip.stops.firstOrNull { it.id == stopId } ?: return
        val currentPoll = stop.foodPoll ?: return
        val updatedPoll = currentPoll.withAddedOption(optionLabel)
        if (updatedPoll == currentPoll) return

        val day = currentTrip.days.firstOrNull { it.id == stop.dayId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingStop = true, detailBannerMessage = null) }
            tripRepository.upsertStop(
                tripId = currentTrip.id,
                dayId = day.id,
                dayDateIso = day.tripDate,
                stopId = stop.id,
                input = AddStopInput(
                    stopType = stop.stopType,
                    title = stop.title,
                    notes = stop.notes,
                    timeHhMm = stop.startTimeIso?.substringAfter('T')?.take(5),
                    confirmationCode = stop.confirmationCode,
                    foodPoll = updatedPoll,
                    transitMeta = stop.transitMeta,
                    districtLabel = stop.districtLabel,
                    weatherLabel = stop.weatherLabel
                ),
                sortOrder = stop.sortOrder
            ).fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            isMutatingStop = false,
                            activeTripDetail = updated,
                            detailBannerMessage = "Added option \"$optionLabel\" to food poll",
                            isDetailBannerError = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isMutatingStop = false,
                            detailBannerMessage = err.message ?: "Could not add poll option.",
                            isDetailBannerError = true
                        )
                    }
                }
            )
        }
    }

    fun onCreateFoodPollForStop(stopId: String, poll: FoodPoll) {
        val currentTrip = _uiState.value.activeTripDetail ?: return
        val stop = currentTrip.stops.firstOrNull { it.id == stopId } ?: return
        val day = currentTrip.days.firstOrNull { it.id == stop.dayId } ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingStop = true, detailBannerMessage = null) }
            tripRepository.upsertStop(
                tripId = currentTrip.id,
                dayId = day.id,
                dayDateIso = day.tripDate,
                stopId = stop.id,
                input = AddStopInput(
                    stopType = stop.stopType,
                    title = poll.question,
                    notes = stop.notes,
                    timeHhMm = stop.startTimeIso?.substringAfter('T')?.take(5),
                    confirmationCode = stop.confirmationCode,
                    foodPoll = poll,
                    districtLabel = "GROUP POLL",
                    weatherLabel = stop.weatherLabel
                ),
                sortOrder = stop.sortOrder
            ).fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            isMutatingStop = false,
                            activeTripDetail = updated,
                            detailBannerMessage = "Food poll is live for voting",
                            isDetailBannerError = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isMutatingStop = false,
                            detailBannerMessage = err.message ?: "Could not start food poll.",
                            isDetailBannerError = true
                        )
                    }
                }
            )
        }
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
        if (_uiState.value.isMutatingStop || input.title.trim().isEmpty()) return

        val nextOrder = currentTrip.stops.count { it.dayId == dayId }
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingStop = true, detailBannerMessage = null) }
            tripRepository.upsertStop(
                tripId = currentTrip.id,
                dayId = dayId,
                dayDateIso = dayDateIso,
                stopId = null,
                input = input,
                sortOrder = nextOrder
            ).fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            isMutatingStop = false,
                            activeTripDetail = updated,
                            selectedDetailDayId = dayId,
                            detailBannerMessage = "Added \"${input.title.trim()}\" to schedule",
                            isDetailBannerError = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isMutatingStop = false,
                            detailBannerMessage = err.message ?: "Failed to add stop.",
                            isDetailBannerError = true
                        )
                    }
                }
            )
        }
    }

    fun onDeleteStop(stopId: String) {
        val currentTrip = _uiState.value.activeTripDetail ?: return
        if (_uiState.value.isMutatingStop) return

        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingStop = true, detailBannerMessage = null) }
            tripRepository.deleteStop(currentTrip.id, stopId).fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            isMutatingStop = false,
                            activeTripDetail = updated
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isMutatingStop = false,
                            detailBannerMessage = err.message ?: "Failed to remove stop.",
                            isDetailBannerError = true
                        )
                    }
                }
            )
        }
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
                interests = updated.byoSelectedVibes,
                budget = updated.byoBudgetTier
            )
            updated.copy(byoPromptBundle = bundle, byoError = null)
        }
    }

    private fun refreshPromptFromBackendIfOnline() {
        val state = _uiState.value
        viewModelScope.launch {
            val remote = tripRepository.buildAiPrompt(
                destination = state.byoDestination,
                startDate = state.byoStartDate,
                endDate = state.byoEndDate,
                interests = state.byoSelectedVibes,
                budget = state.byoBudgetTier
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
