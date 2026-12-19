package com.aero.travel.data.trips

import android.content.Context
import com.aero.travel.BuildConfig
import com.aero.travel.data.network.ApiErrorParser
import com.aero.travel.domain.auth.AuthRepository
import com.aero.travel.domain.trips.AddStopInput
import com.aero.travel.domain.trips.AiDraftTrip
import com.aero.travel.domain.trips.AiPromptBundle
import com.aero.travel.domain.trips.BudgetTier
import com.aero.travel.domain.trips.OnlineViewer
import com.aero.travel.domain.trips.ShareLinkInfo
import com.aero.travel.domain.trips.StopRichMetadataCodec
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripRepository
import com.aero.travel.domain.trips.TripRole
import com.aero.travel.domain.trips.TripSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

@Serializable
data class CachedTripsSnapshot(
    val summaries: List<TripEntityDto> = emptyList(),
    val details: Map<String, TripDetailResponseDto> = emptyMap()
)

interface TripCacheStore {
    suspend fun loadSnapshot(): CachedTripsSnapshot
    suspend fun saveSummaries(summaries: List<TripEntityDto>)
    suspend fun saveDetail(detail: TripDetailResponseDto)
    suspend fun clear()
}

class InMemoryTripCacheStore : TripCacheStore {
    private var snapshot = CachedTripsSnapshot()
    override suspend fun loadSnapshot(): CachedTripsSnapshot = snapshot
    override suspend fun saveSummaries(summaries: List<TripEntityDto>) {
        snapshot = snapshot.copy(summaries = summaries)
    }
    override suspend fun saveDetail(detail: TripDetailResponseDto) {
        snapshot = snapshot.copy(details = snapshot.details + (detail.id to detail))
    }
    override suspend fun clear() {
        snapshot = CachedTripsSnapshot()
    }
}

/**
 * Stores non-secret itinerary summaries and offline stop details in sandbox storage for <16ms startup.
 */
class FileTripCacheStore(
    context: Context,
    private val json: Json = Json { ignoreUnknownKeys = true; explicitNulls = false }
) : TripCacheStore {

    private val cacheFile = File(context.applicationContext.filesDir, CACHE_FILE_NAME)

    override suspend fun loadSnapshot(): CachedTripsSnapshot = withContext(Dispatchers.IO) {
        if (!cacheFile.exists()) return@withContext CachedTripsSnapshot()
        runCatching {
            json.decodeFromString(CachedTripsSnapshot.serializer(), cacheFile.readText())
        }.getOrElse {
            CachedTripsSnapshot()
        }
    }

    override suspend fun saveSummaries(summaries: List<TripEntityDto>) = withContext(Dispatchers.IO) {
        val current = loadSnapshot()
        persist(current.copy(summaries = summaries))
    }

    override suspend fun saveDetail(detail: TripDetailResponseDto) = withContext(Dispatchers.IO) {
        val current = loadSnapshot()
        val updatedDetails = current.details + (detail.id to detail)
        val summaryItem = TripEntityDto(
            id = detail.id,
            title = detail.title,
            destination = detail.destination,
            startDate = detail.startDate,
            endDate = detail.endDate
        )
        val mergedSummaries = listOf(summaryItem) + current.summaries.filterNot { it.id == detail.id }
        persist(CachedTripsSnapshot(summaries = mergedSummaries, details = updatedDetails))
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        if (cacheFile.exists()) {
            cacheFile.delete()
        }
        Unit
    }

    private fun persist(snapshot: CachedTripsSnapshot) {
        runCatching {
            cacheFile.parentFile?.mkdirs()
            val temp = File(cacheFile.parentFile, "$CACHE_FILE_NAME.tmp")
            temp.writeText(json.encodeToString(CachedTripsSnapshot.serializer(), snapshot))
            if (!temp.renameTo(cacheFile)) {
                temp.copyTo(cacheFile, overwrite = true)
                temp.delete()
            }
        }
    }

    companion object {
        private const val CACHE_FILE_NAME = "aero_trips_cache.json"
    }
}

/**
 * Production TripRepository backed by aero-backend REST APIs + offline sandbox cache.
 */
class RemoteTripRepository(
    private val tripsApi: AeroTripsApi,
    private val cacheStore: TripCacheStore,
    private val authRepository: AuthRepository,
    private val errorParser: ApiErrorParser = ApiErrorParser(),
    private val pollVoteStore: FoodPollVoteStore = InMemoryFoodPollVoteStore()
) : TripRepository {

    private val _trips = MutableStateFlow<List<TripSummary>>(emptyList())
    override val trips: StateFlow<List<TripSummary>> = _trips.asStateFlow()

    override suspend fun loadCachedTrips(): List<TripSummary> {
        val cached = cacheStore.loadSnapshot().summaries.map { it.toDomain() }
        if (cached.isNotEmpty()) {
            _trips.value = cached
        }
        return cached
    }

    override suspend fun refreshTrips(): Result<List<TripSummary>> = executeGuarded {
        val dtos = tripsApi.listMyTrips()
        cacheStore.saveSummaries(dtos)
        dtos.map { it.toDomain() }.also { _trips.value = it }
    }

    override suspend fun getTripDetail(tripId: String): Result<TripDetail> {
        val localVotes = pollVoteStore.getAllVotes()
        val networkResult = executeGuarded {
            val dto = tripsApi.getTripDetail(tripId)
            cacheStore.saveDetail(dto)
            dto.toDomain(localVotes)
        }
        if (networkResult.isSuccess) return networkResult

        val cached = cacheStore.loadSnapshot().details[tripId]?.toDomain(localVotes)
        return if (cached != null) Result.success(cached) else networkResult
    }

    override suspend fun createBlankTrip(
        title: String,
        destination: String,
        startDate: String,
        endDate: String
    ): Result<TripDetail> = executeGuarded {
        val dto = tripsApi.createTrip(
            CreateTripRequestDto(
                title = title.trim(),
                destination = destination.trim(),
                startDate = startDate.trim(),
                endDate = endDate.trim()
            )
        )
        cacheStore.saveDetail(dto)
        val domain = dto.toDomain(pollVoteStore.getAllVotes())
        _trips.value = listOf(domain.toSummary()) + _trips.value.filterNot { it.id == domain.id }
        domain
    }

    override suspend fun buildAiPrompt(
        destination: String,
        startDate: String,
        endDate: String,
        interests: List<String>,
        budget: BudgetTier
    ): AiPromptBundle {
        val networkBundle = runCatching {
            val resp = tripsApi.buildAiPrompt(
                PromptBuilderRequestDto(
                    destination = destination.trim(),
                    startDate = startDate.trim(),
                    endDate = endDate.trim(),
                    interests = interests.takeIf { it.isNotEmpty() }?.joinToString(", "),
                    budget = budget.promptValue
                )
            )
            AiPromptBundle(
                promptText = resp.promptText,
                claudeUrl = resp.claudePrefillUrl,
                chatgptUrl = resp.chatgptPrefillUrl
            )
        }.getOrNull()

        return networkBundle ?: AiDraftParser.buildOfflinePrompt(
            destination = destination,
            startDate = startDate,
            endDate = endDate,
            interests = interests,
            budget = budget
        )
    }

    override suspend fun importDraft(draft: AiDraftTrip): Result<TripDetail> = executeGuarded {
        val dto = tripsApi.importFromStructuredJson(draft.toDto())
        cacheStore.saveDetail(dto)
        val domain = dto.toDomain(pollVoteStore.getAllVotes())
        _trips.value = listOf(domain.toSummary()) + _trips.value.filterNot { it.id == domain.id }
        domain
    }

    override suspend fun importRawText(rawText: String): Result<TripDetail> = executeGuarded {
        val dto = tripsApi.importFromAiText(ImportRawTextRequestDto(rawText = rawText))
        cacheStore.saveDetail(dto)
        val domain = dto.toDomain(pollVoteStore.getAllVotes())
        _trips.value = listOf(domain.toSummary()) + _trips.value.filterNot { it.id == domain.id }
        domain
    }

    override suspend fun upsertStop(
        tripId: String,
        dayId: String,
        dayDateIso: String,
        stopId: String?,
        input: AddStopInput,
        sortOrder: Int
    ): Result<TripDetail> = executeGuarded {
        val resolvedStopId = stopId ?: UUID.randomUUID().toString()
        val encodedNotes = StopRichMetadataCodec.encode(
            visibleNotes = input.notes,
            foodPoll = input.foodPoll,
            transitMeta = input.transitMeta,
            districtLabel = input.districtLabel,
            weatherLabel = input.weatherLabel,
            fallbackConfirmationCode = input.confirmationCode
        )
        if (input.foodPoll?.selectedOptionId != null) {
            pollVoteStore.saveVote(resolvedStopId, input.foodPoll.selectedOptionId)
        }
        val startIso = formatInstantIso(dayDateIso, input.timeHhMm)
        val mutation = OutboxMutationDto(
            clientMutationId = UUID.randomUUID().toString(),
            op = "UPSERT_STOP",
            stopId = resolvedStopId,
            dayId = dayId,
            stopType = input.stopType.code,
            title = input.title.trim(),
            notes = encodedNotes,
            startTime = startIso,
            confirmationCode = input.confirmationCode?.trim()?.ifBlank { null },
            sortOrder = sortOrder
        )
        tripsApi.syncOutbox(tripId, SyncBatchRequestDto(mutations = listOf(mutation)))
        val refreshed = tripsApi.getTripDetail(tripId)
        cacheStore.saveDetail(refreshed)
        refreshed.toDomain(pollVoteStore.getAllVotes())
    }

    override suspend fun deleteStop(tripId: String, stopId: String): Result<TripDetail> = executeGuarded {
        val mutation = OutboxMutationDto(
            clientMutationId = UUID.randomUUID().toString(),
            op = "DELETE_STOP",
            stopId = stopId
        )
        tripsApi.syncOutbox(tripId, SyncBatchRequestDto(mutations = listOf(mutation)))
        val refreshed = tripsApi.getTripDetail(tripId)
        cacheStore.saveDetail(refreshed)
        refreshed.toDomain(pollVoteStore.getAllVotes())
    }

    override suspend fun voteFoodPoll(
        tripId: String,
        stopId: String,
        optionId: String
    ): Result<TripDetail> = executeGuarded {
        pollVoteStore.saveVote(stopId, optionId)
        val votes = pollVoteStore.getAllVotes()
        val cachedSnapshot = cacheStore.loadSnapshot().details[tripId]
        val detail = cachedSnapshot?.toDomain(votes)
            ?: tripsApi.getTripDetail(tripId).also { cacheStore.saveDetail(it) }.toDomain(votes)

        val targetStop = detail.stops.firstOrNull { it.id == stopId }
        val updatedPoll = targetStop?.foodPoll?.withVote(optionId)
        if (targetStop != null && updatedPoll != null && detail.viewerRole in setOf(TripRole.OWNER, TripRole.EDITOR)) {
            val updatedNotes = StopRichMetadataCodec.encode(
                visibleNotes = targetStop.notes,
                foodPoll = updatedPoll,
                transitMeta = targetStop.transitMeta,
                districtLabel = targetStop.districtLabel,
                weatherLabel = targetStop.weatherLabel,
                photoTimestamps = targetStop.photoTimestamps,
                exifExtraCount = targetStop.exifExtraCount,
                fallbackConfirmationCode = targetStop.confirmationCode
            )
            runCatching {
                tripsApi.syncOutbox(
                    tripId,
                    SyncBatchRequestDto(
                        mutations = listOf(
                            OutboxMutationDto(
                                clientMutationId = UUID.randomUUID().toString(),
                                op = "UPSERT_STOP",
                                stopId = targetStop.id,
                                dayId = targetStop.dayId,
                                stopType = targetStop.stopType.code,
                                title = targetStop.title,
                                notes = updatedNotes,
                                startTime = targetStop.startTimeIso,
                                endTime = targetStop.endTimeIso,
                                latitude = targetStop.latitude,
                                longitude = targetStop.longitude,
                                confirmationCode = targetStop.confirmationCode,
                                sortOrder = targetStop.sortOrder
                            )
                        )
                    )
                )
                val remoteLatest = tripsApi.getTripDetail(tripId)
                cacheStore.saveDetail(remoteLatest)
                return@executeGuarded remoteLatest.toDomain(votes)
            }
        }
        detail.copy(
            stops = detail.stops.map { s ->
                if (s.id == stopId && s.foodPoll != null) s.copy(foodPoll = s.foodPoll.withVote(optionId)) else s
            }
        )
    }

    override suspend fun pingPresence(tripId: String, activeScreen: String): List<OnlineViewer> =
        runCatching {
            tripsApi.heartbeatPresence(tripId, PresenceHeartbeatRequestDto(activeScreen))
                .map { it.toDomain() }
        }.getOrDefault(emptyList())

    override suspend fun createShareLink(
        tripId: String,
        role: TripRole,
        validForHours: Long
    ): Result<ShareLinkInfo> = executeGuarded {
        val resp = tripsApi.createShareLink(
            tripId = tripId,
            request = ShareLinkRequestDto(role = role.name, validForHours = validForHours)
        )
        val base = BuildConfig.AERO_API_BASE_URL.trimEnd('/')
        val fullUrl = if (resp.sharePath.startsWith("http")) {
            resp.sharePath
        } else {
            "$base${if (resp.sharePath.startsWith("/")) "" else "/"}${resp.sharePath}"
        }
        ShareLinkInfo(
            token = resp.token,
            fullShareUrl = fullUrl,
            role = role,
            expiresAt = resp.expiresAt
        )
    }

    override suspend fun clearLocalCache() {
        cacheStore.clear()
        pollVoteStore.clear()
        _trips.value = emptyList()
    }

    private suspend inline fun <T> executeGuarded(crossinline block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (ex: HttpException) {
            if (ex.code() == 401) {
                authRepository.handleUnauthorized()
            }
            Result.failure(IllegalStateException(errorParser.toUserMessage(ex), ex))
        } catch (ex: Throwable) {
            Result.failure(IllegalStateException(errorParser.toUserMessage(ex), ex))
        }
    }

    private fun formatInstantIso(dayDateIso: String, hhMm: String?): String? {
        val rawTime = hhMm?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return runCatching {
            val date = LocalDate.parse(dayDateIso)
            val time = LocalTime.parse(rawTime, DateTimeFormatter.ofPattern("H:mm"))
            "${date}T${time.format(DateTimeFormatter.ofPattern("HH:mm"))}:00Z"
        }.getOrNull()
    }
}
