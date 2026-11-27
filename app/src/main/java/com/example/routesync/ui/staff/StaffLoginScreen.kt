package com.example.routesync.ui.staff

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.routesync.R
import com.example.routesync.ui.theme.RouteSyncTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffLoginScreen(
    viewModel: StaffViewModel,
    onNavigateBack: () -> Unit,
    onDriverAuthenticated: () -> Unit,
    onBusAdminAuthenticated: () -> Unit,
    onSuperAdminAuthenticated: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pinVisible by remember { mutableStateOf(false) }
    val colors = RouteSyncTheme.colors

    val roles = StaffRole.entries

    fun triggerLogin() {
        viewModel.login { role ->
            when (role) {
                StaffRole.DRIVER -> onDriverAuthenticated()
                StaffRole.BUS_ADMIN -> onBusAdminAuthenticated()
                StaffRole.SUPER_ADMIN -> onSuperAdminAuthenticated()
            }
        }
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.transitAccent,
        unfocusedBorderColor = colors.hairlineBorder,
        focusedLabelColor = colors.transitAccent,
        unfocusedLabelColor = colors.inkSecondary,
        focusedTextColor = colors.inkPrimary,
        unfocusedTextColor = colors.inkPrimary,
        focusedPlaceholderColor = colors.inkMuted,
        unfocusedPlaceholderColor = colors.inkMuted,
        focusedLeadingIconColor = colors.transitAccent,
        unfocusedLeadingIconColor = colors.inkSecondary,
        focusedTrailingIconColor = colors.inkSecondary,
        unfocusedTrailingIconColor = colors.inkSecondary,
        cursorColor = colors.transitAccent,
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent
    )

    Scaffold(
        containerColor = colors.canvasBackground,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.staff_portal),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkPrimary
                            )
                            Text(
                                text = "Authorized fleet & schedule access",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = colors.inkMuted
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.inkPrimary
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
            // Segmented Role Tab Selector (Flat surfaceSubtle container, 8.dp corners, 44.dp tabs)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.surfaceSubtle,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    roles.forEach { role ->
                        val isSelected = uiState.selectedRole == role
                        val label = when (role) {
                            StaffRole.DRIVER -> stringResource(R.string.staff_role_driver)
                            StaffRole.BUS_ADMIN -> stringResource(R.string.staff_role_bus_admin)
                            StaffRole.SUPER_ADMIN -> stringResource(R.string.staff_role_super_admin)
                        }
                        Surface(
                            onClick = { viewModel.selectRole(role) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) colors.surfaceCard else colors.surfaceSubtle,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) colors.transitAccent else colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            val roleTitle = when (uiState.selectedRole) {
                StaffRole.DRIVER -> stringResource(R.string.driver_portal_title)
                StaffRole.BUS_ADMIN -> stringResource(R.string.bus_admin_portal_title)
                StaffRole.SUPER_ADMIN -> stringResource(R.string.super_admin_portal_title)
            }
            val roleDescription = when (uiState.selectedRole) {
                StaffRole.DRIVER -> "Broadcast live 90-minute traffic, breakdown, or roadblock alerts to commuters."
                StaffRole.BUS_ADMIN -> "Manage route trips, adjust stop-by-stop timings, and publish schedule updates."
                StaffRole.SUPER_ADMIN -> "Control fleet registry, trackerHashId assignments, and staff access."
            }
            val roleIcon = when (uiState.selectedRole) {
                StaffRole.DRIVER -> Icons.Default.DirectionsBus
                StaffRole.BUS_ADMIN -> Icons.Default.AdminPanelSettings
                StaffRole.SUPER_ADMIN -> Icons.Default.Security
            }

            // Role Header Card (10.dp surfaceCard, zero resting border)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surfaceCard,
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.transitAccentContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = roleIcon,
                                contentDescription = null,
                                tint = colors.transitAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = roleTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = roleDescription,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = colors.inkSecondary
                        )
                    }
                }
            }

            val identifierLabel = when (uiState.selectedRole) {
                StaffRole.DRIVER -> stringResource(R.string.staff_label_bus_number)
                StaffRole.BUS_ADMIN -> stringResource(R.string.staff_label_staff_id)
                StaffRole.SUPER_ADMIN -> stringResource(R.string.staff_label_admin_id)
            }
            val identifierPlaceholder = when (uiState.selectedRole) {
                StaffRole.DRIVER -> "e.g., KA-19-F-1201"
                StaffRole.BUS_ADMIN -> "e.g., ADM001"
                StaffRole.SUPER_ADMIN -> "e.g., SUP001"
            }

            // Login Form Card (10.dp surfaceCard, zero resting border)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surfaceCard,
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.identifierInput,
                        onValueChange = viewModel::onIdentifierChange,
                        label = { Text(identifierLabel) },
                        placeholder = { Text(identifierPlaceholder) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (uiState.selectedRole == StaffRole.DRIVER) {
                                    Icons.Default.DirectionsBus
                                } else {
                                    Icons.Default.Badge
                                },
                                contentDescription = null
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    OutlinedTextField(
                        value = uiState.pinInput,
                        onValueChange = viewModel::onPinChange,
                        label = { Text(stringResource(R.string.staff_label_pin)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = null)
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { pinVisible = !pinVisible },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = if (pinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (pinVisible) "Hide PIN" else "Show PIN"
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (pinVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { triggerLogin() }),
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    uiState.authError?.let { error ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.statusAlertContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = error,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.statusAlert,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { triggerLogin() },
                        enabled = !uiState.isAuthenticating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.transitAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(8.dp)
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
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
