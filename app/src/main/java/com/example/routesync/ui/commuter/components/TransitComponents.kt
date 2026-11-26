package com.example.routesync.ui.commuter.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.routesync.R
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.ui.theme.StatusDelayed
import com.example.routesync.ui.theme.StatusDelayedContainerDark
import com.example.routesync.ui.theme.StatusDelayedContainerLight
import com.example.routesync.ui.theme.StatusDeparted
import com.example.routesync.ui.theme.StatusDepartedContainerDark
import com.example.routesync.ui.theme.StatusDepartedContainerLight
import com.example.routesync.ui.theme.StatusNextWindow
import com.example.routesync.ui.theme.StatusNextWindowContainerDark
import com.example.routesync.ui.theme.StatusNextWindowContainerLight
import com.example.routesync.ui.theme.StatusUpcoming
import com.example.routesync.ui.theme.StatusUpcomingContainerDark
import com.example.routesync.ui.theme.StatusUpcomingContainerLight

/**
 * Route badge (e.g. "51A") on a 4dp grid with tabular figures.
 */
@Composable
fun RouteBadge(
    routeCode: String,
    modifier: Modifier = Modifier,
    showIcon: Boolean = false,
    isHighlighted: Boolean = true
) {
    val bgColor = if (isHighlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val fgColor = if (isHighlighted) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = bgColor,
        contentColor = fgColor,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.semantics {
            contentDescription = "Route $routeCode"
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showIcon) {
                Icon(
                    imageVector = Icons.Default.DirectionsBus,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = routeCode,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Distinguishes live tracking from static timetable estimates without distracting looping motion.
 */
@Composable
fun LiveIndicator(
    isLive: Boolean,
    modifier: Modifier = Modifier,
    liveLabel: String = stringResource(R.string.live_indicator_label),
    scheduledLabel: String = stringResource(R.string.scheduled_indicator_label)
) {
    val isDark = isSystemInDarkTheme()
    val containerColor = if (isLive) {
        if (isDark) StatusNextWindowContainerDark else StatusNextWindowContainerLight
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (isLive) {
        if (isDark) Color(0xFF86EFAC) else StatusNextWindow
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isLive) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(contentColor, CircleShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = if (isLive) liveLabel else scheduledLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

data class StatusVisualStyle(
    val foreground: Color,
    val container: Color,
    val icon: ImageVector
)

@Composable
fun rememberStatusVisualStyle(status: BusStatus): StatusVisualStyle {
    val isDark = isSystemInDarkTheme()
    return when (status) {
        BusStatus.NEXT_WINDOW -> StatusVisualStyle(
            foreground = if (isDark) Color(0xFF86EFAC) else StatusNextWindow,
            container = if (isDark) StatusNextWindowContainerDark else StatusNextWindowContainerLight,
            icon = Icons.Default.DirectionsBus
        )
        BusStatus.DELAYED -> StatusVisualStyle(
            foreground = if (isDark) Color(0xFFFCA5A5) else StatusDelayed,
            container = if (isDark) StatusDelayedContainerDark else StatusDelayedContainerLight,
            icon = Icons.Default.Warning
        )
        BusStatus.UPCOMING -> StatusVisualStyle(
            foreground = if (isDark) Color(0xFF93C5FD) else StatusUpcoming,
            container = if (isDark) StatusUpcomingContainerDark else StatusUpcomingContainerLight,
            icon = Icons.Default.Schedule
        )
        BusStatus.DEPARTED -> StatusVisualStyle(
            foreground = if (isDark) Color(0xFF94A3B8) else StatusDeparted,
            container = if (isDark) StatusDepartedContainerDark else StatusDepartedContainerLight,
            icon = Icons.Default.CheckCircle
        )
    }
}

/**
 * Quiet status pill pairing semantic color with an icon and clear sentence-case label.
 */
@Composable
fun BusStatusPill(
    status: BusStatus,
    label: String,
    modifier: Modifier = Modifier
) {
    val style = rememberStatusVisualStyle(status)
    Surface(
        color = style.container,
        contentColor = style.foreground,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, style.foreground.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

/**
 * Reusable header for bus stop boards and stop detail sheets.
 */
@Composable
fun StopHeader(
    stop: StopPoint,
    subtitle: String,
    modifier: Modifier = Modifier,
    isFavourite: Boolean? = null,
    onToggleFavourite: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stop.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val secondaryText = buildString {
                    if (stop.landmark.isNotBlank()) {
                        append(stop.landmark)
                        append(" · ")
                    }
                    append(subtitle)
                }
                Text(
                    text = secondaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isFavourite != null && onToggleFavourite != null) {
                IconButton(
                    onClick = onToggleFavourite,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = if (isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavourite) "Remove favourite" else "Save favourite",
                        tint = if (isFavourite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
