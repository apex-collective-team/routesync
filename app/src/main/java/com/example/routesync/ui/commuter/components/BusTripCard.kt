package com.example.routesync.ui.commuter.components

import androidx.compose.animation.animateColorAsState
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
import com.example.routesync.domain.model.BusTripUi
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TABULAR_NUMBERS
import com.example.routesync.ui.theme.TabularMonoCodeStyle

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
        targetValue = if (isTracked) targetCardBorderColor else colors.surfaceCard,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "trip_card_border"
    )
    val borderStroke = if (isTracked) {
        BorderStroke(if (colors.isDark) 1.dp else 2.dp, cardBorderColor)
    } else {
        null
    }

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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // --- Top Row: Crisp 8.dp Route Tag + Bus Name (Left) & Semantic Dot Pill (Right) ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = colors.surfaceSubtle,
                        contentColor = colors.inkSecondary,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = trip.routeCode,
                            style = TabularMonoCodeStyle,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = trip.busDisplayName,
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
                            text = pillText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = TABULAR_NUMBERS
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            // --- Middle Line: Tabular Monospace Vehicle Plate + Destination Arrival ---
            val destArrivalSuffix = if (trip.destinationStopName.isNotBlank() &&
                (trip.isTargetOrigin || trip.destinationStopName != trip.targetStopName)
            ) {
                val destShort = TimeFormatUtils.shortStopName(trip.destinationStopName)
                val destTime = TimeFormatUtils.minutesTo12Hour(trip.destinationArrivalMinutes)
                " • Arrives $destShort ~$destTime"
            } else {
                ""
            }
            val metaText = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = TABULAR_NUMBERS
                    )
                ) {
                    append(trip.busNumber)
                }
                if (destArrivalSuffix.isNotEmpty()) {
                    append(destArrivalSuffix)
                }
            }
            Text(
                text = metaText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    fontFeatureSettings = TABULAR_NUMBERS
                ),
                color = colors.inkSecondary,
                maxLines = 2
            )

            // --- Signature Visual: Thin 2.dp Corridor Route-Track Indicator ---
            val trackState = rememberTripTrackState(trip)
            CorridorRouteTrack(
                progress = trackState.progress,
                activeColor = trackState.activeColor,
                surfaceColor = colors.surfaceCard
            )

            // --- Bottom Split Row: Single-Line Tabular Clock + Stop Context (Left) & Bell + Track (Right) ---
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
                        text = trip.windowFormatted,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMBERS
                        ),
                        color = if (isDeparted) colors.inkMuted else colors.inkPrimary,
                        maxLines = 1,
                        softWrap = false
                    )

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

                    Text(
                        text = stopContextLine,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 16.sp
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

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { onRemindClick(trip) },
                        shape = RoundedCornerShape(8.dp),
                        color = bellBg,
                        border = if (trip.isReminded && colors.isDark) {
                            BorderStroke(1.dp, colors.hairlineHighlight)
                        } else {
                            null
                        },
                        modifier = Modifier.size(44.dp)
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
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { onTrackClick(trip) },
                        shape = RoundedCornerShape(8.dp),
                        color = trackBg,
                        modifier = Modifier.height(44.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Navigation,
                                contentDescription = null,
                                tint = trackIconFg,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(if (isTracked) R.string.action_tracking else R.string.action_track),
                                fontSize = 14.sp,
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
