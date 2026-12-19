package com.aero.travel.domain.trips

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Serializes optional rich itinerary metadata (universal group polls, perforated transit leg details,
 * district weather tags, EXIF photo preview stamps) cleanly inside backend stop notes so trips sync
 * with zero PostgreSQL schema breakage while stripping internal tags from visible UI copy.
 */
object StopRichMetadataCodec {

    private const val START_TAG = "[AERO_META]"
    private const val END_TAG = "[/AERO_META]"

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    @Serializable
    private data class PollOptionPayload(
        val id: String,
        val label: String,
        val baseVotes: Int = 0
    )

    @Serializable
    private data class PollPayload(
        val question: String,
        val options: List<PollOptionPayload> = emptyList(),
        val selectedOptionId: String? = null
    )

    @Serializable
    private data class TransitPayload(
        val badgeLabel: String = "RAIL PASS",
        val originCode: String,
        val originLabel: String,
        val destinationCode: String,
        val destinationLabel: String,
        val carrierLine: String,
        val seatInfo: String = "",
        val offlineQrReady: Boolean = true,
        val code: String? = null
    )

    @Serializable
    private data class RichMetaPayload(
        val poll: PollPayload? = null,
        val transit: TransitPayload? = null,
        val districtLabel: String? = null,
        val weatherLabel: String? = null,
        val photoTimestamps: List<String> = emptyList(),
        val exifExtraCount: Int = 0,
        val code: String? = null
    )

    data class DecodedStopMetadata(
        val visibleNotes: String?,
        val groupPoll: GroupPoll? = null,
        val transitMeta: TransitStopMeta? = null,
        val districtLabel: String? = null,
        val weatherLabel: String? = null,
        val photoTimestamps: List<String> = emptyList(),
        val exifExtraCount: Int = 0,
        val fallbackConfirmationCode: String? = null
    )

    /** Convenience wrapper encoding all rich metadata fields from an existing [TripStop]. */
    fun encodeStop(stop: TripStop, groupPollOverride: GroupPoll? = stop.groupPoll): String? = encode(
        visibleNotes = stop.notes,
        groupPoll = groupPollOverride,
        transitMeta = stop.transitMeta,
        districtLabel = stop.districtLabel,
        weatherLabel = stop.weatherLabel,
        photoTimestamps = stop.photoTimestamps,
        exifExtraCount = stop.exifExtraCount,
        fallbackConfirmationCode = stop.confirmationCode
    )

    fun encode(
        visibleNotes: String?,
        groupPoll: GroupPoll? = null,
        transitMeta: TransitStopMeta? = null,
        districtLabel: String? = null,
        weatherLabel: String? = null,
        photoTimestamps: List<String> = emptyList(),
        exifExtraCount: Int = 0,
        fallbackConfirmationCode: String? = null
    ): String? {
        val cleanNotes = stripTag(visibleNotes)
        val hasRichFields = groupPoll != null ||
            transitMeta != null ||
            !districtLabel.isNullOrBlank() ||
            !weatherLabel.isNullOrBlank() ||
            photoTimestamps.isNotEmpty() ||
            exifExtraCount > 0 ||
            !fallbackConfirmationCode.isNullOrBlank()

        if (!hasRichFields) return cleanNotes

        val payload = RichMetaPayload(
            poll = groupPoll?.let { poll ->
                PollPayload(
                    question = poll.question,
                    options = poll.options.map { PollOptionPayload(it.id, it.label, it.baseVotes) },
                    selectedOptionId = poll.selectedOptionId
                )
            },
            transit = transitMeta?.let {
                TransitPayload(
                    badgeLabel = it.badgeLabel,
                    originCode = it.originCode,
                    originLabel = it.originLabel,
                    destinationCode = it.destinationCode,
                    destinationLabel = it.destinationLabel,
                    carrierLine = it.carrierLine,
                    seatInfo = it.seatInfo,
                    offlineQrReady = it.offlineQrReady,
                    code = fallbackConfirmationCode
                )
            },
            districtLabel = districtLabel?.trim()?.ifBlank { null },
            weatherLabel = weatherLabel?.trim()?.ifBlank { null },
            photoTimestamps = photoTimestamps,
            exifExtraCount = exifExtraCount,
            code = fallbackConfirmationCode?.trim()?.ifBlank { null }
        )
        val encoded = json.encodeToString(RichMetaPayload.serializer(), payload)
        return buildString {
            if (!cleanNotes.isNullOrBlank()) {
                append(cleanNotes)
                append('\n')
            }
            append(START_TAG)
            append(encoded)
            append(END_TAG)
        }
    }

    fun decode(rawNotes: String?): DecodedStopMetadata {
        if (rawNotes.isNullOrBlank()) return DecodedStopMetadata(visibleNotes = null)
        val startIdx = rawNotes.indexOf(START_TAG)
        val endIdx = if (startIdx >= 0) rawNotes.indexOf(END_TAG, startIdx + START_TAG.length) else -1
        if (startIdx < 0 || endIdx < 0) {
            return DecodedStopMetadata(visibleNotes = rawNotes.trim().ifBlank { null })
        }

        val visible = (rawNotes.substring(0, startIdx) + rawNotes.substring(endIdx + END_TAG.length))
            .trim()
            .ifBlank { null }
        val jsonBody = rawNotes.substring(startIdx + START_TAG.length, endIdx)
        val parsed = runCatching {
            json.decodeFromString(RichMetaPayload.serializer(), jsonBody)
        }.getOrNull() ?: return DecodedStopMetadata(visibleNotes = visible)

        val poll = parsed.poll?.let { p ->
            val options = p.options.map { PollOption(it.id, it.label, it.baseVotes) }
            if (options.isNotEmpty()) {
                GroupPoll(question = p.question, options = options, selectedOptionId = p.selectedOptionId)
            } else {
                null
            }
        }
        val transit = parsed.transit?.let { t ->
            TransitStopMeta(
                badgeLabel = t.badgeLabel,
                originCode = t.originCode,
                originLabel = t.originLabel,
                destinationCode = t.destinationCode,
                destinationLabel = t.destinationLabel,
                carrierLine = t.carrierLine,
                seatInfo = t.seatInfo,
                offlineQrReady = t.offlineQrReady
            )
        }
        return DecodedStopMetadata(
            visibleNotes = visible,
            groupPoll = poll,
            transitMeta = transit,
            districtLabel = parsed.districtLabel,
            weatherLabel = parsed.weatherLabel,
            photoTimestamps = parsed.photoTimestamps,
            exifExtraCount = parsed.exifExtraCount,
            fallbackConfirmationCode = parsed.code ?: parsed.transit?.code
        )
    }

    private fun stripTag(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val startIdx = raw.indexOf(START_TAG)
        val endIdx = if (startIdx >= 0) raw.indexOf(END_TAG, startIdx + START_TAG.length) else -1
        return if (startIdx >= 0 && endIdx > startIdx) {
            (raw.substring(0, startIdx) + raw.substring(endIdx + END_TAG.length)).trim().ifBlank { null }
        } else {
            raw.trim().ifBlank { null }
        }
    }
}
