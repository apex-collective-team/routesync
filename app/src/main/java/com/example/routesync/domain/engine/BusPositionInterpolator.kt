package com.example.routesync.domain.engine

import com.example.routesync.domain.model.StopPoint

sealed class PositionState {
    abstract val latitude: Double
    abstract val longitude: Double

    data class AtOrigin(
        override val latitude: Double,
        override val longitude: Double,
        val stopName: String,
        val minutesUntilDeparture: Int
    ) : PositionState()

    data class EnRoute(
        override val latitude: Double,
        override val longitude: Double,
        val prevStopName: String,
        val nextStopName: String,
        val etaMinutesToNextStop: Int,
        val progressPercent: Float
    ) : PositionState()

    data class Completed(
        override val latitude: Double,
        override val longitude: Double,
        val destStopName: String
    ) : PositionState()
}

/**
 * Pure Kotlin simulation engine for time-based linear (lat, lng) bus interpolation.
 * Zero Android dependencies so JVM unit tests execute in milliseconds.
 */
object BusPositionInterpolator {

    /**
     * Interpolates the geographic (latitude, longitude) position of a bus along its
     * ordered sequence of stops at a given second of the day.
     *
     * @param stops Ordered list of StopPoints with arrivalMinutes.
     * @param currentTimeSeconds Current time in seconds since midnight (0..86399).
     * @return PositionState representing AtOrigin, EnRoute, or Completed, or null if stops is empty.
     */
    fun interpolate(
        stops: List<StopPoint>,
        currentTimeSeconds: Int
    ): PositionState? {
        if (stops.isEmpty()) return null

        if (stops.size == 1) {
            val single = stops.first()
            val arrivalSec = single.arrivalMinutes * 60
            return if (currentTimeSeconds < arrivalSec) {
                val minsUntil = ((arrivalSec - currentTimeSeconds + 59) / 60).coerceAtLeast(0)
                PositionState.AtOrigin(single.latitude, single.longitude, single.name, minsUntil)
            } else {
                PositionState.Completed(single.latitude, single.longitude, single.name)
            }
        }

        val firstStop = stops.first()
        val firstStopSec = firstStop.arrivalMinutes * 60

        // 1. Before first stop
        if (currentTimeSeconds < firstStopSec) {
            val minsUntil = ((firstStopSec - currentTimeSeconds + 59) / 60).coerceAtLeast(0)
            return PositionState.AtOrigin(
                latitude = firstStop.latitude,
                longitude = firstStop.longitude,
                stopName = firstStop.name,
                minutesUntilDeparture = minsUntil
            )
        }

        val lastStop = stops.last()
        val lastStopSec = lastStop.arrivalMinutes * 60

        // 2. After final stop
        if (currentTimeSeconds >= lastStopSec) {
            return PositionState.Completed(
                latitude = lastStop.latitude,
                longitude = lastStop.longitude,
                destStopName = lastStop.name
            )
        }

        // 3. Between stop i and stop i+1
        for (i in 0 until stops.size - 1) {
            val prev = stops[i]
            val next = stops[i + 1]
            val prevSec = prev.arrivalMinutes * 60
            val nextSec = next.arrivalMinutes * 60

            if (currentTimeSeconds in prevSec until nextSec) {
                val segmentDuration = (nextSec - prevSec).coerceAtLeast(1)
                val elapsedInSegment = (currentTimeSeconds - prevSec).coerceAtLeast(0)
                val fraction = (elapsedInSegment.toDouble() / segmentDuration.toDouble()).coerceIn(0.0, 1.0)

                val lat = prev.latitude + (next.latitude - prev.latitude) * fraction
                val lng = prev.longitude + (next.longitude - prev.longitude) * fraction
                val etaMinutesToNextStop = ((nextSec - currentTimeSeconds + 59) / 60).coerceAtLeast(0)
                val progressPercent = (fraction * 100.0).toFloat()

                return PositionState.EnRoute(
                    latitude = lat,
                    longitude = lng,
                    prevStopName = prev.name,
                    nextStopName = next.name,
                    etaMinutesToNextStop = etaMinutesToNextStop,
                    progressPercent = progressPercent
                )
            }
        }

        // Fallback for edge cases
        return PositionState.Completed(
            latitude = lastStop.latitude,
            longitude = lastStop.longitude,
            destStopName = lastStop.name
        )
    }
}
