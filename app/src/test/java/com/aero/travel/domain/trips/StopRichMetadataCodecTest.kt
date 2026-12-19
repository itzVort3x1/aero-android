package com.aero.travel.domain.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StopRichMetadataCodecTest {

    @Test
    fun encodeAndDecode_preservesGroupPollTransitAndWeatherWhileStrippingInternalTags() {
        val poll = GroupPoll(
            question = "Lunch Consensus: Soba or Kaiseki?",
            options = listOf(
                PollOption("A", "Yoshimura River Soba", baseVotes = 2),
                PollOption("B", "Shoraian Tofu Kaiseki", baseVotes = 1)
            ),
            selectedOptionId = "A"
        )
        val encoded = StopRichMetadataCodec.encode(
            visibleNotes = "Riverfront lunch stop",
            groupPoll = poll,
            districtLabel = "GROUP POLL",
            weatherLabel = "21°C ☀"
        )

        assertNotNull(encoded)
        val decoded = StopRichMetadataCodec.decode(encoded)
        assertEquals("Riverfront lunch stop", decoded.visibleNotes)
        assertEquals("GROUP POLL", decoded.districtLabel)
        assertEquals("21°C ☀", decoded.weatherLabel)
        assertEquals("Lunch Consensus: Soba or Kaiseki?", decoded.groupPoll?.question)
        assertEquals(2, decoded.groupPoll?.options?.size)
        assertEquals(75, decoded.groupPoll?.percentageFor(decoded.groupPoll!!.options[0]))
        assertEquals(25, decoded.groupPoll?.percentageFor(decoded.groupPoll!!.options[1]))
    }

    @Test
    fun groupPollVoteSwitch_updatesPercentagesAndSupportsAddingOption() {
        val poll = GroupPoll(
            question = "Route Consensus",
            options = listOf(
                PollOption("A", "Haruka Express", baseVotes = 2),
                PollOption("B", "Airport Bus", baseVotes = 1)
            ),
            selectedOptionId = "A"
        )
        val switched = poll.withVote("B")
        assertEquals(50, switched.percentageFor(switched.options[0]))
        assertEquals(50, switched.percentageFor(switched.options[1]))

        val expanded = switched.withAddedOption("Private Transfer")
        assertEquals(3, expanded.options.size)
        assertEquals("C", expanded.options[2].id)
        assertEquals("Private Transfer", expanded.options[2].label)
    }

    @Test
    fun decodePlainNotes_returnsUnmodifiedNotesWithoutMetadata() {
        val plain = StopRichMetadataCodec.decode("Car 4 unreserved")
        assertEquals("Car 4 unreserved", plain.visibleNotes)
        assertNull(plain.groupPoll)
        assertNull(plain.transitMeta)
    }

    @Test
    fun encodeAndDecode_preservesTransitMetadataAlongsideGroupPoll() {
        val encoded = StopRichMetadataCodec.encode(
            visibleNotes = "Morning airport transfer vote",
            transitMeta = TransitStopMeta(
                originCode = "KIX",
                originLabel = "Kansai T1",
                destinationCode = "KYT",
                destinationLabel = "Kyoto Stn",
                carrierLine = "HARUKA #18"
            ),
            groupPoll = GroupPoll(
                question = "KIX -> Kyoto Transfer?",
                options = listOf(
                    PollOption("A", "Haruka Express"),
                    PollOption("B", "MK Skygate Shuttle")
                )
            ),
            districtLabel = "TRANSIT POLL"
        )
        val decoded = StopRichMetadataCodec.decode(encoded)
        assertEquals("KIX", decoded.transitMeta?.originCode)
        assertEquals("KYT", decoded.transitMeta?.destinationCode)
        assertEquals("HARUKA #18", decoded.transitMeta?.carrierLine)
        assertEquals("KIX -> Kyoto Transfer?", decoded.groupPoll?.question)
    }
}
