package com.example.routesync.ui.commuter.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.routesync.R
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.domain.model.StopTimetableItem
import com.example.routesync.ui.theme.StatusDeparted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StopTimetableBottomSheet(
    stop: StopPoint,
    timetableItems: List<StopTimetableItem>,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var directionFilter by rememberSaveable { mutableStateOf<String?>(null) }

    val filteredItems = remember(timetableItems, directionFilter) {
        if (directionFilter == null) {
            timetableItems
        } else {
            timetableItems.filter { it.direction == directionFilter }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // --- Stop Header ---
            StopHeader(
                stop = stop,
                subtitle = stringResource(R.string.timetable_bottom_sheet_title),
                onClose = onDismissRequest
            )

            // --- Direction Filter Chips ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = directionFilter == null,
                    onClick = { directionFilter = null },
                    label = { Text(stringResource(R.string.timetable_filter_all)) }
                )
                FilterChip(
                    selected = directionFilter == TripEntity.DIRECTION_TO_CAMPUS,
                    onClick = {
                        directionFilter = if (directionFilter == TripEntity.DIRECTION_TO_CAMPUS) {
                            null
                        } else {
                            TripEntity.DIRECTION_TO_CAMPUS
                        }
                    },
                    label = { Text(stringResource(R.string.direction_to_campus)) }
                )
                FilterChip(
                    selected = directionFilter == TripEntity.DIRECTION_FROM_CAMPUS,
                    onClick = {
                        directionFilter = if (directionFilter == TripEntity.DIRECTION_FROM_CAMPUS) {
                            null
                        } else {
                            TripEntity.DIRECTION_FROM_CAMPUS
                        }
                    },
                    label = { Text(stringResource(R.string.direction_from_campus)) }
                )
            }

            // --- Chronological Timetable List ---
            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.timetable_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredItems, key = { it.tripId }) { item ->
                        val isNextWindow = item.status == BusStatus.NEXT_WINDOW
                        val isDeparted = item.status == BusStatus.DEPARTED

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isNextWindow) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isNextWindow) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RouteBadge(
                                            routeCode = item.routeCode,
                                            isHighlighted = !isDeparted
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = item.busDisplayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(5.dp))

                                    Text(
                                        text = if (item.direction == TripEntity.DIRECTION_TO_CAMPUS) {
                                            stringResource(R.string.direction_to_campus)
                                        } else {
                                            stringResource(R.string.direction_from_campus)
                                        } + " • ${item.busNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = item.formattedArrivalTime,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isDeparted) StatusDeparted else MaterialTheme.colorScheme.primary
                                    )

                                    BusStatusPill(
                                        status = item.status,
                                        label = item.countdownText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
