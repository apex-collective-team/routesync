package com.example.routesync.ui.commuter.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.ViewGroup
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.example.routesync.core.config.AppBranding
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.core.util.OsmdroidConfigHelper
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.domain.engine.PositionState
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.domain.model.TrackedBusUi
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TABULAR_NUMBERS
import com.example.routesync.ui.theme.TabularMonoCodeStyle
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

enum class MapDisplayMode {
    HIDDEN,
    COMPACT,
    MEDIUM,
    EXPANDED
}

@Composable
fun ExpandableTransitMap(
    stops: List<StopPoint>,
    selectedStopId: String?,
    mapMode: MapDisplayMode,
    onSetMapMode: (MapDisplayMode) -> Unit,
    onStopClick: (StopPoint) -> Unit,
    trackedBus: TrackedBusUi? = null,
    onStopTracking: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (mapMode == MapDisplayMode.HIDDEN) {
        val colors = RouteSyncTheme.colors
        Surface(
            onClick = { onSetMapMode(MapDisplayMode.COMPACT) },
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.hairlineBorder),
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = null,
                        tint = colors.primaryActionContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (trackedBus != null) {
                            "Tracking ${trackedBus.busDisplayName}"
                        } else if (stops.isNotEmpty()) {
                            "${AppBranding.CORRIDOR_TITLE} • ${stops.size} stops"
                        } else {
                            AppBranding.CORRIDOR_TITLE
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = TABULAR_NUMBERS
                        ),
                        fontWeight = FontWeight.Medium,
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.hairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.map_show),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkPrimary
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.map_show),
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        return
    }

    val isExpanded = mapMode == MapDisplayMode.EXPANDED
    val currentMapMode by rememberUpdatedState(mapMode)
    val currentOnSetMapMode by rememberUpdatedState(onSetMapMode)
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
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(TransitConfig.DEFAULT_MAP_ZOOM)
            controller.setCenter(GeoPoint(TransitConfig.DEFAULT_MAP_LAT, TransitConfig.DEFAULT_MAP_LNG))
            overlays.add(
                0,
                MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                        when (currentMapMode) {
                            MapDisplayMode.COMPACT -> currentOnSetMapMode(MapDisplayMode.MEDIUM)
                            MapDisplayMode.MEDIUM -> currentOnSetMapMode(MapDisplayMode.COMPACT)
                            else -> Unit
                        }
                        return true
                    }

                    override fun longPressHelper(p: GeoPoint?): Boolean = false
                })
            )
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
            mapView.onPause()
            mapView.onDetach()
        }
    }

    val stopsKey = remember(stops) {
        stops.joinToString(separator = ",") { it.stopId }
    }

    var lastFramedKey by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
            .background(colors.surfaceSubtle)
    ) {
        AndroidView(
            factory = { _ ->
                (mapView.parent as? ViewGroup)?.removeView(mapView)
                mapView
            },
            update = { view ->
                // Clear existing stop markers
                val existingStopMarkers = view.overlays.filterIsInstance<Marker>()
                    .filter { it.id?.startsWith("stop_pin_") == true }
                view.overlays.removeAll(existingStopMarkers)

                // Add pins for current stops (skipping invalid 0.0, 0.0 coordinates)
                val validStops = stops.filter { it.latitude != 0.0 || it.longitude != 0.0 }
                validStops.forEach { stop ->
                    val isSelected = stop.stopId == selectedStopId
                    val marker = Marker(view).apply {
                        id = "stop_pin_${stop.stopId}"
                        relatedObject = stop
                        position = GeoPoint(stop.latitude, stop.longitude)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = stop.name
                        snippet = stop.landmark.ifEmpty { "Stop #${stop.stopOrder}" }
                        icon = if (isSelected) selectedPinDrawable else pinDrawable
                        infoWindow = null
                        setOnMarkerClickListener { _, _ ->
                            onStopClick(stop)
                            true
                        }
                    }
                    view.overlays.add(marker)
                }

                // --- Simulated Live Tracking Overlays (Polyline + Moving Bus Marker) ---
                if (trackedBus != null) {
                    var polyline = view.overlays.filterIsInstance<Polyline>().firstOrNull { it.id == "tracked_route_polyline" }
                    if (polyline == null) {
                        polyline = Polyline(view).apply {
                            id = "tracked_route_polyline"
                            outlinePaint.color = routeLineColor
                            outlinePaint.strokeWidth = 10f
                            outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                            outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
                        }
                        view.overlays.add(0, polyline)
                    } else {
                        polyline.outlinePaint.color = routeLineColor
                    }
                    val routePoints = trackedBus.routeStops
                        .filter { it.latitude != 0.0 || it.longitude != 0.0 }
                        .map { GeoPoint(it.latitude, it.longitude) }
                    polyline.setPoints(routePoints)

                    val posLat = trackedBus.positionState.latitude
                    val posLng = trackedBus.positionState.longitude
                    val hasValidPosition = posLat != 0.0 || posLng != 0.0

                    if (hasValidPosition) {
                        var busMarker = view.overlays.filterIsInstance<Marker>().firstOrNull { it.id == "tracked_bus_marker" }
                        if (busMarker == null) {
                            busMarker = Marker(view).apply {
                                id = "tracked_bus_marker"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = busMarkerDrawable
                                infoWindow = null
                            }
                            view.overlays.add(busMarker)
                        }
                        val targetGeoPoint = GeoPoint(posLat, posLng)
                        busMarker.position = targetGeoPoint
                        busMarker.title = trackedBus.busDisplayName
                        busMarker.snippet = trackedBus.trackerHashId

                        if (lastTrackedTripId != trackedBus.tripId) {
                            lastTrackedTripId = trackedBus.tripId
                            if (validStops.isNotEmpty()) {
                                frameStops(view, validStops, animate = true)
                            } else {
                                view.controller.animateTo(targetGeoPoint)
                            }
                        }
                    } else {
                        view.overlays.removeAll { it is Marker && it.id == "tracked_bus_marker" }
                    }
                } else {
                    if (lastTrackedTripId != null) {
                        lastTrackedTripId = null
                    }
                    val overlaysToRemove = view.overlays.filter {
                        (it is Polyline && it.id == "tracked_route_polyline") ||
                            (it is Marker && it.id == "tracked_bus_marker")
                    }
                    if (overlaysToRemove.isNotEmpty()) {
                        view.overlays.removeAll(overlaysToRemove)
                    }
                }

                // If route stops changed, auto-frame camera to enclose route
                if (stopsKey != lastFramedKey && validStops.isNotEmpty()) {
                    lastFramedKey = stopsKey
                    frameStops(view, validStops, animate = true)
                }

                view.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        // Corridor badge at top-left (high-contrast surface + hairline border, 8.dp corners)
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            shape = RoundedCornerShape(8.dp),
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.hairlineBorder)
        ) {
            Text(
                text = if (stops.isNotEmpty()) {
                    "${AppBranding.CORRIDOR_TITLE} • ${stops.size} stops"
                } else {
                    AppBranding.CORRIDOR_TITLE
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = TABULAR_NUMBERS
                ),
                fontWeight = FontWeight.Medium,
                color = colors.inkPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Map action buttons at top-right (40.dp touch targets, 8.dp corners, 6.dp spacing)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isExpanded) {
                Surface(
                    onClick = { onSetMapMode(MapDisplayMode.HIDDEN) },
                    color = colors.surfaceCard,
                    contentColor = colors.inkSecondary,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.map_hide),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Surface(
                onClick = { frameStops(mapView, stops, animate = true) },
                color = colors.surfaceCard,
                contentColor = colors.inkSecondary,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(40.dp)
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
                onClick = {
                    onSetMapMode(
                        if (isExpanded) MapDisplayMode.COMPACT else MapDisplayMode.EXPANDED
                    )
                },
                color = expandBg,
                contentColor = expandFg,
                border = if (isExpanded) null else BorderStroke(1.dp, colors.hairlineBorder),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(40.dp)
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

        // --- Floating Tracking Status Pill with Signature Corridor Route Track ---
        AnimatedVisibility(
            visible = trackedBus != null,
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
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = bus.busDisplayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        color = colors.surfaceSubtle,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = bus.trackerHashId,
                                            style = TabularMonoCodeStyle,
                                            color = colors.inkSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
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
                                Text(
                                    text = segmentText,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = TABULAR_NUMBERS
                                    ),
                                    color = colors.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = onStopTracking,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_stop_tracking),
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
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
        }
    }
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
