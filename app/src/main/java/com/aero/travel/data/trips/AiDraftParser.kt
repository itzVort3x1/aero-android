package com.aero.travel.data.trips

import com.aero.travel.domain.trips.AiDraftTrip
import com.aero.travel.domain.trips.AiPromptBundle
import com.aero.travel.domain.trips.BudgetTier
import com.aero.travel.domain.trips.PromptCategory
import kotlinx.serialization.json.Json
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.LocalDate

sealed interface DraftParseResult {
    data class Success(val draft: AiDraftTrip, val gpsStopsCount: Int) : DraftParseResult
    data class Failure(val reason: String, val fixerPrompt: String) : DraftParseResult
}

/**
 * Pure Kotlin client parser & prompt builder mirroring backend AiDraftImportService / ByoPromptBuilder rules.
 * Strips conversational AI prose and markdown code fences offline in <16ms.
 */
object AiDraftParser {

    private val json = Json { ignoreUnknownKeys = true }
    private val jsonFenceRegex = Regex("```(?:json)?\\s*(\\{.*\\})\\s*```", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

    fun buildOfflinePrompt(
        destination: String,
        startDate: String,
        endDate: String,
        categories: List<PromptCategory>,
        selections: Map<String, Set<String>>
    ): AiPromptBundle {
        val preferenceLines = categories
            .sortedBy { it.sortOrder }
            .mapNotNull { category ->
                val selectedValues = category.selectedPromptValues(selections[category.key].orEmpty())
                if (selectedValues.isEmpty()) {
                    null
                } else {
                    val label = category.promptLabel.trim().ifBlank { category.title }
                    "$label: ${selectedValues.joinToString(", ")}."
                }
            }
        val preferenceSection = if (preferenceLines.isEmpty()) {
            "Interests: highlights, local food. Budget: moderate."
        } else {
            preferenceLines.joinToString("\n")
        }
        return buildBundleFromPreferences(
            destination = destination,
            startDate = startDate,
            endDate = endDate,
            preferenceSection = preferenceSection
        )
    }

    fun buildOfflinePrompt(
        destination: String,
        startDate: String,
        endDate: String,
        interests: List<String>,
        budget: BudgetTier
    ): AiPromptBundle {
        val cleanInterests = interests.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "highlights, local food"
        return buildBundleFromPreferences(
            destination = destination,
            startDate = startDate,
            endDate = endDate,
            preferenceSection = "Interests: $cleanInterests. Budget: ${budget.promptValue}."
        )
    }

    private fun buildBundleFromPreferences(
        destination: String,
        startDate: String,
        endDate: String,
        preferenceSection: String
    ): AiPromptBundle {
        val cleanDest = destination.trim().ifBlank { "Kyoto, Japan" }
        val prompt = """
            Plan a trip to $cleanDest from $startDate to $endDate.
            $preferenceSection
            Group stops logically by neighborhood to minimize transit time.
            Return ONLY a valid JSON object inside a ```json code block matching this exact schema:
            {
              "title": "string",
              "destination": "$cleanDest",
              "startDate": "$startDate",
              "endDate": "$endDate",
              "days": [
                {
                  "dayNumber": 1,
                  "label": "Neighborhood or theme",
                  "stops": [
                    {
                      "stopType": "ACTIVITY|FOOD|HOTEL|TRANSIT",
                      "title": "Place name",
                      "notes": "Short practical tip",
                      "startTime": "09:30",
                      "endTime": "11:00",
                      "latitude": 35.0169,
                      "longitude": 135.6713
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val encoded = URLEncoder.encode(prompt, StandardCharsets.UTF_8.name())
        return AiPromptBundle(
            promptText = prompt,
            claudeUrl = "https://claude.ai/new?q=$encoded",
            chatgptUrl = "https://chatgpt.com/?q=$encoded"
        )
    }

    fun parseDraft(rawText: String): DraftParseResult {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return DraftParseResult.Failure(
                reason = "Paste or share your Claude/ChatGPT response above to extract stops.",
                fixerPrompt = buildFixerPrompt("your destination")
            )
        }

        val candidate = extractJsonObject(trimmed)
        if (candidate == null) {
            return DraftParseResult.Failure(
                reason = "No ```json code block was found in the shared reply.",
                fixerPrompt = buildFixerPrompt("the same trip")
            )
        }

        val dto = runCatching { json.decodeFromString(DraftTripPayloadDto.serializer(), candidate) }.getOrNull()
            ?: return DraftParseResult.Failure(
                reason = "JSON syntax could not be parsed cleanly. Ask AI to re-output the valid JSON schema only.",
                fixerPrompt = buildFixerPrompt("the same trip")
            )

        val validStart = runCatching { LocalDate.parse(dto.startDate) }.getOrNull()
        val validEnd = runCatching { LocalDate.parse(dto.endDate) }.getOrNull()
        if (dto.title.isBlank() || validStart == null || validEnd == null || validEnd.isBefore(validStart)) {
            return DraftParseResult.Failure(
                reason = "Draft JSON must include title plus valid ISO startDate and endDate (YYYY-MM-DD).",
                fixerPrompt = buildFixerPrompt(dto.destination ?: "the same trip")
            )
        }

        val domainDraft = dto.toDomain()
        if (domainDraft.days.isEmpty() || domainDraft.totalStopsCount == 0) {
            return DraftParseResult.Failure(
                reason = "Draft JSON parsed cleanly, but contained 0 itinerary stops.",
                fixerPrompt = buildFixerPrompt(domainDraft.destination)
            )
        }

        val gpsCount = domainDraft.days
            .flatMap { it.stops }
            .count { it.latitude != null && it.longitude != null }

        return DraftParseResult.Success(draft = domainDraft, gpsStopsCount = gpsCount)
    }

    fun buildFixerPrompt(destination: String): String = """
        Convert the itinerary for $destination above into ONLY one valid ```json code block matching:
        {"title":"string","destination":"$destination","startDate":"YYYY-MM-DD","endDate":"YYYY-MM-DD","days":[{"dayNumber":1,"label":"Theme","stops":[{"stopType":"ACTIVITY","title":"Place","notes":"Tip","startTime":"09:30","endTime":"11:00","latitude":35.0169,"longitude":135.6713}]}]}
        Do not omit JSON braces or use trailing commas.
    """.trimIndent()

    private fun extractJsonObject(input: String): String? {
        val fenced = jsonFenceRegex.find(input)?.groupValues?.getOrNull(1)
        if (!fenced.isNullOrBlank()) return fenced.trim()

        val firstBrace = input.indexOf('{')
        val lastBrace = input.lastIndexOf('}')
        return if (firstBrace in 0 until lastBrace) {
            input.substring(firstBrace, lastBrace + 1).trim()
        } else {
            null
        }
    }
}
