package com.example.routesync.ui.commuter.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.routesync.R
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.ui.commuter.SavedFavouriteUi
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TabularMonoCodeStyle
import com.example.routesync.ui.theme.pressScale

/**
 * Two-column From / To location selector with center swap icon and favourite toggle.
 * Clicking From opens the From Stop selector; clicking To opens the To Stop selector.
 * Holding down the favourite heart icon opens a menu of saved favourite routes.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RouteControlBar(
    savedFavourites: List<SavedFavouriteUi>,
    selectedRouteId: String,
    selectedDirection: String,
    selectedFromStop: StopPoint?,
    selectedToStop: StopPoint?,
    isFavourite: Boolean,
    onOpenFromSelector: () -> Unit,
    onOpenToSelector: () -> Unit,
    onSelectFavourite: (String, String) -> Unit,
    onSwapDirection: () -> Unit,
    onToggleFavourite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RouteSyncTheme.colors
    val haptic = LocalHapticFeedback.current
    var showFavMenu by remember { mutableStateOf(false) }
    var favouriteTapCount by remember { mutableStateOf(0) }
    val favouriteInteractionSource = remember { MutableInteractionSource() }
    val favouritePressed by favouriteInteractionSource.collectIsPressedAsState()
    val favouritePop = remember { Animatable(1f) }

    LaunchedEffect(favouriteTapCount) {
        if (favouriteTapCount == 0) return@LaunchedEffect
        favouritePop.snapTo(0.72f)
        favouritePop.animateTo(1.18f, tween(durationMillis = 90))
        favouritePop.animateTo(1f, tween(durationMillis = 120))
    }

    val favHeartTint by animateColorAsState(
        targetValue = if (isFavourite) colors.statusAlert else colors.inkSecondary,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "fav_heart_tint"
    )
    val favouriteIconScale by animateFloatAsState(
        targetValue = if (isFavourite) 1.12f else 1f,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "fav_heart_scale"
    )
    val favouriteHoldScale by animateFloatAsState(
        targetValue = when {
            favouritePressed -> 0.82f
            showFavMenu -> 0.94f
            else -> 1f
        },
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "fav_hold_scale"
    )
    val swapRotation by animateFloatAsState(
        targetValue = if (selectedDirection == TripEntity.DIRECTION_TO_CAMPUS) 0f else 180f,
        animationSpec = RouteSyncMotion.transitionTween(),
        label = "route_direction_rotation"
    )

    val selectBusStop = stringResource(R.string.select_bus_stop)

    val fromLocation = selectedFromStop?.let { TimeFormatUtils.shortStopName(it.name) } ?: selectBusStop
    val toLocation = selectedToStop?.let { TimeFormatUtils.shortStopName(it.name) } ?: selectBusStop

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
                    onClick = onOpenFromSelector,
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceCard,
                    modifier = Modifier
                        .weight(1f)
                        .pressScale()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "FROM",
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
                    modifier = Modifier
                        .size(40.dp)
                        .pressScale()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = stringResource(R.string.swap_direction),
                            tint = colors.inkSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = swapRotation }
                        )
                    }
                }

                // Right Column: TO
                Surface(
                    onClick = onOpenToSelector,
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceCard,
                    modifier = Modifier
                        .weight(1f)
                        .pressScale()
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

        // Favourite Toggle (tap to toggle, hold to open saved favourite routes menu)
        Box {
            val favShape = RoundedCornerShape(12.dp)
            Surface(
                shape = favShape,
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier
                    .size(48.dp)
                    .clip(favShape)
                    .graphicsLayer {
                        scaleX = favouriteHoldScale
                        scaleY = favouriteHoldScale
                    }
                    .combinedClickable(
                        interactionSource = favouriteInteractionSource,
                        onClick = {
                            favouriteTapCount += 1
                            onToggleFavourite()
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showFavMenu = true
                        }
                    )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Crossfade(
                        targetState = isFavourite,
                        animationSpec = RouteSyncMotion.feedbackTween(),
                        label = "fav_heart_swap"
                    ) { favourite ->
                        Icon(
                            imageVector = if (favourite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Toggle Favourite (Hold for saved routes)",
                            tint = favHeartTint,
                            modifier = Modifier
                                .size(19.dp)
                                .graphicsLayer {
                                    scaleX = favouriteIconScale * favouritePop.value
                                    scaleY = favouriteIconScale * favouritePop.value
                                }
                        )
                    }
                }
            }

            DropdownMenu(
                expanded = showFavMenu,
                onDismissRequest = { showFavMenu = false },
                containerColor = colors.surfaceCard
            ) {
                Text(
                    text = "Favourite Routes",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    ),
                    color = colors.inkMuted,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
                HorizontalDivider(thickness = 1.dp, color = colors.hairlineBorder)
                if (savedFavourites.isEmpty()) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "No favourite routes yet",
                                fontSize = 13.sp,
                                color = colors.inkMuted
                            )
                        },
                        onClick = { showFavMenu = false },
                        enabled = false
                    )
                } else {
                    val hasCustomStopFilter = selectedFromStop != null && selectedToStop != null
                    savedFavourites.forEach { fav ->
                        val isCurrentActive = if (fav.routeId.startsWith("stop_pair:")) {
                            hasCustomStopFilter &&
                                fav.routeId == "stop_pair:${selectedFromStop?.stopId}->${selectedToStop?.stopId}"
                        } else {
                            !hasCustomStopFilter &&
                                fav.routeId == selectedRouteId &&
                                fav.direction == selectedDirection
                        }
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = colors.statusOrigin,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = if (isCurrentActive) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Active",
                                        tint = colors.primaryActionContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                null
                            },
                            text = {
                                Column {
                                    Text(
                                        text = fav.label,
                                        style = TabularMonoCodeStyle.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.inkPrimary
                                    )
                                    Text(
                                        text = fav.routeName,
                                        fontSize = 11.sp,
                                        color = colors.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            onClick = {
                                showFavMenu = false
                                onSelectFavourite(fav.routeId, fav.direction)
                            }
                        )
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

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "stops_label") {
            Text(
                text = "Stops:",
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = colors.inkMuted
            )
        }
        items(items = stops, key = { it.stopId }) { stop ->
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
                },
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .pressScale(pressedScale = 0.96f)
            ) {
                Text(
                    text = stop.name,
                    fontSize = 12.sp,
                    fontWeight = if (isSelectedStop) FontWeight.Medium else FontWeight.Normal,
                    color = stopChipFg,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}
