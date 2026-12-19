package com.aero.travel.ui.trips

import com.aero.travel.data.trips.DraftParseResult
import com.aero.travel.data.trips.SampleRouteCatalog
import com.aero.travel.domain.trips.AddStopInput
import com.aero.travel.domain.trips.FoodPoll
import com.aero.travel.domain.trips.FoodPollOption
import com.aero.travel.domain.trips.InMemoryTripRepository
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
    fun foodPollVotingAddOptionAndShareLink_updateDetailState() = runTest(testDispatcher) {
        val repo = InMemoryTripRepository()
        val viewModel = TripsViewModel(repo)
        val kyotoTemplate = SampleRouteCatalog.templates().first()

        viewModel.onCloneSampleRoute(kyotoTemplate) {}
        runCurrent()

        val initial = viewModel.uiState.value.activeTripDetail!!
        val pollStop = initial.stops.first { it.foodPoll != null }
        assertEquals("A", pollStop.foodPoll?.selectedOptionId)
        assertEquals(75, pollStop.foodPoll?.percentageFor(pollStop.foodPoll!!.options[0]))

        viewModel.onVoteFoodPoll(pollStop.id, "B")
        runCurrent()
        val afterVote = viewModel.uiState.value.activeTripDetail!!.stops.first { it.id == pollStop.id }.foodPoll!!
        assertEquals("B", afterVote.selectedOptionId)
        assertEquals(50, afterVote.percentageFor(afterVote.options[0]))
        assertEquals(50, afterVote.percentageFor(afterVote.options[1]))

        viewModel.onAddFoodPollOption(pollStop.id, "Gion Matcha Cafe")
        runCurrent()
        val afterOption = viewModel.uiState.value.activeTripDetail!!.stops.first { it.id == pollStop.id }.foodPoll!!
        assertEquals(3, afterOption.options.size)
        assertEquals("Gion Matcha Cafe", afterOption.options[2].label)

        viewModel.onCreateShareLink(TripRole.COMMENTER)
        runCurrent()
        val shareInfo = viewModel.uiState.value.shareLinkInfo
        assertNotNull(shareInfo)
        assertEquals(TripRole.COMMENTER, shareInfo?.role)

        // Create poll directly on plain FOOD stop
        val plainFoodStop = viewModel.uiState.value.activeTripDetail!!.stops.first {
            it.stopType == TripStopType.FOOD && it.foodPoll == null
        }
        viewModel.onCreateFoodPollForStop(
            plainFoodStop.id,
            FoodPoll(
                question = "Tea Dessert Vote",
                options = listOf(FoodPollOption("A", "Parfait"), FoodPollOption("B", "Kakigori")),
                selectedOptionId = "A"
            )
        )
        runCurrent()
        val converted = viewModel.uiState.value.activeTripDetail!!.stops.first { it.id == plainFoodStop.id }
        assertEquals("Tea Dessert Vote", converted.foodPoll?.question)
    }

    @Test
    fun validateAndBuildAddStopInput_enforcesFoodPollAndTransitFieldsCleanly() {
        val missingOptions = validateAndBuildAddStopInput(
            dayLabel = "Arashiyama",
            selectedType = TripStopType.FOOD,
            createFoodPoll = true,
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

        val validPoll = validateAndBuildAddStopInput(
            dayLabel = "Arashiyama",
            selectedType = TripStopType.FOOD,
            createFoodPoll = true,
            title = "",
            notes = "Riverfront lunch",
            timeHhMm = "12:30",
            confirmation = "",
            transitOriginCode = "",
            transitDestCode = "",
            transitCarrier = "",
            pollQuestion = "Lunch Vote?",
            optionALabel = "Soba",
            optionBLabel = "Kaiseki",
            optionCLabel = "Ramen"
        ).getOrThrow()
        assertEquals("Lunch Vote?", validPoll.title)
        assertEquals(3, validPoll.foodPoll?.options?.size)
        assertEquals("GROUP POLL", validPoll.districtLabel)

        val validTransit = validateAndBuildAddStopInput(
            dayLabel = "Arashiyama",
            selectedType = TripStopType.TRANSIT,
            createFoodPoll = false,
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
        assertEquals("KIX", validTransit.transitMeta?.originCode)
        assertEquals("KYT", validTransit.transitMeta?.destinationCode)
    }
}
