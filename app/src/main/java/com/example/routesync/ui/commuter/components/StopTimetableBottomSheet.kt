package com.example.routesync.ui.commuter.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.routesync.R
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.domain.model.StopTimetableItem
import com.example.routesync.ui.theme.StatusDelayed
import com.example.routesync.ui.theme.StatusDeparted
import com.example.routesync.ui.theme.StatusNextWindow
import com.example.routesync.ui.theme.StatusUpcoming
import com.example.routesync.ui.theme.TransitAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StopTimetableBottomSheet(
    stop: StopPoint,
    timetableItems: List<StopTimetableItem>,
    snackbarHostState: SnackbarHostState? = null,
    onDismissRequest: () -> Unit,
    onTrackTrip: (StopTimetableItem) -> Unit = {},
    onToggleReminder: (StopTimetableItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedDestStopId by remember(stop.stopId) { mutableStateOf<String?>(null) }
    var showDeparted by remember(stop.stopId) { mutableStateOf(false) }

    // Reachable downstream stops (stopOrder > tapped stop), terminal destinations prioritized first
    val reachableDestinations = remember(timetableItems) {
        val terminalIds = timetableItems
            .mapNotNull { it.downstreamStops.lastOrNull()?.stopId }
            .toSet()
        val uniqueStops = linkedMapOf<String, StopPoint>()
        timetableItems.forEach { item ->
            item.downstreamStops.forEach { ds ->
                uniqueStops.putIfAbsent(ds.stopId, ds)
            }
        }
        val terminals = uniqueStops.values.filter { it.stopId in terminalIds }
        val intermediates = uniqueStops.values.filterNot { it.stopId in terminalIds }
        terminals + intermediates
    }

    val filteredItems = remember(timetableItems, selectedDestStopId) {
        val destId = selectedDestStopId
        if (destId == null) {
            timetableItems
        } else {
            timetableItems.filter { item ->
                item.downstreamStops.any { it.stopId == destId }
            }
        }
    }

    val activeItems = remember(filteredItems) {
        filteredItems.filter { it.status != BusStatus.DEPARTED }
    }
    val departedItems = remember(filteredItems) {
        filteredItems.filter { it.status == BusStatus.DEPARTED }
    }
    val displayedItems = remember(activeItems, departedItems, showDeparted) {
        if (showDeparted) activeItems + departedItems else activeItems
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // --- Sheet Header ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Column {
                        Text(
                            text = stop.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (stop.landmark.isNotBlank()) {
                            Text(
                                text = stop.landmark,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                IconButton(onClick = onDismissRequest) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close"
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.timetable_bottom_sheet_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                if (departedItems.isNotEmpty()) {
                    TextButton(
                        onClick = { showDeparted = !showDeparted },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(
                            text = if (showDeparted) {
                                "Hide departed (${departedItems.size})"
                            } else {
                                "Show departed (${departedItems.size})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // --- Reachable Destination Filter Chips ---
            if (reachableDestinations.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DestinationFilterChip(
                        label = "All",
                        selected = selectedDestStopId == null,
                        onClick = { selectedDestStopId = null }
                    )
                    reachableDestinations.forEach { destStop ->
                        DestinationFilterChip(
                            label = "→ ${TimeFormatUtils.shortStopName(destStop.name)}",
                            selected = selectedDestStopId == destStop.stopId,
                            onClick = {
                                selectedDestStopId = if (selectedDestStopId == destStop.stopId) {
                                    null
                                } else {
                                    destStop.stopId
                                }
                            }
                        )
                    }
                }
            }

            // --- Upcoming-First Timetable List ---
            if (displayedItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (departedItems.isNotEmpty()) {
                                "All remaining buses for this filter have departed today."
                            } else {
                                stringResource(R.string.timetable_empty)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (departedItems.isNotEmpty() && !showDeparted) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(onClick = { showDeparted = true }) {
                                Text("Show departed (${departedItems.size})")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(displayedItems, key = { it.tripId }) { item ->
                        val statusColor = when (item.status) {
                            BusStatus.DEPARTED -> StatusDeparted
                            BusStatus.EN_ROUTE -> TransitAccent
                            BusStatus.NEXT_WINDOW -> StatusNextWindow
                            BusStatus.UPCOMING -> StatusUpcoming
                            BusStatus.DELAYED -> StatusDelayed
                        }
                        val isHighlighted = item.status == BusStatus.NEXT_WINDOW || item.status == BusStatus.EN_ROUTE

                        Card(
                            onClick = { onTrackTrip(item) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isHighlighted) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isHighlighted) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = item.routeCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = item.busDisplayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Surface(
                                        color = statusColor.copy(alpha = 0.15f),
                                        contentColor = statusColor,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = item.countdownText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "${item.routeEndpointLabel} • ${item.busNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.standArrivalLabel.ifBlank { item.formattedArrivalTime },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (item.status == BusStatus.DEPARTED) {
                                                StatusDeparted
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
                                        if (item.livePositionText.isNotBlank()) {
                                            Text(
                                                text = item.livePositionText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = statusColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (item.status != BusStatus.DEPARTED) {
                                            Surface(
                                                onClick = { onToggleReminder(item) },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (item.isReminded) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                                },
                                                border = if (item.isReminded) {
                                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                                } else {
                                                    null
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (item.isReminded) {
                                                        Icons.Filled.Notifications
                                                    } else {
                                                        Icons.Outlined.Notifications
                                                    },
                                                    contentDescription = stringResource(R.string.action_remind),
                                                    tint = if (item.isReminded) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier
                                                        .padding(7.dp)
                                                        .size(16.dp)
                                                )
                                            }
                                        }

                                        Surface(
                                            onClick = { onTrackTrip(item) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Navigation,
                                                    contentDescription = stringResource(R.string.action_track),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.action_track),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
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

            Spacer(modifier = Modifier.height(24.dp))
        }
        if (snackbarHostState != null) {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        }
    }
}

@Composable
private fun DestinationFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = if (selected) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
