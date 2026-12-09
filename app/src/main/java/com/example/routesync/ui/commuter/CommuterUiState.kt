package com.example.routesync.ui.commuter

import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.domain.model.ActiveDriverAlert
import com.example.routesync.domain.model.BusTripUi
import com.example.routesync.domain.model.NextBusSummary
import com.example.routesync.domain.model.RouteOverview
import com.example.routesync.domain.model.RoutePath
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.domain.model.StopTimetableItem

/**
 * Clean UI representation of a user-bookmarked route & direction for one-tap switching.
 */
data class SavedFavouriteUi(
    val favId: Long,
    val routeId: String,
    val routeCode: String,
    val routeName: String,
    val direction: String,
    val label: String
)

/**
 * Immutable UI State for the Commuter Screen.
 * Fully drives the Zero-Login commuter experience with unidirectional data flow.
 */
data class CommuterUiState(
    val isLoading: Boolean = true,
    val routes: List<RouteOverview> = emptyList(),
    val savedFavourites: List<SavedFavouriteUi> = emptyList(),
    val selectedRouteId: String = "",
    val selectedDirection: String = TripEntity.DIRECTION_TO_CAMPUS,
    val stops: List<StopPoint> = emptyList(),
    val routePaths: List<RoutePath> = emptyList(),
    val allStops: List<StopPoint> = emptyList(),
    val selectedFromStop: StopPoint? = null,
    val selectedToStop: StopPoint? = null,
    val draftFromStopId: String? = null,
    val reachableToStops: List<StopPoint> = emptyList(),
    val selectedBoardingStopId: String? = null,
    val selectedBoardingStopName: String? = null,
    val trips: List<BusTripUi> = emptyList(),
    val nextBusSummary: NextBusSummary = NextBusSummary(),
    val isFavourite: Boolean = false,
    val trackedTripId: String? = null,
    val trackedBus: com.example.routesync.domain.model.TrackedBusUi? = null,
    val activeAlerts: Map<String, ActiveDriverAlert> = emptyMap(),
    // Tap-a-Stop Bottom Sheet State
    val timetableStop: StopPoint? = null,
    val timetableRows: List<StopTimetableItem> = emptyList(),
    val isTimetableLoading: Boolean = false
) {
    val selectedRoute: RouteOverview?
        get() = routes.firstOrNull { it.routeId == selectedRouteId }

    val currentStopName: String
        get() = selectedBoardingStopName
            ?: stops.firstOrNull { it.stopId == selectedBoardingStopId }?.name
            ?: if (selectedDirection == TripEntity.DIRECTION_TO_CAMPUS) {
                selectedRoute?.outboundLabel ?: "City Origin"
            } else {
                selectedRoute?.inboundLabel ?: "Campus"
            }
}
