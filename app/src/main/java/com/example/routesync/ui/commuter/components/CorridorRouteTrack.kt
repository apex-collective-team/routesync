package com.example.routesync.ui.commuter.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.domain.engine.PositionState
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.BusTripUi
import com.example.routesync.domain.model.TrackedBusUi
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.RouteSyncMotion
import java.time.LocalTime

data class CorridorTrackVisualState(
    val progress: Float,
    val activeColor: Color
)

@Composable
fun rememberTripTrackState(trip: BusTripUi): CorridorTrackVisualState {
    val colors = RouteSyncTheme.colors
    val originSec = trip.departureMinutes * 60
    val destSec = trip.destinationArrivalMinutes * 60
    val nowSec = TimeFormatUtils.toSecondsFromMidnight(LocalTime.now())

    val midTripProgress = if (destSec > originSec) {
        ((nowSec - originSec).toFloat() / (destSec - originSec).toFloat()).coerceIn(0.05f, 0.95f)
    } else {
        0.5f
    }

    return when (trip.status) {
        BusStatus.DEPARTED -> CorridorTrackVisualState(
            progress = 1f,
            activeColor = colors.inkMuted
        )
        BusStatus.EN_ROUTE -> CorridorTrackVisualState(
            progress = midTripProgress,
            activeColor = colors.statusLive
        )
        BusStatus.NEXT_WINDOW -> CorridorTrackVisualState(
            progress = 0f,
            activeColor = colors.statusOrigin
        )
        BusStatus.UPCOMING -> CorridorTrackVisualState(
            progress = 0f,
            activeColor = colors.transitAccent
        )
        BusStatus.DELAYED -> {
            val delayedProgress = when {
                nowSec < originSec -> 0f
                destSec > originSec && nowSec >= destSec -> 1f
                destSec > originSec -> midTripProgress
                else -> 0f
            }
            CorridorTrackVisualState(
                progress = delayedProgress,
                activeColor = colors.statusAlert
            )
        }
    }
}

@Composable
fun rememberTrackedBusTrackState(bus: TrackedBusUi): CorridorTrackVisualState {
    val colors = RouteSyncTheme.colors
    return when (val state = bus.positionState) {
        is PositionState.AtOrigin -> CorridorTrackVisualState(
            progress = 0f,
            activeColor = colors.statusOrigin
        )
        is PositionState.Completed -> CorridorTrackVisualState(
            progress = 1f,
            activeColor = colors.inkMuted
        )
        is PositionState.EnRoute -> {
            val stops = bus.routeStops.filter { it.latitude != 0.0 || it.longitude != 0.0 }
            val progress = if (stops.size >= 2) {
                routeProgressAtPosition(stops, state.latitude, state.longitude)
                    .coerceIn(0.05f, 0.95f)
            } else {
                0.5f
            }
            CorridorTrackVisualState(
                progress = progress,
                activeColor = colors.statusLive
            )
        }
    }
}

/**
 * Finds the nearest route segment and projects the live bus coordinate onto it.
 * This remains correct when different stops share the same display name.
 */
private fun routeProgressAtPosition(
    stops: List<com.example.routesync.domain.model.StopPoint>,
    latitude: Double,
    longitude: Double
): Float {
    val firstArrival = stops.first().arrivalMinutes
    val totalDuration = stops.last().arrivalMinutes - firstArrival
    var nearestSegment = 0
    var nearestFraction = 0f
    var bestDistanceSquared = Double.MAX_VALUE

    for (index in 0 until stops.lastIndex) {
        val start = stops[index]
        val end = stops[index + 1]
        val deltaLat = end.latitude - start.latitude
        val deltaLng = end.longitude - start.longitude
        val segmentLengthSquared = deltaLat * deltaLat + deltaLng * deltaLng
        val fraction = if (segmentLengthSquared > 0.0) {
            (((latitude - start.latitude) * deltaLat + (longitude - start.longitude) * deltaLng) /
                segmentLengthSquared).coerceIn(0.0, 1.0)
        } else {
            0.0
        }
        val projectedLat = start.latitude + deltaLat * fraction
        val projectedLng = start.longitude + deltaLng * fraction
        val distanceSquared = (latitude - projectedLat) * (latitude - projectedLat) +
            (longitude - projectedLng) * (longitude - projectedLng)

        if (distanceSquared < bestDistanceSquared) {
            bestDistanceSquared = distanceSquared
            nearestSegment = index
            nearestFraction = fraction.toFloat()
        }
    }

    return if (totalDuration > 0) {
        val segmentStart = stops[nearestSegment].arrivalMinutes - firstArrival
        val segmentDuration = stops[nearestSegment + 1].arrivalMinutes - stops[nearestSegment].arrivalMinutes
        ((segmentStart + segmentDuration * nearestFraction) / totalDuration.toFloat()).coerceIn(0f, 1f)
    } else {
        (nearestSegment + nearestFraction) / stops.lastIndex.toFloat()
    }
}

/**
 * RouteSync signature visual: a clear horizontal corridor route-track indicator
 * displaying origin stop dot, live bus position beacon, and destination stop dot.
 */
@Composable
fun CorridorRouteTrack(
    progress: Float,
    activeColor: Color,
    surfaceColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = RouteSyncTheme.colors
    val mutedTrackColor = colors.inkMuted.copy(alpha = 0.25f)
    val mutedEndpointColor = colors.inkMuted.copy(alpha = 0.45f)
    val clampedProgress = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = RouteSyncMotion.transitionTween(),
        label = "corridor_track_progress"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(20.dp)
    ) {
        val strokePx = 4.dp.toPx()
        val insetPx = 7.dp.toPx()
        val endRadiusPx = 3.dp.toPx()
        val markerHaloPx = 8.dp.toPx()
        val markerRadiusPx = 5.dp.toPx()
        val centerCorePx = 2.dp.toPx()

        val startX = insetPx
        val endX = (size.width - insetPx).coerceAtLeast(startX)
        val centerY = size.height / 2f
        val markerX = startX + (endX - startX) * animatedProgress

        // Base corridor track
        drawLine(
            color = mutedTrackColor,
            start = Offset(startX, centerY),
            end = Offset(endX, centerY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )

        // Elapsed corridor progress
        if (animatedProgress > 0f) {
            drawLine(
                color = activeColor,
                start = Offset(startX, centerY),
                end = Offset(markerX, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        // Origin stop dot
        drawCircle(
            color = if (animatedProgress > 0f) activeColor else mutedEndpointColor,
            radius = endRadiusPx,
            center = Offset(startX, centerY)
        )

        // Destination stop dot
        drawCircle(
            color = if (animatedProgress >= 1f) activeColor else mutedEndpointColor,
            radius = endRadiusPx,
            center = Offset(endX, centerY)
        )

        // Live bus position marker with crisp surface cutout ring
        drawCircle(
            color = surfaceColor,
            radius = markerHaloPx,
            center = Offset(markerX, centerY)
        )
        drawCircle(
            color = activeColor,
            radius = markerRadiusPx,
            center = Offset(markerX, centerY)
        )
        if (animatedProgress in 0.01f..0.99f) {
            drawCircle(
                color = surfaceColor,
                radius = centerCorePx,
                center = Offset(markerX, centerY)
            )
        }
    }
}
