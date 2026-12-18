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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CenterAlignedTopAppBar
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.routesync.R
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.core.util.NetworkMonitor
import com.example.routesync.domain.alarm.ReminderToggleResult
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.BusTripUi
import com.example.routesync.ui.commuter.components.BusTripCard
import com.example.routesync.ui.commuter.components.DriverAlertBanner
import com.example.routesync.ui.commuter.components.ExpandableTransitMap
import com.example.routesync.ui.commuter.components.RouteControlBar
import com.example.routesync.ui.commuter.components.StopChipsBar
import com.example.routesync.ui.commuter.components.StopSelectorBottomSheet
import com.example.routesync.ui.commuter.components.StopSelectorMode
import com.example.routesync.ui.commuter.components.StopTimetableBottomSheet
import com.example.routesync.ui.commuter.components.TrackedBusCard
import com.example.routesync.ui.theme.BrandHeaderFontFamily
import com.example.routesync.ui.theme.BrandHeaderTitleColor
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
    val actionSettingsLabel = stringResource(R.string.action_settings)
    val exactAlarmRationale = stringResource(R.string.permission_exact_alarm_rationale)
    val actionAllowExactLabel = stringResource(R.string.action_allow_exact)
    val scheduleSyncUpdatedMsg = stringResource(R.string.schedule_sync_updated)
    val scheduleSyncUpToDateMsg = stringResource(R.string.schedule_sync_up_to_date)

    val listState = rememberLazyListState()
    var activeStopSelectorMode by rememberSaveable { mutableStateOf<StopSelectorMode?>(null) }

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
                actionLabel = actionSettingsLabel,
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
                            message = "${result.message}. $exactAlarmRationale",
                            actionLabel = actionAllowExactLabel,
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

    // Auto-scroll to first active/upcoming trip when route/direction/stop-pair changes
    LaunchedEffect(
        uiState.selectedRouteId,
        uiState.selectedDirection,
        uiState.selectedFromStop?.stopId,
        uiState.selectedToStop?.stopId,
        uiState.trips.isEmpty()
    ) {
        val nextActiveIndex = uiState.trips.indexOfFirst {
            it.status == BusStatus.EN_ROUTE || it.status == BusStatus.NEXT_WINDOW
        }
        if (nextActiveIndex > 0) {
            listState.animateScrollToItem(nextActiveIndex + 2)
        }
    }

    val colors = RouteSyncTheme.colors

    Scaffold(
        containerColor = colors.canvasBackground,
        topBar = {
            Column {
                CenterAlignedTopAppBar(
                    expandedHeight = 52.dp,
                    navigationIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onStaffPortalClick,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Group,
                                    contentDescription = stringResource(R.string.staff_portal),
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (isOffline) {
                                Surface(
                                    color = colors.surfaceSubtle,
                                    contentColor = colors.inkSecondary,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.padding(start = 4.dp)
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
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.offline_mode_pill),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    },
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = BrandHeaderFontFamily,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Bold,
                                fontSize = 30.sp,
                                lineHeight = 26.sp
                            ),
                            color = BrandHeaderTitleColor
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.size(44.dp)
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
                                        scheduleSyncUpdatedMsg
                                    } else {
                                        scheduleSyncUpToDateMsg
                                    }
                                    snackbarHostState.showSnackbar(msg)
                                }
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.action_sync_schedule),
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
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
                var isMapExpanded by rememberSaveable { mutableStateOf(false) }
                val animatedHeightFraction by animateFloatAsState(
                    targetValue = if (isMapExpanded) {
                        TransitConfig.MAP_EXPANDED_HEIGHT_FRACTION
                    } else {
                        TransitConfig.MAP_COLLAPSED_HEIGHT_FRACTION
                    },
                    animationSpec = RouteSyncMotion.layoutTween(),
                    label = "map_height_animation"
                )

                Column(modifier = Modifier.fillMaxSize()) {
                    // --- 1. Single-Screen Expandable OSMdroid Map ---
                    val isMapFullscreenSettled = isMapExpanded && animatedHeightFraction >= 0.995f
                    ExpandableTransitMap(
                        stops = uiState.stops,
                        routePaths = uiState.routePaths,
                        selectedStopId = uiState.selectedBoardingStopId,
                        selectedFromStop = uiState.selectedFromStop,
                        selectedToStop = uiState.selectedToStop,
                        isExpanded = isMapExpanded,
                        onToggleExpand = { isMapExpanded = !isMapExpanded },
                        onStopClick = { stop -> viewModel.openStopTimetable(stop) },
                        trackedBus = uiState.trackedBus,
                        onStopTracking = { viewModel.stopTracking() },
                        modifier = if (isMapFullscreenSettled) {
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .height(totalHeight * animatedHeightFraction)
                        }
                    )

                    // --- 2. Pinned Route Controls ---
                    AnimatedVisibility(
                        visible = !isMapExpanded,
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
                                    savedFavourites = uiState.savedFavourites,
                                    selectedRouteId = uiState.selectedRouteId,
                                    selectedDirection = uiState.selectedDirection,
                                    selectedFromStop = uiState.selectedFromStop,
                                    selectedToStop = uiState.selectedToStop,
                                    isFavourite = uiState.isFavourite,
                                    onOpenFromSelector = { activeStopSelectorMode = StopSelectorMode.FROM },
                                    onOpenToSelector = {
                                        if (uiState.selectedFromStop != null) {
                                            viewModel.setDraftFromStop(uiState.selectedFromStop?.stopId)
                                        }
                                        activeStopSelectorMode = StopSelectorMode.TO
                                    },
                                    onSelectFavourite = { routeId, direction ->
                                        viewModel.selectFavourite(routeId, direction)
                                    },
                                    onSwapDirection = { viewModel.swapDirection() },
                                    onToggleFavourite = { viewModel.toggleFavourite() }
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = colors.hairlineBorder
                                )
                            }
                        }
                    }

                    // --- 3. Scrollable Stop Chips, Alerts & Bus Trips List (hidden when fullscreen) ---
                    if (!isMapFullscreenSettled) {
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
                            contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                        item(key = "stop_chips_bar") {
                            StopChipsBar(
                                stops = uiState.stops,
                                selectedStopId = uiState.selectedBoardingStopId,
                                onStopTimetableClick = { stop -> viewModel.openStopTimetable(stop) }
                            )
                        }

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
                        item(key = "driver_alert_banner") {
                            AnimatedVisibility(
                                visible = routeAlerts.isNotEmpty(),
                                enter = fadeIn(RouteSyncMotion.transitionTween()) +
                                    expandVertically(RouteSyncMotion.layoutTween()),
                                exit = fadeOut(RouteSyncMotion.feedbackTween()) +
                                    shrinkVertically(RouteSyncMotion.transitionTween())
                            ) {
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
                                key = { it.tripId },
                                contentType = { "trip_card" }
                            ) { trip ->
                                BusTripCard(
                                    trip = trip,
                                    isTracked = uiState.trackedTripId == trip.tripId,
                                    onTrackClick = {
                                        viewModel.toggleTrackedBus(trip.tripId)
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

                    // --- Docked Tracked Bus Card at bottom of screen when map is fullscreen ---
                    AnimatedVisibility(
                        visible = isMapExpanded && uiState.trackedBus != null,
                        enter = slideInVertically(
                            animationSpec = RouteSyncMotion.layoutTween(),
                            initialOffsetY = { it }
                        ) + fadeIn(RouteSyncMotion.transitionTween()),
                        exit = slideOutVertically(
                            animationSpec = RouteSyncMotion.transitionTween(),
                            targetOffsetY = { it }
                        ) + fadeOut(RouteSyncMotion.feedbackTween())
                    ) {
                        uiState.trackedBus?.let { bus ->
                            Surface(
                                color = colors.canvasBackground,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = colors.hairlineBorder
                                    )
                                    TrackedBusCard(
                                        bus = bus,
                                        onStopTracking = { viewModel.stopTracking() },
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- 5. Separate From / To Stop Selector Bottom Sheet ---
    activeStopSelectorMode?.let { mode ->
        val stopsForMode = when (mode) {
            StopSelectorMode.FROM -> uiState.allStops
            StopSelectorMode.TO -> if (uiState.selectedFromStop != null) {
                uiState.reachableToStops.filter { it.stopId != uiState.selectedFromStop?.stopId }
            } else {
                uiState.allStops
            }
        }
        val selectedIdForMode = when (mode) {
            StopSelectorMode.FROM -> uiState.selectedFromStop?.stopId
            StopSelectorMode.TO -> uiState.selectedToStop?.stopId
        }
        StopSelectorBottomSheet(
            mode = mode,
            stops = stopsForMode,
            selectedStopId = selectedIdForMode,
            hasActiveFilter = uiState.selectedFromStop != null || uiState.selectedToStop != null,
            onSelectStop = { stop ->
                when (mode) {
                    StopSelectorMode.FROM -> viewModel.selectFromStop(stop)
                    StopSelectorMode.TO -> viewModel.selectToStop(stop)
                }
            },
            onResetFilter = { viewModel.clearFromToStops() },
            onDismissRequest = { activeStopSelectorMode = null }
        )
    }

    // --- 6. Tap-a-Stop Bus Stand Timetable Bottom Sheet ---
    uiState.timetableStop?.let { stop ->
        StopTimetableBottomSheet(
            stop = stop,
            timetableItems = uiState.timetableRows,
            snackbarHostState = snackbarHostState,
            onDismissRequest = { viewModel.closeStopTimetable() },
            onTrackTrip = { item ->
                viewModel.trackTripFromTimetable(item)
            },
            onToggleReminder = { item ->
                runWithNotificationPermission {
                    viewModel.toggleStopReminder(item)
                }
            }
        )
    }
}
