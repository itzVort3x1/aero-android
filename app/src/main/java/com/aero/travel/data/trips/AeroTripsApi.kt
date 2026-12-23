package com.aero.travel.data.trips

import com.aero.travel.domain.trips.AiDraftDay
import com.aero.travel.domain.trips.AiDraftStop
import com.aero.travel.domain.trips.AiDraftTrip
import com.aero.travel.domain.trips.OnlineViewer
import com.aero.travel.domain.trips.PromptCatalog
import com.aero.travel.domain.trips.PromptCategory
import com.aero.travel.domain.trips.PromptCategoryOption
import com.aero.travel.domain.trips.PromptSelectionMode
import com.aero.travel.domain.trips.StopRichMetadataCodec
import com.aero.travel.domain.trips.TripDay
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripRole
import com.aero.travel.domain.trips.TripStop
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.domain.trips.TripSummary
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

@Serializable
data class CreateTripRequestDto(
    val title: String,
    val destination: String,
    val startDate: String,
    val endDate: String
)

@Serializable
data class TripEntityDto(
    val id: String,
    val ownerId: String = "",
    val title: String = "",
    val destination: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val template: Boolean = false
)

@Serializable
data class TripDayDto(
    val id: String,
    val tripId: String = "",
    val dayNumber: Int = 1,
    val tripDate: String = "",
    val label: String? = null
)

@Serializable
data class TripStopDto(
    val id: String,
    val dayId: String,
    val stopType: String = "ACTIVITY",
    val title: String = "",
    val notes: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val confirmationCode: String? = null,
    val sortOrder: Int = 0
)

@Serializable
data class TripDetailResponseDto(
    val id: String,
    val title: String,
    val destination: String,
    val startDate: String,
    val endDate: String,
    val viewerRole: String = "OWNER",
    val days: List<TripDayDto> = emptyList(),
    val stops: List<TripStopDto> = emptyList()
)

@Serializable
data class PromptOptionDto(
    val id: String,
    val label: String,
    val promptValue: String,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)

@Serializable
data class PromptCategoryDto(
    val key: String,
    val title: String,
    val selectionMode: String = "MULTI",
    val hintLabel: String = "",
    val promptLabel: String = "",
    val sortOrder: Int = 0,
    val options: List<PromptOptionDto> = emptyList()
)

@Serializable
data class PromptCatalogResponseDto(
    val versionHash: Long = 0L,
    val categories: List<PromptCategoryDto> = emptyList()
)

@Serializable
data class PromptBuilderRequestDto(
    val destination: String,
    val startDate: String,
    val endDate: String,
    val interests: String? = null,
    val budget: String? = null,
    val categorySelections: Map<String, List<String>>? = null
)

@Serializable
data class PromptBuilderResponseDto(
    val promptText: String,
    val claudePrefillUrl: String,
    val chatgptPrefillUrl: String
)

@Serializable
data class ImportRawTextRequestDto(
    val rawText: String
)

@Serializable
data class DraftStopPayloadDto(
    val stopType: String = "ACTIVITY",
    val title: String,
    val notes: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

@Serializable
data class DraftDayPayloadDto(
    val dayNumber: Int,
    val label: String? = null,
    val stops: List<DraftStopPayloadDto> = emptyList()
)

@Serializable
data class DraftTripPayloadDto(
    val title: String,
    val destination: String? = null,
    val startDate: String,
    val endDate: String,
    val days: List<DraftDayPayloadDto> = emptyList()
)

@Serializable
data class OutboxMutationDto(
    val clientMutationId: String,
    val op: String,
    val stopId: String,
    val dayId: String? = null,
    val stopType: String? = null,
    val title: String? = null,
    val notes: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val confirmationCode: String? = null,
    val sortOrder: Int? = null
)

@Serializable
data class SyncBatchRequestDto(
    val lastSyncedAt: String? = null,
    val mutations: List<OutboxMutationDto>
)

@Serializable
data class SyncBatchResponseDto(
    val serverTime: String = "",
    val appliedCount: Int = 0
)

@Serializable
data class PresenceHeartbeatRequestDto(
    val activeScreen: String = "timeline"
)

@Serializable
data class OnlineViewerDto(
    val userId: String = "",
    val displayName: String = "",
    val activeScreen: String = ""
)

@Serializable
data class ShareLinkRequestDto(
    val role: String,
    val validForHours: Long = 168L
)

@Serializable
data class ShareLinkResponseDto(
    val token: String = "",
    val sharePath: String = "",
    val expiresAt: String = ""
)

/**
 * Retrofit contract matching aero-backend TripController, AiDraftImportController,
 * PresenceController, and ShareController.
 */
interface AeroTripsApi {
    @GET("api/trips")
    suspend fun listMyTrips(): List<TripEntityDto>

    @POST("api/trips")
    suspend fun createTrip(@Body request: CreateTripRequestDto): TripDetailResponseDto

    @GET("api/trips/{tripId}")
    suspend fun getTripDetail(@Path("tripId") tripId: String): TripDetailResponseDto

    @POST("api/trips/{tripId}/sync")
    suspend fun syncOutbox(
        @Path("tripId") tripId: String,
        @Body request: SyncBatchRequestDto
    ): SyncBatchResponseDto

    @GET("api/trips/import/categories")
    suspend fun getPromptCategories(
        @Header("If-None-Match") ifNoneMatch: String? = null
    ): Response<PromptCatalogResponseDto>

    @POST("api/trips/import/prompt")
    suspend fun buildAiPrompt(@Body request: PromptBuilderRequestDto): PromptBuilderResponseDto

    @POST("api/trips/import/ai-text")
    suspend fun importFromAiText(@Body request: ImportRawTextRequestDto): TripDetailResponseDto

    @POST("api/trips/import/ai-json")
    suspend fun importFromStructuredJson(@Body request: DraftTripPayloadDto): TripDetailResponseDto

    @POST("api/trips/{tripId}/presence/heartbeat")
    suspend fun heartbeatPresence(
        @Path("tripId") tripId: String,
        @Body request: PresenceHeartbeatRequestDto
    ): List<OnlineViewerDto>

    @POST("api/trips/{tripId}/share-link")
    suspend fun createShareLink(
        @Path("tripId") tripId: String,
        @Body request: ShareLinkRequestDto
    ): ShareLinkResponseDto
}

fun PromptCatalogResponseDto.toDomain(): PromptCatalog = PromptCatalog(
    versionHash = versionHash,
    categories = categories
        .sortedWith(compareBy<PromptCategoryDto> { it.sortOrder }.thenBy { it.key })
        .map { cat ->
            val mode = PromptSelectionMode.fromWire(cat.selectionMode)
            PromptCategory(
                key = cat.key,
                title = cat.title,
                selectionMode = mode,
                hintLabel = cat.hintLabel.ifBlank {
                    if (mode == PromptSelectionMode.SINGLE) "SINGLE CHOICE" else "MULTI-SELECT"
                },
                promptLabel = cat.promptLabel.ifBlank { cat.title },
                sortOrder = cat.sortOrder,
                options = cat.options
                    .sortedWith(compareBy<PromptOptionDto> { it.sortOrder }.thenBy { it.id })
                    .map { opt ->
                        PromptCategoryOption(
                            id = opt.id,
                            label = opt.label,
                            promptValue = opt.promptValue,
                            isDefault = opt.isDefault,
                            sortOrder = opt.sortOrder
                        )
                    }
            )
        }
)

fun TripEntityDto.toDomain(): TripSummary = TripSummary(
    id = id,
    ownerId = ownerId,
    title = title,
    destination = destination,
    startDate = startDate,
    endDate = endDate,
    isTemplate = template
)

fun TripDetailResponseDto.toDomain(localPollVotes: Map<String, String> = emptyMap()): TripDetail = TripDetail(
    id = id,
    title = title,
    destination = destination,
    startDate = startDate,
    endDate = endDate,
    viewerRole = runCatching { TripRole.valueOf(viewerRole.uppercase()) }.getOrDefault(TripRole.OWNER),
    days = days.map { d ->
        TripDay(
            id = d.id,
            tripId = d.tripId,
            dayNumber = d.dayNumber,
            tripDate = d.tripDate,
            label = d.label?.ifBlank { null } ?: "Day ${d.dayNumber}"
        )
    },
    stops = stops.map { s ->
        val decoded = StopRichMetadataCodec.decode(s.notes)
        val mergedPoll = decoded.groupPoll?.let { poll ->
            val savedOption = localPollVotes[s.id]
            if (savedOption != null) poll.withVote(savedOption) else poll
        }
        TripStop(
            id = s.id,
            dayId = s.dayId,
            stopType = TripStopType.fromWire(s.stopType),
            title = s.title,
            notes = decoded.visibleNotes,
            startTimeIso = s.startTime,
            endTimeIso = s.endTime,
            latitude = s.latitude,
            longitude = s.longitude,
            confirmationCode = s.confirmationCode?.ifBlank { null } ?: decoded.fallbackConfirmationCode,
            sortOrder = s.sortOrder,
            groupPoll = mergedPoll,
            transitMeta = decoded.transitMeta,
            districtLabel = decoded.districtLabel,
            weatherLabel = decoded.weatherLabel,
            photoTimestamps = decoded.photoTimestamps,
            exifExtraCount = decoded.exifExtraCount
        )
    }
)

fun AiDraftTrip.toDto(): DraftTripPayloadDto = DraftTripPayloadDto(
    title = title,
    destination = destination,
    startDate = startDate,
    endDate = endDate,
    days = days.map { day ->
        DraftDayPayloadDto(
            dayNumber = day.dayNumber,
            label = day.label,
            stops = day.stops.map { stop ->
                val encodedNotes = StopRichMetadataCodec.encode(
                    visibleNotes = stop.notes,
                    groupPoll = stop.groupPoll,
                    transitMeta = stop.transitMeta,
                    districtLabel = stop.districtLabel,
                    weatherLabel = stop.weatherLabel,
                    photoTimestamps = stop.photoTimestamps,
                    exifExtraCount = stop.exifExtraCount,
                    fallbackConfirmationCode = stop.confirmationCode
                )
                DraftStopPayloadDto(
                    stopType = stop.stopType.code,
                    title = stop.title,
                    notes = encodedNotes,
                    startTime = stop.startTime,
                    endTime = stop.endTime,
                    latitude = stop.latitude,
                    longitude = stop.longitude
                )
            }
        )
    }
)

fun OnlineViewerDto.toDomain(): OnlineViewer = OnlineViewer(
    userId = userId,
    displayName = displayName.ifBlank { "Traveler" },
    activeScreen = activeScreen.ifBlank { "timeline" }
)

fun DraftTripPayloadDto.toDomain(): AiDraftTrip = AiDraftTrip(
    title = title,
    destination = destination?.ifBlank { null } ?: title,
    startDate = startDate,
    endDate = endDate,
    days = days.map { day ->
        AiDraftDay(
            dayNumber = day.dayNumber,
            label = day.label?.ifBlank { null } ?: "Day ${day.dayNumber}",
            stops = day.stops.map { stop ->
                val decoded = StopRichMetadataCodec.decode(stop.notes)
                AiDraftStop(
                    stopType = TripStopType.fromWire(stop.stopType),
                    title = stop.title,
                    notes = decoded.visibleNotes,
                    startTime = stop.startTime,
                    endTime = stop.endTime,
                    latitude = stop.latitude,
                    longitude = stop.longitude,
                    confirmationCode = decoded.fallbackConfirmationCode,
                    groupPoll = decoded.groupPoll,
                    transitMeta = decoded.transitMeta,
                    districtLabel = decoded.districtLabel,
                    weatherLabel = decoded.weatherLabel,
                    photoTimestamps = decoded.photoTimestamps,
                    exifExtraCount = decoded.exifExtraCount
                )
            }
        )
    }
)
