package com.example.routesync.ui.commuter.components

import android.content.Context
import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.routesync.R
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.core.util.OsmdroidConfigHelper
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.domain.engine.PositionState
import com.example.routesync.domain.model.RoutePath
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.domain.model.TrackedBusUi
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TABULAR_NUMBERS
import com.example.routesync.ui.theme.TabularMonoCodeStyle
import com.example.routesync.ui.theme.pressScale
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

@Composable
fun ExpandableTransitMap(
    stops: List<StopPoint>,
    routePaths: List<RoutePath>,
    selectedStopId: String?,
    selectedFromStop: StopPoint?,
    selectedToStop: StopPoint?,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onStopClick: (StopPoint) -> Unit,
    trackedBus: TrackedBusUi? = null,
    onStopTracking: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val pinDrawable = remember(context) {
        vectorToBitmapDrawable(context, R.drawable.ic_stop_pin)
    }
    val selectedPinDrawable = remember(context) {
        vectorToBitmapDrawable(context, R.drawable.ic_stop_pin_selected)
    }
    val busMarkerDrawable = remember(context) {
        vectorToBitmapDrawable(context, R.drawable.ic_bus_marker)
    }

    var lastTrackedTripId by remember { mutableStateOf<String?>(null) }

    val selectedFromStopId = selectedFromStop?.stopId
    val selectedToStopId = selectedToStop?.stopId
    val hasStopPair = selectedFromStopId != null && selectedToStopId != null
    // Kulshekar Chowki -> SJEC Gate is served by R1, R2 and R4 in the seed data,
    // but only R1 should be shown for this stop pair (see TransitDao queries).
    val displayedRoutePaths = remember(routePaths, selectedFromStopId, selectedToStopId, trackedBus?.routeId, trackedBus?.direction) {
        val isKulshekarToSjec = selectedFromStopId == "stop_kulshekar" && selectedToStopId == "stop_sjec"
        val selectedRoutePaths = if (hasStopPair) {
            routePaths.filter { path ->
                val fromIndex = path.stops.indexOfFirst { it.stopId == selectedFromStopId }
                val toIndex = path.stops.indexOfFirst { it.stopId == selectedToStopId }
                fromIndex >= 0 && toIndex > fromIndex &&
                    !(isKulshekarToSjec && path.routeId in setOf("route_02", "route_04"))
            }
        } else {
            routePaths
        }
        // Keep the user's From/To route context visible while a bus is tracked. The tracked
        // route itself is drawn as a separate live overlay below, so it needn't replace the
        // selected corridor and interrupt its animation when a stop pair is chosen.
        if (hasStopPair) {
            selectedRoutePaths
        } else {
            trackedBus?.let { bus ->
                routePaths.filter { it.routeId == bus.routeId && it.direction == bus.direction }
            } ?: selectedRoutePaths
        }
    }

    val colors = RouteSyncTheme.colors
    val routeLineColor = colors.transitAccent.toArgb()

    val expandBg by animateColorAsState(
        targetValue = if (isExpanded) colors.primaryActionContainer else colors.surfaceCard,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "map_expand_bg"
    )
    val expandFg by animateColorAsState(
        targetValue = if (isExpanded) colors.primaryActionInk else colors.inkSecondary,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "map_expand_fg"
    )

    val mapView = remember(context) {
        OsmdroidConfigHelper.ensureInitialized(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setUseDataConnection(true)
            setMultiTouchControls(true)
            isVerticalMapRepetitionEnabled = false
            isHorizontalMapRepetitionEnabled = false
            minZoomLevel = TransitConfig.MIN_MAP_ZOOM
            setScrollableAreaLimitLatitude(
                MapView.getTileSystem().maxLatitude,
                MapView.getTileSystem().minLatitude,
                0
            )
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(TransitConfig.DEFAULT_MAP_ZOOM)
            controller.setCenter(GeoPoint(TransitConfig.DEFAULT_MAP_LAT, TransitConfig.DEFAULT_MAP_LNG))
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }
                false
            }
        }
    }
    val overlayState = remember { MapOverlayState() }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            overlayState.busPositionAnimator?.cancel()
            mapView.onPause()
            mapView.onDetach()
        }
    }

    val routePathsKey = remember(displayedRoutePaths) {
        displayedRoutePaths.joinToString(separator = ",") { path ->
            "${path.routeId}:${path.direction}:${path.stops.joinToString("-") { it.stopId }}"
        }
    }

    var lastFramedKey by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .clip(
                if (isExpanded) RoundedCornerShape(0.dp)
                else RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
            )
            .background(colors.surfaceSubtle)
    ) {
        AndroidView(
            factory = { _ ->
                (mapView.parent as? ViewGroup)?.removeView(mapView)
                mapView
            },
            update = { view ->
                var needsInvalidate = false
                val pathsChanged = overlayState.routePathsKey != routePathsKey ||
                    overlayState.hasStopPair != hasStopPair
                val pinsChanged = pathsChanged ||
                    overlayState.selectedStopId != selectedStopId ||
                    overlayState.isTracked != (trackedBus != null)

                if (pathsChanged) {
                    val existingRoutePaths = view.overlays.filterIsInstance<Polyline>()
                        .filter { it.id?.startsWith("route_path_") == true }
                    view.overlays.removeAll(existingRoutePaths)

                    displayedRoutePaths.forEach { path ->
                        val points = if (path.shapePoints.size >= 2) {
                            path.shapePoints.map { GeoPoint(it.latitude, it.longitude) }
                        } else {
                            path.stops
                                .filter { it.latitude != 0.0 || it.longitude != 0.0 }
                                .map { GeoPoint(it.latitude, it.longitude) }
                        }
                        if (points.size >= 2) {
                            view.overlays.add(0, Polyline(view).apply {
                                id = "route_path_${path.routeId}_${path.direction}"
                                setPoints(points)
                                outlinePaint.color = routePathColor(path.routeId)
                                outlinePaint.strokeWidth = if (hasStopPair) 12f else 8f
                                outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                                outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
                                infoWindow = null
                                setOnClickListener { _, _, _ -> false }
                            })
                        }
                    }
                    overlayState.routePathsKey = routePathsKey
                    overlayState.hasStopPair = hasStopPair
                    needsInvalidate = true
                }

                if (pinsChanged) {
                    // Clear existing stop markers
                    val existingStopMarkers = view.overlays.filterIsInstance<Marker>()
                        .filter { it.id?.startsWith("stop_pin_") == true }
                    view.overlays.removeAll(existingStopMarkers)

                    // Show one marker per unique stop across displayed paths, keeping selected pins on top.
                    val isInitialOverview = !hasStopPair && trackedBus == null
                    val uniqueStopsById = linkedMapOf<String, Pair<StopPoint, Int>>()
                    displayedRoutePaths.forEach { path ->
                        val pinColor = routePathColor(path.routeId, alpha = 255)
                        path.stops
                            .filter { it.latitude != 0.0 || it.longitude != 0.0 }
                            .forEach { stop ->
                                uniqueStopsById.putIfAbsent(stop.stopId, stop to pinColor)
                            }
                    }
                    uniqueStopsById.values
                        .sortedBy { (stop, _) -> stop.stopId == selectedStopId }
                        .forEach { (stop, pinColor) ->
                            val isSelected = stop.stopId == selectedStopId
                            val marker = Marker(view).apply {
                                id = "stop_pin_${stop.stopId}"
                                relatedObject = stop
                                position = GeoPoint(stop.latitude, stop.longitude)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                title = stop.name
                                snippet = stop.landmark.ifEmpty { "Stop #${stop.stopOrder}" }
                                icon = tintedPinDrawable(
                                    if (isSelected) selectedPinDrawable else pinDrawable,
                                    pinColor
                                )
                                alpha = if (isInitialOverview && !isSelected) 0.85f else 1.0f
                                infoWindow = null
                                setOnMarkerClickListener { _, _ ->
                                    onStopClick(stop)
                                    true
                                }
                            }
                            view.overlays.add(marker)
                        }
                    overlayState.selectedStopId = selectedStopId
                    overlayState.isTracked = (trackedBus != null)
                    needsInvalidate = true
                }

                // --- Simulated Live Tracking Overlays (Polyline + Moving Bus Marker) ---
                if (trackedBus != null) {
                    val trackedTripChanged = overlayState.trackedTripId != trackedBus.tripId
                    val colorChanged = overlayState.routeLineColor != routeLineColor
                    if (trackedTripChanged || colorChanged) {
                        var polyline = view.overlays.filterIsInstance<Polyline>().firstOrNull { it.id == "tracked_route_polyline" }
                        if (polyline == null) {
                            polyline = Polyline(view).apply {
                                id = "tracked_route_polyline"
                                outlinePaint.color = routeLineColor
                                outlinePaint.strokeWidth = 10f
                                outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                                outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
                                infoWindow = null
                                setOnClickListener { _, _, _ -> false }
                            }
                            view.overlays.add(0, polyline)
                        } else {
                            polyline.outlinePaint.color = routeLineColor
                        }
                        if (trackedTripChanged) {
                            val routePoints = if (trackedBus.routeShapePoints.size >= 2) {
                                trackedBus.routeShapePoints.map { GeoPoint(it.latitude, it.longitude) }
                            } else {
                                trackedBus.routeStops
                                    .filter { it.latitude != 0.0 || it.longitude != 0.0 }
                                    .map { GeoPoint(it.latitude, it.longitude) }
                            }
                            polyline.setPoints(routePoints)
                        }
                        overlayState.routeLineColor = routeLineColor
                        needsInvalidate = true
                    }

                    val posLat = trackedBus.positionState.latitude
                    val posLng = trackedBus.positionState.longitude
                    val hasValidPosition = posLat != 0.0 || posLng != 0.0

                    if (hasValidPosition) {
                        val posChanged = trackedTripChanged ||
                            overlayState.trackedLat != posLat ||
                            overlayState.trackedLng != posLng
                        if (posChanged) {
                            var busMarker = overlayState.busMarker
                                ?: view.overlays.filterIsInstance<Marker>()
                                    .firstOrNull { it.id == "tracked_bus_marker" }
                            if (busMarker == null) {
                                busMarker = Marker(view).apply {
                                    id = "tracked_bus_marker"
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                    icon = busMarkerDrawable
                                    infoWindow = null
                                }
                                view.overlays.add(busMarker)
                                overlayState.busMarker = busMarker
                            }
                            val targetGeoPoint = GeoPoint(posLat, posLng)
                            if (trackedTripChanged || overlayState.trackedLat == null) {
                                overlayState.busPositionAnimator?.cancel()
                                overlayState.busPositionAnimator = null
                                busMarker.position = targetGeoPoint
                            } else {
                                animateBusMarker(view, busMarker, targetGeoPoint, overlayState)
                            }
                            busMarker.title = trackedBus.busDisplayName
                            busMarker.snippet = trackedBus.trackerHashId

                            if (lastTrackedTripId != trackedBus.tripId) {
                                lastTrackedTripId = trackedBus.tripId
                                if (routePathsKey == lastFramedKey) {
                                    val trackedStops = trackedBus.routeStops.filter { it.latitude != 0.0 || it.longitude != 0.0 }
                                    if (trackedStops.isNotEmpty()) {
                                        frameStops(view, trackedStops, animate = true)
                                    } else {
                                        view.controller.animateTo(targetGeoPoint)
                                    }
                                }
                            }
                            overlayState.trackedLat = posLat
                            overlayState.trackedLng = posLng
                            needsInvalidate = true
                        }
                    } else if (overlayState.trackedLat != null || overlayState.trackedLng != null) {
                        overlayState.busPositionAnimator?.cancel()
                        overlayState.busPositionAnimator = null
                        view.overlays.removeAll { it is Marker && it.id == "tracked_bus_marker" }
                        overlayState.busMarker = null
                        overlayState.trackedLat = null
                        overlayState.trackedLng = null
                        needsInvalidate = true
                    }
                    overlayState.trackedTripId = trackedBus.tripId
                } else {
                    if (lastTrackedTripId != null) {
                        lastTrackedTripId = null
                    }
                    if (overlayState.trackedTripId != null) {
                        val overlaysToRemove = view.overlays.filter {
                            (it is Polyline && it.id == "tracked_route_polyline") ||
                                (it is Marker && it.id == "tracked_bus_marker")
                        }
                        if (overlaysToRemove.isNotEmpty()) {
                            view.overlays.removeAll(overlaysToRemove)
                            needsInvalidate = true
                        }
                        overlayState.busPositionAnimator?.cancel()
                        overlayState.busPositionAnimator = null
                        overlayState.busMarker = null
                        overlayState.trackedTripId = null
                        overlayState.trackedLat = null
                        overlayState.trackedLng = null
                    }
                }

                // Frame all routes initially, then only the matching paths after a stop pair is chosen.
                if (routePathsKey != lastFramedKey) {
                    val pathStops = displayedRoutePaths.flatMap { it.stops }
                        .filter { it.latitude != 0.0 || it.longitude != 0.0 }
                    if (pathStops.isNotEmpty()) {
                        lastFramedKey = routePathsKey
                        frameStops(view, pathStops, animate = true)
                        needsInvalidate = true
                    }
                }

                if (needsInvalidate) {
                    view.invalidate()
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Map action buttons at top-right (44.dp touch targets, 8.dp corners, 8.dp spacing)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = {
                    val targetStops = trackedBus?.routeStops?.filter { it.latitude != 0.0 || it.longitude != 0.0 }
                        ?.takeIf { it.isNotEmpty() }
                        ?: displayedRoutePaths.flatMap { it.stops }.filter { it.latitude != 0.0 || it.longitude != 0.0 }
                            .takeIf { it.isNotEmpty() }
                        ?: stops
                    frameStops(mapView, targetStops, animate = true)
                },
                color = colors.surfaceCard,
                contentColor = colors.inkSecondary,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .size(44.dp)
                    .pressScale()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = stringResource(R.string.map_recenter),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                onClick = onToggleExpand,
                color = expandBg,
                contentColor = expandFg,
                border = if (isExpanded) null else BorderStroke(1.dp, colors.hairlineBorder),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .size(44.dp)
                    .pressScale()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = stringResource(
                            if (isExpanded) R.string.map_collapse else R.string.map_expand
                        ),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // --- Floating live-tracking card (shown over map only when collapsed; docked at screen bottom when fullscreen) ---
        AnimatedVisibility(
            visible = trackedBus != null && !isExpanded,
            enter = slideInVertically(
                animationSpec = RouteSyncMotion.layoutTween(),
                initialOffsetY = { it }
            ) + fadeIn(RouteSyncMotion.transitionTween()),
            exit = slideOutVertically(
                animationSpec = RouteSyncMotion.transitionTween(),
                targetOffsetY = { it }
            ) + fadeOut(RouteSyncMotion.feedbackTween()),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            trackedBus?.let { bus ->
                TrackedBusCard(
                    bus = bus,
                    onStopTracking = onStopTracking
                )
            }
        }
    }
}

@Composable
fun TrackedBusCard(
    bus: TrackedBusUi,
    onStopTracking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RouteSyncTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.hairlineBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(colors.statusLive, CircleShape)
                        )
                        Text(
                            text = bus.busDisplayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = colors.primaryActionContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = bus.routeCode,
                                style = TabularMonoCodeStyle,
                                color = colors.primaryActionInk,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "${stringResource(R.string.action_tracking)} • ${bus.trackerHashId}",
                        style = TabularMonoCodeStyle,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val boardingShort = bus.boardingStopName
                        ?.takeIf { it.isNotBlank() }
                        ?.let { TimeFormatUtils.shortStopName(it) }
                    val segmentText = when (val state = bus.positionState) {
                        is PositionState.AtOrigin -> when {
                            boardingShort != null && bus.etaToBoardingStopMinutes != null ->
                                "At Origin – Departs in ${state.minutesUntilDeparture}m • ${bus.etaToBoardingStopMinutes}m to $boardingShort"
                            boardingShort != null && bus.passedBoardingStopMinutes != null ->
                                "At Origin • Passed $boardingShort ${bus.passedBoardingStopMinutes}m ago"
                            else -> stringResource(
                                R.string.tracking_at_origin,
                                state.minutesUntilDeparture
                            )
                        }
                        is PositionState.EnRoute -> {
                            val prevShort = TimeFormatUtils.shortStopName(state.prevStopName)
                            when {
                                boardingShort != null && bus.etaToBoardingStopMinutes != null -> {
                                    if (bus.etaToBoardingStopMinutes == 0) {
                                        "Near $prevShort • Arriving at $boardingShort"
                                    } else {
                                        "Near $prevShort • ${bus.etaToBoardingStopMinutes}m to $boardingShort"
                                    }
                                }
                                boardingShort != null && bus.passedBoardingStopMinutes != null ->
                                    "Near $prevShort • Passed $boardingShort ${bus.passedBoardingStopMinutes}m ago"
                                else -> stringResource(
                                    R.string.tracking_en_route,
                                    state.prevStopName,
                                    state.nextStopName,
                                    state.etaMinutesToNextStop
                                )
                            }
                        }
                        is PositionState.Completed -> {
                            val destination = state.destStopName.ifBlank {
                                bus.routeStops.lastOrNull()?.name.orEmpty().ifBlank { "Destination" }
                            }
                            stringResource(R.string.tracking_trip_completed, destination)
                        }
                    }
                    Surface(
                        color = colors.surfaceSubtle,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Text(
                            text = segmentText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = TABULAR_NUMBERS,
                                fontWeight = FontWeight.Medium
                            ),
                            color = colors.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    onClick = onStopTracking,
                    color = colors.surfaceSubtle,
                    contentColor = colors.inkSecondary,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_stop_tracking),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            val trackState = rememberTrackedBusTrackState(bus)
            CorridorRouteTrack(
                progress = trackState.progress,
                activeColor = trackState.activeColor,
                surfaceColor = colors.surfaceCard
            )
        }
    }
}

private class MapOverlayState {
    var routePathsKey: String? = null
    var hasStopPair: Boolean? = null
    var selectedStopId: String? = null
    var isTracked: Boolean? = null
    var trackedTripId: String? = null
    var trackedLat: Double? = null
    var trackedLng: Double? = null
    var routeLineColor: Int? = null
    var busMarker: Marker? = null
    var busPositionAnimator: ValueAnimator? = null
}

/**
 * The tracking source advances every two seconds. Interpolating on the map's render
 * cadence removes the visible two-second jump without increasing database or network work.
 */
private fun animateBusMarker(
    mapView: MapView,
    marker: Marker,
    target: GeoPoint,
    overlayState: MapOverlayState
) {
    val start = marker.position ?: target
    overlayState.busPositionAnimator?.cancel()
    if (start.latitude == target.latitude && start.longitude == target.longitude) return

    overlayState.busPositionAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = (TransitConfig.SIMULATION_TICK_MS - 100L).coerceAtLeast(300L)
        interpolator = LinearInterpolator()
        addUpdateListener { animator ->
            val fraction = animator.animatedFraction.toDouble()
            marker.position = GeoPoint(
                start.latitude + (target.latitude - start.latitude) * fraction,
                start.longitude + (target.longitude - start.longitude) * fraction
            )
            // OSMdroid overlays are drawn by a View, so request a frame directly rather
            // than forcing a Compose recomposition for each animation frame.
            mapView.invalidate()
        }
    }.also { it.start() }
}

private val ROUTE_NUMBER_REGEX = Regex("\\d+")
private val ROUTE_HUES = floatArrayOf(220f, 20f, 145f, 280f, 48f, 350f)

private fun routePathColor(routeId: String, alpha: Int = 210): Int {
    // Route IDs are sequential (route_01, route_02, …), so a hue hash puts
    // neighbouring routes too close together. Use a high-contrast palette instead.
    val routeNumber = ROUTE_NUMBER_REGEX.findAll(routeId).lastOrNull()
        ?.value
        ?.toIntOrNull()
    val paletteIndex = routeNumber?.minus(1)?.let { Math.floorMod(it, ROUTE_HUES.size) }
        ?: Math.floorMod(routeId.hashCode(), ROUTE_HUES.size)
    val hue = ROUTE_HUES[paletteIndex]
    return Color.HSVToColor(alpha, floatArrayOf(hue, 0.72f, 0.82f))
}

private fun tintedPinDrawable(source: Drawable, color: Int): Drawable {
    return source.constantState?.newDrawable()?.mutate()?.apply {
        colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
    } ?: source
}

private fun frameStops(mapView: MapView, stops: List<StopPoint>, animate: Boolean = true) {
    val validStops = stops.filter { it.latitude != 0.0 || it.longitude != 0.0 }
    if (validStops.isEmpty()) {
        val defaultPoint = GeoPoint(TransitConfig.DEFAULT_MAP_LAT, TransitConfig.DEFAULT_MAP_LNG)
        if (animate) {
            mapView.controller.animateTo(defaultPoint)
        } else {
            mapView.controller.setCenter(defaultPoint)
        }
        mapView.controller.setZoom(TransitConfig.DEFAULT_MAP_ZOOM)
        return
    }

    if (validStops.size == 1) {
        val singlePoint = GeoPoint(validStops.first().latitude, validStops.first().longitude)
        if (animate) {
            mapView.controller.animateTo(singlePoint)
        } else {
            mapView.controller.setCenter(singlePoint)
        }
        mapView.controller.setZoom(15.0)
        return
    }

    val minLat = validStops.minOf { it.latitude }
    val maxLat = validStops.maxOf { it.latitude }
    val minLng = validStops.minOf { it.longitude }
    val maxLng = validStops.maxOf { it.longitude }

    val latDelta = (maxLat - minLat).coerceAtLeast(0.002)
    val lngDelta = (maxLng - minLng).coerceAtLeast(0.002)

    val boundingBox = BoundingBox(
        maxLat + (latDelta * 0.20),
        maxLng + (lngDelta * 0.20),
        minLat - (latDelta * 0.20),
        minLng - (lngDelta * 0.20)
    )

    val applyZoom = Runnable {
        try {
            if (mapView.width > 0 && mapView.height > 0) {
                mapView.zoomToBoundingBox(boundingBox, animate, 72)
            } else {
                val center = GeoPoint((minLat + maxLat) / 2.0, (minLng + maxLng) / 2.0)
                mapView.controller.setCenter(center)
                mapView.controller.setZoom(TransitConfig.DEFAULT_MAP_ZOOM)
            }
        } catch (e: Exception) {
            val center = GeoPoint((minLat + maxLat) / 2.0, (minLng + maxLng) / 2.0)
            mapView.controller.setCenter(center)
            mapView.controller.setZoom(TransitConfig.DEFAULT_MAP_ZOOM)
        }
    }

    if (mapView.width > 0 && mapView.height > 0) {
        applyZoom.run()
    } else {
        mapView.post(applyZoom)
    }
}

private fun vectorToBitmapDrawable(context: Context, @DrawableRes id: Int): Drawable {
    val drawable = ContextCompat.getDrawable(context, id)
        ?: return BitmapDrawable(context.resources, Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888))
    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return BitmapDrawable(context.resources, bitmap)
}
