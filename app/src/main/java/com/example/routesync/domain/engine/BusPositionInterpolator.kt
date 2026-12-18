package com.example.routesync.domain.engine

import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.domain.model.RouteCoordinate
import com.example.routesync.domain.model.StopPoint
import kotlin.math.cos
import kotlin.math.hypot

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
        currentTimeSeconds: Int,
        segmentShapes: Map<String, List<RouteCoordinate>> = emptyMap()
    ): PositionState? {
        val validStops = stops.filter { it.latitude != 0.0 || it.longitude != 0.0 }
        if (validStops.isEmpty()) return null

        if (validStops.size == 1) {
            val single = validStops.first()
            val arrivalSec = single.arrivalMinutes * 60
            return if (currentTimeSeconds < arrivalSec) {
                val minsUntil = TimeFormatUtils.remainingMinutes(arrivalSec, currentTimeSeconds)
                PositionState.AtOrigin(single.latitude, single.longitude, single.name, minsUntil)
            } else {
                PositionState.Completed(single.latitude, single.longitude, single.name)
            }
        }

        val firstStop = validStops.first()
        val firstStopSec = firstStop.arrivalMinutes * 60

        // 1. Before first stop
        if (currentTimeSeconds < firstStopSec) {
            val minsUntil = TimeFormatUtils.remainingMinutes(firstStopSec, currentTimeSeconds)
            return PositionState.AtOrigin(
                latitude = firstStop.latitude,
                longitude = firstStop.longitude,
                stopName = firstStop.name,
                minutesUntilDeparture = minsUntil
            )
        }

        val lastStop = validStops.last()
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
        for (i in 0 until validStops.size - 1) {
            val prev = validStops[i]
            val next = validStops[i + 1]
            val prevSec = prev.arrivalMinutes * 60
            val nextSec = next.arrivalMinutes * 60

            if (currentTimeSeconds in prevSec until nextSec) {
                val segmentDuration = (nextSec - prevSec).coerceAtLeast(1)
                val elapsedInSegment = (currentTimeSeconds - prevSec).coerceAtLeast(0)
                val fraction = (elapsedInSegment.toDouble() / segmentDuration.toDouble()).coerceIn(0.0, 1.0)

                val roadPoints = segmentShapes["${prev.stopId}->${next.stopId}"]
                val (lat, lng) = if (roadPoints != null && roadPoints.size >= 2) {
                    interpolateAlongPolyline(roadPoints, fraction)
                } else {
                    (prev.latitude + (next.latitude - prev.latitude) * fraction) to
                        (prev.longitude + (next.longitude - prev.longitude) * fraction)
                }
                val etaMinutesToNextStop = TimeFormatUtils.remainingMinutes(nextSec, currentTimeSeconds)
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

    private fun interpolateAlongPolyline(
        points: List<RouteCoordinate>,
        fraction: Double
    ): Pair<Double, Double> {
        val clamped = fraction.coerceIn(0.0, 1.0)
        if (clamped <= 0.0) return points.first().latitude to points.first().longitude
        if (clamped >= 1.0) return points.last().latitude to points.last().longitude

        val segmentLengths = DoubleArray(points.size - 1)
        var totalLength = 0.0
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            val avgLatRad = Math.toRadians((a.latitude + b.latitude) * 0.5)
            val dLat = b.latitude - a.latitude
            val dLng = (b.longitude - a.longitude) * cos(avgLatRad)
            val len = hypot(dLat, dLng)
            segmentLengths[i] = len
            totalLength += len
        }

        if (totalLength <= 0.0) {
            return points.first().latitude to points.first().longitude
        }

        val targetDistance = clamped * totalLength
        var accumulated = 0.0
        for (i in segmentLengths.indices) {
            val segLen = segmentLengths[i]
            if (accumulated + segLen >= targetDistance && segLen > 0.0) {
                val localFraction = (targetDistance - accumulated) / segLen
                val a = points[i]
                val b = points[i + 1]
                return (a.latitude + (b.latitude - a.latitude) * localFraction) to
                    (a.longitude + (b.longitude - a.longitude) * localFraction)
            }
            accumulated += segLen
        }

        return points.last().latitude to points.last().longitude
    }
}
