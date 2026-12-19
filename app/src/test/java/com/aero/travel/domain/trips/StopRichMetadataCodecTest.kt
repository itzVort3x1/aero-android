package com.aero.travel.domain.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StopRichMetadataCodecTest {

    @Test
    fun encodeAndDecode_preservesFoodPollTransitAndWeatherWhileStrippingInternalTags() {
        val poll = FoodPoll(
            question = "Lunch Consensus: Soba or Kaiseki?",
            options = listOf(
                FoodPollOption("A", "Yoshimura River Soba", baseVotes = 2),
                FoodPollOption("B", "Shoraian Tofu Kaiseki", baseVotes = 1)
            ),
            selectedOptionId = "A"
        )
        val encoded = StopRichMetadataCodec.encode(
            visibleNotes = "Riverfront lunch stop",
            foodPoll = poll,
            districtLabel = "GROUP POLL",
            weatherLabel = "21°C ☀"
        )

        assertNotNull(encoded)
        val decoded = StopRichMetadataCodec.decode(encoded)
        assertEquals("Riverfront lunch stop", decoded.visibleNotes)
        assertEquals("GROUP POLL", decoded.districtLabel)
        assertEquals("21°C ☀", decoded.weatherLabel)
        assertEquals("Lunch Consensus: Soba or Kaiseki?", decoded.foodPoll?.question)
        assertEquals(2, decoded.foodPoll?.options?.size)
        assertEquals(75, decoded.foodPoll?.percentageFor(decoded.foodPoll!!.options[0]))
        assertEquals(25, decoded.foodPoll?.percentageFor(decoded.foodPoll!!.options[1]))
    }

    @Test
    fun foodPollVoteSwitch_updatesPercentagesAndSupportsAddingOption() {
        val poll = FoodPoll(
            question = "Lunch Consensus",
            options = listOf(
                FoodPollOption("A", "Soba", baseVotes = 2),
                FoodPollOption("B", "Kaiseki", baseVotes = 1)
            ),
            selectedOptionId = "A"
        )
        val switched = poll.withVote("B")
        assertEquals(50, switched.percentageFor(switched.options[0]))
        assertEquals(50, switched.percentageFor(switched.options[1]))

        val expanded = switched.withAddedOption("Ramen Street")
        assertEquals(3, expanded.options.size)
        assertEquals("C", expanded.options[2].id)
        assertEquals("Ramen Street", expanded.options[2].label)
    }

    @Test
    fun decodePlainNotes_returnsUnmodifiedNotesWithoutMetadata() {
        val plain = StopRichMetadataCodec.decode("Car 4 unreserved")
        assertEquals("Car 4 unreserved", plain.visibleNotes)
        assertNull(plain.foodPoll)
        assertNull(plain.transitMeta)
    }
}
