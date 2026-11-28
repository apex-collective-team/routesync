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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.domain.model.RouteOverview
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.ui.commuter.SavedFavouriteUi
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TABULAR_NUMBERS
import com.example.routesync.ui.theme.TabularMonoCodeStyle

/**
 * Merged Route Selector + Saved Favourites Shortcut + Direction Swap strip.
 */
@Composable
fun RouteControlBar(
    routes: List<RouteOverview>,
    savedFavourites: List<SavedFavouriteUi>,
    selectedRouteId: String,
    selectedDirection: String,
    isFavourite: Boolean,
    onSelectRoute: (String) -> Unit,
    onSelectFavourite: (String, String) -> Unit,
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // --- Row 1 (44.dp): Merged Saved Favourites Shortcuts + R1–R4 Route Pills ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            savedFavourites.forEach { fav ->
                val isCurrentActive = fav.routeId == selectedRouteId && fav.direction == selectedDirection
                val favBg by animateColorAsState(
                    targetValue = if (isCurrentActive) colors.activeSurface else colors.surfaceSubtle,
                    animationSpec = RouteSyncMotion.feedbackTween(),
                    label = "fav_chip_bg"
                )
                val favFg by animateColorAsState(
                    targetValue = if (isCurrentActive) colors.activeSurfaceInk else colors.inkSecondary,
                    animationSpec = RouteSyncMotion.feedbackTween(),
                    label = "fav_chip_fg"
                )
                Surface(
                    onClick = { onSelectFavourite(fav.routeId, fav.direction) },
                    shape = RoundedCornerShape(8.dp),
                    color = favBg,
                    border = if (isCurrentActive && colors.isDark) {
                        BorderStroke(1.dp, colors.hairlineHighlight)
                    } else {
                        null
                    },
                    modifier = Modifier.height(44.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Star,
                            contentDescription = null,
                            tint = favFg,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = fav.routeCode,
                            style = TabularMonoCodeStyle,
                            color = favFg
                        )
                    }
                }
            }

            routes.forEach { route ->
                val isSelected = route.routeId == selectedRouteId
                val shortOrigin = route.outboundLabel.substringBefore(" →").trim()
                val chipBg by animateColorAsState(
                    targetValue = if (isSelected) colors.primaryActionContainer else colors.surfaceSubtle,
                    animationSpec = RouteSyncMotion.feedbackTween(),
                    label = "route_chip_bg"
                )
                val chipFg by animateColorAsState(
                    targetValue = if (isSelected) colors.primaryActionInk else colors.inkPrimary,
                    animationSpec = RouteSyncMotion.feedbackTween(),
                    label = "route_chip_fg"
                )
                val routeLabel = buildAnnotatedString {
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
                    onClick = { onSelectRoute(route.routeId) },
                    shape = RoundedCornerShape(8.dp),
                    color = chipBg,
                    modifier = Modifier.height(44.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = routeLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = TABULAR_NUMBERS
                            ),
                            color = chipFg,
                            maxLines = 1
                        )
                    }
                }
            }
        }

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

        // --- Row 2 (52.dp): Merged Direction Swap Bar (12.dp outer, 4.dp pad, 8.dp inner buttons) ---
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            color = colors.surfaceCard,
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$directionPrefix: $directionRouteText",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = onSwapDirection,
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

                    Surface(
                        onClick = onToggleFavourite,
                        shape = RoundedCornerShape(8.dp),
                        color = colors.surfaceSubtle,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Toggle Favourite",
                                tint = favHeartTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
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
