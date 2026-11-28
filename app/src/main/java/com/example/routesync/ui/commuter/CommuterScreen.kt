package com.example.routesync.ui.commuter

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.routesync.R
import com.example.routesync.core.config.AppBranding
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.core.util.NetworkMonitor
import com.example.routesync.domain.alarm.ReminderToggleResult
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.BusTripUi
import com.example.routesync.ui.commuter.components.BusTripCard
import com.example.routesync.ui.commuter.components.DriverAlertBanner
import com.example.routesync.ui.commuter.components.ExpandableTransitMap
import com.example.routesync.ui.commuter.components.MapDisplayMode
import com.example.routesync.ui.commuter.components.RouteControlBar
import com.example.routesync.ui.commuter.components.RoutePickerBottomSheet
import com.example.routesync.ui.commuter.components.StopPickerBottomSheet
import com.example.routesync.ui.commuter.components.StopPickerMode
import com.example.routesync.ui.commuter.components.StopTimetableBottomSheet
import com.example.routesync.ui.commuter.components.StopTimetablePickerBottomSheet
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TABULAR_NUMBERS
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommuterScreen(
    viewModel: CommuterViewModel,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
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
    var mapMode by rememberSaveable { mutableStateOf(MapDisplayMode.COMPACT) }
    var activeStopPickerMode by remember { mutableStateOf<StopPickerMode?>(null) }
    var showRoutePicker by remember { mutableStateOf(false) }
    var showStopTimetablePicker by remember { mutableStateOf(false) }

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

    // Holds pending reminder action while runtime permission dialog is shown
    var pendingReminderAction by remember { mutableStateOf<(suspend () -> ReminderToggleResult)?>(null) }

    fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun showNotificationsBlockedPrompt() {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val actionResult = snackbarHostState.showSnackbar(
                message = permissionRationale,
                actionLabel = context.getString(R.string.action_settings),
                duration = SnackbarDuration.Long
            )
            if (actionResult == SnackbarResult.ActionPerformed) {
                openAppNotificationSettings()
            }
        }
    }

    fun executeReminderAction(action: suspend () -> ReminderToggleResult) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            showNotificationsBlockedPrompt()
            return
        }
        coroutineScope.launch {
            val result = action()
            snackbarHostState.currentSnackbarData?.dismiss()
            when (result) {
                is ReminderToggleResult.Scheduled -> {
                    if (!result.usedExactAlarm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val actionResult = snackbarHostState.showSnackbar(
                            message = "${result.message}. ${context.getString(R.string.permission_exact_alarm_rationale)}",
                            actionLabel = context.getString(R.string.action_allow_exact),
                            duration = SnackbarDuration.Long
                        )
                        if (actionResult == SnackbarResult.ActionPerformed) {
                            openExactAlarmSettings()
                        }
                    } else {
                        snackbarHostState.showSnackbar(
                            message = result.message,
                            duration = SnackbarDuration.Short
                        )
                    }
                }
                is ReminderToggleResult.Cancelled -> {
                    snackbarHostState.showSnackbar(
                        message = result.message,
                        duration = SnackbarDuration.Short
                    )
                }
                is ReminderToggleResult.Error -> {
                    snackbarHostState.showSnackbar(
                        message = result.message,
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }
    }

    // Polite runtime permission launcher for Android 13+ (POST_NOTIFICATIONS)
    // ONLY invoked when user explicitly taps Remind bell
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val actionToRun = pendingReminderAction
        pendingReminderAction = null
        if (isGranted) {
            actionToRun?.let { executeReminderAction(it) }
        } else {
            showNotificationsBlockedPrompt()
        }
    }

    fun runWithNotificationPermission(action: suspend () -> ReminderToggleResult) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (granted) {
                executeReminderAction(action)
            } else {
                pendingReminderAction = action
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            executeReminderAction(action)
        }
    }

    fun onRemindClick(trip: BusTripUi) {
        runWithNotificationPermission {
            viewModel.toggleReminder(trip, uiState.currentStopName)
        }
    }

    // Auto-scroll to first active/upcoming trip when earlier trips have already departed
    LaunchedEffect(uiState.selectedRouteId, uiState.selectedDirection, uiState.trips) {
        val nextActiveIndex = uiState.trips.indexOfFirst {
            it.status == BusStatus.EN_ROUTE || it.status == BusStatus.NEXT_WINDOW
        }
        if (nextActiveIndex > 0) {
            listState.animateScrollToItem(nextActiveIndex + 1)
        }
    }

    val colors = RouteSyncTheme.colors

    Scaffold(
        containerColor = colors.canvasBackground,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = colors.activeSurface,
                                shape = RoundedCornerShape(8.dp),
                                border = if (colors.isDark) {
                                    BorderStroke(1.dp, colors.hairlineHighlight)
                                } else {
                                    null
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsBus,
                                        contentDescription = stringResource(R.string.app_name),
                                        tint = colors.activeSurfaceInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkPrimary
                            )
                        }
                    },
                    actions = {
                        if (isOffline) {
                            Surface(
                                color = colors.surfaceSubtle,
                                contentColor = colors.inkSecondary,
                                border = BorderStroke(1.dp, colors.hairlineBorder),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = stringResource(R.string.offline_mode_pill),
                                        tint = colors.inkSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.offline_mode_pill),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (isDarkTheme) "Switch to Daylight Light theme" else "Switch to Carbon Dark theme",
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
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
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.action_sync_schedule),
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onStaffPortalClick,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = stringResource(R.string.staff_portal),
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.surfaceCard
                    )
                )
                HorizontalDivider(thickness = 1.dp, color = colors.hairlineBorder)
            }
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
                CircularProgressIndicator(color = colors.primaryActionContainer)
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val totalHeight = maxHeight
                val animatedMapHeight by animateDpAsState(
                    targetValue = when (mapMode) {
                        MapDisplayMode.HIDDEN -> TransitConfig.MAP_HIDDEN_STRIP_HEIGHT_DP.dp
                        MapDisplayMode.COMPACT -> totalHeight * TransitConfig.MAP_COLLAPSED_HEIGHT_FRACTION
                        MapDisplayMode.MEDIUM -> totalHeight * TransitConfig.MAP_MEDIUM_HEIGHT_FRACTION
                        MapDisplayMode.EXPANDED -> totalHeight * TransitConfig.MAP_EXPANDED_HEIGHT_FRACTION
                    },
                    animationSpec = RouteSyncMotion.layoutTween(),
                    label = "map_height_animation"
                )

                Column(modifier = Modifier.fillMaxSize()) {
                    // --- 1. Single-Screen Collapsible & Expandable OSMdroid Map ---
                    ExpandableTransitMap(
                        stops = uiState.stops,
                        selectedStopId = uiState.selectedBoardingStopId,
                        mapMode = mapMode,
                        onSetMapMode = { mapMode = it },
                        onStopClick = { stop -> viewModel.openStopTimetable(stop) },
                        trackedBus = uiState.trackedBus,
                        onStopTracking = { viewModel.stopTracking() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(animatedMapHeight)
                    )

                    // --- 2. Pinned Route Controls & Stops (Always visible when map is not expanded) ---
                    AnimatedVisibility(
                        visible = mapMode != MapDisplayMode.EXPANDED,
                        enter = fadeIn(RouteSyncMotion.transitionTween()) +
                            expandVertically(RouteSyncMotion.layoutTween()),
                        exit = fadeOut(RouteSyncMotion.feedbackTween()) +
                            shrinkVertically(RouteSyncMotion.transitionTween())
                    ) {
                        Surface(
                            color = colors.canvasBackground,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                RouteControlBar(
                                    routes = uiState.routes,
                                    selectedRouteId = uiState.selectedRouteId,
                                    stops = uiState.stops,
                                    selectedBoardingStopId = uiState.selectedBoardingStopId,
                                    selectedDestinationStopId = uiState.selectedDestinationStopId,
                                    isFavourite = uiState.isFavourite,
                                    onRoutePickerClick = { showRoutePicker = true },
                                    onStopTimetablePickerClick = { showStopTimetablePicker = true },
                                    onFromClick = { activeStopPickerMode = StopPickerMode.FROM },
                                    onToClick = { activeStopPickerMode = StopPickerMode.TO },
                                    onSwapDirection = { viewModel.swapDirection() },
                                    onToggleFavourite = { viewModel.toggleFavourite() }
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = colors.hairlineBorder
                                )
                            }
                        }
                    }

                    // --- 3. Scrollable Alerts & Bus Trips List ---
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
                        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        // --- Anchored Boarding Stop Chip (dismissible) ---
                        val boardingStopName = uiState.selectedBoardingStopName
                        if (uiState.selectedBoardingStopId != null && !boardingStopName.isNullOrBlank()) {
                            item(key = "anchored_boarding_stop_chip") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = { viewModel.clearBoardingStop() },
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.activeSurface,
                                        border = if (colors.isDark) {
                                            BorderStroke(1.dp, colors.hairlineHighlight)
                                        } else {
                                            null
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Stop: $boardingStopName",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.activeSurfaceInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear boarding stop",
                                                tint = colors.activeSurfaceInk,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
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
                                        .padding(horizontal = 16.dp),
                                    color = colors.surfaceCard,
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.all_departed_banner,
                                                summary.tomorrowFirstTripTimeFormatted ?: "06:00 AM"
                                            ),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFeatureSettings = TABULAR_NUMBERS
                                            ),
                                            fontWeight = FontWeight.Medium,
                                            color = colors.inkPrimary
                                        )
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
                                        color = colors.inkSecondary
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
                                        if (willTrack && (mapMode == MapDisplayMode.HIDDEN || mapMode == MapDisplayMode.COMPACT)) {
                                            mapMode = MapDisplayMode.MEDIUM
                                        }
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
            snackbarHostState = snackbarHostState,
            onDismissRequest = { viewModel.closeStopTimetable() },
            onTrackTrip = { item ->
                viewModel.trackTripFromTimetable(item)
                if (mapMode == MapDisplayMode.HIDDEN || mapMode == MapDisplayMode.COMPACT) {
                    mapMode = MapDisplayMode.MEDIUM
                }
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(context.getString(R.string.tracking_toast))
                }
            },
            onToggleReminder = { item ->
                runWithNotificationPermission {
                    viewModel.toggleStopReminder(item)
                }
            }
        )
    }

    // --- 6. Route Picker Bottom Sheet ---
    if (showRoutePicker) {
        RoutePickerBottomSheet(
            routes = uiState.routes,
            savedFavourites = uiState.savedFavourites,
            selectedRouteId = uiState.selectedRouteId,
            selectedDirection = uiState.selectedDirection,
            onSelectRoute = { routeId ->
                viewModel.selectRoute(routeId)
                showRoutePicker = false
            },
            onSelectFavourite = { routeId, direction ->
                viewModel.selectFavourite(routeId, direction)
                showRoutePicker = false
            },
            onDismiss = { showRoutePicker = false }
        )
    }

    // --- 7. Stop Timetable Picker Bottom Sheet ---
    if (showStopTimetablePicker) {
        StopTimetablePickerBottomSheet(
            stops = uiState.stops,
            selectedStopId = uiState.selectedBoardingStopId,
            onSelectStop = { stop ->
                showStopTimetablePicker = false
                viewModel.openStopTimetable(stop)
            },
            onDismiss = { showStopTimetablePicker = false }
        )
    }

    // --- 8. From / To Stop Picker Bottom Sheet ---
    activeStopPickerMode?.let { mode ->
        StopPickerBottomSheet(
            mode = mode,
            stops = uiState.stops,
            selectedBoardingStopId = uiState.selectedBoardingStopId,
            selectedDestinationStopId = uiState.selectedDestinationStopId,
            onSelectStop = { stop ->
                when (mode) {
                    StopPickerMode.FROM -> viewModel.selectBoardingStop(stop.stopId, stop.name)
                    StopPickerMode.TO -> viewModel.selectDestinationStop(stop.stopId, stop.name)
                }
                activeStopPickerMode = null
            },
            onResetDefault = {
                when (mode) {
                    StopPickerMode.FROM -> viewModel.clearBoardingStop()
                    StopPickerMode.TO -> viewModel.selectDestinationStop(null, null)
                }
                activeStopPickerMode = null
            },
            onDismiss = { activeStopPickerMode = null }
        )
    }
}
