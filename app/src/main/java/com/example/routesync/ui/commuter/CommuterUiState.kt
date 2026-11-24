package com.example.routesync.ui.commuter

import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.domain.model.ActiveDriverAlert
import com.example.routesync.domain.model.BusTripUi
import com.example.routesync.domain.model.NextBusSummary
import com.example.routesync.domain.model.RouteOverview
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.domain.model.StopTimetableItem

/**
 * Immutable UI State for the Commuter Screen.
 * Fully drives the Zero-Login commuter experience with unidirectional data flow.
 */
data class CommuterUiState(
    val isLoading: Boolean = true,
    val routes: List<RouteOverview> = emptyList(),
    val selectedRouteId: String = "",
    val selectedDirection: String = TripEntity.DIRECTION_TO_CAMPUS,
    val stops: List<StopPoint> = emptyList(),
    val selectedStopId: String? = null,
    val trips: List<BusTripUi> = emptyList(),
    val nextBusSummary: NextBusSummary = NextBusSummary(),
    val isFavourite: Boolean = false,
    val trackedTripId: String? = null,
    val activeAlerts: Map<String, ActiveDriverAlert> = emptyMap(),
    // Tap-a-Stop Bottom Sheet State
    val timetableStop: StopPoint? = null,
    val timetableRows: List<StopTimetableItem> = emptyList(),
    val isTimetableLoading: Boolean = false
) {
    val selectedRoute: RouteOverview?
        get() = routes.firstOrNull { it.routeId == selectedRouteId }

    val currentStopName: String
        get() = stops.firstOrNull { it.stopId == selectedStopId }?.name
            ?: if (selectedDirection == TripEntity.DIRECTION_TO_CAMPUS) {
                selectedRoute?.outboundLabel ?: "City Origin"
            } else {
                selectedRoute?.inboundLabel ?: "Campus"
            }
}
