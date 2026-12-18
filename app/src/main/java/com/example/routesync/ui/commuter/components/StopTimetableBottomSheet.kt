package com.example.routesync.ui.commuter.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.routesync.R
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.domain.model.StopTimetableItem
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TABULAR_NUMBERS
import com.example.routesync.ui.theme.TabularMonoCodeStyle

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
    val colors = RouteSyncTheme.colors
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
        containerColor = colors.surfaceCard,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // --- Sheet Header ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stop.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkPrimary
                        )
                        if (stop.landmark.isNotBlank()) {
                            Text(
                                text = stop.landmark,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = colors.inkMuted
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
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
                        fontSize = 14.sp,
                        color = colors.inkSecondary,
                        fontWeight = FontWeight.Medium
                    )
                    if (departedItems.isNotEmpty()) {
                        TextButton(
                            onClick = { showDeparted = !showDeparted },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(
                                text = if (showDeparted) {
                                    "Hide departed (${departedItems.size})"
                                } else {
                                    "Show departed (${departedItems.size})"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFeatureSettings = TABULAR_NUMBERS
                                ),
                                color = colors.activeSurfaceInk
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
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (departedItems.isNotEmpty()) {
                                    "All remaining buses for this filter have departed today"
                                } else {
                                    stringResource(R.string.timetable_empty)
                                },
                                fontSize = 14.sp,
                                color = colors.inkSecondary
                            )
                            if (departedItems.isNotEmpty() && !showDeparted) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { showDeparted = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primaryActionContainer,
                                        contentColor = colors.primaryActionInk
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Text(
                                        text = "Show departed (${departedItems.size})",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFeatureSettings = TABULAR_NUMBERS
                                        )
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(displayedItems, key = { it.tripId }) { item ->
                            val isDeparted = item.status == BusStatus.DEPARTED
                            val statusDotColor = when (item.status) {
                                BusStatus.EN_ROUTE -> colors.statusLive
                                BusStatus.NEXT_WINDOW -> colors.statusOrigin
                                BusStatus.UPCOMING -> colors.transitAccent
                                BusStatus.DELAYED -> colors.statusAlert
                                BusStatus.DEPARTED -> colors.inkMuted
                            }
                            val badgeBg = if (item.status == BusStatus.DELAYED) {
                                colors.statusAlertContainer
                            } else {
                                colors.surfaceSubtle
                            }
                            val badgeFg = when {
                                item.status == BusStatus.DELAYED -> colors.statusAlert
                                isDeparted -> colors.inkSecondary
                                else -> colors.inkPrimary
                            }
                            val bellBg by animateColorAsState(
                                targetValue = if (item.isReminded) colors.activeSurface else colors.surfaceSubtle,
                                animationSpec = RouteSyncMotion.feedbackTween(),
                                label = "sheet_bell_bg"
                            )
                            val bellFg by animateColorAsState(
                                targetValue = if (item.isReminded) colors.activeSurfaceInk else colors.inkSecondary,
                                animationSpec = RouteSyncMotion.feedbackTween(),
                                label = "sheet_bell_fg"
                            )

                            Surface(
                                onClick = { onTrackTrip(item) },
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.canvasBackground,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                                color = colors.surfaceSubtle,
                                                contentColor = colors.inkSecondary,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = item.routeCode,
                                                    style = TabularMonoCodeStyle,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = item.busDisplayName,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isDeparted) colors.inkSecondary else colors.inkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Surface(
                                            color = badgeBg,
                                            contentColor = badgeFg,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .background(statusDotColor, CircleShape)
                                                )
                                                Text(
                                                    text = item.countdownText,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        fontFeatureSettings = TABULAR_NUMBERS
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    val routeMetaText = buildAnnotatedString {
                                        append(item.routeEndpointLabel)
                                        append(" • ")
                                        withStyle(
                                            SpanStyle(
                                                fontFamily = FontFamily.Monospace,
                                                fontFeatureSettings = TABULAR_NUMBERS
                                            )
                                        ) {
                                            append(item.busNumber)
                                        }
                                    }
                                    Text(
                                        text = routeMetaText,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Normal,
                                            fontFeatureSettings = TABULAR_NUMBERS
                                        ),
                                        color = colors.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = item.standArrivalLabel.ifBlank { item.formattedArrivalTime },
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFeatureSettings = TABULAR_NUMBERS
                                                ),
                                                color = if (isDeparted) {
                                                    colors.inkMuted
                                                } else {
                                                    colors.inkPrimary
                                                },
                                                maxLines = 2
                                            )
                                            if (item.livePositionText.isNotBlank()) {
                                                Text(
                                                    text = item.livePositionText,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontSize = 12.sp,
                                                        fontFeatureSettings = TABULAR_NUMBERS
                                                    ),
                                                    color = if (item.status == BusStatus.EN_ROUTE) {
                                                        colors.statusLive
                                                    } else {
                                                        colors.inkSecondary
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (!isDeparted) {
                                                Surface(
                                                    onClick = { onToggleReminder(item) },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = bellBg,
                                                    border = if (item.isReminded && colors.isDark) {
                                                        BorderStroke(1.dp, colors.hairlineHighlight)
                                                    } else {
                                                        null
                                                    },
                                                    modifier = Modifier.size(44.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = if (item.isReminded) {
                                                                Icons.Rounded.NotificationsActive
                                                            } else {
                                                                Icons.Rounded.NotificationsNone
                                                            },
                                                            contentDescription = stringResource(R.string.action_remind),
                                                            tint = bellFg,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Surface(
                                                onClick = { onTrackTrip(item) },
                                                shape = RoundedCornerShape(8.dp),
                                                color = colors.surfaceSubtle,
                                                modifier = Modifier.height(44.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Navigation,
                                                        contentDescription = stringResource(R.string.action_track),
                                                        tint = colors.inkSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.action_track),
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = colors.inkPrimary,
                                                        maxLines = 1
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

                Spacer(modifier = Modifier.height(20.dp))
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
    val colors = RouteSyncTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.primaryActionContainer else colors.surfaceSubtle,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "dest_chip_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.primaryActionInk else colors.inkPrimary,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "dest_chip_fg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
