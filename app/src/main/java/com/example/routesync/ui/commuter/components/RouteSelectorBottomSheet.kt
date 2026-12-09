package com.example.routesync.ui.commuter.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.domain.model.RouteOverview
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TabularMonoCodeStyle

/**
 * Bottom sheet for choosing From and To bus stops in a two-column layout:
 * Left column = Available From stops, Right column = Reachable To stops.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteSelectorBottomSheet(
    routes: List<RouteOverview>,
    selectedRouteId: String,
    allStops: List<StopPoint>,
    draftFromStopId: String?,
    reachableToStops: List<StopPoint>,
    selectedFromStop: StopPoint?,
    selectedToStop: StopPoint?,
    onSelectDraftFromStop: (String) -> Unit,
    onConfirmStopPair: (StopPoint, StopPoint) -> Unit,
    onSelectRoute: (String) -> Unit,
    onClearStopPair: () -> Unit,
    onDismissRequest: () -> Unit
) {
    val colors = RouteSyncTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val effectiveFromStopId = draftFromStopId ?: selectedFromStop?.stopId ?: allStops.firstOrNull()?.stopId
    val effectiveFromStop = allStops.firstOrNull { it.stopId == effectiveFromStopId }
    val filteredToStops = reachableToStops.filter { it.stopId != effectiveFromStopId }
    val isStopPairActive = selectedFromStop != null && selectedToStop != null

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
        contentColor = colors.inkPrimary,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            // --- Header ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Select From & To Stops",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.inkPrimary
                    )
                    val subtitle = if (effectiveFromStop != null) {
                        "From ${TimeFormatUtils.shortStopName(effectiveFromStop.name)} • Choose destination"
                    } else {
                        "Pick a boarding stop and destination stop"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isStopPairActive) {
                    TextButton(onClick = {
                        onClearStopPair()
                        onDismissRequest()
                    }) {
                        Text(
                            text = "Reset",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.transitAccent
                        )
                    }
                }
                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.inkSecondary
                    )
                }
            }

            // --- Optional Route Quick-Filter Strip ---
            if (routes.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    routes.forEach { route ->
                        val isRouteActive = !isStopPairActive && route.routeId == selectedRouteId
                        val shortOrigin = route.outboundLabel.substringBefore(" →").trim()
                        Surface(
                            onClick = {
                                onSelectRoute(route.routeId)
                                onDismissRequest()
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isRouteActive) colors.primaryActionContainer else colors.surfaceSubtle,
                            border = if (isRouteActive && colors.isDark) {
                                BorderStroke(1.dp, colors.hairlineHighlight)
                            } else {
                                null
                            }
                        ) {
                            Text(
                                text = "${route.routeCode} • $shortOrigin",
                                style = TabularMonoCodeStyle.copy(fontSize = 12.sp),
                                color = if (isRouteActive) colors.primaryActionInk else colors.inkSecondary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            HorizontalDivider(thickness = 1.dp, color = colors.hairlineBorder)

            // --- Two-Column Row: Available FROM Stops | Reachable TO Stops ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 380.dp)
            ) {
                // Left Column: FROM Stops
                Column(
                    modifier = Modifier
                        .weight(0.5f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = "FROM STOP",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = colors.inkMuted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                    LazyColumn(
                        contentPadding = PaddingValues(start = 12.dp, end = 8.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(allStops, key = { it.stopId }) { stop ->
                            val isSelected = stop.stopId == effectiveFromStopId
                            val itemBg by animateColorAsState(
                                targetValue = if (isSelected) colors.primaryActionContainer else colors.surfaceSubtle,
                                animationSpec = RouteSyncMotion.feedbackTween(),
                                label = "sheet_from_stop_bg"
                            )
                            val itemFg by animateColorAsState(
                                targetValue = if (isSelected) colors.primaryActionInk else colors.inkPrimary,
                                animationSpec = RouteSyncMotion.feedbackTween(),
                                label = "sheet_from_stop_fg"
                            )

                            Surface(
                                onClick = { onSelectDraftFromStop(stop.stopId) },
                                shape = RoundedCornerShape(10.dp),
                                color = itemBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = TimeFormatUtils.shortStopName(stop.name),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = itemFg,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                VerticalDivider(
                    thickness = 1.dp,
                    color = colors.hairlineBorder,
                    modifier = Modifier.fillMaxHeight()
                )

                // Right Column: TO Stops (Reachable from selected FROM stop)
                Column(
                    modifier = Modifier
                        .weight(0.5f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = "TO STOP (${filteredToStops.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = colors.inkMuted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                    if (filteredToStops.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No downstream stops",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 8.dp, end = 12.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredToStops, key = { it.stopId }) { toStop ->
                                val isCurrentTo = selectedToStop?.stopId == toStop.stopId &&
                                    selectedFromStop?.stopId == effectiveFromStopId
                                Surface(
                                    onClick = {
                                        if (effectiveFromStop != null) {
                                            onConfirmStopPair(effectiveFromStop, toStop)
                                            onDismissRequest()
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isCurrentTo) colors.activeSurface else colors.surfaceSubtle.copy(alpha = 0.65f),
                                    border = if (isCurrentTo && colors.isDark) {
                                        BorderStroke(1.dp, colors.hairlineHighlight)
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = TimeFormatUtils.shortStopName(toStop.name),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.sp,
                                            fontWeight = if (isCurrentTo) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (isCurrentTo) colors.activeSurfaceInk else colors.inkPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = colors.hairlineBorder)

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onDismissRequest,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryActionContainer,
                    contentColor = colors.primaryActionInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(44.dp)
            ) {
                Text(
                    text = "Close",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
