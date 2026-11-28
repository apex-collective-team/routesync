package com.example.routesync.ui.staff

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.routesync.R
import com.example.routesync.data.local.entity.BusEntity
import com.example.routesync.data.local.entity.StaffAccountEntity
import com.example.routesync.ui.theme.RouteSyncMotion
import com.example.routesync.ui.theme.RouteSyncTheme
import com.example.routesync.ui.theme.TABULAR_NUMBERS
import com.example.routesync.ui.theme.TabularMonoCodeStyle

private data class BusDialogState(
    val existingBusId: String? = null,
    val busNumber: String = "",
    val displayName: String = "",
    val trackerHashId: String = ""
)

private fun formatStaffRoleLabel(role: String): String = when (role) {
    StaffAccountEntity.ROLE_DRIVER -> "Driver"
    StaffAccountEntity.ROLE_BUS_ADMIN -> "Bus Admin"
    StaffAccountEntity.ROLE_SUPER_ADMIN -> "Super Admin"
    else -> role.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAdminScreen(
    viewModel: StaffViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = RouteSyncTheme.colors
    var selectedTab by remember { mutableIntStateOf(0) }

    var busDialogState by remember { mutableStateOf<BusDialogState?>(null) }
    var busToDelete by remember { mutableStateOf<BusEntity?>(null) }
    var showAddStaffDialog by remember { mutableStateOf(false) }
    var staffToDelete by remember { mutableStateOf<StaffAccountEntity?>(null) }

    LaunchedEffect(uiState.actionMessage) {
        uiState.actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    val tabs = listOf(
        stringResource(R.string.super_admin_tab_fleet),
        stringResource(R.string.super_admin_tab_staff),
        stringResource(R.string.super_admin_tab_corridors)
    )

    Scaffold(
        containerColor = colors.canvasBackground,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.super_admin_portal_title),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkPrimary
                            )
                            Text(
                                text = "Schedule v${uiState.scheduleVersion} • ${uiState.loggedInStaff?.displayName.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontFeatureSettings = TABULAR_NUMBERS
                                ),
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
        ) {
            // Segmented Tab Switcher (12.dp outer, 4.dp padding, 8.dp inner tabs)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceSubtle,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { index, title ->
                        val isSelected = selectedTab == index
                        val tabBg by animateColorAsState(
                            targetValue = if (isSelected) colors.surfaceCard else colors.surfaceSubtle,
                            animationSpec = RouteSyncMotion.feedbackTween(),
                            label = "super_tab_bg"
                        )
                        val tabFg by animateColorAsState(
                            targetValue = if (isSelected) colors.inkPrimary else colors.inkSecondary,
                            animationSpec = RouteSyncMotion.feedbackTween(),
                            label = "super_tab_fg"
                        )
                        Surface(
                            onClick = { selectedTab = index },
                            shape = RoundedCornerShape(8.dp),
                            color = tabBg,
                            border = if (isSelected && colors.isDark) {
                                BorderStroke(1.dp, colors.hairlineHighlight)
                            } else {
                                null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Medium,
                                    color = tabFg
                                )
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> FleetRegistryTab(
                    buses = uiState.buses,
                    onAddBusClick = { busDialogState = BusDialogState() },
                    onEditBusClick = { bus ->
                        busDialogState = BusDialogState(
                            existingBusId = bus.busId,
                            busNumber = bus.busNumber,
                            displayName = bus.displayName,
                            trackerHashId = bus.trackerHashId
                        )
                    },
                    onDeleteBusClick = { bus -> busToDelete = bus }
                )

                1 -> StaffAccountsTab(
                    staffAccounts = uiState.staffAccounts,
                    buses = uiState.buses,
                    currentStaffId = uiState.loggedInStaff?.staffId,
                    onAddStaffClick = { showAddStaffDialog = true },
                    onDeleteStaffClick = { account -> staffToDelete = account }
                )

                else -> CorridorsAndCloudTab(
                    uiState = uiState,
                    onSyncSeedToCloud = { viewModel.syncLocalSeedToCloud() }
                )
            }
        }
    }

    // Add / Edit Bus Dialog
    busDialogState?.let { draft ->
        BusEditorDialog(
            draft = draft,
            isSaving = uiState.isActionInProgress,
            onDismiss = { busDialogState = null },
            onSave = { number, name, tracker ->
                viewModel.saveBus(
                    existingBusId = draft.existingBusId,
                    busNumber = number,
                    displayName = name,
                    trackerHashId = tracker,
                    onSuccess = { busDialogState = null }
                )
            }
        )
    }

    // Delete Bus Confirmation
    busToDelete?.let { bus ->
        AlertDialog(
            onDismissRequest = { busToDelete = null },
            containerColor = colors.surfaceCard,
            titleContentColor = colors.inkPrimary,
            textContentColor = colors.inkSecondary,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = "Remove Bus?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = "Remove ${bus.displayName} (${bus.busNumber}) from the fleet registry?",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontFeatureSettings = TABULAR_NUMBERS
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteBus(bus.busId)
                        busToDelete = null
                    }
                ) {
                    Text(
                        text = "Remove",
                        color = colors.statusAlert,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { busToDelete = null }) {
                    Text(text = "Cancel", color = colors.inkSecondary)
                }
            }
        )
    }

    // Add Staff Dialog
    if (showAddStaffDialog) {
        AddStaffDialog(
            buses = uiState.buses,
            isSaving = uiState.isActionInProgress,
            onDismiss = { showAddStaffDialog = false },
            onSave = { id, name, role, busId, pin ->
                viewModel.saveStaffAccount(
                    staffId = id,
                    displayName = name,
                    role = role,
                    assignedBusId = busId,
                    pin = pin,
                    onSuccess = { showAddStaffDialog = false }
                )
            }
        )
    }

    // Delete Staff Confirmation
    staffToDelete?.let { account ->
        AlertDialog(
            onDismissRequest = { staffToDelete = null },
            containerColor = colors.surfaceCard,
            titleContentColor = colors.inkPrimary,
            textContentColor = colors.inkSecondary,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = "Remove Staff Account?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = "Remove ${account.displayName} (${account.staffId})?",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontFeatureSettings = TABULAR_NUMBERS
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteStaffAccount(account.staffId)
                        staffToDelete = null
                    }
                ) {
                    Text(
                        text = "Remove",
                        color = colors.statusAlert,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { staffToDelete = null }) {
                    Text(text = "Cancel", color = colors.inkSecondary)
                }
            }
        )
    }
}

@Composable
private fun FleetRegistryTab(
    buses: List<BusEntity>,
    onAddBusClick: () -> Unit,
    onEditBusClick: (BusEntity) -> Unit,
    onDeleteBusClick: (BusEntity) -> Unit
) {
    val colors = RouteSyncTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "register_bus_btn") {
            Button(
                onClick = onAddBusClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryActionContainer,
                    contentColor = colors.primaryActionInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.super_admin_register_bus),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (buses.isNotEmpty()) {
            item(key = "fleet_table_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.surfaceCard,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        buses.forEachIndexed { index, bus ->
                            if (index > 0) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = colors.hairlineBorder
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 72.dp)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = bus.displayName,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = bus.busNumber,
                                            style = TabularMonoCodeStyle,
                                            color = colors.inkSecondary,
                                            maxLines = 1
                                        )
                                        Surface(
                                            color = colors.surfaceSubtle,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = bus.trackerHashId,
                                                style = TabularMonoCodeStyle,
                                                color = colors.inkSecondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(
                                    onClick = { onEditBusClick(bus) },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit Bus",
                                        tint = colors.inkSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteBusClick(bus) },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Delete Bus",
                                        tint = colors.inkSecondary,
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
}

@Composable
private fun StaffAccountsTab(
    staffAccounts: List<StaffAccountEntity>,
    buses: List<BusEntity>,
    currentStaffId: String?,
    onAddStaffClick: () -> Unit,
    onDeleteStaffClick: (StaffAccountEntity) -> Unit
) {
    val colors = RouteSyncTheme.colors
    val busById = remember(buses) { buses.associateBy { it.busId } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "add_staff_btn") {
            Button(
                onClick = onAddStaffClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryActionContainer,
                    contentColor = colors.primaryActionInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.super_admin_add_staff),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (staffAccounts.isNotEmpty()) {
            item(key = "staff_table_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.surfaceCard,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        staffAccounts.forEachIndexed { index, account ->
                            if (index > 0) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = colors.hairlineBorder
                                )
                            }
                            val assignedBusText = account.assignedBusId?.let { id ->
                                busById[id]?.let { "${it.displayName} (${it.busNumber})" } ?: id
                            }
                            val staffMeta = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontFeatureSettings = TABULAR_NUMBERS
                                    )
                                ) {
                                    append(account.staffId)
                                }
                                append(" • ${formatStaffRoleLabel(account.role)}")
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 88.dp)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = account.displayName,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = staffMeta,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.sp,
                                            fontFeatureSettings = TABULAR_NUMBERS
                                        ),
                                        color = colors.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (assignedBusText != null) {
                                        Text(
                                            text = "Bus: $assignedBusText",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 12.sp,
                                                fontFeatureSettings = TABULAR_NUMBERS
                                            ),
                                            color = colors.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (account.staffId != currentStaffId) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(
                                        onClick = { onDeleteStaffClick(account) },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Delete Staff",
                                            tint = colors.inkSecondary,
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
    }
}

@Composable
private fun CorridorsAndCloudTab(
    uiState: StaffUiState,
    onSyncSeedToCloud: () -> Unit
) {
    val colors = RouteSyncTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "cloud_seed_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surfaceCard,
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Cloud catalog initializer",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkPrimary
                        )
                        Text(
                            text = "Upload all local routes, stops, buses, trips, and staff accounts to Firestore for initial setup",
                            fontSize = 12.sp,
                            color = colors.inkSecondary
                        )
                    }
                    Button(
                        onClick = onSyncSeedToCloud,
                        enabled = !uiState.isActionInProgress,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryActionContainer,
                            contentColor = colors.primaryActionInk
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        if (uiState.isActionInProgress) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.primaryActionInk
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = stringResource(R.string.super_admin_sync_seed_cloud),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        item(key = "corridor_stats") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surfaceCard,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn("Routes", uiState.routes.size.toString())
                    StatColumn("Stops", uiState.allStops.size.toString())
                    StatColumn("Buses", uiState.buses.size.toString())
                    StatColumn("Version", "v${uiState.scheduleVersion}")
                }
            }
        }

        if (uiState.routes.isNotEmpty()) {
            item(key = "corridors_table_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.surfaceCard,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        uiState.routes.forEachIndexed { index, route ->
                            if (index > 0) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = colors.hairlineBorder
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 88.dp)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = colors.surfaceSubtle,
                                        contentColor = colors.inkSecondary,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = route.routeCode,
                                            style = TabularMonoCodeStyle,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = route.name,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${route.outboundLabel}  |  ${route.inboundLabel}",
                                    fontSize = 12.sp,
                                    color = colors.inkSecondary
                                )
                                Text(
                                    text = route.corridorTag,
                                    fontSize = 12.sp,
                                    color = colors.inkMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    val colors = RouteSyncTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = TABULAR_NUMBERS
            ),
            color = colors.inkPrimary
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = colors.inkSecondary
        )
    }
}

@Composable
private fun BusEditorDialog(
    draft: BusDialogState,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (busNumber: String, displayName: String, trackerHashId: String) -> String?
) {
    val colors = RouteSyncTheme.colors
    var busNumber by remember(draft) { mutableStateOf(draft.busNumber) }
    var displayName by remember(draft) { mutableStateOf(draft.displayName) }
    var trackerHashId by remember(draft) { mutableStateOf(draft.trackerHashId) }
    var errorText by remember(draft) { mutableStateOf<String?>(null) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.inkSecondary,
        unfocusedBorderColor = colors.hairlineBorder,
        focusedLabelColor = colors.inkPrimary,
        unfocusedLabelColor = colors.inkSecondary,
        focusedTextColor = colors.inkPrimary,
        unfocusedTextColor = colors.inkPrimary,
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        titleContentColor = colors.inkPrimary,
        textContentColor = colors.inkSecondary,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = if (draft.existingBusId == null) {
                    stringResource(R.string.super_admin_register_bus)
                } else {
                    "Edit bus & tracker code"
                },
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = busNumber,
                    onValueChange = { busNumber = it; errorText = null },
                    label = { Text("Bus number") },
                    placeholder = { Text("KA-19-ZZ-9999") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it; errorText = null },
                    label = { Text("Display name") },
                    placeholder = { Text("Express 3X") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = trackerHashId,
                    onValueChange = { trackerHashId = it; errorText = null },
                    label = { Text("Tracker code") },
                    placeholder = { Text("TRK-3X-999") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let { err ->
                    Text(
                        text = err,
                        fontSize = 12.sp,
                        color = colors.statusAlert
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSaving,
                onClick = {
                    val err = onSave(busNumber, displayName, trackerHashId)
                    if (err != null) errorText = err
                }
            ) {
                Text(text = "Save", color = colors.activeSurfaceInk, fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = colors.inkSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddStaffDialog(
    buses: List<BusEntity>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (staffId: String, displayName: String, role: String, assignedBusId: String?, pin: String) -> String?
) {
    val colors = RouteSyncTheme.colors
    var staffId by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(StaffAccountEntity.ROLE_DRIVER) }
    var selectedBusId by remember { mutableStateOf(buses.firstOrNull()?.busId) }
    var pin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var busDropdownExpanded by remember { mutableStateOf(false) }

    val selectedBus = buses.firstOrNull { it.busId == selectedBusId }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.inkSecondary,
        unfocusedBorderColor = colors.hairlineBorder,
        focusedLabelColor = colors.inkPrimary,
        unfocusedLabelColor = colors.inkSecondary,
        focusedTextColor = colors.inkPrimary,
        unfocusedTextColor = colors.inkPrimary,
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard,
        titleContentColor = colors.inkPrimary,
        textContentColor = colors.inkSecondary,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = stringResource(R.string.super_admin_add_staff),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isDriver = selectedRole == StaffAccountEntity.ROLE_DRIVER
                    val driverBg by animateColorAsState(
                        targetValue = if (isDriver) colors.primaryActionContainer else colors.surfaceSubtle,
                        animationSpec = RouteSyncMotion.feedbackTween(),
                        label = "add_staff_driver_bg"
                    )
                    val driverFg by animateColorAsState(
                        targetValue = if (isDriver) colors.primaryActionInk else colors.inkPrimary,
                        animationSpec = RouteSyncMotion.feedbackTween(),
                        label = "add_staff_driver_fg"
                    )
                    val adminBg by animateColorAsState(
                        targetValue = if (!isDriver) colors.primaryActionContainer else colors.surfaceSubtle,
                        animationSpec = RouteSyncMotion.feedbackTween(),
                        label = "add_staff_admin_bg"
                    )
                    val adminFg by animateColorAsState(
                        targetValue = if (!isDriver) colors.primaryActionInk else colors.inkPrimary,
                        animationSpec = RouteSyncMotion.feedbackTween(),
                        label = "add_staff_admin_fg"
                    )
                    Surface(
                        onClick = { selectedRole = StaffAccountEntity.ROLE_DRIVER; errorText = null },
                        shape = RoundedCornerShape(8.dp),
                        color = driverBg,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Driver",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = driverFg
                            )
                        }
                    }
                    Surface(
                        onClick = { selectedRole = StaffAccountEntity.ROLE_BUS_ADMIN; errorText = null },
                        shape = RoundedCornerShape(8.dp),
                        color = adminBg,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Bus Admin",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = adminFg
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = staffId,
                    onValueChange = { staffId = it; errorText = null },
                    label = { Text("Staff ID") },
                    placeholder = { Text("DRV002 / ADM002") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it; errorText = null },
                    label = { Text("Display name") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedRole == StaffAccountEntity.ROLE_DRIVER) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedBus?.let { "${it.displayName} (${it.busNumber})" } ?: "Select bus",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Assigned bus") },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = TABULAR_NUMBERS
                            ),
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDropDown,
                                    contentDescription = null,
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = textFieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { busDropdownExpanded = true }
                        )
                        DropdownMenu(
                            expanded = busDropdownExpanded,
                            onDismissRequest = { busDropdownExpanded = false },
                            containerColor = colors.surfaceCard
                        ) {
                            buses.forEach { bus ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${bus.displayName} (${bus.busNumber})",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFeatureSettings = TABULAR_NUMBERS
                                            ),
                                            color = colors.inkPrimary
                                        )
                                    },
                                    onClick = {
                                        selectedBusId = bus.busId
                                        busDropdownExpanded = false
                                        errorText = null
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(4); errorText = null },
                    label = { Text("4-digit PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(8.dp),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                errorText?.let { err ->
                    Text(
                        text = err,
                        fontSize = 12.sp,
                        color = colors.statusAlert
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSaving,
                onClick = {
                    val err = onSave(staffId, displayName, selectedRole, selectedBusId, pin)
                    if (err != null) errorText = err
                }
            ) {
                Text(text = "Save", color = colors.activeSurfaceInk, fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = colors.inkSecondary)
            }
        }
    )
}
