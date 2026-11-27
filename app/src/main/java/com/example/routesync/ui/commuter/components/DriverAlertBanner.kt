package com.example.routesync.ui.commuter.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.routesync.R
import com.example.routesync.domain.model.ActiveDriverAlert
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TABULAR_NUMBERS
import kotlin.math.ceil

@Composable
fun DriverAlertBanner(
    alerts: List<ActiveDriverAlert>,
    modifier: Modifier = Modifier
) {
    if (alerts.isEmpty()) return

    val colors = RouteSyncTheme.colors
    val nowMs = System.currentTimeMillis()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        alerts.forEach { alert ->
            val remainingMs = (alert.expiresAtMs - nowMs).coerceAtLeast(0L)
            val remainingMinutes = ceil(remainingMs / 60_000.0).toInt().coerceAtLeast(1)
            val busTitle = buildString {
                append(alert.busDisplayName.ifBlank { alert.busId })
                if (alert.busNumber.isNotBlank()) {
                    append(" (${alert.busNumber})")
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.statusAlertContainer,
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = stringResource(R.string.driver_alert_banner_title),
                        tint = colors.statusAlert,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = alert.label,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.statusAlert
                        )
                        Text(
                            text = busTitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = colors.inkPrimary
                        )
                    }
                    Surface(
                        color = colors.statusAlert,
                        contentColor = MaterialTheme.colorScheme.onError,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.driver_alert_expires_in, remainingMinutes),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = TABULAR_NUMBERS
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
