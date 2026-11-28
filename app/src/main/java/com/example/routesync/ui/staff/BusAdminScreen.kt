package com.example.routesync.ui.staff

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.routesync.R
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TABULAR_NUMBERS

private data class TripEditorState(
    val existingTripId: String? = null,
    val selectedBusId: String = "",
    val stopTimings: List<AdminStopTiming> = emptyList()
)

private fun formatScheduleRange(firstMinutes: Int, lastMinutes: Int): String {
    val firstFormatted = TimeFormatUtils.minutesTo12Hour(firstMinutes)
    val lastFormatted = TimeFormatUtils.minutesTo12Hour(lastMinutes)
    val firstMeridiem = firstFormatted.takeLast(2)
    val lastMeridiem = lastFormatted.takeLast(2)
    return if (firstMeridiem == lastMeridiem && firstFormatted.length > 3) {
        "${firstFormatted.dropLast(3)} – $lastFormatted"
    } else {
        "$firstFormatted – $lastFormatted"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusAdminScreen(
    viewModel: StaffViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = RouteSyncTheme.colors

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
        containerColor = colors.canvasBackground,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.bus_admin_portal_title),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkPrimary
                            )
                            Text(
                                text = "Schedule v${uiState.scheduleVersion} • ${uiState.loggedInStaff?.displayName.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontFeatureSettings = TABULAR_NUMBERS
                                ),
                                color = colors.inkMuted
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                viewModel.logout()
                                onLogout()
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = stringResource(R.string.action_logout),
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(18.dp)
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
                containerColor = colors.primaryActionContainer,
                contentColor = colors.primaryActionInk,
                shape = RoundedCornerShape(8.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.bus_admin_add_trip),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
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
            // Route Selector Pills (8.dp chips, 44.dp touch targets, animated quiet chrome)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.routes, key = { it.routeId }) { route ->
                    val isSelected = route.routeId == uiState.selectedAdminRouteId
                    val shortOrigin = route.outboundLabel.substringBefore(" →").trim()
                    val chipBg by animateColorAsState(
                        targetValue = if (isSelected) colors.primaryActionContainer else colors.surfaceSubtle,
                        animationSpec = RouteSyncMotion.feedbackTween(),
                        label = "admin_route_bg"
                    )
                    val chipFg by animateColorAsState(
                        targetValue = if (isSelected) colors.primaryActionInk else colors.inkPrimary,
                        animationSpec = RouteSyncMotion.feedbackTween(),
                        label = "admin_route_fg"
                    )
                    val label = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = TABULAR_NUMBERS
                            )
                        ) {
                            append(route.routeCode)
                        }
                        append(" • $shortOrigin")
                    }
                    Surface(
                        onClick = { viewModel.selectAdminRoute(route.routeId) },
                        shape = RoundedCornerShape(8.dp),
                        color = chipBg,
                        modifier = Modifier.height(44.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = TABULAR_NUMBERS
                                ),
                                color = chipFg
                            )
                        }
                    }
                }
            }

            // Direction Bar (16.dp outer, 8.dp padding, 8.dp inner swap button)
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
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = directionLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.adminTrips.size} scheduled trips",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontFeatureSettings = TABULAR_NUMBERS
                            ),
                            color = colors.inkSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = { viewModel.swapAdminDirection() },
                        shape = RoundedCornerShape(8.dp),
                        color = colors.surfaceSubtle,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.SwapVert,
                                contentDescription = stringResource(R.string.swap_direction),
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Clean Divided Schedule List inside a single SurfaceCard (16.dp radius, uniform row heights)
            if (uiState.adminTrips.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.no_buses_found),
                        fontSize = 14.sp,
                        color = colors.inkSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 80.dp)
                ) {
                    item(key = "schedule_list_card") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.surfaceCard,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                uiState.adminTrips.forEachIndexed { index, tripRow ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = colors.hairlineBorder
                                        )
                                    }

                                    val lastArrival = tripRow.stopTimes.lastOrNull()?.arrivalMinutes
                                        ?: tripRow.departureMinutes
                                    val timeRangeText = formatScheduleRange(
                                        firstMinutes = tripRow.departureMinutes,
                                        lastMinutes = lastArrival
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 72.dp)
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = timeRangeText,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFeatureSettings = TABULAR_NUMBERS
                                                ),
                                                color = colors.inkPrimary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = "${tripRow.busDisplayName} • ${tripRow.stopTimes.size} stops",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 12.sp,
                                                    fontFeatureSettings = TABULAR_NUMBERS
                                                ),
                                                color = colors.inkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        IconButton(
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
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = "Edit Trip",
                                                tint = colors.inkSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { tripToDelete = tripRow },
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = "Delete Trip",
                                                tint = colors.inkSecondary,
                                                modifier = Modifier.size(18.dp)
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
            containerColor = colors.surfaceCard,
            titleContentColor = colors.inkPrimary,
            textContentColor = colors.inkSecondary,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = "Delete Scheduled Trip?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = "Remove ${target.busDisplayName} departing at ${
                        TimeFormatUtils.minutesTo12Hour(target.departureMinutes)
                    }? This will publish a new schedule version.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontFeatureSettings = TABULAR_NUMBERS
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteAdminTrip(target.tripId)
                        tripToDelete = null
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = colors.statusAlert,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { tripToDelete = null }) {
                    Text(text = "Cancel", color = colors.inkSecondary)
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
    val colors = RouteSyncTheme.colors
    var selectedBusId by remember(draft) { mutableStateOf(draft.selectedBusId) }
    var timings by remember(draft) { mutableStateOf(draft.stopTimings) }
    var validationError by remember(draft) { mutableStateOf<String?>(null) }
    var busDropdownExpanded by remember { mutableStateOf(false) }

    val selectedBus = buses.firstOrNull { it.busId == selectedBusId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (draft.existingTripId == null) {
                    stringResource(R.string.bus_admin_add_trip)
                } else {
                    stringResource(R.string.bus_admin_edit_trip)
                },
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.inkPrimary
            )

            // Bus Picker Dropdown
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = selectedBus?.let { "${it.displayName} (${it.busNumber})" } ?: "Select bus",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(text = "Assigned bus") },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFeatureSettings = TABULAR_NUMBERS
                    ),
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.ArrowDropDown,
                            contentDescription = null,
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.inkSecondary,
                        unfocusedBorderColor = colors.hairlineBorder,
                        focusedLabelColor = colors.inkPrimary,
                        unfocusedLabelColor = colors.inkSecondary,
                        focusedTextColor = colors.inkPrimary,
                        unfocusedTextColor = colors.inkPrimary,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { busDropdownExpanded = true }
                )
                DropdownMenu(
                    expanded = busDropdownExpanded,
                    onDismissRequest = { busDropdownExpanded = false },
                    containerColor = colors.surfaceCard
                ) {
                    buses.forEach { bus ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${bus.displayName} (${bus.busNumber})",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = TABULAR_NUMBERS
                                    ),
                                    color = colors.inkPrimary
                                )
                            },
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
                    text = "Stop-by-stop timings",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.inkPrimary
                )
                Surface(
                    onClick = {
                        val start = timings.firstOrNull()?.arrivalMinutes ?: 480
                        timings = timings.mapIndexed { idx, item ->
                            item.copy(arrivalMinutes = (start + idx * 5).coerceIn(0, 1439))
                        }
                        validationError = null
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceSubtle,
                    modifier = Modifier.height(44.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = "Auto-fill +5m",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = TABULAR_NUMBERS
                            ),
                            color = colors.inkPrimary
                        )
                    }
                }
            }

            // Stop Timing Rows (16.dp outer, 8.dp padding, 8.dp stepper chips, tnum clock)
            timings.forEachIndexed { index, stopItem ->
                Surface(
                    color = colors.canvasBackground,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}. ${stopItem.stopName}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = TABULAR_NUMBERS
                                ),
                                color = colors.inkPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = TimeFormatUtils.minutesTo12Hour(stopItem.arrivalMinutes),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = TABULAR_NUMBERS
                                ),
                                color = colors.inkPrimary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TimeAdjustChip("-5", Modifier.weight(1f)) {
                                timings = timings.toMutableList().apply {
                                    this[index] = stopItem.copy(
                                        arrivalMinutes = (stopItem.arrivalMinutes - 5).coerceIn(0, 1439)
                                    )
                                }
                                validationError = null
                            }
                            TimeAdjustChip("-1", Modifier.weight(1f)) {
                                timings = timings.toMutableList().apply {
                                    this[index] = stopItem.copy(
                                        arrivalMinutes = (stopItem.arrivalMinutes - 1).coerceIn(0, 1439)
                                    )
                                }
                                validationError = null
                            }
                            TimeAdjustChip("+1", Modifier.weight(1f)) {
                                timings = timings.toMutableList().apply {
                                    this[index] = stopItem.copy(
                                        arrivalMinutes = (stopItem.arrivalMinutes + 1).coerceIn(0, 1439)
                                    )
                                }
                                validationError = null
                            }
                            TimeAdjustChip("+5", Modifier.weight(1f)) {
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
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.statusAlertContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = err,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.statusAlert,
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryActionContainer,
                    contentColor = colors.primaryActionInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.bus_admin_save_publish),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TimeAdjustChip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = RouteSyncTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = colors.surfaceSubtle,
        modifier = modifier.height(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = TABULAR_NUMBERS
                ),
                color = colors.inkPrimary
            )
        }
    }
}
