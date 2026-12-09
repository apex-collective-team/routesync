package com.example.routesync.ui.commuter.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.routesync.R
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.domain.model.RouteOverview
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme

/**
 * Two-column From / To location selector with center swap icon and favourite toggle.
 * Clicking either From or To opens the route selector bottom sheet.
 */
@Composable
fun RouteControlBar(
    routes: List<RouteOverview>,
    selectedRouteId: String,
    selectedDirection: String,
    selectedFromStop: StopPoint?,
    selectedToStop: StopPoint?,
    isFavourite: Boolean,
    onOpenRouteSelector: () -> Unit,
    onSwapDirection: () -> Unit,
    onToggleFavourite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RouteSyncTheme.colors

    val favHeartTint by animateColorAsState(
        targetValue = if (isFavourite) colors.statusAlert else colors.inkSecondary,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "fav_heart_tint"
    )

    val activeRoute = routes.firstOrNull { it.routeId == selectedRouteId }
    val isToCampus = selectedDirection == TripEntity.DIRECTION_TO_CAMPUS
    val directionPrefix = stringResource(
        if (isToCampus) R.string.direction_to_campus else R.string.direction_from_campus
    )
    val directionRouteText = if (isToCampus) {
        activeRoute?.outboundLabel ?: directionPrefix
    } else {
        activeRoute?.inboundLabel ?: directionPrefix
    }

    val routeParts = directionRouteText.split("→")
    val defaultFromLocation = routeParts.getOrNull(0)?.trim()?.ifBlank { directionPrefix } ?: directionPrefix
    val defaultToLocation = routeParts.getOrNull(1)?.trim()?.ifBlank { directionPrefix } ?: directionPrefix

    val isStopPairActive = selectedFromStop != null && selectedToStop != null
    val fromLocation = if (isStopPairActive) {
        TimeFormatUtils.shortStopName(selectedFromStop!!.name)
    } else {
        defaultFromLocation
    }
    val toLocation = if (isStopPairActive) {
        TimeFormatUtils.shortStopName(selectedToStop!!.name)
    } else {
        defaultToLocation
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // --- Two-Column From | Swap | To Selector Card ---
        Surface(
            modifier = Modifier.weight(1f),
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.hairlineBorder),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Column: FROM
                Surface(
                    onClick = onOpenRouteSelector,
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceCard,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (!isStopPairActive && activeRoute != null) "FROM • ${activeRoute.routeCode}" else "FROM",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.4.sp
                            ),
                            color = colors.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = fromLocation,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Center: Swap Icon
                Surface(
                    onClick = onSwapDirection,
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceSubtle,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = stringResource(R.string.swap_direction),
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Right Column: TO
                Surface(
                    onClick = onOpenRouteSelector,
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceCard,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "TO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.4.sp
                            ),
                            color = colors.inkMuted,
                            maxLines = 1
                        )
                        Text(
                            text = toLocation,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkPrimary,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Favourite Toggle
        Surface(
            onClick = onToggleFavourite,
            shape = RoundedCornerShape(12.dp),
            color = colors.surfaceCard,
            border = BorderStroke(1.dp, colors.hairlineBorder),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isFavourite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Toggle Favourite",
                    tint = favHeartTint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

/**
 * Scrollable horizontal stop chips for opening the Tap-a-Stop Bus Stand Timetable.
 */
@Composable
fun StopChipsBar(
    stops: List<StopPoint>,
    selectedStopId: String?,
    onStopTimetableClick: (StopPoint) -> Unit,
    modifier: Modifier = Modifier
) {
    if (stops.isEmpty()) return
    val colors = RouteSyncTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Stops:",
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            color = colors.inkMuted
        )
        stops.forEach { stop ->
            val isSelectedStop = stop.stopId == selectedStopId
            val stopChipBg by animateColorAsState(
                targetValue = if (isSelectedStop) colors.activeSurface else colors.surfaceSubtle,
                animationSpec = RouteSyncMotion.feedbackTween(),
                label = "stop_chip_bg"
            )
            val stopChipFg by animateColorAsState(
                targetValue = if (isSelectedStop) colors.activeSurfaceInk else colors.inkPrimary,
                animationSpec = RouteSyncMotion.feedbackTween(),
                label = "stop_chip_fg"
            )
            Surface(
                onClick = { onStopTimetableClick(stop) },
                shape = RoundedCornerShape(8.dp),
                color = stopChipBg,
                border = if (isSelectedStop && colors.isDark) {
                    BorderStroke(1.dp, colors.hairlineHighlight)
                } else {
                    null
                }
            ) {
                Text(
                    text = stop.name,
                    fontSize = 12.sp,
                    fontWeight = if (isSelectedStop) FontWeight.Medium else FontWeight.Normal,
                    color = stopChipFg,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
