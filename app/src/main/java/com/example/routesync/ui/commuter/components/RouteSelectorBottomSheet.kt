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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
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
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.domain.model.RouteOverview
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.ui.commuter.SavedFavouriteUi
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TabularMonoCodeStyle

/**
 * Dedicated bottom sheet for selecting a transit route with a two-column layout:
 * Left column = Route selector, Right column = Bus stops of that route.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteSelectorBottomSheet(
    routes: List<RouteOverview>,
    savedFavourites: List<SavedFavouriteUi>,
    selectedRouteId: String,
    selectedDirection: String,
    stops: List<StopPoint>,
    onSelectRoute: (String) -> Unit,
    onSelectFavourite: (String, String) -> Unit,
    onStopClick: (StopPoint) -> Unit,
    onDismissRequest: () -> Unit
) {
    val colors = RouteSyncTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeRoute = routes.firstOrNull { it.routeId == selectedRouteId }
    val isToCampus = selectedDirection == TripEntity.DIRECTION_TO_CAMPUS
    val directionLabel = if (isToCampus) {
        activeRoute?.outboundLabel.orEmpty()
    } else {
        activeRoute?.inboundLabel.orEmpty()
    }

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
                        text = "Select Route",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.inkPrimary
                    )
                    if (activeRoute != null) {
                        Text(
                            text = "${activeRoute.routeCode} • $directionLabel",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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

            // --- Optional Saved Favourites Quick-Pick Row ---
            if (savedFavourites.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    savedFavourites.forEach { fav ->
                        val isActiveFav = fav.routeId == selectedRouteId && fav.direction == selectedDirection
                        Surface(
                            onClick = {
                                onSelectFavourite(fav.routeId, fav.direction)
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isActiveFav) colors.activeSurface else colors.surfaceSubtle,
                            border = if (isActiveFav && colors.isDark) {
                                BorderStroke(1.dp, colors.hairlineHighlight)
                            } else {
                                null
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (isActiveFav) colors.activeSurfaceInk else colors.inkSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = fav.label,
                                    style = TabularMonoCodeStyle,
                                    color = if (isActiveFav) colors.activeSurfaceInk else colors.inkSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            HorizontalDivider(thickness = 1.dp, color = colors.hairlineBorder)

            // --- Two-Column Row: Route Selector | Bus Stops of That Route ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 380.dp)
            ) {
                // Left Column: Route Selector
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = "ROUTES",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = colors.inkMuted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                    LazyColumn(
                        contentPadding = PaddingValues(start = 12.dp, end = 10.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(routes, key = { it.routeId }) { route ->
                            val isSelected = route.routeId == selectedRouteId
                            val itemBg by animateColorAsState(
                                targetValue = if (isSelected) colors.primaryActionContainer else colors.surfaceSubtle,
                                animationSpec = RouteSyncMotion.feedbackTween(),
                                label = "sheet_route_bg"
                            )
                            val itemFg by animateColorAsState(
                                targetValue = if (isSelected) colors.primaryActionInk else colors.inkPrimary,
                                animationSpec = RouteSyncMotion.feedbackTween(),
                                label = "sheet_route_fg"
                            )
                            val subFg by animateColorAsState(
                                targetValue = if (isSelected) {
                                    colors.primaryActionInk.copy(alpha = 0.8f)
                                } else {
                                    colors.inkSecondary
                                },
                                animationSpec = RouteSyncMotion.feedbackTween(),
                                label = "sheet_route_sub_fg"
                            )
                            val shortOrigin = route.outboundLabel.substringBefore(" →").trim()

                            Surface(
                                onClick = { onSelectRoute(route.routeId) },
                                shape = RoundedCornerShape(10.dp),
                                color = itemBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = route.routeCode,
                                        style = TabularMonoCodeStyle.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        ),
                                        color = itemFg
                                    )
                                    Text(
                                        text = shortOrigin,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = subFg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                VerticalDivider(
                    thickness = 1.dp,
                    color = colors.hairlineBorder,
                    modifier = Modifier.fillMaxHeight()
                )

                // Right Column: Bus Stops of Selected Route
                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = "BUS STOPS (${stops.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = colors.inkMuted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                    if (stops.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No stops found",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 10.dp, end = 14.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(stops, key = { _, stop -> stop.stopId }) { index, stop ->
                                Surface(
                                    onClick = { onStopClick(stop) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.surfaceSubtle.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .background(
                                                    color = colors.surfaceSubtle,
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${index + 1}",
                                                style = TabularMonoCodeStyle.copy(fontSize = 11.sp),
                                                color = colors.inkSecondary
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stop.name,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = colors.inkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (stop.landmark.isNotBlank()) {
                                                Text(
                                                    text = stop.landmark,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                    color = colors.inkMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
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
                    text = "Done",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
