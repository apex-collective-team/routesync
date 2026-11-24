package com.example.routesync.domain.engine

import com.example.routesync.core.config.TransitConfig
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.domain.model.ActiveDriverAlert
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.BusTripUi
import com.example.routesync.domain.model.NextBusSummary
import com.example.routesync.domain.model.StopPoint

data class TripCalculationInput(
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
    val trackerHashId: String,
    val stopTimes: List<StopPoint> = emptyList(),
    val isReminded: Boolean = false
)

data class ArrivalCalculationResult(
    val trips: List<BusTripUi>,
    val nextBusSummary: NextBusSummary
)

object ArrivalWindowCalculator {

    /**
     * Evaluates a list of scheduled trips against the current time (nowSeconds)
     * and any active driver alerts to determine the ±2.5 min window, status, and next bus.
     *
     * Pure Kotlin function with ZERO Android dependencies for 100% deterministic JVM tests.
     *
     * @param trips List of scheduled trips for route and direction, ordered by targetStopArrivalMinutes.
     * @param nowSeconds Current device time in seconds from midnight (0..86399).
     * @param activeAlerts Map of busId to ActiveDriverAlert.
     * @param halfWindowSeconds Window half-duration in seconds (default from TransitConfig: 150s).
     */
    fun calculate(
        trips: List<TripCalculationInput>,
        nowSeconds: Int,
        activeAlerts: Map<String, ActiveDriverAlert> = emptyMap(),
        halfWindowSeconds: Long = TransitConfig.ARRIVAL_WINDOW_HALF_SECONDS
    ): ArrivalCalculationResult {
        if (trips.isEmpty()) {
            return ArrivalCalculationResult(
                trips = emptyList(),
                nextBusSummary = NextBusSummary(
                    nextTrip = null,
                    isNextBusTomorrow = false,
                    tomorrowFirstTripTimeFormatted = null,
                    totalActiveBuses = 0
                )
            )
        }

        var nextWindowAssigned = false

        val evaluatedTrips = trips.map { input ->
            val scheduledSeconds = input.targetStopArrivalMinutes * 60
            val windowStartSec = scheduledSeconds - halfWindowSeconds
            val windowEndSec = scheduledSeconds + halfWindowSeconds

            val windowStartMin = (windowStartSec / 60L).toInt()
            val windowEndMin = (windowEndSec / 60L).toInt()

            val alert = activeAlerts[input.busId]?.takeIf { !it.isExpired() }

            val status = when {
                alert != null -> BusStatus.DELAYED
                nowSeconds > windowEndSec -> BusStatus.DEPARTED
                !nextWindowAssigned -> {
                    nextWindowAssigned = true
                    BusStatus.NEXT_WINDOW
                }
                else -> BusStatus.UPCOMING
            }

            val statusLabel = when (status) {
                BusStatus.DEPARTED -> "Departed"
                BusStatus.NEXT_WINDOW -> "Next Window"
                BusStatus.UPCOMING -> "Upcoming"
                BusStatus.DELAYED -> alert?.label ?: "Delayed"
            }

            val countdownText = TimeFormatUtils.formatCountdown(
                scheduledMinutes = input.targetStopArrivalMinutes,
                nowSeconds = nowSeconds,
                halfWindowSeconds = halfWindowSeconds
            )

            val windowFormatted = TimeFormatUtils.formatArrivalWindow(
                scheduledMinutes = input.targetStopArrivalMinutes,
                halfWindowSeconds = halfWindowSeconds
            )

            BusTripUi(
                tripId = input.tripId,
                busId = input.busId,
                busNumber = input.busNumber,
                busDisplayName = input.busDisplayName,
                routeId = input.routeId,
                routeName = input.routeName,
                routeCode = input.routeCode,
                direction = input.direction,
                departureMinutes = input.departureMinutes,
                targetStopArrivalMinutes = input.targetStopArrivalMinutes,
                windowStartMinutes = windowStartMin,
                windowEndMinutes = windowEndMin,
                windowFormatted = windowFormatted,
                status = status,
                statusLabel = statusLabel,
                countdownText = countdownText,
                trackerHashId = input.trackerHashId,
                activeAlert = alert,
                stopTimes = input.stopTimes,
                isReminded = input.isReminded
            )
        }

        val allDeparted = evaluatedTrips.isNotEmpty() && evaluatedTrips.all { it.status == BusStatus.DEPARTED }
        val isNextBusTomorrow = allDeparted
        val firstTripTomorrow = if (isNextBusTomorrow) evaluatedTrips.firstOrNull() else null
        val tomorrowFirstTripTimeFormatted = firstTripTomorrow?.let {
            TimeFormatUtils.minutesTo12Hour(it.targetStopArrivalMinutes)
        }

        val nextTrip = if (isNextBusTomorrow) {
            firstTripTomorrow
        } else {
            evaluatedTrips.firstOrNull { it.status == BusStatus.NEXT_WINDOW }
                ?: evaluatedTrips.firstOrNull { it.status != BusStatus.DEPARTED }
        }

        val summary = NextBusSummary(
            nextTrip = nextTrip,
            isNextBusTomorrow = isNextBusTomorrow,
            tomorrowFirstTripTimeFormatted = tomorrowFirstTripTimeFormatted,
            totalActiveBuses = evaluatedTrips.count { it.status != BusStatus.DEPARTED }
        )

        return ArrivalCalculationResult(
            trips = evaluatedTrips,
            nextBusSummary = summary
        )
    }
}
