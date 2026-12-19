package com.aero.travel.data.trips

import com.aero.travel.domain.trips.AiDraftDay
import com.aero.travel.domain.trips.AiDraftStop
import com.aero.travel.domain.trips.AiDraftTrip
import com.aero.travel.domain.trips.SampleRouteTemplate
import com.aero.travel.domain.trips.TripStopType
import java.time.LocalDate

/**
 * Curated 1-tap cloneable sample expeditions from the AERO Travel PRD.
 */
object SampleRouteCatalog {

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

    fun defaultClaudeSampleResponse(anchorStart: LocalDate = LocalDate.now().plusDays(14)): String {
        val kyoto = buildKyotoDraft(anchorStart.toString(), anchorStart.plusDays(4).toString())
        val firstStops = kyoto.days.take(2).joinToString(",") { day ->
            val stopsJson = day.stops.joinToString(",") { stop ->
                """{"stopType":"${stop.stopType.code}","title":"${stop.title}","notes":"${stop.notes.orEmpty()}","startTime":"${stop.startTime ?: "09:30"}","endTime":"${stop.endTime ?: "11:00"}","latitude":${stop.latitude ?: 35.01},"longitude":${stop.longitude ?: 135.67}}"""
            }
            """{"dayNumber":${day.dayNumber},"label":"${day.label}","stops":[$stopsJson]}"""
        }
        return """
            Here is your structured Kyoto itinerary tailored for food & temples:
            ```json
            {"title":"${kyoto.title}","destination":"${kyoto.destination}","startDate":"${kyoto.startDate}","endDate":"${kyoto.endDate}","days":[$firstStops]}
            ```
        """.trimIndent()
    }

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
                    AiDraftStop(stopType = TripStopType.TRANSIT, title = "Haruka Express KIX → Kyoto", notes = "Car 4 unreserved / QR rail pass", startTime = "08:45", endTime = "10:00", latitude = 34.9858, longitude = 135.7588),
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Sagano Bamboo Grove", notes = "North Gate entrance before crowds • 35.01° N", startTime = "10:30", endTime = "11:45", latitude = 35.0169, longitude = 135.6713),
                    AiDraftStop(stopType = TripStopType.FOOD, title = "Nishiki Market Food Crawl", notes = "Matcha sweets, yuba & skewers", startTime = "12:30", endTime = "14:00", latitude = 35.0050, longitude = 135.7649),
                    AiDraftStop(stopType = TripStopType.HOTEL, title = "The Celestine Kyoto Gion", notes = "Check-in & luggage drop • Yashio-dori", startTime = "15:30", endTime = "16:30", latitude = 35.0007, longitude = 135.7745)
                )
            ),
            AiDraftDay(
                dayNumber = 2,
                label = "Fushimi & Uji",
                stops = listOf(
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Fushimi Inari Summit Hike", notes = "Early dawn loop along upper torii path", startTime = "07:00", endTime = "09:15", latitude = 34.9671, longitude = 135.7727),
                    AiDraftStop(stopType = TripStopType.FOOD, title = "Nakamura Tokichi Uji", notes = "Stone-milled ceremonial matcha parfaits", startTime = "11:30", endTime = "13:00", latitude = 34.8893, longitude = 135.8007),
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Byodoin Phoenix Hall", notes = "Timed reflection garden entry", startTime = "13:30", endTime = "15:00", latitude = 34.8893, longitude = 135.8077),
                    AiDraftStop(stopType = TripStopType.FOOD, title = "Pontocho Riverside Izakaya", notes = "Evening lanterns along Kamogawa", startTime = "18:30", endTime = "20:30", latitude = 35.0063, longitude = 135.7707)
                )
            ),
            AiDraftDay(
                dayNumber = 3,
                label = "Higashiyama",
                stops = listOf(
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Kiyomizu-dera Terrace", notes = "Wooden stage overlooking Kyoto valley", startTime = "08:00", endTime = "09:45", latitude = 34.9949, longitude = 135.7850),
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
                    AiDraftStop(stopType = TripStopType.TRANSIT, title = "Keihan Line to Namba", notes = "45m ride to Dotonbori food district", startTime = "14:00", endTime = "15:00", latitude = 34.6687, longitude = 135.5013),
                    AiDraftStop(stopType = TripStopType.FOOD, title = "Kuromon & Dotonbori Bites", notes = "Takoyaki, okonomiyaki & kushikatsu", startTime = "17:30", endTime = "20:00", latitude = 34.6687, longitude = 135.5029)
                )
            ),
            AiDraftDay(
                dayNumber = 5,
                label = "Kinkaku-ji & Departure",
                stops = listOf(
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Kinkaku-ji Golden Pavilion", notes = "Morning pond reflection view", startTime = "09:00", endTime = "10:30", latitude = 35.0394, longitude = 135.7292),
                    AiDraftStop(stopType = TripStopType.FOOD, title = "Kyoto Station Ramen Street", notes = "10th floor regional bowls", startTime = "12:00", endTime = "13:15", latitude = 34.9858, longitude = 135.7588),
                    AiDraftStop(stopType = TripStopType.TRANSIT, title = "Return to Kansai Airport (KIX)", notes = "Airport baggage check 2h pre-flight", startTime = "14:15", endTime = "15:45", latitude = 34.4320, longitude = 135.2304)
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
                    AiDraftStop(stopType = TripStopType.ACTIVITY, title = "Miradouro de Santa Luzia", notes = "Sunrise azulejo tiles & Tagus overlook", startTime = "09:00", endTime = "10:00", latitude = 38.7116, longitude = -9.1304),
                    AiDraftStop(stopType = TripStopType.FOOD, title = "Time Out Market Lisboa", notes = "Prego sandwiches & petiscos stalls", startTime = "12:30", endTime = "14:15", latitude = 38.7071, longitude = -9.1459),
                    AiDraftStop(stopType = TripStopType.HOTEL, title = "AlmaLusa Baixa/Chiado", notes = "Boutique stay near Praça do Município", startTime = "15:00", endTime = "16:00", latitude = 38.7084, longitude = -9.1394),
                    AiDraftStop(stopType = TripStopType.FOOD, title = "Cervejaria Ramiro", notes = "Garlic tiger prawns & steak sandwich dessert", startTime = "19:30", endTime = "21:30", latitude = 38.7234, longitude = -9.1355)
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
                    AiDraftStop(stopType = TripStopType.TRANSIT, title = "Rossio Train to Sintra", notes = "40m direct commuter train", startTime = "08:20", endTime = "09:05", latitude = 38.7145, longitude = -9.1407),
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
