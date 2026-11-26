package com.example.routesync.ui.commuter

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.routesync.R
import com.example.routesync.core.config.AppBranding
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.core.util.NetworkMonitor
import com.example.routesync.core.util.ShareUtils
import com.example.routesync.domain.alarm.ReminderToggleResult
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.BusTripUi
import com.example.routesync.ui.commuter.components.BusStatusPill
import com.example.routesync.ui.commuter.components.BusTripCard
import com.example.routesync.ui.commuter.components.DriverAlertBanner
import com.example.routesync.ui.commuter.components.ExpandableTransitMap
import com.example.routesync.ui.commuter.components.RouteBadge
import com.example.routesync.ui.commuter.components.RouteControlBar
import com.example.routesync.ui.commuter.components.RouteTimelineBottomSheet
import com.example.routesync.ui.commuter.components.StopChipsBar
import com.example.routesync.ui.commuter.components.StopTimetableBottomSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommuterScreen(
    viewModel: CommuterViewModel,
    onStaffPortalClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isOffline by remember(context) {
        NetworkMonitor.observeIsOffline(context)
    }.collectAsStateWithLifecycle(initialValue = false)

    val permissionRationale = stringResource(R.string.permission_notification_rationale)

    val listState = rememberLazyListState()

    // Battery-Safe Tracking Loop:
    // Runs simulated movement coroutine (SIMULATION_TICK_MS = 2000ms) ONLY while trackedTripId != null and Lifecycle is STARTED
    LaunchedEffect(uiState.trackedTripId, lifecycleOwner) {
        if (uiState.trackedTripId != null) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    viewModel.tickSimulation()
                    delay(TransitConfig.SIMULATION_TICK_MS)
                }
            }
        }
    }

    // Holds pending trip while permission dialog is shown
    var pendingReminderTrip by remember { mutableStateOf<BusTripUi?>(null) }
    // Holds selected trip for the Route & Live Bus Detail Timeline Sheet
    var detailTripId by rememberSaveable { mutableStateOf<String?>(null) }
    val detailTrip = remember(uiState.trips, detailTripId) {
        detailTripId?.let { id -> uiState.trips.firstOrNull { it.tripId == id } }
    }

    // Polite runtime permission launcher for Android 13+ (POST_NOTIFICATIONS)
    // ONLY invoked when user explicitly taps Remind bell
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            pendingReminderTrip?.let { trip ->
                coroutineScope.launch {
                    val result = viewModel.toggleReminder(trip, uiState.currentStopName)
                    val message = when (result) {
                        is ReminderToggleResult.Scheduled -> result.message
                        is ReminderToggleResult.Cancelled -> result.message
                        is ReminderToggleResult.Error -> result.message
                    }
                    snackbarHostState.showSnackbar(message)
                }
            }
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(permissionRationale)
            }
        }
        pendingReminderTrip = null
    }

    fun onRemindClick(trip: BusTripUi) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (granted) {
                coroutineScope.launch {
                    val result = viewModel.toggleReminder(trip, uiState.currentStopName)
                    val message = when (result) {
                        is ReminderToggleResult.Scheduled -> result.message
                        is ReminderToggleResult.Cancelled -> result.message
                        is ReminderToggleResult.Error -> result.message
                    }
                    snackbarHostState.showSnackbar(message)
                }
            } else {
                pendingReminderTrip = trip
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            coroutineScope.launch {
                val result = viewModel.toggleReminder(trip, uiState.currentStopName)
                val message = when (result) {
                    is ReminderToggleResult.Scheduled -> result.message
                    is ReminderToggleResult.Cancelled -> result.message
                    is ReminderToggleResult.Error -> result.message
                }
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    // Auto-scroll to NEXT_WINDOW when morning trips have already departed (>= 1)
    // RouteControlBar stays pinned above the LazyColumn so it never gets clipped.
    LaunchedEffect(uiState.selectedRouteId, uiState.selectedDirection, uiState.trips) {
        val nextWindowIndex = uiState.trips.indexOfFirst { it.status == BusStatus.NEXT_WINDOW }
        if (nextWindowIndex > 0) {
            listState.animateScrollToItem(nextWindowIndex + 2)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    if (isOffline) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.padding(start = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = stringResource(R.string.offline_mode_pill),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.offline_mode_pill),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_brand_logo),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppBranding.CORRIDOR_TITLE,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                val updated = viewModel.syncScheduleNow()
                                val msg = if (updated) {
                                    context.getString(R.string.schedule_sync_updated)
                                } else {
                                    context.getString(R.string.schedule_sync_up_to_date)
                                }
                                snackbarHostState.showSnackbar(msg)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = stringResource(R.string.action_sync_schedule),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onStaffPortalClick
                    ) {
                        Icon(
                            imageVector = Icons.Default.SupervisorAccount,
                            contentDescription = stringResource(R.string.staff_portal),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val totalHeight = maxHeight
                var isMapExpanded by rememberSaveable { mutableStateOf(false) }
                val animatedHeightFraction by animateFloatAsState(
                    targetValue = if (isMapExpanded) {
                        TransitConfig.MAP_EXPANDED_HEIGHT_FRACTION
                    } else {
                        TransitConfig.MAP_COLLAPSED_HEIGHT_FRACTION
                    },
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    label = "map_height_animation"
                )

                Column(modifier = Modifier.fillMaxSize()) {
                    // --- 1. Single-Screen Expandable OSMdroid Map (Phase 06 & 07) ---
                    ExpandableTransitMap(
                        stops = uiState.stops,
                        selectedStopId = uiState.selectedStopId,
                        isExpanded = isMapExpanded,
                        onToggleExpand = { isMapExpanded = !isMapExpanded },
                        onStopClick = { stop -> viewModel.openStopTimetable(stop) },
                        trackedBus = uiState.trackedBus,
                        onStopTracking = { viewModel.stopTracking() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(totalHeight * animatedHeightFraction)
                    )

                    // --- 2. Pinned Route Controls (Always visible below collapsed map) ---
                    AnimatedVisibility(visible = !isMapExpanded) {
                        RouteControlBar(
                            routes = uiState.routes,
                            savedFavourites = uiState.savedFavourites,
                            selectedRouteId = uiState.selectedRouteId,
                            selectedDirection = uiState.selectedDirection,
                            isFavourite = uiState.isFavourite,
                            onSelectRoute = { routeId -> viewModel.selectRoute(routeId) },
                            onSelectFavourite = { routeId, direction -> viewModel.selectFavourite(routeId, direction) },
                            onSwapDirection = { viewModel.swapDirection() },
                            onToggleFavourite = { viewModel.toggleFavourite() }
                        )
                    }

                    // --- 3. Scrollable Stop Chips, Alerts & Bus Trips List ---
                    val routeBusIds = remember(uiState.trips) {
                        uiState.trips.map { it.busId }.toSet()
                    }
                    val routeAlerts = remember(uiState.activeAlerts, routeBusIds, uiState.selectedRouteId) {
                        val nowMs = System.currentTimeMillis()
                        uiState.activeAlerts.values.filter { alert ->
                            !alert.isExpired(nowMs) &&
                                (alert.busId in routeBusIds || alert.routeId == uiState.selectedRouteId)
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        item(key = "stop_chips_bar") {
                            StopChipsBar(
                                stops = uiState.stops,
                                selectedStopId = uiState.selectedStopId,
                                onStopTimetableClick = { stop -> viewModel.openStopTimetable(stop) }
                            )
                        }

                        // --- Live Driver Emergency Alert Banner ---
                        if (routeAlerts.isNotEmpty()) {
                            item(key = "driver_alert_banner") {
                                DriverAlertBanner(alerts = routeAlerts)
                            }
                        }

                        // --- Next Bus Summary Banner ---
                        item(key = "summary_banner") {
                            val summary = uiState.nextBusSummary
                            if (summary.isNextBusTomorrow) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(end = 10.dp)
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.all_departed_banner,
                                                summary.tomorrowFirstTripTimeFormatted ?: "06:00 AM"
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            } else {
                                summary.nextTrip?.let { nextTrip ->
                                    Surface(
                                        onClick = { detailTripId = nextTrip.tripId },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(R.string.next_bus_hero_label),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    RouteBadge(routeCode = nextTrip.routeCode)
                                                    Text(
                                                        text = "${nextTrip.busDisplayName} · ${nextTrip.windowFormatted}",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                            BusStatusPill(
                                                status = nextTrip.status,
                                                label = nextTrip.countdownText
                                            )
                                        }
                                    }
                                }
                            }
                        }

                // --- 4. Bus Trips List ---
                if (uiState.trips.isEmpty()) {
                    item(key = "empty_trips") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.no_buses_found),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(
                        items = uiState.trips,
                        key = { it.tripId }
                    ) { trip ->
                        BusTripCard(
                            trip = trip,
                            isTracked = uiState.trackedTripId == trip.tripId,
                            onTrackClick = {
                                val willTrack = uiState.trackedTripId != trip.tripId
                                viewModel.toggleTrackedBus(trip.tripId)
                                coroutineScope.launch {
                                    val message = if (willTrack) {
                                        context.getString(R.string.tracking_toast)
                                    } else {
                                        context.getString(R.string.tracking_stopped_toast)
                                    }
                                    snackbarHostState.showSnackbar(message)
                                }
                            },
                            onRemindClick = {
                                onRemindClick(trip)
                            },
                            onShareClick = {
                                ShareUtils.shareBusArrival(
                                    context = context,
                                    busDisplayName = trip.busDisplayName,
                                    routeCode = trip.routeCode,
                                    stopName = uiState.currentStopName,
                                    arrivalWindow = trip.windowFormatted
                                )
                            },
                            onViewStopsClick = {
                                detailTripId = trip.tripId
                            }
                        )
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}
}

    // --- 5. Tap-a-Stop Bus Stand Timetable Bottom Sheet ---
    uiState.timetableStop?.let { stop ->
        StopTimetableBottomSheet(
            stop = stop,
            timetableItems = uiState.timetableRows,
            onDismissRequest = { viewModel.closeStopTimetable() }
        )
    }

    // --- 6. Route & Live Bus Stop-by-Stop Timeline Detail Sheet ---
    detailTrip?.let { trip ->
        RouteTimelineBottomSheet(
            trip = trip,
            trackedBus = uiState.trackedBus,
            onDismissRequest = { detailTripId = null },
            onTrackClick = { target ->
                val willTrack = uiState.trackedTripId != target.tripId
                viewModel.toggleTrackedBus(target.tripId)
                coroutineScope.launch {
                    val message = if (willTrack) {
                        context.getString(R.string.tracking_toast)
                    } else {
                        context.getString(R.string.tracking_stopped_toast)
                    }
                    snackbarHostState.showSnackbar(message)
                }
            },
            onRemindClick = { target -> onRemindClick(target) },
            onShareClick = { target ->
                ShareUtils.shareBusArrival(
                    context = context,
                    busDisplayName = target.busDisplayName,
                    routeCode = target.routeCode,
                    stopName = uiState.currentStopName,
                    arrivalWindow = target.windowFormatted
                )
            },
            onStopClick = { stop ->
                detailTripId = null
                viewModel.openStopTimetable(stop)
            }
        )
    }
}
