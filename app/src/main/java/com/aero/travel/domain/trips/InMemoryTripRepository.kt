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
    private val forcedFailure: Throwable? = null
) : TripRepository {

    private val details = initialTrips.associateBy { it.id }.toMutableMap()
    private val _trips = MutableStateFlow(initialTrips.map { it.toSummary() })
    override val trips: StateFlow<List<TripSummary>> = _trips.asStateFlow()

    var refreshCount: Int = 0
    var clearCacheCount: Int = 0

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
                    sortOrder = idx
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
        val newStop = TripStop(
            id = resolvedStopId,
            dayId = dayId,
            stopType = input.stopType,
            title = input.title.trim(),
            notes = input.notes?.trim()?.ifBlank { null },
            startTimeIso = input.timeHhMm?.trim()?.takeIf { it.isNotEmpty() }?.let { "${dayDateIso}T$it:00Z" },
            confirmationCode = input.confirmationCode?.trim()?.ifBlank { null },
            sortOrder = sortOrder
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
