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
    val targetStopId: String? = null,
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
            val originStop = input.stopTimes.firstOrNull()
            val destinationStop = input.stopTimes.lastOrNull()
            val originDepartureMinutes = originStop?.arrivalMinutes ?: input.departureMinutes
            val destinationArrivalMinutes = destinationStop?.arrivalMinutes ?: input.targetStopArrivalMinutes
            val originDepartureSec = originDepartureMinutes * 60
            val destinationArrivalSec = destinationArrivalMinutes * 60

            val scheduledSeconds = input.targetStopArrivalMinutes * 60
            val windowStartSec = scheduledSeconds - halfWindowSeconds
            val windowEndSec = scheduledSeconds + halfWindowSeconds

            val windowStartMin = (windowStartSec / 60L).toInt()
            val windowEndMin = (windowEndSec / 60L).toInt()

            val targetStopPoint = if (!input.targetStopId.isNullOrBlank()) {
                input.stopTimes.firstOrNull { it.stopId == input.targetStopId } ?: originStop
            } else {
                input.stopTimes.firstOrNull { it.arrivalMinutes == input.targetStopArrivalMinutes }
                    ?: originStop
            }
            val isTargetOrigin = if (targetStopPoint != null && originStop != null) {
                targetStopPoint.stopId == originStop.stopId
            } else {
                input.targetStopArrivalMinutes == originDepartureMinutes
            }

            val alert = activeAlerts[input.busId]?.takeIf { !it.isExpired() }

            val isMidTrip = destinationArrivalSec > originDepartureSec &&
                nowSeconds in originDepartureSec until destinationArrivalSec

            val status = when {
                alert != null -> BusStatus.DELAYED
                isMidTrip -> BusStatus.EN_ROUTE
                nowSeconds > windowEndSec -> BusStatus.DEPARTED
                !nextWindowAssigned -> {
                    nextWindowAssigned = true
                    BusStatus.NEXT_WINDOW
                }
                else -> BusStatus.UPCOMING
            }

            val statusLabel = when (status) {
                BusStatus.DEPARTED -> "Departed"
                BusStatus.EN_ROUTE -> "En Route"
                BusStatus.NEXT_WINDOW -> "Next Window"
                BusStatus.UPCOMING -> "Upcoming"
                BusStatus.DELAYED -> alert?.label ?: "Delayed"
            }

            val targetStopShort = TimeFormatUtils.shortStopName(
                targetStopPoint?.name.orEmpty().ifBlank { "Stop" }
            )
            val originStopShort = TimeFormatUtils.shortStopName(
                originStop?.name.orEmpty().ifBlank { "Origin" }
            )

            val countdownText = when {
                // Before origin departure (AtOrigin): never show "Arriving now"
                nowSeconds < originDepartureSec -> {
                    val minsUntil = TimeFormatUtils.remainingMinutes(scheduledSeconds, nowSeconds)
                    if (isTargetOrigin) {
                        "Departs in ${TimeFormatUtils.formatDurationCompact(minsUntil)}"
                    } else {
                        "In ${TimeFormatUtils.formatDurationCompact(minsUntil)}"
                    }
                }
                status == BusStatus.EN_ROUTE -> {
                    if (!isTargetOrigin) {
                        if (nowSeconds <= windowEndSec) {
                            if (nowSeconds >= scheduledSeconds - halfWindowSeconds) {
                                "Arriving now"
                            } else {
                                val minsUntil = TimeFormatUtils.remainingMinutes(scheduledSeconds, nowSeconds)
                                "In ${TimeFormatUtils.formatDurationCompact(minsUntil)}"
                            }
                        } else {
                            val passedMin = ((nowSeconds - scheduledSeconds + 30) / 60).coerceAtLeast(1)
                            "Passed $targetStopShort ${TimeFormatUtils.formatDurationCompact(passedMin)} ago"
                        }
                    } else {
                        // No boarding stop selected: never mislead with final-destination ETA
                        val passedOriginMin = ((nowSeconds - originDepartureSec + 30) / 60).coerceAtLeast(0)
                        if (passedOriginMin == 0) {
                            "Left $originStopShort now"
                        } else {
                            "Left $originStopShort ${TimeFormatUtils.formatDurationCompact(passedOriginMin)} ago"
                        }
                    }
                }
                !isTargetOrigin && nowSeconds > windowEndSec -> {
                    val passedMin = ((nowSeconds - scheduledSeconds + 30) / 60).coerceAtLeast(1)
                    "Passed $targetStopShort ${TimeFormatUtils.formatDurationCompact(passedMin)} ago"
                }
                else -> TimeFormatUtils.formatCountdown(
                    scheduledMinutes = input.targetStopArrivalMinutes,
                    nowSeconds = nowSeconds,
                    halfWindowSeconds = halfWindowSeconds
                )
            }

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
                departureMinutes = originDepartureMinutes,
                targetStopArrivalMinutes = input.targetStopArrivalMinutes,
                destinationArrivalMinutes = destinationArrivalMinutes,
                originStopName = originStop?.name.orEmpty(),
                destinationStopName = destinationStop?.name.orEmpty(),
                targetStopName = targetStopPoint?.name.orEmpty(),
                isTargetOrigin = isTargetOrigin,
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
                ?: evaluatedTrips.firstOrNull { it.status == BusStatus.EN_ROUTE }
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
