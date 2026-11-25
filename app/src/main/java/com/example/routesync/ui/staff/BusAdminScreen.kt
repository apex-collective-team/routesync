package com.example.routesync.ui.staff

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.routesync.R
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.data.local.entity.TripEntity

private data class TripEditorState(
    val existingTripId: String? = null,
    val selectedBusId: String = "",
    val stopTimings: List<AdminStopTiming> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusAdminScreen(
    viewModel: StaffViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var editorState by remember { mutableStateOf<TripEditorState?>(null) }
    var tripToDelete by remember { mutableStateOf<AdminTripRow?>(null) }

    LaunchedEffect(uiState.actionMessage) {
        uiState.actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    val selectedRoute = uiState.routes.firstOrNull { it.routeId == uiState.selectedAdminRouteId }
    val directionLabel = if (uiState.selectedAdminDirection == TripEntity.DIRECTION_TO_CAMPUS) {
        selectedRoute?.outboundLabel ?: stringResource(R.string.direction_to_campus)
    } else {
        selectedRoute?.inboundLabel ?: stringResource(R.string.direction_from_campus)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.bus_admin_portal_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Schedule v${uiState.scheduleVersion} • ${uiState.loggedInStaff?.displayName.orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.logout()
                            onLogout()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.action_logout)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    val baseStops = if (uiState.adminRouteStops.isNotEmpty()) {
                        uiState.adminRouteStops.mapIndexed { idx, stop ->
                            AdminStopTiming(
                                stopId = stop.stopId,
                                stopName = stop.name,
                                stopOrder = idx + 1,
                                arrivalMinutes = 480 + idx * 5
                            )
                        }
                    } else {
                        uiState.allStops.take(4).mapIndexed { idx, stop ->
                            AdminStopTiming(
                                stopId = stop.stopId,
                                stopName = stop.name,
                                stopOrder = idx + 1,
                                arrivalMinutes = 480 + idx * 5
                            )
                        }
                    }
                    editorState = TripEditorState(
                        existingTripId = null,
                        selectedBusId = uiState.buses.firstOrNull()?.busId.orEmpty(),
                        stopTimings = baseStops
                    )
                },
                icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
                text = { Text(text = stringResource(R.string.bus_admin_add_trip), fontWeight = FontWeight.Bold) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Route Selector Pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.routes, key = { it.routeId }) { route ->
                    val isSelected = route.routeId == uiState.selectedAdminRouteId
                    val shortOrigin = route.outboundLabel.substringBefore(" →").trim()
                    Surface(
                        onClick = { viewModel.selectAdminRoute(route.routeId) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "${route.routeCode} • $shortOrigin",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Direction Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = directionLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${uiState.adminTrips.size} scheduled trips",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        onClick = { viewModel.swapAdminDirection() },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = stringResource(R.string.swap_direction),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(18.dp)
                        )
                    }
                }
            }

            // Trips List
            if (uiState.adminTrips.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.no_buses_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.adminTrips, key = { it.tripId }) { tripRow ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.DirectionsBus,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tripRow.busDisplayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val firstTime = TimeFormatUtils.minutesTo12Hour(tripRow.departureMinutes)
                                    val lastTime = tripRow.stopTimes.lastOrNull()?.arrivalMinutes?.let {
                                        TimeFormatUtils.minutesTo12Hour(it)
                                    } ?: firstTime
                                    Text(
                                        text = "$firstTime → $lastTime • ${tripRow.stopTimes.size} stops",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        onClick = {
                                            val timings = tripRow.stopTimes.ifEmpty {
                                                uiState.adminRouteStops.mapIndexed { idx, stop ->
                                                    AdminStopTiming(
                                                        stopId = stop.stopId,
                                                        stopName = stop.name,
                                                        stopOrder = idx + 1,
                                                        arrivalMinutes = tripRow.departureMinutes + idx * 5
                                                    )
                                                }
                                            }
                                            editorState = TripEditorState(
                                                existingTripId = tripRow.tripId,
                                                selectedBusId = tripRow.busId,
                                                stopTimings = timings
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Trip",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .padding(7.dp)
                                                .size(18.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = { tripToDelete = tripRow },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete Trip",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier
                                                .padding(7.dp)
                                                .size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Trip Sheet
    editorState?.let { draft ->
        TripEditorSheet(
            draft = draft,
            buses = uiState.buses,
            isSaving = uiState.isActionInProgress,
            onDismiss = { editorState = null },
            onSave = { busId, timings ->
                viewModel.saveAdminTrip(
                    existingTripId = draft.existingTripId,
                    busId = busId,
                    stopTimings = timings,
                    onSuccess = { editorState = null }
                )
            }
        )
    }

    // Delete Confirmation Dialog
    tripToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { tripToDelete = null },
            title = { Text(text = "Delete Scheduled Trip?") },
            text = {
                Text(
                    text = "Remove ${target.busDisplayName} departing at ${
                        TimeFormatUtils.minutesTo12Hour(target.departureMinutes)
                    }? This will publish a new schedule version."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteAdminTrip(target.tripId)
                        tripToDelete = null
                    }
                ) {
                    Text(text = "Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { tripToDelete = null }) {
                    Text(text = "Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripEditorSheet(
    draft: TripEditorState,
    buses: List<com.example.routesync.data.local.entity.BusEntity>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (busId: String, timings: List<AdminStopTiming>) -> String?
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedBusId by remember(draft) { mutableStateOf(draft.selectedBusId) }
    var timings by remember(draft) { mutableStateOf(draft.stopTimings) }
    var validationError by remember(draft) { mutableStateOf<String?>(null) }
    var busDropdownExpanded by remember { mutableStateOf(false) }

    val selectedBus = buses.firstOrNull { it.busId == selectedBusId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (draft.existingTripId == null) {
                    stringResource(R.string.bus_admin_add_trip)
                } else {
                    stringResource(R.string.bus_admin_edit_trip)
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Bus Picker Dropdown
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = selectedBus?.let { "${it.displayName} (${it.busNumber})" } ?: "Select Bus",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(text = "Assigned Bus") },
                    trailingIcon = {
                        Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { busDropdownExpanded = true }
                )
                DropdownMenu(
                    expanded = busDropdownExpanded,
                    onDismissRequest = { busDropdownExpanded = false }
                ) {
                    buses.forEach { bus ->
                        DropdownMenuItem(
                            text = { Text("${bus.displayName} (${bus.busNumber})") },
                            onClick = {
                                selectedBusId = bus.busId
                                busDropdownExpanded = false
                                validationError = null
                            }
                        )
                    }
                }
            }

            // Quick Auto-Fill / Shift Helper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stop-by-Stop Timings",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = {
                        val start = timings.firstOrNull()?.arrivalMinutes ?: 480
                        timings = timings.mapIndexed { idx, item ->
                            item.copy(arrivalMinutes = (start + idx * 5).coerceIn(0, 1439))
                        }
                        validationError = null
                    }
                ) {
                    Text(text = "Auto-fill +5m")
                }
            }

            // Stop Timing Rows
            timings.forEachIndexed { index, stopItem ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${index + 1}. ${stopItem.stopName}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = TimeFormatUtils.minutesTo12Hour(stopItem.arrivalMinutes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TimeAdjustChip("-5") {
                                timings = timings.toMutableList().apply {
                                    this[index] = stopItem.copy(
                                        arrivalMinutes = (stopItem.arrivalMinutes - 5).coerceIn(0, 1439)
                                    )
                                }
                                validationError = null
                            }
                            TimeAdjustChip("-1") {
                                timings = timings.toMutableList().apply {
                                    this[index] = stopItem.copy(
                                        arrivalMinutes = (stopItem.arrivalMinutes - 1).coerceIn(0, 1439)
                                    )
                                }
                                validationError = null
                            }
                            TimeAdjustChip("+1") {
                                timings = timings.toMutableList().apply {
                                    this[index] = stopItem.copy(
                                        arrivalMinutes = (stopItem.arrivalMinutes + 1).coerceIn(0, 1439)
                                    )
                                }
                                validationError = null
                            }
                            TimeAdjustChip("+5") {
                                timings = timings.toMutableList().apply {
                                    this[index] = stopItem.copy(
                                        arrivalMinutes = (stopItem.arrivalMinutes + 5).coerceIn(0, 1439)
                                    )
                                }
                                validationError = null
                            }
                        }
                    }
                }
            }

            validationError?.let { err ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val error = onSave(selectedBusId, timings)
                    if (error != null) {
                        validationError = error
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.bus_admin_save_publish),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TimeAdjustChip(
    label: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.height(34.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}
