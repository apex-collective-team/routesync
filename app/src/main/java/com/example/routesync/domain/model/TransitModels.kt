package com.example.routesync.domain.model

import com.example.routesync.core.config.TransitConfig

/**
 * Tap-a-Stop Bus Stand Timetable model returned by the TransitDao JOIN query.
 * Represents an individual scheduled bus arrival passing through a specific bus stop.
 */
data class StopTimetableRow(
    val tripId: String,
    val routeId: String,
    val routeName: String,
    val routeCode: String,
    val busId: String,
    val busNumber: String,
    val busDisplayName: String,
    val direction: String,
    val arrivalMinutes: Int,
    val stopOrder: Int,
    val stopId: String,
    val stopName: String
)

/**
 * Represents an active driver emergency or traffic alert.
 */
data class ActiveDriverAlert(
    val busId: String,
    val busNumber: String = "",
    val busDisplayName: String = "",
    val routeId: String = "",
    val alertType: String,
    val label: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val expiresAtMs: Long = createdAtMs + TransitConfig.DRIVER_ALERT_EXPIRY_MS
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean = nowMs >= expiresAtMs

    companion object {
        const val TYPE_TRAFFIC_DELAY = "TRAFFIC_DELAY"
        const val TYPE_BREAKDOWN = "BREAKDOWN"
        const val TYPE_ROADBLOCK = "ROADBLOCK"
        const val TYPE_BUS_FULL = "BUS_FULL"
    }
}

/**
 * Geographical stop point representation.
 */
data class StopPoint(
    val stopId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val landmark: String = "",
    val stopOrder: Int = 0,
    val arrivalMinutes: Int = 0
)

/**
 * High-level overview of a transit route.
 */
data class RouteOverview(
    val routeId: String,
    val routeCode: String,
    val name: String,
    val outboundLabel: String,
    val inboundLabel: String,
    val corridorTag: String,
    val stops: List<StopPoint> = emptyList(),
    val isFavourite: Boolean = false
)

/** A latitude/longitude coordinate pair along a road-snapped route segment. */
data class RouteCoordinate(
    val latitude: Double,
    val longitude: Double
)

/** A direction-specific route shape used by the commuter map. */
data class RoutePath(
    val routeId: String,
    val direction: String,
    val routeCode: String,
    val stops: List<StopPoint>,
    val shapePoints: List<RouteCoordinate> = emptyList()
)

/**
 * Fully formatted UI model for an individual bus trip on a route.
 */
data class BusTripUi(
    val tripId: String,
    val busId: String,
    val busNumber: String,
    val busDisplayName: String,
    val routeId: String,
    val routeName: String,
    val routeCode: String,
    val direction: String,
    val departureMinutes: Int,
    val targetStopArrivalMinutes: Int,
    val destinationArrivalMinutes: Int = targetStopArrivalMinutes,
    val originStopName: String = "",
    val destinationStopName: String = "",
    val targetStopName: String = "",
    val isTargetOrigin: Boolean = true,
    val windowStartMinutes: Int,
    val windowEndMinutes: Int,
    val windowFormatted: String,
    val status: BusStatus,
    val statusLabel: String,
    val countdownText: String,
    val trackerHashId: String,
    val activeAlert: ActiveDriverAlert? = null,
    val stopTimes: List<StopPoint> = emptyList(),
    val isReminded: Boolean = false
)

/**
 * Formatted item for the Tap-a-Stop Bus Stand Timetable bottom sheet.
 */
data class StopTimetableItem(
    val tripId: String,
    val routeId: String,
    val routeName: String,
    val routeCode: String,
    val busId: String,
    val busNumber: String,
    val busDisplayName: String,
    val direction: String,
    val arrivalMinutes: Int,
    val formattedArrivalTime: String,
    val status: BusStatus,
    val countdownText: String,
    val stopOrder: Int,
    val stopId: String,
    val stopName: String,
    val originStopName: String = "",
    val destinationStopName: String = "",
    val routeEndpointLabel: String = "",
    val standArrivalLabel: String = "",
    val livePositionText: String = "",
    val downstreamStops: List<StopPoint> = emptyList(),
    val destinationArrivalMinutes: Int = arrivalMinutes,
    val isReminded: Boolean = false
)

/**
 * Summary of the next upcoming bus on a selected route.
 */
data class NextBusSummary(
    val nextTrip: BusTripUi? = null,
    val isNextBusTomorrow: Boolean = false,
    val tomorrowFirstTripTimeFormatted: String? = null,
    val totalActiveBuses: Int = 0
)

/**
 * UI representation of a bus actively tracked by the commuter.
 */
data class TrackedBusUi(
    val tripId: String,
    val busId: String,
    val busDisplayName: String,
    val busNumber: String,
    val trackerHashId: String,
    val routeId: String,
    val direction: String,
    val routeCode: String,
    val positionState: com.example.routesync.domain.engine.PositionState,
    val routeStops: List<StopPoint> = emptyList(),
    val routeShapePoints: List<RouteCoordinate> = emptyList(),
    val boardingStopName: String? = null,
    val etaToBoardingStopMinutes: Int? = null,
    val passedBoardingStopMinutes: Int? = null
)
