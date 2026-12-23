package com.aero.travel.domain.trips

import com.aero.travel.data.trips.AiDraftParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

/**
 * Deterministic in-memory [TripRepository] for JVM unit and Compose UI tests.
 */
class InMemoryTripRepository(
    initialTrips: List<TripDetail> = emptyList(),
    private val forcedFailure: Throwable? = null,
    initialPromptCatalog: PromptCatalog = DefaultPromptCatalog.catalog()
) : TripRepository {

    private var promptCatalog: PromptCatalog = initialPromptCatalog
    private val details = initialTrips.associateBy { it.id }.toMutableMap()
    private val _trips = MutableStateFlow(initialTrips.map { it.toSummary() })
    override val trips: StateFlow<List<TripSummary>> = _trips.asStateFlow()

    var refreshCount: Int = 0
    var clearCacheCount: Int = 0

    fun updatePromptCatalog(catalog: PromptCatalog) {
        promptCatalog = catalog
    }

    override suspend fun loadCachedTrips(): List<TripSummary> = _trips.value

    override suspend fun refreshTrips(): Result<List<TripSummary>> {
        refreshCount++
        forcedFailure?.let { return Result.failure(it) }
        return Result.success(_trips.value)
    }

    override suspend fun getTripDetail(tripId: String): Result<TripDetail> {
        forcedFailure?.let { return Result.failure(it) }
        val found = details[tripId] ?: return Result.failure(IllegalStateException("Trip not found"))
        return Result.success(found)
    }

    override suspend fun createBlankTrip(
        title: String,
        destination: String,
        startDate: String,
        endDate: String
    ): Result<TripDetail> {
        forcedFailure?.let { return Result.failure(it) }
        val tripId = UUID.randomUUID().toString()
        val start = LocalDate.parse(startDate)
        val end = LocalDate.parse(endDate)
        val dayCount = (ChronoUnit.DAYS.between(start, end) + 1L).coerceAtLeast(1L).toInt()
        val days = (0 until dayCount).map { idx ->
            TripDay(
                id = UUID.randomUUID().toString(),
                tripId = tripId,
                dayNumber = idx + 1,
                tripDate = start.plusDays(idx.toLong()).toString(),
                label = "Day ${idx + 1}"
            )
        }
        val detail = TripDetail(
            id = tripId,
            title = title.trim(),
            destination = destination.trim(),
            startDate = startDate,
            endDate = endDate,
            viewerRole = TripRole.OWNER,
            days = days,
            stops = emptyList()
        )
        storeDetail(detail)
        return Result.success(detail)
    }

    override suspend fun loadCachedPromptCatalog(): PromptCatalog = promptCatalog

    override suspend fun refreshPromptCatalog(): Result<PromptCatalog> {
        forcedFailure?.let { return Result.failure(it) }
        return Result.success(promptCatalog)
    }

    override suspend fun buildAiPrompt(
        destination: String,
        startDate: String,
        endDate: String,
        categories: List<PromptCategory>,
        selections: Map<String, Set<String>>
    ): AiPromptBundle = AiDraftParser.buildOfflinePrompt(destination, startDate, endDate, categories, selections)

    override suspend fun buildAiPrompt(
        destination: String,
        startDate: String,
        endDate: String,
        interests: List<String>,
        budget: BudgetTier
    ): AiPromptBundle = AiDraftParser.buildOfflinePrompt(destination, startDate, endDate, interests, budget)

    override suspend fun importDraft(draft: AiDraftTrip): Result<TripDetail> {
        forcedFailure?.let { return Result.failure(it) }
        val tripId = UUID.randomUUID().toString()
        val start = LocalDate.parse(draft.startDate)
        val days = mutableListOf<TripDay>()
        val stops = mutableListOf<TripStop>()

        draft.days.forEach { d ->
            val dayId = UUID.randomUUID().toString()
            val dayDate = start.plusDays((d.dayNumber - 1).coerceAtLeast(0).toLong()).toString()
            days += TripDay(dayId, tripId, d.dayNumber, dayDate, d.label)
            d.stops.forEachIndexed { idx, s ->
                stops += TripStop(
                    id = UUID.randomUUID().toString(),
                    dayId = dayId,
                    stopType = s.stopType,
                    title = s.title,
                    notes = s.notes,
                    startTimeIso = s.startTime?.let { "${dayDate}T$it:00Z" },
                    endTimeIso = s.endTime?.let { "${dayDate}T$it:00Z" },
                    latitude = s.latitude,
                    longitude = s.longitude,
                    confirmationCode = s.confirmationCode,
                    sortOrder = idx,
                    groupPoll = s.groupPoll,
                    transitMeta = s.transitMeta,
                    districtLabel = s.districtLabel,
                    weatherLabel = s.weatherLabel,
                    photoTimestamps = s.photoTimestamps,
                    exifExtraCount = s.exifExtraCount
                )
            }
        }

        val detail = TripDetail(
            id = tripId,
            title = draft.title,
            destination = draft.destination,
            startDate = draft.startDate,
            endDate = draft.endDate,
            viewerRole = TripRole.OWNER,
            days = days,
            stops = stops
        )
        storeDetail(detail)
        return Result.success(detail)
    }

    override suspend fun importRawText(rawText: String): Result<TripDetail> {
        return when (val parsed = AiDraftParser.parseDraft(rawText)) {
            is com.aero.travel.data.trips.DraftParseResult.Success -> importDraft(parsed.draft)
            is com.aero.travel.data.trips.DraftParseResult.Failure ->
                Result.failure(IllegalArgumentException(parsed.reason))
        }
    }

    override suspend fun upsertStop(
        tripId: String,
        dayId: String,
        dayDateIso: String,
        stopId: String?,
        input: AddStopInput,
        sortOrder: Int
    ): Result<TripDetail> {
        forcedFailure?.let { return Result.failure(it) }
        val existing = details[tripId] ?: return Result.failure(IllegalStateException("Trip not found"))
        val resolvedStopId = stopId ?: UUID.randomUUID().toString()
        val existingStop = existing.stops.firstOrNull { it.id == resolvedStopId }
        val newStop = buildUpsertedStop(
            resolvedStopId = resolvedStopId,
            dayId = dayId,
            dayDateIso = dayDateIso,
            input = input,
            sortOrder = sortOrder,
            existingStop = existingStop
        )
        val updatedStops = existing.stops.filterNot { it.id == resolvedStopId } + newStop
        val updated = existing.copy(stops = updatedStops)
        storeDetail(updated)
        return Result.success(updated)
    }

    override suspend fun deleteStop(tripId: String, stopId: String): Result<TripDetail> {
        forcedFailure?.let { return Result.failure(it) }
        val existing = details[tripId] ?: return Result.failure(IllegalStateException("Trip not found"))
        val updated = existing.copy(stops = existing.stops.filterNot { it.id == stopId })
        storeDetail(updated)
        return Result.success(updated)
    }

    override suspend fun reorderDayStops(
        tripId: String,
        dayId: String,
        reorderedStopIds: List<String>
    ): Result<TripDetail> {
        forcedFailure?.let { return Result.failure(it) }
        val existing = details[tripId] ?: return Result.failure(IllegalStateException("Trip not found"))
        val orderById = reorderedStopIds.withIndex().associate { it.value to it.index }
        val updatedStops = existing.stops.map { stop ->
            if (stop.dayId == dayId) {
                orderById[stop.id]?.let { newOrder -> stop.copy(sortOrder = newOrder) } ?: stop
            } else {
                stop
            }
        }
        val updated = existing.copy(stops = updatedStops)
        storeDetail(updated)
        return Result.success(updated)
    }

    override suspend fun moveStopToDay(
        tripId: String,
        stop: TripStop,
        targetDayId: String,
        targetDayDateIso: String,
        input: AddStopInput
    ): Result<TripDetail> {
        forcedFailure?.let { return Result.failure(it) }
        val existing = details[tripId] ?: return Result.failure(IllegalStateException("Trip not found"))
        val existingStop = existing.stops.firstOrNull { it.id == stop.id } ?: stop
        val nextSortOrder = existing.stops.count { it.dayId == targetDayId }
        val moved = buildUpsertedStop(
            resolvedStopId = stop.id,
            dayId = targetDayId,
            dayDateIso = targetDayDateIso,
            input = input,
            sortOrder = nextSortOrder,
            existingStop = existingStop
        )
        val updated = existing.copy(stops = existing.stops.filterNot { it.id == stop.id } + moved)
        storeDetail(updated)
        return Result.success(updated)
    }

    private fun buildUpsertedStop(
        resolvedStopId: String,
        dayId: String,
        dayDateIso: String,
        input: AddStopInput,
        sortOrder: Int,
        existingStop: TripStop?
    ): TripStop = TripStop(
        id = resolvedStopId,
        dayId = dayId,
        stopType = input.stopType,
        title = input.title.trim(),
        notes = input.notes?.trim()?.ifBlank { null },
        startTimeIso = input.timeHhMm?.trim()?.takeIf { it.isNotEmpty() }?.let { "${dayDateIso}T$it:00Z" }
            ?: existingStop?.startTimeIso,
        endTimeIso = existingStop?.endTimeIso,
        latitude = existingStop?.latitude,
        longitude = existingStop?.longitude,
        confirmationCode = input.confirmationCode?.trim()?.ifBlank { null },
        sortOrder = sortOrder,
        groupPoll = input.groupPoll,
        transitMeta = if (input.stopType == TripStopType.TRANSIT) input.transitMeta ?: existingStop?.transitMeta else null,
        districtLabel = input.districtLabel ?: existingStop?.districtLabel,
        weatherLabel = input.weatherLabel ?: existingStop?.weatherLabel,
        photoTimestamps = existingStop?.photoTimestamps.orEmpty(),
        exifExtraCount = existingStop?.exifExtraCount ?: 0
    )

    override suspend fun voteGroupPoll(tripId: String, stopId: String, optionId: String): Result<TripDetail> {
        forcedFailure?.let { return Result.failure(it) }
        val existing = details[tripId] ?: return Result.failure(IllegalStateException("Trip not found"))
        val updated = existing.withPollVote(stopId, optionId)
        storeDetail(updated)
        return Result.success(updated)
    }

    override suspend fun pingPresence(tripId: String, activeScreen: String): List<OnlineViewer> = listOf(
        OnlineViewer("u-ken", "Ken", activeScreen),
        OnlineViewer("u-maya", "Maya", activeScreen)
    )

    override suspend fun createShareLink(
        tripId: String,
        role: TripRole,
        validForHours: Long
    ): Result<ShareLinkInfo> {
        forcedFailure?.let { return Result.failure(it) }
        val token = "demo-${tripId.take(8)}-${role.name.lowercase()}"
        return Result.success(
            ShareLinkInfo(
                token = token,
                fullShareUrl = "https://aero-backend-muy9.onrender.com/api/shared/$token",
                role = role,
                expiresAt = LocalDate.now().plusDays((validForHours / 24L).coerceAtLeast(1L)).toString()
            )
        )
    }

    override suspend fun clearLocalCache() {
        clearCacheCount++
        details.clear()
        _trips.value = emptyList()
    }

    private fun storeDetail(detail: TripDetail) {
        details[detail.id] = detail
        _trips.value = listOf(detail.toSummary()) + _trips.value.filterNot { it.id == detail.id }
    }
}
