package com.aero.travel.data.trips

import com.aero.travel.domain.trips.AiDraftDay
import com.aero.travel.domain.trips.AiDraftStop
import com.aero.travel.domain.trips.AiDraftTrip
import com.aero.travel.domain.trips.FoodPoll
import com.aero.travel.domain.trips.FoodPollOption
import com.aero.travel.domain.trips.SampleRouteTemplate
import com.aero.travel.domain.trips.StopRichMetadataCodec
import com.aero.travel.domain.trips.TransitStopMeta
import com.aero.travel.domain.trips.TripStopType
import kotlinx.serialization.json.Json
import java.time.LocalDate

/**
 * Curated 1-tap cloneable sample expeditions from the AERO Travel PRD,
 * including perforated rail/transit passes, EXIF photo cues, and interactive group food polls.
 */
object SampleRouteCatalog {

    private val json = Json { encodeDefaults = false }

    fun templates(anchorStart: LocalDate = LocalDate.now().plusDays(14)): List<SampleRouteTemplate> {
        val kyotoStart = anchorStart
        val kyotoEnd = kyotoStart.plusDays(4)

        val lisbonStart = anchorStart.plusDays(30)
        val lisbonEnd = lisbonStart.plusDays(3)

        return listOf(
            SampleRouteTemplate(
                id = "kyoto-autumn-5d",
                airportCode = "KIX",
                usesWarmGradient = false,
                title = "Autumn in Kyoto (5 Days)",
                subtitle = "18 stops • Offline map + dinner poll",
                draftTrip = buildKyotoDraft(kyotoStart.toString(), kyotoEnd.toString())
            ),
            SampleRouteTemplate(
                id = "lisbon-sintra-4d",
                airportCode = "LIS",
                usesWarmGradient = true,
                title = "Lisbon & Sintra Food Trail",
                subtitle = "4 days • 15 stops • Moderate $$",
                draftTrip = buildLisbonDraft(lisbonStart.toString(), lisbonEnd.toString())
            )
        )
    }

    fun buildKyotoSampleDraft(anchorStart: LocalDate = LocalDate.now().plusDays(14)): AiDraftTrip =
        buildKyotoDraft(anchorStart.toString(), anchorStart.plusDays(4).toString())

    fun defaultClaudeSampleResponse(anchorStart: LocalDate = LocalDate.now().plusDays(14)): String {
        val kyoto = buildKyotoDraft(anchorStart.toString(), anchorStart.plusDays(4).toString())
        val twoDaysDraft = kyoto.copy(days = kyoto.days.take(2)).toDto()
        val rawJson = json.encodeToString(DraftTripPayloadDto.serializer(), twoDaysDraft)
        return """
            Here is your structured Kyoto itinerary tailored for food & temples:
            ```json
            $rawJson
            ```
        """.trimIndent()
    }

    private fun encodedNotes(
        notes: String?,
        foodPoll: FoodPoll? = null,
        transitMeta: TransitStopMeta? = null,
        districtLabel: String? = null,
        weatherLabel: String? = null,
        photoTimestamps: List<String> = emptyList(),
        exifExtraCount: Int = 0,
        code: String? = null
    ): Pair<String?, String?> = Pair(
        notes,
        StopRichMetadataCodec.encode(
            visibleNotes = notes,
            foodPoll = foodPoll,
            transitMeta = transitMeta,
            districtLabel = districtLabel,
            weatherLabel = weatherLabel,
            photoTimestamps = photoTimestamps,
            exifExtraCount = exifExtraCount,
            fallbackConfirmationCode = code
        )
    )

    private fun buildKyotoDraft(startIso: String, endIso: String): AiDraftTrip = AiDraftTrip(
        title = "Autumn in Kyoto & Osaka",
        destination = "Kyoto, Japan",
        startDate = startIso,
        endDate = endIso,
        days = listOf(
            AiDraftDay(
                dayNumber = 1,
                label = "Arashiyama",
                stops = listOf(
                    AiDraftStop(
                        stopType = TripStopType.TRANSIT,
                        title = "Haruka Express KIX → Kyoto",
                        notes = "Car 4 • Seats 12A–D",
                        startTime = "08:45",
                        endTime = "10:00",
                        latitude = 34.9858,
                        longitude = 135.7588,
                        confirmationCode = "JR-9482",
                        transitMeta = TransitStopMeta(
                            badgeLabel = "RAIL PASS",
                            originCode = "KIX",
                            originLabel = "Kansai T1",
                            destinationCode = "KYT",
                            destinationLabel = "Kyoto Stn",
                            carrierLine = "HARUKA #18 • 75M",
                            seatInfo = "Car 4 • Seats 12A–D",
                            offlineQrReady = true
                        )
                    ),
                    AiDraftStop(
                        stopType = TripStopType.ACTIVITY,
                        title = "Sagano Bamboo Sanctuary",
                        notes = "North Gate entrance • EXIF matched 6 photos",
                        startTime = "10:30",
                        endTime = "11:45",
                        latitude = 35.0169,
                        longitude = 135.6713,
                        districtLabel = "ARASHIYAMA",
                        weatherLabel = "21°C ☀",
                        photoTimestamps = listOf("10:42", "11:15"),
                        exifExtraCount = 4
                    ),
                    AiDraftStop(
                        stopType = TripStopType.FOOD,
                        title = "Lunch Consensus: Soba or Kaiseki?",
                        notes = "Riverfront lunch poll along Katsura River",
                        startTime = "12:30",
                        endTime = "14:00",
                        latitude = 35.0134,
                        longitude = 135.6762,
                        districtLabel = "GROUP POLL",
                        foodPoll = FoodPoll(
                            question = "Lunch Consensus: Soba or Kaiseki?",
                            options = listOf(
                                FoodPollOption("A", "Yoshimura River Soba", baseVotes = 2),
                                FoodPollOption("B", "Shoraian Tofu Kaiseki", baseVotes = 1)
                            ),
                            selectedOptionId = "A"
                        )
                    ),
                    AiDraftStop(
                        stopType = TripStopType.HOTEL,
                        title = "The Celestine Kyoto Gion",
                        notes = "Check-in & luggage drop • Yashio-dori",
                        startTime = "15:30",
                        endTime = "16:30",
                        latitude = 35.0007,
                        longitude = 135.7745,
                        confirmationCode = "CEL-8821",
                        districtLabel = "HOTEL • 4 NIGHTS"
                    )
                )
            ),
            AiDraftDay(
                dayNumber = 2,
                label = "Fushimi & Uji",
                stops = listOf(
                    AiDraftStop(
                        stopType = TripStopType.ACTIVITY,
                        title = "Fushimi Inari Summit Hike",
                        notes = "Early dawn loop along upper torii path",
                        startTime = "07:00",
                        endTime = "09:15",
                        latitude = 34.9671,
                        longitude = 135.7727,
                        districtLabel = "FUSHIMI",
                        weatherLabel = "19°C ☀"
                    ),
                    AiDraftStop(
                        stopType = TripStopType.FOOD,
                        title = "Nakamura Tokichi Uji",
                        notes = "Stone-milled ceremonial matcha parfaits",
                        startTime = "11:30",
                        endTime = "13:00",
                        latitude = 34.8893,
                        longitude = 135.8007,
                        districtLabel = "UJI • FOOD"
                    ),
                    AiDraftStop(
                        stopType = TripStopType.ACTIVITY,
                        title = "Byodoin Phoenix Hall",
                        notes = "Timed reflection garden entry",
                        startTime = "13:30",
                        endTime = "15:00",
                        latitude = 34.8893,
                        longitude = 135.8077,
                        districtLabel = "UJI"
                    ),
                    AiDraftStop(
                        stopType = TripStopType.FOOD,
                        title = "Dinner Vote: Pontocho Izakaya or Obanzai?",
                        notes = "Kamogawa lantern alley dinner poll",
                        startTime = "18:30",
                        endTime = "20:30",
                        latitude = 35.0063,
                        longitude = 135.7707,
                        districtLabel = "GROUP POLL",
                        foodPoll = FoodPoll(
                            question = "Dinner Vote: Pontocho Izakaya or Obanzai?",
                            options = listOf(
                                FoodPollOption("A", "Pontocho Yakitori Skewers", baseVotes = 2),
                                FoodPollOption("B", "Kyoto Seasonal Obanzai", baseVotes = 1)
                            ),
                            selectedOptionId = null
                        )
                    )
                )
            ),
            AiDraftDay(
                dayNumber = 3,
                label = "Higashiyama",
                stops = listOf(
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Kiyomizu-dera Terrace", notes = "Wooden stage overlooking Kyoto valley", startTime = "08:00", endTime = "09:45", latitude = 34.9949, longitude = 135.7850, districtLabel = "HIGASHIYAMA", weatherLabel = "20°C ☀"),
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Sannenzaka & Ninenzaka Lanes", notes = "Historic ceramic shops & teahouses", startTime = "10:00", endTime = "11:30", latitude = 34.9978, longitude = 135.7809),
                    AiDraftStop(stopType = TripStopType.FOOD, title = "Gion Karyo Kaiseki", notes = "Seasonal autumn tasting lunch", startTime = "12:15", endTime = "14:00", latitude = 35.0021, longitude = 135.7755),
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Nanzen-ji Aqueduct & Eikando", notes = "Crimson maple foliage walk", startTime = "15:00", endTime = "17:00", latitude = 35.0114, longitude = 135.7937)
                )
            ),
            AiDraftDay(
                dayNumber = 4,
                label = "Philosopher's Path & Osaka",
                stops = listOf(
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Ginkaku-ji Silver Pavilion", notes = "Moss garden and white sand cone", startTime = "08:30", endTime = "10:00", latitude = 35.0270, longitude = 135.7982),
                    AiDraftStop(
                        stopType = TripStopType.TRANSIT,
                        title = "Keihan Line to Namba",
                        notes = "45m ride to Dotonbori food district",
                        startTime = "14:00",
                        endTime = "15:00",
                        latitude = 34.6687,
                        longitude = 135.5013,
                        confirmationCode = "KEI-410",
                        transitMeta = TransitStopMeta(
                            badgeLabel = "RAIL PASS",
                            originCode = "KYT",
                            originLabel = "Gion Shijo",
                            destinationCode = "OSA",
                            destinationLabel = "Namba Stn",
                            carrierLine = "KEIHAN LTD • 45M",
                            seatInfo = "Car 2 • ICOCA Tap",
                            offlineQrReady = true
                        )
                    ),
                    AiDraftStop(
                        stopType = TripStopType.FOOD,
                        title = "Day 4 Dinner: Osaka Street Food or Wagyu Kaiseki?",
                        notes = "Vote before heading to Dotonbori canal",
                        startTime = "18:30",
                        endTime = "20:30",
                        latitude = 34.6687,
                        longitude = 135.5029,
                        districtLabel = "GROUP POLL",
                        foodPoll = FoodPoll(
                            question = "Dinner on Day 4: Osaka Street Food vs Wagyu Kaiseki?",
                            options = listOf(
                                FoodPollOption("A", "Dotonbori Takoyaki & Okonomiyaki", baseVotes = 2),
                                FoodPollOption("B", "Matsusakagyu Yakiniku M", baseVotes = 1)
                            ),
                            selectedOptionId = "A"
                        )
                    )
                )
            ),
            AiDraftDay(
                dayNumber = 5,
                label = "Kinkaku-ji & Departure",
                stops = listOf(
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Kinkaku-ji Golden Pavilion", notes = "Morning pond reflection view", startTime = "09:00", endTime = "10:30", latitude = 35.0394, longitude = 135.7292),
                    AiDraftStop(stopType = TripStopType.FOOD, title = "Kyoto Station Ramen Street", notes = "10th floor regional bowls", startTime = "12:00", endTime = "13:15", latitude = 34.9858, longitude = 135.7588),
                    AiDraftStop(
                        stopType = TripStopType.TRANSIT,
                        title = "Return to Kansai Airport (KIX)",
                        notes = "Airport baggage check 2h pre-flight",
                        startTime = "14:15",
                        endTime = "15:45",
                        latitude = 34.4320,
                        longitude = 135.2304,
                        confirmationCode = "ANA-7489",
                        transitMeta = TransitStopMeta(
                            badgeLabel = "FLIGHT • NH109",
                            originCode = "KIX",
                            originLabel = "Kansai Int'l",
                            destinationCode = "SFO",
                            destinationLabel = "San Francisco",
                            carrierLine = "ANA NH109 • 11H",
                            seatInfo = "Seat 14A • Gate 22",
                            offlineQrReady = true
                        )
                    )
                )
            )
        )
    )

    private fun buildLisbonDraft(startIso: String, endIso: String): AiDraftTrip = AiDraftTrip(
        title = "Lisbon & Sintra Food Trail",
        destination = "Lisbon, Portugal",
        startDate = startIso,
        endDate = endIso,
        days = listOf(
            AiDraftDay(
                dayNumber = 1,
                label = "Alfama & Baixa",
                stops = listOf(
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Miradouro de Santa Luzia", notes = "Sunrise azulejo tiles & Tagus overlook", startTime = "09:00", endTime = "10:00", latitude = 38.7116, longitude = -9.1304, districtLabel = "ALFAMA", weatherLabel = "23°C ☀"),
                    AiDraftStop(
                        stopType = TripStopType.FOOD,
                        title = "Lunch Consensus: Time Out Market or Ramiro?",
                        notes = "Prego sandwiches or garlic tiger prawns",
                        startTime = "12:30",
                        endTime = "14:15",
                        latitude = 38.7071,
                        longitude = -9.1459,
                        districtLabel = "GROUP POLL",
                        foodPoll = FoodPoll(
                            question = "Lunch Consensus: Time Out Market or Ramiro?",
                            options = listOf(
                                FoodPollOption("A", "Time Out Market Lisboa", baseVotes = 2),
                                FoodPollOption("B", "Cervejaria Ramiro Seafood", baseVotes = 1)
                            ),
                            selectedOptionId = "A"
                        )
                    ),
                    AiDraftStop(stopType = TripStopType.HOTEL, title = "AlmaLusa Baixa/Chiado", notes = "Boutique stay near Praça do Município", startTime = "15:00", endTime = "16:00", latitude = 38.7084, longitude = -9.1394, confirmationCode = "ALM-2041"),
                    AiDraftStop(stopType = TripStopType.FOOD, title = "Taberna da Bairro", notes = "Petiscos tasting plates & vinho verde", startTime = "19:30", endTime = "21:30", latitude = 38.7124, longitude = -9.1445)
                )
            ),
            AiDraftDay(
                dayNumber = 2,
                label = "Belém & LX Factory",
                stops = listOf(
                    AiDraftStop(stopType = TripStopType.FOOD, title = "Pastéis de Belém", notes = "Warm custard tarts dusted with cinnamon", startTime = "08:30", endTime = "09:30", latitude = 38.6975, longitude = -9.2032),
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Jerónimos Monastery Cloister", notes = "Timed morning entry ticket", startTime = "09:45", endTime = "11:30", latitude = 38.6979, longitude = -9.2067),
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "LX Factory Bookshop & Lofts", notes = "Independent craft studios under the bridge", startTime = "14:00", endTime = "16:30", latitude = 38.7034, longitude = -9.1786),
                    AiDraftStop(stopType = TripStopType.FOOD, title = "Taberna da Rua das Flores", notes = "Blackboard daily seasonal tapas", startTime = "19:00", endTime = "21:00", latitude = 38.7099, longitude = -9.1432)
                )
            ),
            AiDraftDay(
                dayNumber = 3,
                label = "Sintra Palaces",
                stops = listOf(
                    AiDraftStop(
                        stopType = TripStopType.TRANSIT,
                        title = "Rossio Train to Sintra",
                        notes = "40m direct commuter train",
                        startTime = "08:20",
                        endTime = "09:05",
                        latitude = 38.7145,
                        longitude = -9.1407,
                        confirmationCode = "CP-881",
                        transitMeta = TransitStopMeta(
                            badgeLabel = "RAIL PASS",
                            originCode = "LIS",
                            originLabel = "Rossio Stn",
                            destinationCode = "SNT",
                            destinationLabel = "Sintra Stn",
                            carrierLine = "CP URBAN • 40M",
                            seatInfo = "Car 3 • Navegante Pass",
                            offlineQrReady = true
                        )
                    ),
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Quinta da Regaleira Well", notes = "Spiral initiation staircase & grottoes", startTime = "09:30", endTime = "11:30", latitude = 38.7963, longitude = -9.3960),
                    AiDraftStop(stopType = TripStopType.FOOD, title = "Piriquita Travesseiros", notes = "Flaky almond puff pastry in old town", startTime = "12:15", endTime = "13:15", latitude = 38.7975, longitude = -9.3906),
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Palácio Nacional da Pena", notes = "Terraces overlooking Atlantic pines", startTime = "14:00", endTime = "16:30", latitude = 38.7876, longitude = -9.3906)
                )
            ),
            AiDraftDay(
                dayNumber = 4,
                label = "Príncipe Real & Farewell",
                stops = listOf(
                    AiDraftStop(stopType = TripStopType.FOOD, title = "Copenhagen Coffee Lab", notes = "Cardamom bun & espresso on tiled courtyard", startTime = "09:30", endTime = "10:45", latitude = 38.7160, longitude = -9.1489),
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Elevador da Bica Walk", notes = "Classic yellow funicular tram hill", startTime = "11:30", endTime = "13:00", latitude = 38.7088, longitude = -9.1469),
                    AiDraftStop(stopType = TripStopType.TRANSIT, title = "Aeroporto Humberto Delgado (LIS)", notes = "Metro Red Line straight to Terminal 1", startTime = "15:30", endTime = "16:30", latitude = 38.7742, longitude = -9.1342)
                )
            )
        )
    )
}
