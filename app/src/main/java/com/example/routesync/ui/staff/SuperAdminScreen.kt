package com.example.routesync.ui.staff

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.routesync.R
import com.example.routesync.data.local.entity.BusEntity
import com.example.routesync.data.local.entity.StaffAccountEntity
import com.example.routesync.ui.commuter.components.RouteBadge
import com.example.routesync.ui.staff.components.StaffActionIconButton
import com.example.routesync.ui.staff.components.StaffPortalTopBar

private data class BusDialogState(
    val existingBusId: String? = null,
    val busNumber: String = "",
    val displayName: String = "",
    val trackerHashId: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAdminScreen(
    viewModel: StaffViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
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
        topBar = {
            StaffPortalTopBar(
                title = stringResource(R.string.super_admin_portal_title),
                subtitle = uiState.loggedInStaff?.displayName.orEmpty(),
                scheduleVersion = uiState.scheduleVersion,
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
        ) {
            // Segmented Pill Tab Switcher
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { index, title ->
                        val isSelected = selectedTab == index
                        Surface(
                            onClick = { selectedTab = index },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = if (isSelected) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            } else null,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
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
            title = { Text(text = "Remove Bus?") },
            text = { Text(text = "Remove ${bus.displayName} (${bus.busNumber}) from the fleet registry?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteBus(bus.busId)
                        busToDelete = null
                    }
                ) {
                    Text(text = "Remove", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { busToDelete = null }) {
                    Text(text = "Cancel")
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
            title = { Text(text = "Remove Staff Account?") },
            text = { Text(text = "Remove ${account.displayName} (${account.staffId})?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteStaffAccount(account.staffId)
                        staffToDelete = null
                    }
                ) {
                    Text(text = "Remove", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { staffToDelete = null }) {
                    Text(text = "Cancel")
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
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val filteredBuses = remember(buses, searchQuery) {
        if (searchQuery.isBlank()) {
            buses
        } else {
            val q = searchQuery.trim()
            buses.filter {
                it.displayName.contains(q, ignoreCase = true) ||
                    it.busNumber.contains(q, ignoreCase = true) ||
                    it.trackerHashId.contains(q, ignoreCase = true)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "register_bus_btn") {
            Button(
                onClick = onAddBusClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.super_admin_register_bus), fontWeight = FontWeight.Bold)
            }
        }

        item(key = "fleet_search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search fleet", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filteredBuses, key = { it.busId }) { bus ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DirectionsBus,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bus.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = bus.busNumber,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "ID: ${bus.trackerHashId}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        StaffActionIconButton(
                            icon = Icons.Default.Edit,
                            contentDescription = "Edit Bus",
                            tint = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            onClick = { onEditBusClick(bus) }
                        )
                        StaffActionIconButton(
                            icon = Icons.Default.Delete,
                            contentDescription = "Delete Bus",
                            tint = MaterialTheme.colorScheme.error,
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                            onClick = { onDeleteBusClick(bus) }
                        )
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
    val busById = remember(buses) { buses.associateBy { it.busId } }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val filteredStaff = remember(staffAccounts, searchQuery) {
        if (searchQuery.isBlank()) {
            staffAccounts
        } else {
            val q = searchQuery.trim()
            staffAccounts.filter {
                it.displayName.contains(q, ignoreCase = true) ||
                    it.staffId.contains(q, ignoreCase = true) ||
                    it.role.contains(q, ignoreCase = true)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "add_staff_btn") {
            Button(
                onClick = onAddStaffClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.super_admin_add_staff), fontWeight = FontWeight.Bold)
            }
        }

        item(key = "staff_search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search staff", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filteredStaff, key = { it.staffId }) { account ->
            val assignedBusText = account.assignedBusId?.let { id ->
                busById[id]?.let { "${it.displayName} (${it.busNumber})" } ?: id
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${account.staffId} • ${account.role}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (assignedBusText != null) {
                            Text(
                                text = "Bus: $assignedBusText",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (account.staffId != currentStaffId) {
                        StaffActionIconButton(
                            icon = Icons.Default.Delete,
                            contentDescription = "Delete Staff",
                            tint = MaterialTheme.colorScheme.error,
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                            onClick = { onDeleteStaffClick(account) }
                        )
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
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "cloud_seed_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Cloud catalog initializer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Upload all local routes, stops, buses, trips, and staff accounts to Firestore (runs once when setting up a fresh cloud database).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onSyncSeedToCloud,
                        enabled = !uiState.isActionInProgress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (uiState.isActionInProgress) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = stringResource(R.string.super_admin_sync_seed_cloud),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item(key = "corridor_stats") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn("Routes", uiState.routes.size.toString())
                    StatColumn("Stops", uiState.allStops.size.toString())
                    StatColumn("Buses", uiState.buses.size.toString())
                    StatColumn("Version", "v${uiState.scheduleVersion}")
                }
            }
        }

        items(uiState.routes, key = { it.routeId }) { route ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RouteBadge(routeCode = route.routeCode, showIcon = true)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = route.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${route.outboundLabel}  |  ${route.inboundLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = route.corridorTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
    var busNumber by remember(draft) { mutableStateOf(draft.busNumber) }
    var displayName by remember(draft) { mutableStateOf(draft.displayName) }
    var trackerHashId by remember(draft) { mutableStateOf(draft.trackerHashId) }
    var errorText by remember(draft) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (draft.existingBusId == null) {
                    stringResource(R.string.super_admin_register_bus)
                } else {
                    "Edit Bus & Tracker ID"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = busNumber,
                    onValueChange = { busNumber = it; errorText = null },
                    label = { Text("Bus Number (e.g., KA-19-ZZ-9999)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it; errorText = null },
                    label = { Text("Display Name (e.g., Express 3X)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = trackerHashId,
                    onValueChange = { trackerHashId = it; errorText = null },
                    label = { Text("Tracker Hash ID (e.g., TRK-3X-999)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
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
                Text(text = "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel")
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
    var staffId by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(StaffAccountEntity.ROLE_DRIVER) }
    var selectedBusId by remember { mutableStateOf(buses.firstOrNull()?.busId) }
    var pin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var busDropdownExpanded by remember { mutableStateOf(false) }

    val selectedBus = buses.firstOrNull { it.busId == selectedBusId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.super_admin_add_staff), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedRole == StaffAccountEntity.ROLE_DRIVER,
                        onClick = { selectedRole = StaffAccountEntity.ROLE_DRIVER; errorText = null },
                        label = { Text(text = "Driver") }
                    )
                    FilterChip(
                        selected = selectedRole == StaffAccountEntity.ROLE_BUS_ADMIN,
                        onClick = { selectedRole = StaffAccountEntity.ROLE_BUS_ADMIN; errorText = null },
                        label = { Text(text = "Bus Admin") }
                    )
                }

                OutlinedTextField(
                    value = staffId,
                    onValueChange = { staffId = it; errorText = null },
                    label = { Text("Staff ID (e.g., DRV002 / ADM002)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it; errorText = null },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedRole == StaffAccountEntity.ROLE_DRIVER) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedBus?.let { "${it.displayName} (${it.busNumber})" } ?: "Select Bus",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Assigned Bus") },
                            trailingIcon = {
                                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { busDropdownExpanded = true }
                        )
                        DropdownMenu(
                            expanded = busDropdownExpanded,
                            onDismissRequest = { busDropdownExpanded = false }
                        ) {
                            buses.forEach { bus ->
                                DropdownMenuItem(
                                    text = { Text("${bus.displayName} (${bus.busNumber})") },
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
                    label = { Text("4-Digit PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )

                errorText?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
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
                Text(text = "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        }
    )
}
