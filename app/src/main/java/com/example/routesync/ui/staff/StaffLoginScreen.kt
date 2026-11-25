package com.example.routesync.ui.staff

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.routesync.R
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffLoginScreen(
    viewModel: StaffViewModel,
    onNavigateBack: () -> Unit,
    onDriverAuthenticated: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val roles = StaffRole.entries
    val selectedTabIndex = roles.indexOf(uiState.selectedRole).coerceAtLeast(0)

    fun triggerLogin() {
        viewModel.login { role ->
            when (role) {
                StaffRole.DRIVER -> onDriverAuthenticated()
                StaffRole.BUS_ADMIN,
                StaffRole.SUPER_ADMIN -> {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                            "Signed in as ${role.name.replace('_', ' ')}. Admin portals unlock in Phase 09."
                        )
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.staff_portal),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
                roles.forEach { role ->
                    val label = when (role) {
                        StaffRole.DRIVER -> stringResource(R.string.staff_role_driver)
                        StaffRole.BUS_ADMIN -> stringResource(R.string.staff_role_bus_admin)
                        StaffRole.SUPER_ADMIN -> stringResource(R.string.staff_role_super_admin)
                    }
                    Tab(
                        selected = uiState.selectedRole == role,
                        onClick = { viewModel.selectRole(role) },
                        text = {
                            Text(
                                text = label,
                                maxLines = 1,
                                fontWeight = if (uiState.selectedRole == role) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            val roleDescription = when (uiState.selectedRole) {
                StaffRole.DRIVER -> "Sign in with your assigned Bus Number and 4-digit PIN to broadcast 90-minute live alerts."
                StaffRole.BUS_ADMIN -> "Sign in with your Bus Admin Staff ID and PIN to manage route schedules."
                StaffRole.SUPER_ADMIN -> "Sign in with your Super Admin ID and PIN to manage fleet & tracker IDs."
            }
            val roleIcon = when (uiState.selectedRole) {
                StaffRole.DRIVER -> Icons.Default.DirectionsBus
                StaffRole.BUS_ADMIN -> Icons.Default.AdminPanelSettings
                StaffRole.SUPER_ADMIN -> Icons.Default.Security
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Icon(
                        imageVector = roleIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = roleDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            val identifierLabel = when (uiState.selectedRole) {
                StaffRole.DRIVER -> stringResource(R.string.staff_label_bus_number)
                StaffRole.BUS_ADMIN -> stringResource(R.string.staff_label_staff_id)
                StaffRole.SUPER_ADMIN -> stringResource(R.string.staff_label_admin_id)
            }
            val identifierPlaceholder = when (uiState.selectedRole) {
                StaffRole.DRIVER -> "e.g., KA-19-F-101"
                StaffRole.BUS_ADMIN -> "e.g., ADM001"
                StaffRole.SUPER_ADMIN -> "e.g., SUP001"
            }

            OutlinedTextField(
                value = uiState.identifierInput,
                onValueChange = viewModel::onIdentifierChange,
                label = { Text(identifierLabel) },
                placeholder = { Text(identifierPlaceholder) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = uiState.pinInput,
                onValueChange = viewModel::onPinChange,
                label = { Text(stringResource(R.string.staff_label_pin)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null)
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { triggerLogin() }),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            uiState.authError?.let { error ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Button(
                onClick = { triggerLogin() },
                enabled = !uiState.isAuthenticating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (uiState.isAuthenticating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(
                        text = stringResource(R.string.staff_login_sign_in),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
