package com.aero.travel.ui.trips

import com.aero.travel.data.trips.DraftParseResult
import com.aero.travel.data.trips.SampleRouteCatalog
import com.aero.travel.domain.trips.AddStopInput
import com.aero.travel.domain.trips.DefaultPromptCatalog
import com.aero.travel.domain.trips.GroupPoll
import com.aero.travel.domain.trips.InMemoryTripRepository
import com.aero.travel.domain.trips.PollOption
import com.aero.travel.domain.trips.PromptCatalog
import com.aero.travel.domain.trips.PromptCategory
import com.aero.travel.domain.trips.PromptCategoryOption
import com.aero.travel.domain.trips.PromptSelectionMode
import com.aero.travel.domain.trips.TripRole
import com.aero.travel.domain.trips.TripStopType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TripsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun blankTrip_validatesDatesAndCreatesTrip() = runTest(testDispatcher) {
        val repo = InMemoryTripRepository()
        val viewModel = TripsViewModel(repo)

        viewModel.openBlankTripSheet()
        assertTrue(viewModel.uiState.value.showBlankTripSheet)

        // Blank title rejected locally
        var createdId: String? = null
        viewModel.onSubmitBlankTrip { createdId = it.id }
        assertNotNull(viewModel.uiState.value.blankTripError)
        assertNull(createdId)

        // End date before start date rejected locally
        viewModel.onBlankTitleChange("Tokyo Express")
        viewModel.onBlankDestinationChange("Tokyo, Japan")
        viewModel.onBlankStartDateChange("2026-10-15")
        viewModel.onBlankEndDateChange("2026-10-10")
        viewModel.onSubmitBlankTrip { createdId = it.id }
        assertTrue(viewModel.uiState.value.blankTripError!!.contains("End date"))

        // Valid input creates trip
        viewModel.onBlankEndDateChange("2026-10-18")
        viewModel.onSubmitBlankTrip { createdId = it.id }
        runCurrent()

        assertNotNull(createdId)
        assertFalse(viewModel.uiState.value.showBlankTripSheet)
        assertEquals("Tokyo Express", viewModel.uiState.value.activeTripDetail?.title)
        assertEquals(4, viewModel.uiState.value.activeTripDetail?.days?.size)
        assertEquals(1, viewModel.uiState.value.trips.size)
    }

    @Test
    fun cloneSampleRoute_importsFullMultiDayItineraryAndAllowsAddingStops() = runTest(testDispatcher) {
        val repo = InMemoryTripRepository()
        val viewModel = TripsViewModel(repo)
        val kyotoTemplate = SampleRouteCatalog.templates().first()

        var clonedId: String? = null
        viewModel.onCloneSampleRoute(kyotoTemplate) { clonedId = it.id }
        runCurrent()

        assertNotNull(clonedId)
        val detail = viewModel.uiState.value.activeTripDetail!!
        assertEquals("Autumn in Kyoto & Osaka", detail.title)
        assertEquals(5, detail.days.size)
        assertEquals(18, detail.stops.size)

        val day1 = detail.days.first()
        viewModel.onAddStop(
            dayId = day1.id,
            dayDateIso = day1.tripDate,
            input = AddStopInput(TripStopType.FOOD, "Matcha Cafe", "Near bridge", "11:00")
        )
        runCurrent()

        assertEquals(19, viewModel.uiState.value.activeTripDetail?.stops?.size)
    }

    @Test
    fun byoAiFlow_parsesSharedTextReordersStopsAndSavesDraft() = runTest(testDispatcher) {
        val repo = InMemoryTripRepository()
        val viewModel = TripsViewModel(repo)

        val sampleReply = SampleRouteCatalog.defaultClaudeSampleResponse()
        viewModel.onSharedAiTextReceived(sampleReply)

        assertEquals(ByoAiStep.SHARE, viewModel.uiState.value.byoStep)
        assertTrue(viewModel.uiState.value.byoReceivedFromShare)
        assertTrue(viewModel.uiState.value.byoParseResult is DraftParseResult.Success)

        viewModel.onHydrateAndOpenStep3()
        assertEquals(ByoAiStep.EDIT, viewModel.uiState.value.byoStep)

        val firstBefore = viewModel.uiState.value.byoEditableDraft!!.days.first().stops[0].title
        val secondBefore = viewModel.uiState.value.byoEditableDraft!!.days.first().stops[1].title

        viewModel.onMoveDraftStop(dayNumber = 1, index = 0, delta = +1)
        val day1StopsAfter = viewModel.uiState.value.byoEditableDraft!!.days.first().stops
        assertEquals(secondBefore, day1StopsAfter[0].title)
        assertEquals(firstBefore, day1StopsAfter[1].title)

        var savedTripId: String? = null
        viewModel.onSaveByoDraft { savedTripId = it.id }
        runCurrent()

        assertNotNull(savedTripId)
        assertEquals(1, viewModel.uiState.value.trips.size)
        assertEquals(secondBefore, viewModel.uiState.value.activeTripDetail?.stops?.first()?.title)
    }

    @Test
    fun groupPollVotingAddOptionAndShareLink_updateDetailState() = runTest(testDispatcher) {
        val repo = InMemoryTripRepository()
        val viewModel = TripsViewModel(repo)
        val kyotoTemplate = SampleRouteCatalog.templates().first()

        viewModel.onCloneSampleRoute(kyotoTemplate) {}
        runCurrent()

        val initial = viewModel.uiState.value.activeTripDetail!!
        val pollStop = initial.stops.first { it.groupPoll != null }
        assertEquals("A", pollStop.groupPoll?.selectedOptionId)
        assertEquals(75, pollStop.groupPoll?.percentageFor(pollStop.groupPoll!!.options[0]))

        viewModel.onVotePoll(pollStop.id, "B")
        runCurrent()
        val afterVote = viewModel.uiState.value.activeTripDetail!!.stops.first { it.id == pollStop.id }.groupPoll!!
        assertEquals("B", afterVote.selectedOptionId)
        assertEquals(50, afterVote.percentageFor(afterVote.options[0]))
        assertEquals(50, afterVote.percentageFor(afterVote.options[1]))

        viewModel.onAddPollOption(pollStop.id, "Gion Matcha Cafe")
        runCurrent()
        val afterOption = viewModel.uiState.value.activeTripDetail!!.stops.first { it.id == pollStop.id }.groupPoll!!
        assertEquals(3, afterOption.options.size)
        assertEquals("Gion Matcha Cafe", afterOption.options[2].label)

        viewModel.onCreateShareLink(TripRole.COMMENTER)
        runCurrent()
        val shareInfo = viewModel.uiState.value.shareLinkInfo
        assertNotNull(shareInfo)
        assertEquals(TripRole.COMMENTER, shareInfo?.role)

        // Edit existing non-food stop (ACTIVITY) into an Activity Group Poll while preserving metadata
        val plainActivityStop = viewModel.uiState.value.activeTripDetail!!.stops.first {
            it.stopType == TripStopType.ACTIVITY && it.groupPoll == null
        }
        val day = viewModel.uiState.value.activeTripDetail!!.days.first { it.id == plainActivityStop.dayId }
        val editPollInput = validateAndBuildAddStopInput(
            dayLabel = day.label,
            selectedType = plainActivityStop.stopType,
            enableGroupPoll = true,
            title = plainActivityStop.title,
            notes = plainActivityStop.notes.orEmpty(),
            timeHhMm = plainActivityStop.formattedTimeHhMm(),
            confirmation = plainActivityStop.confirmationCode.orEmpty(),
            transitOriginCode = "",
            transitDestCode = "",
            transitCarrier = "",
            pollQuestion = "Afternoon Shrine Vote",
            optionALabel = "Tenryu-ji",
            optionBLabel = "Ryoan-ji",
            optionCLabel = "",
            existingDistrictLabel = plainActivityStop.districtLabel,
            weatherLabel = plainActivityStop.weatherLabel
        ).getOrThrow()
        viewModel.onEditStop(plainActivityStop, day.id, day.tripDate, editPollInput)
        runCurrent()
        val converted = viewModel.uiState.value.activeTripDetail!!.stops.first { it.id == plainActivityStop.id }
        assertEquals(TripStopType.ACTIVITY, converted.stopType)
        assertEquals("Afternoon Shrine Vote", converted.groupPoll?.question)
        assertEquals(plainActivityStop.weatherLabel, converted.weatherLabel)
        assertEquals(plainActivityStop.photoTimestamps, converted.photoTimestamps)

        // Reorder stops within Day 1 cleanly
        val day1SortedBefore = viewModel.uiState.value.activeTripDetail!!.stops
            .filter { it.dayId == day.id }
            .sortedBy { it.sortOrder }
        val firstStopId = day1SortedBefore[0].id
        val secondStopId = day1SortedBefore[1].id
        viewModel.onMoveStopInDay(firstStopId, +1)
        runCurrent()
        val day1SortedAfter = viewModel.uiState.value.activeTripDetail!!.stops
            .filter { it.dayId == day.id }
            .sortedBy { it.sortOrder }
        assertEquals(secondStopId, day1SortedAfter[0].id)
        assertEquals(firstStopId, day1SortedAfter[1].id)

        // Move a stop to Day 2 via onEditStop
        val day2 = viewModel.uiState.value.activeTripDetail!!.days[1]
        viewModel.onEditStop(
            converted,
            day2.id,
            day2.tripDate,
            editPollInput.copy(districtLabel = day2.label.uppercase())
        )
        runCurrent()
        assertEquals(
            day2.id,
            viewModel.uiState.value.activeTripDetail!!.stops.first { it.id == converted.id }.dayId
        )

        // Delete stop populates Undo snapshot and Undo restores it
        viewModel.onDeleteStop(converted.id)
        runCurrent()
        assertFalse(viewModel.uiState.value.activeTripDetail!!.stops.any { it.id == converted.id })
        assertEquals(converted.id, viewModel.uiState.value.deletedStopUndo?.stop?.id)

        viewModel.onUndoDeleteStop()
        runCurrent()
        assertTrue(viewModel.uiState.value.activeTripDetail!!.stops.any { it.id == converted.id })
        assertNull(viewModel.uiState.value.deletedStopUndo)

        // Editing an existing poll preserves option baseVotes and selectedOptionId
        val editedPollInput = validateAndBuildAddStopInput(
            dayLabel = day.label,
            selectedType = pollStop.stopType,
            enableGroupPoll = true,
            title = "",
            notes = "Updated notes",
            timeHhMm = "12:45",
            confirmation = "",
            transitOriginCode = "",
            transitDestCode = "",
            transitCarrier = "",
            pollQuestion = "Updated Lunch Consensus",
            optionALabel = "Yoshimura River Soba",
            optionBLabel = "Shoraian Tofu Kaiseki",
            optionCLabel = "Gion Matcha Cafe",
            existingPoll = afterOption
        ).getOrThrow()
        assertEquals(2, editedPollInput.groupPoll?.options?.get(0)?.baseVotes)
        assertEquals("B", editedPollInput.groupPoll?.selectedOptionId)
    }

    @Test
    fun validateAndBuildAddStopInput_supportsGroupPollAcrossCategoriesAndTransitFields() {
        val missingOptions = validateAndBuildAddStopInput(
            dayLabel = "Arashiyama",
            selectedType = TripStopType.FOOD,
            enableGroupPoll = true,
            title = "",
            notes = "",
            timeHhMm = "12:30",
            confirmation = "",
            transitOriginCode = "",
            transitDestCode = "",
            transitCarrier = "",
            pollQuestion = "Lunch Vote?",
            optionALabel = "Soba",
            optionBLabel = "",
            optionCLabel = ""
        )
        assertTrue(missingOptions.isFailure)

        val validActivityPoll = validateAndBuildAddStopInput(
            dayLabel = "Arashiyama",
            selectedType = TripStopType.ACTIVITY,
            enableGroupPoll = true,
            title = "",
            notes = "Morning shrine options",
            timeHhMm = "10:00",
            confirmation = "",
            transitOriginCode = "",
            transitDestCode = "",
            transitCarrier = "",
            pollQuestion = "Temple Vote?",
            optionALabel = "Kinkaku-ji",
            optionBLabel = "Ginkaku-ji",
            optionCLabel = "Nanzen-ji"
        ).getOrThrow()
        assertEquals(TripStopType.ACTIVITY, validActivityPoll.stopType)
        assertEquals("Temple Vote?", validActivityPoll.title)
        assertEquals(3, validActivityPoll.groupPoll?.options?.size)
        assertEquals("ARASHIYAMA", validActivityPoll.districtLabel)

        val validTransitPoll = validateAndBuildAddStopInput(
            dayLabel = "Arashiyama",
            selectedType = TripStopType.TRANSIT,
            enableGroupPoll = true,
            title = "",
            notes = "Car 4",
            timeHhMm = "08:45",
            confirmation = "JR-9482",
            transitOriginCode = "KIX",
            transitDestCode = "KYT",
            transitCarrier = "HARUKA #18",
            pollQuestion = "Airport Transfer Vote?",
            optionALabel = "Haruka Express",
            optionBLabel = "Limousine Bus",
            optionCLabel = ""
        ).getOrThrow()
        assertEquals(TripStopType.TRANSIT, validTransitPoll.stopType)
        assertEquals("KIX", validTransitPoll.transitMeta?.originCode)
        assertEquals("KYT", validTransitPoll.transitMeta?.destinationCode)
        assertEquals(2, validTransitPoll.groupPoll?.options?.size)
        assertEquals("ARASHIYAMA", validTransitPoll.districtLabel)

        val plainTransit = validateAndBuildAddStopInput(
            dayLabel = "Arashiyama",
            selectedType = TripStopType.TRANSIT,
            enableGroupPoll = false,
            title = "Haruka Express",
            notes = "Car 4",
            timeHhMm = "08:45",
            confirmation = "JR-9482",
            transitOriginCode = "KIX",
            transitDestCode = "KYT",
            transitCarrier = "HARUKA #18",
            pollQuestion = "",
            optionALabel = "",
            optionBLabel = "",
            optionCLabel = ""
        ).getOrThrow()
        assertNull(plainTransit.groupPoll)
        assertEquals("KIX", plainTransit.transitMeta?.originCode)
    }

    @Test
    fun byoAiCatalog_syncsNewServerCategoryPreservesSelectionsAndBuildsDynamicPrompt() = runTest(testDispatcher) {
        val defaultCatalog = DefaultPromptCatalog.catalog()
        val paceCategory = PromptCategory(
            key = "pace",
            title = "TRIP PACE",
            selectionMode = PromptSelectionMode.SINGLE,
            hintLabel = "SINGLE CHOICE",
            promptLabel = "Pace",
            sortOrder = 3,
            options = listOf(
                PromptCategoryOption("relaxed", "Relaxed", "relaxed", isDefault = false, sortOrder = 1),
                PromptCategoryOption("balanced", "Balanced", "balanced", isDefault = true, sortOrder = 2),
                PromptCategoryOption("packed", "Packed", "packed", isDefault = false, sortOrder = 3)
            )
        )
        val repo = InMemoryTripRepository(
            initialPromptCatalog = PromptCatalog(
                versionHash = 42L,
                categories = defaultCatalog.categories + paceCategory
            )
        )
        val viewModel = TripsViewModel(repo)

        // Customize an existing category before opening wizard
        viewModel.onSelectByoCategoryOption("interests", "museums")
        assertEquals(setOf("food", "temples", "museums"), viewModel.uiState.value.byoSelections["interests"])

        // Opening wizard loads updated 3-category catalog while preserving existing picks & initializing Pace default
        viewModel.openByoAiWizard()
        runCurrent()

        assertEquals(listOf("interests", "budget", "pace"), viewModel.uiState.value.byoCategories.map { it.key })
        assertEquals(setOf("food", "temples", "museums"), viewModel.uiState.value.byoSelections["interests"])
        assertEquals(setOf("balanced"), viewModel.uiState.value.byoSelections["pace"])
        assertTrue(viewModel.uiState.value.byoPromptBundle.promptText.contains("Pace: balanced."))

        // Toggling single-select 3rd category replaces value cleanly
        viewModel.onSelectByoCategoryOption("pace", "relaxed")
        assertEquals(setOf("relaxed"), viewModel.uiState.value.byoSelections["pace"])
        assertTrue(viewModel.uiState.value.byoPromptBundle.promptText.contains("Pace: relaxed."))
    }
}
