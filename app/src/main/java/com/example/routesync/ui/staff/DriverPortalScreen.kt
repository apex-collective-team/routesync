package com.example.routesync.ui.staff

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Traffic
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.routesync.R
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.domain.model.ActiveDriverAlert
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TABULAR_NUMBERS
import com.example.routesync.ui.theme.TabularMonoCodeStyle
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverPortalScreen(
    viewModel: StaffViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val colors = RouteSyncTheme.colors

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

    Scaffold(
        containerColor = colors.canvasBackground,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.driver_portal_title),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkPrimary
                            )
                            Text(
                                text = uiState.loggedInStaff?.displayName.orEmpty(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = colors.inkMuted
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                viewModel.logout()
                                onLogout()
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = stringResource(R.string.action_logout),
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.surfaceCard
                    )
                )
                HorizontalDivider(thickness = 1.dp, color = colors.hairlineBorder)
            }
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
            // Assigned Bus Card (16.dp outer, 16.dp/12.dp padding, 4.dp monospace tracker tag)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surfaceCard,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = uiState.assignedBus?.displayName ?: "Assigned Bus",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = uiState.assignedBus?.busNumber.orEmpty(),
                            style = TabularMonoCodeStyle,
                            color = colors.inkSecondary
                        )
                    }
                    uiState.assignedBus?.trackerHashId?.let { hash ->
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = colors.surfaceSubtle,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = hash,
                                style = TabularMonoCodeStyle,
                                color = colors.inkSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Active Alert Status & Countdown
            val activeAlert = uiState.activeDriverAlert?.takeIf { !it.isExpired(nowMs) }
            if (activeAlert != null) {
                val remainingMs = (activeAlert.expiresAtMs - nowMs).coerceAtLeast(0L)
                val remainingMin = (remainingMs / 60_000L).toInt()
                val remainingSec = ((remainingMs % 60_000L) / 1000L).toInt()

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.statusAlertContainer,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Warning,
                                    contentDescription = null,
                                    tint = colors.statusAlert,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = activeAlert.label,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.statusAlert,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = colors.statusAlert,
                                contentColor = MaterialTheme.colorScheme.onError,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${remainingMin}m ${remainingSec}s",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = TABULAR_NUMBERS
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                if (!uiState.isActionInProgress) viewModel.clearDriverAlert()
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = colors.surfaceCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(R.string.driver_clear_alert),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.statusAlert
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.surfaceCard,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = colors.statusLive,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.driver_no_active_alert),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.inkPrimary
                        )
                    }
                }
            }

            // Unified Segmented Duration Adjuster (-15m | -5m | +5m | +15m)
            val isAdjusterActive = activeAlert != null
            val deltas = listOf(-15, -5, 5, 15)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isAdjusterActive) colors.statusAlertContainer else colors.surfaceSubtle,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    deltas.forEachIndexed { index, delta ->
                        if (index > 0) {
                            VerticalDivider(
                                thickness = 1.dp,
                                color = colors.hairlineBorder,
                                modifier = Modifier.fillMaxHeight()
                            )
                        }
                        val label = if (delta > 0) "+${delta}m" else "${delta}m"
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(enabled = isAdjusterActive && !uiState.isActionInProgress) {
                                    viewModel.adjustAlertDuration(delta)
                                }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = TABULAR_NUMBERS
                                ),
                                color = if (isAdjusterActive) {
                                    colors.statusAlert
                                } else {
                                    colors.inkMuted.copy(alpha = 0.65f)
                                }
                            )
                        }
                    }
                }
            }

            val defaultExpiryMinutes = TransitConfig.DRIVER_ALERT_EXPIRY_MS / 60_000L
            Text(
                text = "One-tap ${defaultExpiryMinutes}-min emergency broadcast",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = TABULAR_NUMBERS
                ),
                color = colors.inkSecondary,
                modifier = Modifier.padding(top = 4.dp)
            )

            // Compact Horizontal 2x2 Action Tiles (16.dp outer, 8.dp pad, 8.dp inner icon box, 72.dp height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DriverAlertTile(
                    label = trafficLabel,
                    subtitle = "90m delay",
                    icon = Icons.Outlined.Traffic,
                    isActive = activeAlert?.alertType == ActiveDriverAlert.TYPE_TRAFFIC_DELAY,
                    enabled = !uiState.isActionInProgress,
                    onClick = {
                        viewModel.postDriverAlert(ActiveDriverAlert.TYPE_TRAFFIC_DELAY, trafficLabel)
                    },
                    modifier = Modifier.weight(1f)
                )
                DriverAlertTile(
                    label = breakdownLabel,
                    subtitle = "Vehicle fault",
                    icon = Icons.Outlined.Build,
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DriverAlertTile(
                    label = roadblockLabel,
                    subtitle = "Route blocked",
                    icon = Icons.Outlined.ReportProblem,
                    isActive = activeAlert?.alertType == ActiveDriverAlert.TYPE_ROADBLOCK,
                    enabled = !uiState.isActionInProgress,
                    onClick = {
                        viewModel.postDriverAlert(ActiveDriverAlert.TYPE_ROADBLOCK, roadblockLabel)
                    },
                    modifier = Modifier.weight(1f)
                )
                DriverAlertTile(
                    label = busFullLabel,
                    subtitle = "At capacity",
                    icon = Icons.Outlined.Groups,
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
    subtitle: String,
    icon: ImageVector,
    isActive: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RouteSyncTheme.colors
    val tileBg by animateColorAsState(
        targetValue = if (isActive) colors.statusAlert else colors.surfaceCard,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "driver_tile_bg"
    )
    val iconBg by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.onError.copy(alpha = 0.2f)
        } else {
            colors.surfaceSubtle
        },
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "driver_tile_icon_bg"
    )
    val iconFg by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.onError else colors.inkSecondary,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "driver_tile_icon_fg"
    )

    Surface(
        onClick = { if (enabled) onClick() },
        shape = RoundedCornerShape(16.dp),
        color = tileBg,
        modifier = modifier.height(72.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = iconBg,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconFg,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isActive) MaterialTheme.colorScheme.onError else colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isActive) "Active (90m)" else subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontFeatureSettings = TABULAR_NUMBERS
                    ),
                    color = if (isActive) {
                        MaterialTheme.colorScheme.onError.copy(alpha = 0.85f)
                    } else {
                        colors.inkMuted
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
