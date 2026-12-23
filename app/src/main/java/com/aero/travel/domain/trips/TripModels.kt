package com.aero.travel.domain.trips

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TripRole {
    OWNER,
    EDITOR,
    COMMENTER,
    VIEWER
}

enum class TripStopType(val code: String, val displayLabel: String) {
    ACTIVITY("ACTIVITY", "ACTIVITY"),
    FOOD("FOOD", "FOOD"),
    HOTEL("HOTEL", "HOTEL"),
    TRANSIT("TRANSIT", "TRANSIT");

    companion object {
        fun fromWire(raw: String?): TripStopType =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: ACTIVITY
    }
}

enum class BudgetTier(val chipLabel: String, val promptValue: String) {
    BUDGET("Budget $", "budget-friendly"),
    MODERATE("Moderate $$", "moderate"),
    LUXURY("Luxury $$$", "luxury")
}

/**
 * Selection cardinality for a server-driven BYO-AI prompt category.
 */
enum class PromptSelectionMode {
    MULTI,
    SINGLE;

    companion object {
        fun fromWire(raw: String?): PromptSelectionMode =
            if (raw.equals("SINGLE", ignoreCase = true)) SINGLE else MULTI
    }
}

data class PromptCategoryOption(
    val id: String,
    val label: String,
    val promptValue: String,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)

data class PromptCategory(
    val key: String,
    val title: String,
    val selectionMode: PromptSelectionMode,
    val hintLabel: String,
    val promptLabel: String,
    val sortOrder: Int = 0,
    val options: List<PromptCategoryOption>
) {
    fun defaultSelectionIds(): Set<String> = when (selectionMode) {
        PromptSelectionMode.MULTI -> options.filter { it.isDefault }.map { it.id }.toSet()
        PromptSelectionMode.SINGLE -> listOfNotNull(
            options.firstOrNull { it.isDefault }?.id ?: options.firstOrNull()?.id
        ).toSet()
    }

    fun toggleOption(currentSelectedIds: Set<String>, optionId: String): Set<String> {
        if (options.none { it.id == optionId }) return currentSelectedIds
        return when (selectionMode) {
            PromptSelectionMode.MULTI -> if (optionId in currentSelectedIds) {
                currentSelectedIds - optionId
            } else {
                currentSelectedIds + optionId
            }
            PromptSelectionMode.SINGLE -> setOf(optionId)
        }
    }

    fun trailingHint(selectedIds: Set<String>): String = when (selectionMode) {
        PromptSelectionMode.MULTI -> if (selectedIds.isNotEmpty()) "${selectedIds.size} SELECTED" else hintLabel
        PromptSelectionMode.SINGLE -> hintLabel
    }

    fun selectedPromptValues(selectedIds: Set<String>): List<String> {
        val selected = options.filter { it.id in selectedIds }.map { it.promptValue }
        return when (selectionMode) {
            PromptSelectionMode.MULTI -> selected.distinct()
            PromptSelectionMode.SINGLE -> selected.take(1)
        }
    }
}

data class PromptCatalog(
    val versionHash: Long = 0L,
    val categories: List<PromptCategory>
) {
    fun defaultSelections(): Map<String, Set<String>> =
        categories.associate { it.key to it.defaultSelectionIds() }

    /**
     * Aligns [existing] user picks to the latest server catalog while initializing newly added categories.
     */
    fun mergeSelections(existing: Map<String, Set<String>>): Map<String, Set<String>> =
        categories.associate { category ->
            val validIds = category.options.map { it.id }.toSet()
            val merged = if (!existing.containsKey(category.key)) {
                category.defaultSelectionIds()
            } else {
                val intersected = existing[category.key].orEmpty().filter { it in validIds }.toSet()
                when (category.selectionMode) {
                    PromptSelectionMode.MULTI -> intersected
                    PromptSelectionMode.SINGLE -> if (intersected.isNotEmpty()) {
                        setOf(category.options.first { it.id in intersected }.id)
                    } else {
                        category.defaultSelectionIds()
                    }
                }
            }
            category.key to merged
        }
}

/**
 * Bundled instant offline fallback catalog matching backend V2__prompt_categories.sql defaults.
 */
object DefaultPromptCatalog {
    fun catalog(): PromptCatalog = PromptCatalog(
        versionHash = 0L,
        categories = listOf(
            PromptCategory(
                key = "interests",
                title = "INTERESTS & VIBES",
                selectionMode = PromptSelectionMode.MULTI,
                hintLabel = "MULTI-SELECT",
                promptLabel = "Interests",
                sortOrder = 1,
                options = listOf(
                    PromptCategoryOption("food", "Food", "Food", isDefault = true, sortOrder = 1),
                    PromptCategoryOption("temples", "Temples", "Temples", isDefault = true, sortOrder = 2),
                    PromptCategoryOption("museums", "Museums", "Museums", isDefault = false, sortOrder = 3),
                    PromptCategoryOption("nature", "Nature", "Nature", isDefault = false, sortOrder = 4),
                    PromptCategoryOption("hidden_cafes", "Hidden Cafes", "Hidden Cafes", isDefault = false, sortOrder = 5)
                )
            ),
            PromptCategory(
                key = "budget",
                title = "BUDGET",
                selectionMode = PromptSelectionMode.SINGLE,
                hintLabel = "SINGLE CHOICE",
                promptLabel = "Budget",
                sortOrder = 2,
                options = listOf(
                    PromptCategoryOption("budget", "Budget $", "budget-friendly", isDefault = false, sortOrder = 1),
                    PromptCategoryOption("moderate", "Moderate $$", "moderate", isDefault = true, sortOrder = 2),
                    PromptCategoryOption("luxury", "Luxury $$$", "luxury", isDefault = false, sortOrder = 3)
                )
            )
        )
    )
}

data class TripSummary(
    val id: String,
    val ownerId: String = "",
    val title: String,
    val destination: String,
    val startDate: String,
    val endDate: String,
    val isTemplate: Boolean = false,
    val cachedMbLabel: String = "Offline Ready"
) {
    val destinationCode: String
        get() = TripAirportLookup.codeFor(destination)

    val dayCount: Int
        get() {
            val start = runCatching { LocalDate.parse(startDate) }.getOrNull() ?: return 1
            val end = runCatching { LocalDate.parse(endDate) }.getOrNull() ?: return 1
            return (ChronoUnit.DAYS.between(start, end) + 1L).coerceAtLeast(1L).toInt()
        }

    val dateRangeLabel: String
        get() {
            val start = runCatching { LocalDate.parse(startDate) }.getOrNull() ?: return "$startDate – $endDate"
            val end = runCatching { LocalDate.parse(endDate) }.getOrNull() ?: return startDate
            val monthDay = DateTimeFormatter.ofPattern("MMM d", Locale.US)
            return if (start.month == end.month && start.year == end.year) {
                "${start.format(monthDay).uppercase(Locale.US)}–${end.dayOfMonth}"
            } else {
                "${start.format(monthDay).uppercase(Locale.US)}–${end.format(monthDay).uppercase(Locale.US)}"
            }
        }
}

data class TripDay(
    val id: String,
    val tripId: String,
    val dayNumber: Int,
    val tripDate: String,
    val label: String
)

data class PollOption(
    val id: String,
    val label: String,
    val baseVotes: Int = 0
)

data class GroupPoll(
    val question: String,
    val options: List<PollOption>,
    val selectedOptionId: String? = null
) {
    val totalVotes: Int
        get() = options.sumOf { votesFor(it) }

    fun votesFor(option: PollOption): Int =
        option.baseVotes.coerceAtLeast(0) + if (selectedOptionId == option.id) 1 else 0

    fun percentageFor(option: PollOption): Int {
        val total = totalVotes
        if (total <= 0) return 0
        return ((votesFor(option) * 100.0) / total).roundToInt()
    }

    fun leadingOption(): PollOption? =
        options.maxByOrNull { votesFor(it) }

    fun withVote(optionId: String): GroupPoll =
        if (options.any { it.id == optionId }) copy(selectedOptionId = optionId) else this

    fun withAddedOption(label: String): GroupPoll {
        val cleanLabel = label.trim()
        if (cleanLabel.isEmpty()) return this
        val nextLetter = ('A' + options.size.coerceAtMost(25)).toString()
        return copy(options = options + PollOption(id = nextLetter, label = cleanLabel, baseVotes = 0))
    }
}

data class TransitStopMeta(
    val badgeLabel: String = "RAIL PASS",
    val originCode: String,
    val originLabel: String,
    val destinationCode: String,
    val destinationLabel: String,
    val carrierLine: String,
    val seatInfo: String = "",
    val offlineQrReady: Boolean = true
)

data class OnlineViewer(
    val userId: String,
    val displayName: String,
    val activeScreen: String
)

data class ShareLinkInfo(
    val token: String,
    val fullShareUrl: String,
    val role: TripRole,
    val expiresAt: String
)

data class TripStop(
    val id: String,
    val dayId: String,
    val stopType: TripStopType,
    val title: String,
    val notes: String? = null,
    val startTimeIso: String? = null,
    val endTimeIso: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val confirmationCode: String? = null,
    val sortOrder: Int = 0,
    val groupPoll: GroupPoll? = null,
    val transitMeta: TransitStopMeta? = null,
    val districtLabel: String? = null,
    val weatherLabel: String? = null,
    val photoTimestamps: List<String> = emptyList(),
    val exifExtraCount: Int = 0
) {
    /** Extracts `HH:mm` from [startTimeIso] or returns [default] when unset. */
    fun formattedTimeHhMm(default: String = "09:00"): String =
        startTimeIso?.substringAfter('T', missingDelimiterValue = "")?.take(5)?.ifBlank { null } ?: default

    /** Builds an [AddStopInput] preserving stop fields while applying optional overrides. */
    fun toUpsertInput(
        groupPollOverride: GroupPoll? = groupPoll,
        titleOverride: String = title,
        districtOverride: String? = districtLabel
    ): AddStopInput = AddStopInput(
        stopType = stopType,
        title = titleOverride,
        notes = notes,
        timeHhMm = startTimeIso?.substringAfter('T', missingDelimiterValue = "")?.take(5)?.ifBlank { null },
        confirmationCode = confirmationCode,
        groupPoll = groupPollOverride,
        transitMeta = transitMeta,
        districtLabel = districtOverride,
        weatherLabel = weatherLabel
    )
}

data class TripDetail(
    val id: String,
    val title: String,
    val destination: String,
    val startDate: String,
    val endDate: String,
    val viewerRole: TripRole = TripRole.OWNER,
    val days: List<TripDay> = emptyList(),
    val stops: List<TripStop> = emptyList()
) {
    /** Applies an optimistic or persisted [GroupPoll] vote to [stopId] without altering other stops. */
    fun withPollVote(stopId: String, optionId: String): TripDetail = copy(
        stops = stops.map { stop ->
            if (stop.id == stopId && stop.groupPoll != null) {
                stop.copy(groupPoll = stop.groupPoll.withVote(optionId))
            } else {
                stop
            }
        }
    )

    fun toSummary(): TripSummary = TripSummary(
        id = id,
        title = title,
        destination = destination,
        startDate = startDate,
        endDate = endDate
    )

    fun headerCoordinatesEyebrow(): String {
        val coordStop = stops.firstOrNull { it.latitude != null && it.longitude != null }
        val cityToken = destination.substringBefore(',').trim().ifBlank { destination }.uppercase(Locale.US)
        return if (coordStop != null && coordStop.latitude != null && coordStop.longitude != null) {
            val latHem = if (coordStop.latitude >= 0) "N" else "S"
            val lonHem = if (coordStop.longitude >= 0) "E" else "W"
            String.format(
                Locale.US,
                "%.2f° %s, %.2f° %s • %s",
                abs(coordStop.latitude),
                latHem,
                abs(coordStop.longitude),
                lonHem,
                cityToken
            )
        } else {
            "${TripAirportLookup.codeFor(destination)} • $cityToken"
        }
    }
}

data class AiDraftStop(
    val localId: String = UUID.randomUUID().toString(),
    val stopType: TripStopType = TripStopType.ACTIVITY,
    val title: String,
    val notes: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val confirmationCode: String? = null,
    val groupPoll: GroupPoll? = null,
    val transitMeta: TransitStopMeta? = null,
    val districtLabel: String? = null,
    val weatherLabel: String? = null,
    val photoTimestamps: List<String> = emptyList(),
    val exifExtraCount: Int = 0
)

data class AiDraftDay(
    val dayNumber: Int,
    val label: String,
    val stops: List<AiDraftStop>
)

data class AiDraftTrip(
    val title: String,
    val destination: String,
    val startDate: String,
    val endDate: String,
    val days: List<AiDraftDay>
) {
    val totalStopsCount: Int
        get() = days.sumOf { it.stops.size }

    fun withDayStopMoved(dayNumber: Int, stopIndex: Int, delta: Int): AiDraftTrip {
        val updatedDays = days.map { day ->
            if (day.dayNumber != dayNumber) return@map day
            val targetIndex = stopIndex + delta
            if (stopIndex !in day.stops.indices || targetIndex !in day.stops.indices) return@map day
            val mutable = day.stops.toMutableList()
            val item = mutable.removeAt(stopIndex)
            mutable.add(targetIndex, item)
            day.copy(stops = mutable)
        }
        return copy(days = updatedDays)
    }

    fun withDayStopRemoved(dayNumber: Int, localId: String): AiDraftTrip {
        val updatedDays = days.map { day ->
            if (day.dayNumber == dayNumber) {
                day.copy(stops = day.stops.filterNot { it.localId == localId })
            } else {
                day
            }
        }
        return copy(days = updatedDays)
    }

    fun withDayStopUpdated(dayNumber: Int, localId: String, title: String, notes: String?): AiDraftTrip {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return this
        val updatedDays = days.map { day ->
            if (day.dayNumber == dayNumber) {
                day.copy(
                    stops = day.stops.map { stop ->
                        if (stop.localId == localId) stop.copy(title = cleanTitle, notes = notes?.trim()?.ifBlank { null }) else stop
                    }
                )
            } else {
                day
            }
        }
        return copy(days = updatedDays)
    }
}

data class AiPromptBundle(
    val promptText: String,
    val claudeUrl: String,
    val chatgptUrl: String
)

data class AddStopInput(
    val stopType: TripStopType,
    val title: String,
    val notes: String? = null,
    val timeHhMm: String? = null,
    val confirmationCode: String? = null,
    val groupPoll: GroupPoll? = null,
    val transitMeta: TransitStopMeta? = null,
    val districtLabel: String? = null,
    val weatherLabel: String? = null
)

data class SampleRouteTemplate(
    val id: String,
    val airportCode: String,
    val usesWarmGradient: Boolean,
    val title: String,
    val subtitle: String,
    val draftTrip: AiDraftTrip
)

/**
 * Resolves compact 3-letter airport/city codes for itinerary badges and boarding passes.
 */
object TripAirportLookup {
    private val knownCodes = listOf(
        "kyoto" to "KIX",
        "osaka" to "KIX",
        "tokyo" to "HND",
        "lisbon" to "LIS",
        "sintra" to "LIS",
        "iceland" to "KEF",
        "reykjavik" to "KEF",
        "paris" to "CDG",
        "london" to "LHR",
        "rome" to "FCO",
        "new york" to "JFK",
        "san francisco" to "SFO",
        "seoul" to "ICN",
        "singapore" to "SIN",
        "bangkok" to "BKK",
        "swiss" to "ZRH",
        "zurich" to "ZRH",
        "barcelona" to "BCN"
    )

    fun codeFor(destination: String): String {
        val lower = destination.trim().lowercase(Locale.US)
        knownCodes.firstOrNull { (needle, _) -> lower.contains(needle) }?.let { return it.second }
        val letters = destination.filter { it.isLetter() }.uppercase(Locale.US)
        return when {
            letters.length >= 3 -> letters.take(3)
            letters.isNotEmpty() -> letters.padEnd(3, 'X')
            else -> "AERO"
        }
    }
}
