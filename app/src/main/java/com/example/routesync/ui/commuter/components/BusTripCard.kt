package com.example.routesync.ui.commuter.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.routesync.R
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.BusTripUi
import com.example.routesync.ui.theme.StatusDelayed
import com.example.routesync.ui.theme.StatusDeparted
import com.example.routesync.ui.theme.StatusNextWindow
import com.example.routesync.ui.theme.StatusUpcoming
import com.example.routesync.ui.theme.TransitAccent

@Composable
fun BusTripCard(
    trip: BusTripUi,
    isTracked: Boolean,
    onTrackClick: (BusTripUi) -> Unit,
    onRemindClick: (BusTripUi) -> Unit,
    onShareClick: (BusTripUi) -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColor = when (trip.status) {
        BusStatus.DEPARTED -> StatusDeparted
        BusStatus.EN_ROUTE -> TransitAccent
        BusStatus.NEXT_WINDOW -> StatusNextWindow
        BusStatus.UPCOMING -> StatusUpcoming
        BusStatus.DELAYED -> StatusDelayed
    }

    val isNextWindow = trip.status == BusStatus.NEXT_WINDOW
    val isEnRoute = trip.status == BusStatus.EN_ROUTE
    val isDelayed = trip.status == BusStatus.DELAYED
    val isDeparted = trip.status == BusStatus.DEPARTED

    val borderStroke = when {
        isDelayed -> BorderStroke(1.2.dp, StatusDelayed.copy(alpha = 0.45f))
        isNextWindow || isEnRoute -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    val containerColor = when {
        isNextWindow || isEnRoute -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        isDeparted -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.surface
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        color = containerColor,
        border = borderStroke,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // --- Header: Bus Name, Number & Status Pill ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trip.busDisplayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isDeparted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Text(
                        text = "${trip.routeCode} • ${trip.busNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = statusColor.copy(alpha = 0.12f),
                    contentColor = statusColor,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = trip.statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // --- Middle: Expected Window & Countdown Pill ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val stopNameForWindow = if (trip.isTargetOrigin) {
                        TimeFormatUtils.shortStopName(trip.originStopName.ifBlank { "Origin" })
                    } else {
                        TimeFormatUtils.shortStopName(trip.targetStopName.ifBlank { "Stop" })
                    }
                    val windowPrefix = if (trip.isTargetOrigin) {
                        "Departs $stopNameForWindow:"
                    } else {
                        "At $stopNameForWindow:"
                    }
                    Text(
                        text = windowPrefix,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = trip.windowFormatted,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = when {
                            isDeparted -> StatusDeparted
                            isDelayed -> StatusDelayed
                            isEnRoute -> TransitAccent
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
                    if (trip.destinationStopName.isNotBlank() &&
                        (trip.isTargetOrigin || trip.destinationStopName != trip.targetStopName)
                    ) {
                        val destShort = TimeFormatUtils.shortStopName(trip.destinationStopName)
                        val destTime = TimeFormatUtils.minutesTo12Hour(trip.destinationArrivalMinutes)
                        Text(
                            text = "Arrives $destShort ~$destTime",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val countdownBg = when {
                    isNextWindow -> MaterialTheme.colorScheme.primary
                    isEnRoute -> TransitAccent.copy(alpha = 0.14f)
                    isDelayed -> StatusDelayed.copy(alpha = 0.12f)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val countdownFg = when {
                    isNextWindow -> MaterialTheme.colorScheme.onPrimary
                    isEnRoute -> TransitAccent
                    isDelayed -> StatusDelayed
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    color = countdownBg,
                    contentColor = countdownFg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = trip.countdownText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
            Spacer(modifier = Modifier.height(8.dp))

            // --- Compact Action Bar: Track, Remind, Share ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isTracked) {
                    Button(
                        onClick = { onTrackClick(trip) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Navigation,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_tracking),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = { onTrackClick(trip) },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Navigation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_track),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { onRemindClick(trip) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (trip.isReminded) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        },
                        border = if (trip.isReminded) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        } else null
                    ) {
                        Icon(
                            imageVector = if (trip.isReminded) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                            contentDescription = stringResource(R.string.action_remind),
                            tint = if (trip.isReminded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(18.dp)
                        )
                    }

                    Surface(
                        onClick = { onShareClick(trip) },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = stringResource(R.string.action_share),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
