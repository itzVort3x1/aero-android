package com.aero.travel.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Train
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.aero.travel.domain.trips.TripStop
import com.aero.travel.domain.trips.TripStopType
import com.aero.travel.ui.theme.AeroPalette
import com.aero.travel.ui.theme.AeroTheme

/**
 * Single source of truth for per-category visual styling and Group Poll form prompts,
 * allowing new stop types or poll categories to be added in one table entry.
 */
data class TripStopCategoryVisualSpec(
    val type: TripStopType,
    val pollNoun: String,
    val pollEyebrowTag: String,
    val icon: ImageVector,
    val accentSelector: (AeroPalette) -> Color,
    val defaultTimeHhMm: String,
    val stopTitlePlaceholder: String,
    val pollQuestionPlaceholder: String,
    val pollOptionAPlaceholder: String,
    val pollOptionBPlaceholder: String,
    val pollOptionCPlaceholder: String
)

private val categorySpecsByType: Map<TripStopType, TripStopCategoryVisualSpec> = mapOf(
    TripStopType.ACTIVITY to TripStopCategoryVisualSpec(
        type = TripStopType.ACTIVITY,
        pollNoun = "Activity",
        pollEyebrowTag = "ACTIVITY POLL",
        icon = Icons.Rounded.Explore,
        accentSelector = { it.success },
        defaultTimeHhMm = "10:30",
        stopTitlePlaceholder = "e.g., Sagano Bamboo Sanctuary",
        pollQuestionPlaceholder = "Afternoon Vote: Bamboo Grove or Monkey Park?",
        pollOptionAPlaceholder = "Sagano Bamboo Sanctuary",
        pollOptionBPlaceholder = "Arashiyama Monkey Park",
        pollOptionCPlaceholder = "Tenryu-ji Zen Garden"
    ),
    TripStopType.FOOD to TripStopCategoryVisualSpec(
        type = TripStopType.FOOD,
        pollNoun = "Food",
        pollEyebrowTag = "FOOD POLL",
        icon = Icons.Rounded.Restaurant,
        accentSelector = { it.warning },
        defaultTimeHhMm = "12:30",
        stopTitlePlaceholder = "e.g., Yoshimura River Soba",
        pollQuestionPlaceholder = "Lunch Consensus: Soba or Kaiseki?",
        pollOptionAPlaceholder = "Yoshimura River Soba",
        pollOptionBPlaceholder = "Shoraian Tofu Kaiseki",
        pollOptionCPlaceholder = "Nishiki Market Bowls"
    ),
    TripStopType.HOTEL to TripStopCategoryVisualSpec(
        type = TripStopType.HOTEL,
        pollNoun = "Stay",
        pollEyebrowTag = "HOTEL POLL",
        icon = Icons.Rounded.Hotel,
        accentSelector = { it.accentSecondary },
        defaultTimeHhMm = "15:00",
        stopTitlePlaceholder = "e.g., The Celestine Kyoto Gion",
        pollQuestionPlaceholder = "Stay Vote: Ryokan or Boutique Hotel?",
        pollOptionAPlaceholder = "The Celestine Kyoto Gion",
        pollOptionBPlaceholder = "Hoshinoya Arashiyama",
        pollOptionCPlaceholder = "Ace Hotel Kyoto"
    ),
    TripStopType.TRANSIT to TripStopCategoryVisualSpec(
        type = TripStopType.TRANSIT,
        pollNoun = "Transit",
        pollEyebrowTag = "TRANSIT POLL",
        icon = Icons.Rounded.Train,
        accentSelector = { it.accent },
        defaultTimeHhMm = "09:00",
        stopTitlePlaceholder = "e.g., Haruka Express KIX → Kyoto",
        pollQuestionPlaceholder = "Route Vote: Express Rail or Scenic Ferry?",
        pollOptionAPlaceholder = "Haruka Express Rail",
        pollOptionBPlaceholder = "Airport Limousine Bus",
        pollOptionCPlaceholder = "Private Van Transfer"
    )
)

fun TripStopType.visualSpec(): TripStopCategoryVisualSpec =
    categorySpecsByType[this] ?: categorySpecsByType.getValue(TripStopType.ACTIVITY)

@Composable
fun TripStopType.accentColor(): Color = visualSpec().accentSelector(AeroTheme.colors)

/** Shared metadata badge rendered on Group Poll cards across Timeline and Vault. */
internal fun TripStop.pollCardMetadataTag(): String? =
    transitMeta?.let { "${it.originCode} → ${it.destinationCode}" } ?: confirmationCode?.let { "#$it" }
