package com.example.routesync.ui.commuter.components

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
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.routesync.R
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.domain.model.RouteOverview
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.ui.commuter.SavedFavouriteUi
import com.example.routesync.ui.theme.RouteSyncTheme

/**
 * Merged Route Selector + Saved Favourites Shortcut + Direction Swap strip (<= 96.dp total height).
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
                Surface(
                    onClick = { onSelectFavourite(fav.routeId, fav.direction) },
                    shape = RoundedCornerShape(6.dp),
                    color = if (isCurrentActive) colors.transitAccentContainer else colors.surfaceSubtle,
                    modifier = Modifier.height(44.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = colors.transitAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = fav.routeCode,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isCurrentActive) colors.transitAccent else colors.inkSecondary
                        )
                    }
                }
            }

            routes.forEach { route ->
                val isSelected = route.routeId == selectedRouteId
                val shortOrigin = route.outboundLabel.substringBefore(" →").trim()
                Surface(
                    onClick = { onSelectRoute(route.routeId) },
                    shape = RoundedCornerShape(6.dp),
                    color = if (isSelected) colors.transitAccent else colors.surfaceSubtle,
                    modifier = Modifier.height(44.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${route.routeCode} • $shortOrigin",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else colors.inkPrimary,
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

        // --- Row 2 (44.dp): Merged Direction Swap Bar ---
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 16.dp),
            color = colors.surfaceCard,
            shape = RoundedCornerShape(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp),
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
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onSwapDirection,
                        shape = RoundedCornerShape(8.dp),
                        color = colors.surfaceSubtle,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = stringResource(R.string.swap_direction),
                                tint = colors.transitAccent,
                                modifier = Modifier.size(20.dp)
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
                                tint = if (isFavourite) colors.statusAlert else colors.inkSecondary,
                                modifier = Modifier.size(20.dp)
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
            Surface(
                onClick = { onStopTimetableClick(stop) },
                shape = RoundedCornerShape(6.dp),
                color = if (isSelectedStop) colors.transitAccentContainer else colors.surfaceSubtle
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = if (isSelectedStop) colors.transitAccent else colors.inkSecondary
                    )
                    Text(
                        text = stop.name,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = if (isSelectedStop) colors.transitAccent else colors.inkPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
