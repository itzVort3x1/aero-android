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

    suspend fun loadCachedPromptCatalog(): PromptCatalog = DefaultPromptCatalog.catalog()

    suspend fun refreshPromptCatalog(): Result<PromptCatalog> = Result.success(DefaultPromptCatalog.catalog())

    suspend fun buildAiPrompt(
        destination: String,
        startDate: String,
        endDate: String,
        categories: List<PromptCategory>,
        selections: Map<String, Set<String>>
    ): AiPromptBundle {
        val interestsCategory = categories.firstOrNull { it.key.equals("interests", ignoreCase = true) }
        val budgetCategory = categories.firstOrNull { it.key.equals("budget", ignoreCase = true) }
        val interestValues = interestsCategory?.selectedPromptValues(selections[interestsCategory.key].orEmpty()).orEmpty()
        val budgetValue = budgetCategory?.selectedPromptValues(selections[budgetCategory.key].orEmpty())?.firstOrNull()
        val tier = BudgetTier.entries.firstOrNull { it.promptValue.equals(budgetValue, ignoreCase = true) }
            ?: BudgetTier.MODERATE
        return buildAiPrompt(destination, startDate, endDate, interestValues, tier)
    }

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
