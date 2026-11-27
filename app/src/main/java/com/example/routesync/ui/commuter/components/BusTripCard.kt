package com.example.routesync.ui.commuter.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Notifications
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
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.BusTripUi
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TABULAR_NUMBERS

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

    val (badgeBg, badgeFg) = when (trip.status) {
        BusStatus.EN_ROUTE -> colors.statusLiveContainer to colors.statusLive
        BusStatus.NEXT_WINDOW -> colors.statusOriginContainer to colors.statusOrigin
        BusStatus.UPCOMING -> colors.transitAccentContainer to colors.transitAccent
        BusStatus.DELAYED -> colors.statusAlertContainer to colors.statusAlert
        BusStatus.DEPARTED -> colors.surfaceSubtle to colors.inkSecondary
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

    val borderStroke = if (isTracked) {
        BorderStroke(1.5.dp, colors.transitAccent)
    } else {
        null
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        color = colors.surfaceCard,
        border = borderStroke,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // --- Top Row: Crisp 6.dp Route Tag + Bus Name (Left) & Color-Coded Status/ETA Pill (Right) ---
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
                        color = colors.transitAccentContainer,
                        contentColor = colors.transitAccent,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = trip.routeCode,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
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
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = pillText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = TABULAR_NUMBERS
                        ),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // --- Middle Line: Full-Width Vehicle Plate + Destination Arrival ---
            val destArrivalSuffix = if (trip.destinationStopName.isNotBlank() &&
                (trip.isTargetOrigin || trip.destinationStopName != trip.targetStopName)
            ) {
                val destShort = TimeFormatUtils.shortStopName(trip.destinationStopName)
                val destTime = TimeFormatUtils.minutesTo12Hour(trip.destinationArrivalMinutes)
                " • Arrives $destShort ~$destTime"
            } else {
                ""
            }
            Text(
                text = "${trip.busNumber}$destArrivalSuffix",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    fontFeatureSettings = TABULAR_NUMBERS
                ),
                color = colors.inkSecondary,
                maxLines = 2
            )

            // --- Bottom Split Row: Single-Line Tabular Clock + Stop Context (Left) & Unified Bell + Track (Right) ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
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
                        color = if (trip.isReminded) {
                            colors.transitAccentContainer
                        } else {
                            colors.surfaceSubtle
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = if (trip.isReminded) {
                                Icons.Filled.Notifications
                            } else {
                                Icons.Outlined.Notifications
                            },
                            contentDescription = stringResource(R.string.action_remind),
                            tint = if (trip.isReminded) {
                                colors.transitAccent
                            } else {
                                colors.inkSecondary
                            },
                            modifier = Modifier
                                .padding(12.dp)
                                .size(20.dp)
                        )
                    }

                    Surface(
                        onClick = { onTrackClick(trip) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isTracked) colors.transitAccent else colors.surfaceSubtle,
                        modifier = Modifier.height(44.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Navigation,
                                contentDescription = null,
                                tint = if (isTracked) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    colors.transitAccent
                                },
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(if (isTracked) R.string.action_tracking else R.string.action_track),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isTracked) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    colors.inkPrimary
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
