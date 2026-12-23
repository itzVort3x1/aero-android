package com.aero.travel.ui.trips

import com.aero.travel.data.trips.AiDraftParser
import com.aero.travel.data.trips.DraftParseResult
import com.aero.travel.data.trips.SampleRouteCatalog
import com.aero.travel.domain.trips.AiDraftTrip
import com.aero.travel.domain.trips.AiPromptBundle
import com.aero.travel.domain.trips.DefaultPromptCatalog
import com.aero.travel.domain.trips.OnlineViewer
import com.aero.travel.domain.trips.PromptCategory
import com.aero.travel.domain.trips.SampleRouteTemplate
import com.aero.travel.domain.trips.ShareLinkInfo
import com.aero.travel.domain.trips.TripDetail
import com.aero.travel.domain.trips.TripStop
import com.aero.travel.domain.trips.TripSummary
import java.time.LocalDate

data class DeletedStopSnapshot(
    val stop: TripStop,
    val dayDateIso: String
)

data class TripsUiState(
    val trips: List<TripSummary> = emptyList(),
    val isRefreshingTrips: Boolean = false,
    val bannerMessage: String? = null,
    val isBannerError: Boolean = false,
    val cloningTemplateId: String? = null,
    val sampleRoutes: List<SampleRouteTemplate> = SampleRouteCatalog.templates(),

    // Blank Trip Modal State
    val showBlankTripSheet: Boolean = false,
    val blankTitle: String = "",
    val blankDestination: String = "",
    val blankStartDate: String = LocalDate.now().plusDays(14).toString(),
    val blankEndDate: String = LocalDate.now().plusDays(18).toString(),
    val isCreatingBlankTrip: Boolean = false,
    val blankTripError: String? = null,

    // BYO-AI 3-Step Wizard State (server-driven categories with offline defaults)
    val byoStep: ByoAiStep = ByoAiStep.REDIRECT,
    val byoDestination: String = "Kyoto, Japan",
    val byoStartDate: String = LocalDate.now().plusDays(14).toString(),
    val byoEndDate: String = LocalDate.now().plusDays(18).toString(),
    val byoCategories: List<PromptCategory> = DefaultPromptCatalog.catalog().categories,
    val byoSelections: Map<String, Set<String>> = DefaultPromptCatalog.catalog().defaultSelections(),
    val byoPromptBundle: AiPromptBundle = AiDraftParser.buildOfflinePrompt(
        destination = "Kyoto, Japan",
        startDate = LocalDate.now().plusDays(14).toString(),
        endDate = LocalDate.now().plusDays(18).toString(),
        categories = DefaultPromptCatalog.catalog().categories,
        selections = DefaultPromptCatalog.catalog().defaultSelections()
    ),
    val byoRawSharedText: String = "",
    val byoReceivedFromShare: Boolean = false,
    val byoParseResult: DraftParseResult = AiDraftParser.parseDraft(""),
    val byoEditableDraft: AiDraftTrip? = null,
    val byoSelectedEditDay: Int = 1,
    val isSavingByoTrip: Boolean = false,
    val byoError: String? = null,

    // Active Trip Detail ("Plan" / Workspace tabs)
    val activeTripDetail: TripDetail? = null,
    val selectedDetailDayId: String? = null,
    val onlineViewers: List<OnlineViewer> = emptyList(),
    val isLoadingDetail: Boolean = false,
    val isMutatingStop: Boolean = false,
    val detailBannerMessage: String? = null,
    val isDetailBannerError: Boolean = false,
    val deletedStopUndo: DeletedStopSnapshot? = null,

    // Share Link sheet state
    val isGeneratingShareLink: Boolean = false,
    val shareLinkInfo: ShareLinkInfo? = null,
    val shareError: String? = null
)
