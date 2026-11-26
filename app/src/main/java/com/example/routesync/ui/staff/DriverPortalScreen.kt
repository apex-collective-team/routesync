package com.example.routesync.ui.staff

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.routesync.R
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.domain.model.ActiveDriverAlert
import com.example.routesync.ui.commuter.components.LiveIndicator
import com.example.routesync.ui.staff.components.StaffPortalTopBar
import com.example.routesync.ui.staff.components.StaffStatusBanner
import com.example.routesync.ui.theme.StatusDelayed
import com.example.routesync.ui.theme.StatusDelayedContainerDark
import com.example.routesync.ui.theme.StatusDelayedContainerLight
import kotlinx.coroutines.delay

@Composable
fun DriverPortalScreen(
    viewModel: StaffViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val isDark = isSystemInDarkTheme()

    LaunchedEffect(uiState.activeDriverAlert) {
        while (uiState.activeDriverAlert != null) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    LaunchedEffect(uiState.actionMessage) {
        uiState.actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    val trafficLabel = stringResource(R.string.driver_alert_traffic)
    val breakdownLabel = stringResource(R.string.driver_alert_breakdown)
    val roadblockLabel = stringResource(R.string.driver_alert_roadblock)
    val busFullLabel = stringResource(R.string.driver_alert_bus_full)
    val activeAlert = uiState.activeDriverAlert?.takeIf { !it.isExpired(nowMs) }

    Scaffold(
        topBar = {
            StaffPortalTopBar(
                title = stringResource(R.string.driver_portal_title),
                subtitle = uiState.loggedInStaff?.displayName.orEmpty(),
                onLogout = {
                    viewModel.logout()
                    onLogout()
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Assigned Bus Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DirectionsBus,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.assignedBus?.displayName ?: "Assigned Bus",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = uiState.assignedBus?.busNumber.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LiveIndicator(
                            isLive = activeAlert != null,
                            liveLabel = "Alert active",
                            scheduledLabel = "On duty"
                        )
                        uiState.assignedBus?.trackerHashId?.let { hash ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = hash,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Active Alert Status & 90-min Countdown
            if (activeAlert != null) {
                val remainingMs = (activeAlert.expiresAtMs - nowMs).coerceAtLeast(0L)
                val remainingMin = (remainingMs / 60_000L).toInt()
                val remainingSec = ((remainingMs % 60_000L) / 1000L).toInt()
                val progressFraction = (remainingMs.toFloat() / TransitConfig.DRIVER_ALERT_EXPIRY_MS.toFloat())
                    .coerceIn(0f, 1f)
                val alertContainer = if (isDark) StatusDelayedContainerDark else StatusDelayedContainerLight
                val alertFg = if (isDark) Color(0xFFFCA5A5) else StatusDelayed

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = alertContainer,
                    border = BorderStroke(1.dp, alertFg.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = alertFg,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = activeAlert.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = alertFg
                                )
                            }
                            Surface(
                                color = alertFg,
                                contentColor = if (isDark) Color.Black else Color.White,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${remainingMin}m ${remainingSec}s",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progressFraction },
                            color = alertFg,
                            trackColor = alertFg.copy(alpha = 0.2f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )

                        OutlinedButton(
                            onClick = { viewModel.clearDriverAlert() },
                            enabled = !uiState.isActionInProgress,
                            border = BorderStroke(1.2.dp, alertFg.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.driver_clear_alert),
                                fontWeight = FontWeight.Bold,
                                color = alertFg
                            )
                        }
                    }
                }
            } else {
                StaffStatusBanner(
                    isAlert = false,
                    icon = Icons.Default.CheckCircle,
                    title = stringResource(R.string.driver_no_active_alert)
                )
            }

            Text(
                text = "One-Tap 90-Min Emergency Broadcast",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 2x2 Tactile Grid of Alert Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DriverAlertTile(
                    label = trafficLabel,
                    icon = Icons.Default.Traffic,
                    isActive = activeAlert?.alertType == ActiveDriverAlert.TYPE_TRAFFIC_DELAY,
                    enabled = !uiState.isActionInProgress,
                    onClick = {
                        viewModel.postDriverAlert(ActiveDriverAlert.TYPE_TRAFFIC_DELAY, trafficLabel)
                    },
                    modifier = Modifier.weight(1f)
                )
                DriverAlertTile(
                    label = breakdownLabel,
                    icon = Icons.Default.Build,
                    isActive = activeAlert?.alertType == ActiveDriverAlert.TYPE_BREAKDOWN,
                    enabled = !uiState.isActionInProgress,
                    onClick = {
                        viewModel.postDriverAlert(ActiveDriverAlert.TYPE_BREAKDOWN, breakdownLabel)
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DriverAlertTile(
                    label = roadblockLabel,
                    icon = Icons.Default.ReportProblem,
                    isActive = activeAlert?.alertType == ActiveDriverAlert.TYPE_ROADBLOCK,
                    enabled = !uiState.isActionInProgress,
                    onClick = {
                        viewModel.postDriverAlert(ActiveDriverAlert.TYPE_ROADBLOCK, roadblockLabel)
                    },
                    modifier = Modifier.weight(1f)
                )
                DriverAlertTile(
                    label = busFullLabel,
                    icon = Icons.Default.Groups,
                    isActive = activeAlert?.alertType == ActiveDriverAlert.TYPE_BUS_FULL,
                    enabled = !uiState.isActionInProgress,
                    onClick = {
                        viewModel.postDriverAlert(ActiveDriverAlert.TYPE_BUS_FULL, busFullLabel)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DriverAlertTile(
    label: String,
    icon: ImageVector,
    isActive: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = { if (enabled) onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) StatusDelayed else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) StatusDelayed else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.height(120.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = CircleShape,
                color = if (isActive) {
                    Color.White.copy(alpha = 0.22f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isActive) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isActive) "Active · 90m" else "Tap to broadcast",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isActive) {
                        Color.White.copy(alpha = 0.90f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}
