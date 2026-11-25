package com.example.routesync.ui.commuter.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.routesync.R
import com.example.routesync.core.config.AppBranding
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.domain.model.StopPoint
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@Composable
fun ExpandableTransitMap(
    stops: List<StopPoint>,
    selectedStopId: String?,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onStopClick: (StopPoint) -> Unit,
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

    val mapView = remember(context) {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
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
            .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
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

                // Add pins for current stops
                stops.forEach { stop ->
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

                // If route stops changed, auto-frame camera to enclose route
                if (stopsKey != lastFramedKey && stops.isNotEmpty()) {
                    lastFramedKey = stopsKey
                    frameStops(view, stops, animate = true)
                }

                view.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        // Corridor badge at top-left
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            shadowElevation = 2.dp
        ) {
            Text(
                text = if (stops.isNotEmpty()) {
                    "${AppBranding.CORRIDOR_TITLE} • ${stops.size} stops"
                } else {
                    AppBranding.CORRIDOR_TITLE
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Floating action buttons at top-right
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Recenter Camera Button
            SmallFloatingActionButton(
                onClick = { frameStops(mapView, stops, animate = true) },
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                contentColor = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = stringResource(R.string.map_recenter),
                    modifier = Modifier.size(18.dp)
                )
            }

            // Expand / Collapse Map Button
            FloatingActionButton(
                onClick = onToggleExpand,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    contentDescription = stringResource(
                        if (isExpanded) R.string.map_collapse else R.string.map_expand
                    ),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private fun frameStops(mapView: MapView, stops: List<StopPoint>, animate: Boolean = true) {
    if (stops.isEmpty()) {
        val defaultPoint = GeoPoint(TransitConfig.DEFAULT_MAP_LAT, TransitConfig.DEFAULT_MAP_LNG)
        if (animate) {
            mapView.controller.animateTo(defaultPoint)
        } else {
            mapView.controller.setCenter(defaultPoint)
        }
        mapView.controller.setZoom(TransitConfig.DEFAULT_MAP_ZOOM)
        return
    }

    if (stops.size == 1) {
        val singlePoint = GeoPoint(stops.first().latitude, stops.first().longitude)
        if (animate) {
            mapView.controller.animateTo(singlePoint)
        } else {
            mapView.controller.setCenter(singlePoint)
        }
        mapView.controller.setZoom(15.0)
        return
    }

    val minLat = stops.minOf { it.latitude }
    val maxLat = stops.maxOf { it.latitude }
    val minLng = stops.minOf { it.longitude }
    val maxLng = stops.maxOf { it.longitude }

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
            mapView.zoomToBoundingBox(boundingBox, animate, 72)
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
