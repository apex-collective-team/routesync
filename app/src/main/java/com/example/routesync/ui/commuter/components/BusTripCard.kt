package com.example.routesync.ui.commuter.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.routesync.R
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.BusTripUi
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TABULAR_NUMBERS
import com.example.routesync.ui.theme.TabularMonoCodeStyle
import com.example.routesync.ui.theme.pressScale

private val LEFT_STOP_AGO_REGEX = Regex("^Left\\s+.+?\\s+(\\d+h(?:\\s+\\d+m)?|\\d+m)\\s+ago$")
private val PASSED_STOP_AGO_REGEX = Regex("^Passed\\s+.+?\\s+(\\d+h(?:\\s+\\d+m)?|\\d+m)\\s+ago$")

private fun compactEnRouteOriginText(countdownText: String): String {
    LEFT_STOP_AGO_REGEX.matchEntire(countdownText)?.let { match ->
        return "En Route • ${match.groupValues[1]} ago"
    }
    if (countdownText.startsWith("Left ") && countdownText.endsWith(" now")) {
        return "En Route • Just left"
    }
    return "En Route"
}

private fun compactStopCountdown(countdownText: String): String {
    PASSED_STOP_AGO_REGEX.matchEntire(countdownText)?.let { match ->
        return "Passed ${match.groupValues[1]} ago"
    }
    return countdownText
}

@Composable
fun BusTripCard(
    trip: BusTripUi,
    isTracked: Boolean,
    onTrackClick: (BusTripUi) -> Unit,
    onRemindClick: (BusTripUi) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RouteSyncTheme.colors
    val isDeparted = trip.status == BusStatus.DEPARTED

    val statusDotColor = when (trip.status) {
        BusStatus.EN_ROUTE -> colors.statusLive
        BusStatus.NEXT_WINDOW -> colors.statusOrigin
        BusStatus.UPCOMING -> colors.transitAccent
        BusStatus.DELAYED -> colors.statusAlert
        BusStatus.DEPARTED -> colors.inkMuted
    }

    val badgeBg = if (trip.status == BusStatus.DELAYED) {
        colors.statusAlertContainer
    } else {
        colors.surfaceSubtle
    }
    val badgeFg = when {
        trip.status == BusStatus.DELAYED -> colors.statusAlert
        isDeparted -> colors.inkSecondary
        else -> colors.inkPrimary
    }

    val pillText = when (trip.status) {
        BusStatus.EN_ROUTE -> if (trip.isTargetOrigin) {
            compactEnRouteOriginText(trip.countdownText)
        } else {
            compactStopCountdown(trip.countdownText)
        }
        BusStatus.DELAYED -> trip.statusLabel
        BusStatus.DEPARTED -> if (!trip.isTargetOrigin && trip.countdownText.startsWith("Passed ")) {
            compactStopCountdown(trip.countdownText)
        } else {
            stringResource(R.string.status_departed)
        }
        else -> compactStopCountdown(trip.countdownText)
    }

    val targetCardBorderColor = if (colors.isDark) {
        colors.hairlineHighlight
    } else {
        colors.transitAccent
    }
    val cardBorderColor by animateColorAsState(
        targetValue = if (isTracked) targetCardBorderColor else colors.hairlineBorder,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "trip_card_border"
    )
    val cardBorderWidth by animateDpAsState(
        targetValue = if (isTracked) (if (colors.isDark) 1.5.dp else 2.dp) else 1.dp,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "trip_card_border_width"
    )
    val borderStroke = BorderStroke(
        width = cardBorderWidth,
        color = cardBorderColor
    )

    val bellBg by animateColorAsState(
        targetValue = if (trip.isReminded) colors.activeSurface else colors.surfaceSubtle,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "trip_bell_bg"
    )
    val bellFg by animateColorAsState(
        targetValue = if (trip.isReminded) colors.activeSurfaceInk else colors.inkSecondary,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "trip_bell_fg"
    )
    val bellIconScale by animateFloatAsState(
        targetValue = if (trip.isReminded) 1.12f else 1f,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "trip_bell_scale"
    )

    val trackBg by animateColorAsState(
        targetValue = if (isTracked) colors.primaryActionContainer else colors.surfaceSubtle,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "trip_track_bg"
    )
    val trackTextFg by animateColorAsState(
        targetValue = if (isTracked) colors.primaryActionInk else colors.inkPrimary,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "trip_track_text_fg"
    )
    val trackIconFg by animateColorAsState(
        targetValue = if (isTracked) colors.primaryActionInk else colors.inkSecondary,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "trip_track_icon_fg"
    )
    val trackIconScale by animateFloatAsState(
        targetValue = if (isTracked) 1.1f else 1f,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "trip_track_scale"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        color = colors.surfaceCard,
        border = borderStroke,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // --- Top Row: Route Tag + Bus Name (Left) & Status Pill (Right) ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = colors.surfaceSubtle,
                        contentColor = colors.inkPrimary,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = trip.routeCode,
                            style = TabularMonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = trip.busDisplayName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDeparted) colors.inkSecondary else colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    color = badgeBg,
                    contentColor = badgeFg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(statusDotColor, CircleShape)
                        )
                        Text(
                            text = pillText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = TABULAR_NUMBERS
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            // --- Middle Block: Transit Timetable Strip (Arrival Window & Destination ETA) ---
            val stopNameForWindow = if (trip.isTargetOrigin) {
                TimeFormatUtils.shortStopName(trip.originStopName.ifBlank { "Origin" })
            } else {
                TimeFormatUtils.shortStopName(trip.targetStopName.ifBlank { "Stop" })
            }
            val stopContextLine = if (trip.isTargetOrigin) {
                "Departs $stopNameForWindow"
            } else {
                "At $stopNameForWindow"
            }
            val hasDestination = trip.destinationStopName.isNotBlank() &&
                (trip.isTargetOrigin || trip.destinationStopName != trip.targetStopName)

            Surface(
                color = colors.surfaceSubtle.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = trip.windowFormatted,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMBERS
                            ),
                            color = if (isDeparted) colors.inkMuted else colors.inkPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = stopContextLine,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 14.sp
                            ),
                            color = if (trip.status == BusStatus.EN_ROUTE) {
                                colors.statusLive
                            } else {
                                colors.inkSecondary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (hasDestination) {
                        val destShort = TimeFormatUtils.shortStopName(trip.destinationStopName)
                        val destTime = TimeFormatUtils.minutesTo12Hour(trip.destinationArrivalMinutes)

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = colors.inkMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = destShort,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "~$destTime",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = TABULAR_NUMBERS
                                ),
                                color = if (isDeparted) colors.inkMuted else colors.inkPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // --- Bottom Footer: Vehicle Plate (Left) & Remind + Track Actions (Right) ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsBus,
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = trip.busNumber,
                        style = TabularMonoCodeStyle.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        ),
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = { onRemindClick(trip) },
                        shape = RoundedCornerShape(10.dp),
                        color = bellBg,
                        border = if (trip.isReminded && colors.isDark) {
                            BorderStroke(1.dp, colors.hairlineHighlight)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .pressScale()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (trip.isReminded) {
                                    Icons.Rounded.NotificationsActive
                                } else {
                                    Icons.Rounded.NotificationsNone
                                },
                                contentDescription = stringResource(R.string.action_remind),
                                tint = bellFg,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer {
                                        scaleX = bellIconScale
                                        scaleY = bellIconScale
                                    }
                            )
                        }
                    }

                    Surface(
                        onClick = { onTrackClick(trip) },
                        shape = RoundedCornerShape(10.dp),
                        color = trackBg,
                        modifier = Modifier
                            .height(40.dp)
                            .pressScale()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Navigation,
                                contentDescription = null,
                                tint = trackIconFg,
                                modifier = Modifier
                                    .size(17.dp)
                                    .graphicsLayer {
                                        scaleX = trackIconScale
                                        scaleY = trackIconScale
                                    }
                            )
                            Text(
                                text = stringResource(if (isTracked) R.string.action_tracking else R.string.action_track),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = trackTextFg,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
