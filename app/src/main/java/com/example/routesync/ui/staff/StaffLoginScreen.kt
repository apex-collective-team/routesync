package com.example.routesync.ui.staff

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.routesync.ui.theme.RouteSyncMotion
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
        focusedBorderColor = colors.inkSecondary,
        unfocusedBorderColor = colors.hairlineBorder,
        focusedLabelColor = colors.inkPrimary,
        unfocusedLabelColor = colors.inkSecondary,
        focusedTextColor = colors.inkPrimary,
        unfocusedTextColor = colors.inkPrimary,
        focusedPlaceholderColor = colors.inkMuted,
        unfocusedPlaceholderColor = colors.inkMuted,
        focusedLeadingIconColor = colors.inkSecondary,
        unfocusedLeadingIconColor = colors.inkMuted,
        focusedTrailingIconColor = colors.inkSecondary,
        unfocusedTrailingIconColor = colors.inkSecondary,
        cursorColor = colors.primaryActionContainer,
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
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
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
            // Segmented Role Tab Selector (12.dp outer, 4.dp padding, 8.dp inner tabs)
            Surface(
                shape = RoundedCornerShape(12.dp),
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
                        val tabBg by animateColorAsState(
                            targetValue = if (isSelected) colors.surfaceCard else colors.surfaceSubtle,
                            animationSpec = RouteSyncMotion.feedbackTween(),
                            label = "login_tab_bg"
                        )
                        val tabFg by animateColorAsState(
                            targetValue = if (isSelected) colors.inkPrimary else colors.inkSecondary,
                            animationSpec = RouteSyncMotion.feedbackTween(),
                            label = "login_tab_fg"
                        )
                        Surface(
                            onClick = { viewModel.selectRole(role) },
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
                                    text = label,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = tabFg,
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
                StaffRole.DRIVER -> "Broadcast live 90-minute traffic, breakdown, or roadblock alerts to commuters"
                StaffRole.BUS_ADMIN -> "Manage route trips, adjust stop-by-stop timings, and publish schedule updates"
                StaffRole.SUPER_ADMIN -> "Control fleet registry, tracker codes, and staff access"
            }

            // Role Header Card (16.dp surfaceCard, zero decorative icon, zero resting border)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surfaceCard,
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = roleTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkPrimary
                    )
                    Text(
                        text = roleDescription,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = colors.inkSecondary
                    )
                }
            }

            val identifierLabel = when (uiState.selectedRole) {
                StaffRole.DRIVER -> stringResource(R.string.staff_label_bus_number)
                StaffRole.BUS_ADMIN -> stringResource(R.string.staff_label_staff_id)
                StaffRole.SUPER_ADMIN -> stringResource(R.string.staff_label_admin_id)
            }
            val identifierPlaceholder = when (uiState.selectedRole) {
                StaffRole.DRIVER -> "KA-19-F-1201"
                StaffRole.BUS_ADMIN -> "ADM001"
                StaffRole.SUPER_ADMIN -> "SUP001"
            }

            // Login Form Card (16.dp outer, 8.dp padding, 8.dp inner fields/button)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surfaceCard,
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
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
                                    Icons.Outlined.DirectionsBus
                                } else {
                                    Icons.Outlined.Badge
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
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
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { pinVisible = !pinVisible },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = if (pinVisible) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = if (pinVisible) "Hide PIN" else "Show PIN",
                                    modifier = Modifier.size(18.dp)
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
                            containerColor = colors.primaryActionContainer,
                            contentColor = colors.primaryActionInk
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
                                color = colors.primaryActionInk
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.staff_login_sign_in),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}
