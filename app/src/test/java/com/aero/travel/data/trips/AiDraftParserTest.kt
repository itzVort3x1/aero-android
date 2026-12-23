package com.aero.travel.data.trips

import com.aero.travel.domain.trips.BudgetTier
import com.aero.travel.domain.trips.PromptCategory
import com.aero.travel.domain.trips.PromptCategoryOption
import com.aero.travel.domain.trips.PromptSelectionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiDraftParserTest {

    @Test
    fun parseDraft_extractsFencedJsonWithProseAndCountsGpsStops() {
        val reply = """
            Sure! Here is your Kyoto route tailored to food and temples:

            ```json
            {
              "title": "Kyoto Food & Temples",
              "destination": "Kyoto, Japan",
              "startDate": "2026-10-12",
              "endDate": "2026-10-14",
              "days": [
                {
                  "dayNumber": 1,
                  "label": "Arashiyama",
                  "stops": [
                    {
                      "stopType": "ACTIVITY",
                      "title": "Sagano Bamboo Grove",
                      "notes": "North Gate at 08:30",
                      "startTime": "08:30",
                      "endTime": "10:00",
                      "latitude": 35.0169,
                      "longitude": 135.6713
                    },
                    {
                      "stopType": "FOOD",
                      "title": "Nishiki Market",
                      "notes": "Matcha & skewers",
                      "startTime": "12:30",
                      "endTime": "14:00"
                    }
                  ]
                }
              ]
            }
            ```

            Let me know if you want transit tweaks!
        """.trimIndent()

        val result = AiDraftParser.parseDraft(reply)
        assertTrue(result is DraftParseResult.Success)
        val success = result as DraftParseResult.Success
        assertEquals("Kyoto Food & Temples", success.draft.title)
        assertEquals("Kyoto, Japan", success.draft.destination)
        assertEquals(1, success.draft.days.size)
        assertEquals(2, success.draft.totalStopsCount)
        assertEquals(1, success.gpsStopsCount)
    }

    @Test
    fun parseDraft_returnsRecoveryFailureWhenJsonMissingOrDatesInvalid() {
        val proseOnly = AiDraftParser.parseDraft("Visit Kinkaku-ji at 9am then lunch nearby.")
        assertTrue(proseOnly is DraftParseResult.Failure)
        assertTrue((proseOnly as DraftParseResult.Failure).fixerPrompt.contains("```json"))

        val reversedDates = AiDraftParser.parseDraft(
            """
            {
              "title": "Invalid Dates",
              "destination": "Kyoto",
              "startDate": "2026-10-15",
              "endDate": "2026-10-10",
              "days": [{"dayNumber": 1, "label": "Day 1", "stops": [{"stopType": "ACTIVITY", "title": "Stop"}]}]
            }
            """.trimIndent()
        )
        assertTrue(reversedDates is DraftParseResult.Failure)
    }

    @Test
    fun buildOfflinePrompt_encodesClaudeAndChatGptUrlsCleanly() {
        val bundle = AiDraftParser.buildOfflinePrompt(
            destination = "Lisbon & Sintra",
            startDate = "2026-11-01",
            endDate = "2026-11-04",
            interests = listOf("Food", "History"),
            budget = BudgetTier.MODERATE
        )

        assertTrue(bundle.promptText.contains("Lisbon & Sintra"))
        assertTrue(bundle.promptText.contains("2026-11-01"))
        assertTrue(bundle.claudeUrl.startsWith("https://claude.ai/new?q="))
        assertTrue(bundle.chatgptUrl.startsWith("https://chatgpt.com/?q="))
    }

    @Test
    fun buildOfflinePrompt_rendersDynamicServerCategoriesAndRespectsCardinality() {
        val categories = listOf(
            PromptCategory(
                key = "interests",
                title = "INTERESTS & VIBES",
                selectionMode = PromptSelectionMode.MULTI,
                hintLabel = "MULTI-SELECT",
                promptLabel = "Interests",
                sortOrder = 1,
                options = listOf(
                    PromptCategoryOption("food", "Food", "Food"),
                    PromptCategoryOption("temples", "Temples", "Temples")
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
                    PromptCategoryOption("moderate", "Moderate $$", "moderate"),
                    PromptCategoryOption("luxury", "Luxury $$$", "luxury")
                )
            ),
            PromptCategory(
                key = "pace",
                title = "TRIP PACE",
                selectionMode = PromptSelectionMode.SINGLE,
                hintLabel = "SINGLE CHOICE",
                promptLabel = "Pace",
                sortOrder = 3,
                options = listOf(
                    PromptCategoryOption("relaxed", "Relaxed", "relaxed"),
                    PromptCategoryOption("packed", "Packed", "packed")
                )
            )
        )
        val selections = mapOf(
            "interests" to setOf("food", "temples"),
            "budget" to setOf("luxury"),
            "pace" to setOf("relaxed")
        )

        val bundle = AiDraftParser.buildOfflinePrompt(
            destination = "Kyoto, Japan",
            startDate = "2026-10-12",
            endDate = "2026-10-16",
            categories = categories,
            selections = selections
        )

        assertTrue(bundle.promptText.contains("Interests: Food, Temples."))
        assertTrue(bundle.promptText.contains("Budget: luxury."))
        assertTrue(bundle.promptText.contains("Pace: relaxed."))
        assertTrue(bundle.claudeUrl.startsWith("https://claude.ai/new?q="))
        assertTrue(bundle.chatgptUrl.startsWith("https://chatgpt.com/?q="))
    }
}
