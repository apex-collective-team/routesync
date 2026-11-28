package com.example.routesync.ui.commuter.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.domain.model.RouteOverview
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.ui.commuter.SavedFavouriteUi
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TABULAR_NUMBERS
import com.example.routesync.ui.theme.TabularMonoCodeStyle

enum class StopPickerMode {
    FROM,
    TO
}

/**
 * Route Selector + Split Two-Column From / To Stop Selector with Swap.
 */
@Composable
fun RouteControlBar(
    routes: List<RouteOverview>,
    savedFavourites: List<SavedFavouriteUi>,
    selectedRouteId: String,
    selectedDirection: String,
    stops: List<StopPoint>,
    selectedBoardingStopId: String?,
    selectedDestinationStopId: String?,
    isFavourite: Boolean,
    onSelectRoute: (String) -> Unit,
    onSelectFavourite: (String, String) -> Unit,
    onFromClick: () -> Unit,
    onToClick: () -> Unit,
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
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // --- Row 1 (44.dp): Saved Favourites + R1–R4 Route Pills + Favourite Toggle ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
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
                        modifier = Modifier.height(40.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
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
                        modifier = Modifier.height(40.dp)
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

            Surface(
                onClick = onToggleFavourite,
                shape = RoundedCornerShape(8.dp),
                color = colors.surfaceSubtle,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isFavourite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Toggle Favourite",
                        tint = favHeartTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // --- Row 2: Two-Column Split From & To Selector with Compact Swap ---
        val fromStop = stops.firstOrNull { it.stopId == selectedBoardingStopId } ?: stops.firstOrNull()
        val toStop = stops.firstOrNull { it.stopId == selectedDestinationStopId } ?: stops.lastOrNull()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StopSelectorColumn(
                overline = "FROM",
                stop = fromStop,
                isCustomSelected = selectedBoardingStopId != null,
                onClick = onFromClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            Surface(
                onClick = onSwapDirection,
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceSubtle,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier.size(width = 36.dp, height = 44.dp)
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

            StopSelectorColumn(
                overline = "TO",
                stop = toStop,
                isCustomSelected = selectedDestinationStopId != null,
                onClick = onToClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun StopSelectorColumn(
    overline: String,
    stop: StopPoint?,
    isCustomSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RouteSyncTheme.colors
    val primaryName = stop?.name?.let { TimeFormatUtils.shortStopName(it) } ?: "Select stop"
    val secondaryContext = stop?.let { point ->
        point.landmark.takeIf { it.isNotBlank() }
            ?: point.name.substringAfter("(", "").substringBefore(")").trim().takeIf { it.isNotBlank() }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCustomSelected) {
                colors.primaryActionContainer.copy(alpha = 0.55f)
            } else {
                colors.hairlineBorder
            }
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = overline,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = colors.inkMuted,
                maxLines = 1
            )
            Text(
                text = primaryName,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!secondaryContext.isNullOrBlank()) {
                Text(
                    text = secondaryContext,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp
                    ),
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StopPickerBottomSheet(
    mode: StopPickerMode,
    stops: List<StopPoint>,
    selectedBoardingStopId: String?,
    selectedDestinationStopId: String?,
    onSelectStop: (StopPoint) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = RouteSyncTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val effectiveFromIndex = stops.indexOfFirst { it.stopId == selectedBoardingStopId }
        .let { if (it >= 0) it else 0 }
    val activeStopId = when (mode) {
        StopPickerMode.FROM -> selectedBoardingStopId ?: stops.firstOrNull()?.stopId
        StopPickerMode.TO -> selectedDestinationStopId ?: stops.lastOrNull()?.stopId
    }
    val selectableStops = when (mode) {
        StopPickerMode.FROM -> if (stops.size > 1) stops.dropLast(1) else stops
        StopPickerMode.TO -> if (effectiveFromIndex + 1 < stops.size) {
            stops.subList(effectiveFromIndex + 1, stops.size)
        } else {
            emptyList()
        }
    }
    val hasCustomSelection = when (mode) {
        StopPickerMode.FROM -> selectedBoardingStopId != null
        StopPickerMode.TO -> selectedDestinationStopId != null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceCard,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (mode == StopPickerMode.FROM) {
                        "Select Boarding Stop"
                    } else {
                        "Select Destination"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasCustomSelection) {
                        TextButton(onClick = onResetDefault) {
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.primaryActionContainer
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = colors.inkSecondary
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(selectableStops, key = { _, stop -> stop.stopId }) { index, stop ->
                    val isSelected = stop.stopId == activeStopId
                    val secondary = stop.landmark.takeIf { it.isNotBlank() }
                        ?: stop.name.substringAfter("(", "").substringBefore(")").trim().takeIf { it.isNotBlank() }

                    Surface(
                        onClick = { onSelectStop(stop) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) colors.activeSurface else colors.surfaceSubtle,
                        border = if (isSelected) {
                            BorderStroke(1.dp, colors.primaryActionContainer.copy(alpha = 0.4f))
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = TabularMonoCodeStyle,
                                    color = if (isSelected) colors.activeSurfaceInk else colors.inkMuted
                                )
                                Column {
                                    Text(
                                        text = TimeFormatUtils.shortStopName(stop.name),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) colors.activeSurfaceInk else colors.inkPrimary
                                    )
                                    if (!secondary.isNullOrBlank()) {
                                        Text(
                                            text = secondary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isSelected) colors.activeSurfaceInk.copy(alpha = 0.8f) else colors.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = colors.activeSurfaceInk,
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
