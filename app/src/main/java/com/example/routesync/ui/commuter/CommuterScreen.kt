package com.example.routesync.ui.commuter

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.routesync.R
import com.example.routesync.core.config.AppBranding
import com.example.routesync.core.util.ShareUtils
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.ui.commuter.components.BusTripCard
import com.example.routesync.ui.commuter.components.RouteControlBar
import com.example.routesync.ui.commuter.components.StopTimetableBottomSheet
import com.example.routesync.ui.theme.StatusDeparted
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

    val trackingMessage = stringResource(R.string.tracking_toast)
    val remindMessage = stringResource(R.string.remind_toast)

    val listState = rememberLazyListState()

    // Auto-scroll to the NEXT_WINDOW bus so commuters don't have to scroll past departed morning buses
    LaunchedEffect(uiState.selectedRouteId, uiState.selectedDirection, uiState.trips) {
        val nextWindowIndex = uiState.trips.indexOfFirst { it.status == BusStatus.NEXT_WINDOW }
        if (nextWindowIndex > 0) {
            listState.animateScrollToItem(nextWindowIndex)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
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
                        onClick = onStaffPortalClick
                    ) {
                        Icon(
                            imageVector = Icons.Default.SupervisorAccount,
                            contentDescription = stringResource(R.string.staff_portal),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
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
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // --- 1. Reserved Top Slot for OSMdroid Map (Phase 06) ---
                item(key = "map_slot") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Map,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.map_placeholder_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.map_placeholder_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // --- 2. Route Control Bar (Chips, Direction Swap ⇅, Stop Chips) ---
                item(key = "route_control_bar") {
                    RouteControlBar(
                        routes = uiState.routes,
                        selectedRouteId = uiState.selectedRouteId,
                        selectedDirection = uiState.selectedDirection,
                        stops = uiState.stops,
                        selectedStopId = uiState.selectedStopId,
                        isFavourite = uiState.isFavourite,
                        onSelectRoute = { routeId -> viewModel.selectRoute(routeId) },
                        onSwapDirection = { viewModel.swapDirection() },
                        onToggleFavourite = { viewModel.toggleFavourite() },
                        onStopTimetableClick = { stop -> viewModel.openStopTimetable(stop) }
                    )
                }

                // --- 3. Next Bus Summary Banner ---
                item(key = "summary_banner") {
                    val summary = uiState.nextBusSummary
                    if (summary.isNextBusTomorrow) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                                Text(
                                    text = stringResource(
                                        R.string.all_departed_banner,
                                        summary.tomorrowFirstTripTimeFormatted ?: "06:00 AM"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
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
                                viewModel.toggleTrackedBus(trip.tripId)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(trackingMessage)
                                }
                            },
                            onRemindClick = {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(remindMessage)
                                }
                            },
                            onShareClick = {
                                ShareUtils.shareBusArrival(
                                    context = context,
                                    busDisplayName = trip.busDisplayName,
                                    routeCode = trip.routeCode,
                                    stopName = uiState.currentStopName,
                                    arrivalWindow = trip.windowFormatted
                                )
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

    // --- 5. Tap-a-Stop Bus Stand Timetable Bottom Sheet ---
    uiState.timetableStop?.let { stop ->
        StopTimetableBottomSheet(
            stop = stop,
            timetableItems = uiState.timetableRows,
            onDismissRequest = { viewModel.closeStopTimetable() }
        )
    }
}
