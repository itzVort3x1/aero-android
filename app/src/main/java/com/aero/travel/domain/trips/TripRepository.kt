package com.aero.travel.domain.trips

import kotlinx.coroutines.flow.StateFlow

/**
 * Port managing traveler trips, blank creation, BYO-AI prompt generation & JSON import,
 * sample route cloning, and offline-cached itinerary state.
 */
interface TripRepository {
    val trips: StateFlow<List<TripSummary>>

    suspend fun loadCachedTrips(): List<TripSummary>
    suspend fun refreshTrips(): Result<List<TripSummary>>
    suspend fun getTripDetail(tripId: String): Result<TripDetail>
    suspend fun createBlankTrip(
        title: String,
        destination: String,
        startDate: String,
        endDate: String
    ): Result<TripDetail>

    suspend fun buildAiPrompt(
        destination: String,
        startDate: String,
        endDate: String,
        interests: List<String>,
        budget: BudgetTier
    ): AiPromptBundle

    suspend fun importDraft(draft: AiDraftTrip): Result<TripDetail>
    suspend fun importRawText(rawText: String): Result<TripDetail>

    suspend fun upsertStop(
        tripId: String,
        dayId: String,
        dayDateIso: String,
        stopId: String?,
        input: AddStopInput,
        sortOrder: Int
    ): Result<TripDetail>

    suspend fun deleteStop(tripId: String, stopId: String): Result<TripDetail>

    suspend fun reorderDayStops(
        tripId: String,
        dayId: String,
        reorderedStopIds: List<String>
    ): Result<TripDetail> = Result.failure(UnsupportedOperationException("Reorder unavailable"))

    suspend fun moveStopToDay(
        tripId: String,
        stop: TripStop,
        targetDayId: String,
        targetDayDateIso: String,
        input: AddStopInput
    ): Result<TripDetail> = Result.failure(UnsupportedOperationException("Move stop unavailable"))

    suspend fun voteGroupPoll(
        tripId: String,
        stopId: String,
        optionId: String
    ): Result<TripDetail> = Result.failure(UnsupportedOperationException("Group voting unavailable"))

    suspend fun pingPresence(
        tripId: String,
        activeScreen: String = "timeline"
    ): List<OnlineViewer> = emptyList()

    suspend fun createShareLink(
        tripId: String,
        role: TripRole,
        validForHours: Long = 168L
    ): Result<ShareLinkInfo> = Result.failure(UnsupportedOperationException("Sharing unavailable"))

    suspend fun clearLocalCache()
}
