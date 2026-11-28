package com.example.routesync.ui.commuter.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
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
            val stops = bus.routeStops
            val progress = if (stops.size >= 2) {
                val firstMin = stops.first().arrivalMinutes
                val lastMin = stops.last().arrivalMinutes
                val totalSpan = (lastMin - firstMin).coerceAtLeast(1)
                val segIdx = (0 until stops.size - 1).firstOrNull { idx ->
                    stops[idx].name == state.prevStopName && stops[idx + 1].name == state.nextStopName
                }
                if (segIdx != null) {
                    val segStart = stops[segIdx].arrivalMinutes - firstMin
                    val segSpan = (stops[segIdx + 1].arrivalMinutes - stops[segIdx].arrivalMinutes).coerceAtLeast(1)
                    ((segStart + segSpan * (state.progressPercent / 100f)) / totalSpan.toFloat())
                        .coerceIn(0.05f, 0.95f)
                } else {
                    (state.progressPercent / 100f).coerceIn(0.05f, 0.95f)
                }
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
 * RouteSync signature visual: a thin 2.dp horizontal corridor route-track indicator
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

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
    ) {
        val strokePx = 2.dp.toPx()
        val insetPx = 4.dp.toPx()
        val endRadiusPx = 2.dp.toPx()
        val markerHaloPx = 5.dp.toPx()
        val markerRadiusPx = 4.dp.toPx()
        val centerCorePx = 1.5.dp.toPx()

        val startX = insetPx
        val endX = (size.width - insetPx).coerceAtLeast(startX)
        val centerY = size.height / 2f
        val markerX = startX + (endX - startX) * clampedProgress

        // Base corridor track
        drawLine(
            color = mutedTrackColor,
            start = Offset(startX, centerY),
            end = Offset(endX, centerY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )

        // Elapsed corridor progress
        if (clampedProgress > 0f) {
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
            color = if (clampedProgress > 0f) activeColor else mutedEndpointColor,
            radius = endRadiusPx,
            center = Offset(startX, centerY)
        )

        // Destination stop dot
        drawCircle(
            color = if (clampedProgress >= 1f) activeColor else mutedEndpointColor,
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
        if (clampedProgress in 0.01f..0.99f) {
            drawCircle(
                color = surfaceColor,
                radius = centerCorePx,
                center = Offset(markerX, centerY)
            )
        }
    }
}
