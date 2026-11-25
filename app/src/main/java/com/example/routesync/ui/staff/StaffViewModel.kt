package com.example.routesync.ui.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.data.local.entity.BusEntity
import com.example.routesync.data.local.entity.StaffAccountEntity
import com.example.routesync.data.repository.TransitRepository
import com.example.routesync.domain.model.ActiveDriverAlert
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StaffRole(val entityRole: String) {
    DRIVER(StaffAccountEntity.ROLE_DRIVER),
    BUS_ADMIN(StaffAccountEntity.ROLE_BUS_ADMIN),
    SUPER_ADMIN(StaffAccountEntity.ROLE_SUPER_ADMIN)
}

data class StaffUiState(
    val selectedRole: StaffRole = StaffRole.DRIVER,
    val identifierInput: String = "",
    val pinInput: String = "",
    val isAuthenticating: Boolean = false,
    val isActionInProgress: Boolean = false,
    val authError: String? = null,
    val loggedInStaff: StaffAccountEntity? = null,
    val assignedBus: BusEntity? = null,
    val activeDriverAlert: ActiveDriverAlert? = null,
    val actionMessage: String? = null
)

class StaffViewModel(
    private val transitRepository: TransitRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StaffUiState())
    val uiState: StateFlow<StaffUiState> = _uiState.asStateFlow()

    private val _latestAlerts = MutableStateFlow<List<ActiveDriverAlert>>(emptyList())

    init {
        viewModelScope.launch {
            transitRepository.observeActiveDriverAlerts().collect { alerts ->
                _latestAlerts.value = alerts
                val busId = _uiState.value.assignedBus?.busId ?: return@collect
                val nowMs = System.currentTimeMillis()
                val match = alerts.firstOrNull { it.busId == busId && !it.isExpired(nowMs) }
                _uiState.update { it.copy(activeDriverAlert = match) }
            }
        }
    }

    fun selectRole(role: StaffRole) {
        _uiState.update {
            it.copy(
                selectedRole = role,
                identifierInput = "",
                pinInput = "",
                authError = null,
                actionMessage = null
            )
        }
    }

    fun onIdentifierChange(value: String) {
        _uiState.update { it.copy(identifierInput = value, authError = null) }
    }

    fun onPinChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(pinInput = filtered, authError = null) }
    }

    fun clearActionMessage() {
        _uiState.update { it.copy(actionMessage = null) }
    }

    fun login(onAuthenticated: (StaffRole) -> Unit) {
        val state = _uiState.value
        val identifier = state.identifierInput.trim()
        val pin = state.pinInput.trim()

        if (identifier.isEmpty() || pin.isEmpty()) {
            _uiState.update { it.copy(authError = "Please enter your ID/Bus Number and PIN.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isAuthenticating = true, authError = null, actionMessage = null) }

            val account = when (state.selectedRole) {
                StaffRole.DRIVER -> transitRepository.authenticateDriver(identifier, pin)
                StaffRole.BUS_ADMIN,
                StaffRole.SUPER_ADMIN -> transitRepository.authenticateStaff(
                    staffId = identifier,
                    pin = pin,
                    expectedRole = state.selectedRole.entityRole
                )
            }

            if (account == null) {
                _uiState.update {
                    it.copy(
                        isAuthenticating = false,
                        authError = "Invalid credentials. Check your ID/Bus Number and PIN."
                    )
                }
                return@launch
            }

            val bus = if (state.selectedRole == StaffRole.DRIVER && !account.assignedBusId.isNullOrBlank()) {
                transitRepository.getBusByIdSync(account.assignedBusId)
            } else {
                null
            }

            if (state.selectedRole == StaffRole.DRIVER && bus == null) {
                _uiState.update {
                    it.copy(
                        isAuthenticating = false,
                        authError = "No bus is assigned to this driver account."
                    )
                }
                return@launch
            }

            val nowMs = System.currentTimeMillis()
            val existingAlert = bus?.let { assigned ->
                _latestAlerts.value.firstOrNull { it.busId == assigned.busId && !it.isExpired(nowMs) }
            }

            _uiState.update {
                it.copy(
                    isAuthenticating = false,
                    loggedInStaff = account,
                    assignedBus = bus,
                    activeDriverAlert = existingAlert,
                    authError = null
                )
            }
            onAuthenticated(state.selectedRole)
        }
    }

    fun postDriverAlert(alertType: String, label: String) {
        val bus = _uiState.value.assignedBus ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true, actionMessage = null) }
            val routeId = transitRepository.getPrimaryRouteIdForBusSync(bus.busId).orEmpty()
            val nowMs = System.currentTimeMillis()
            val alert = ActiveDriverAlert(
                busId = bus.busId,
                busNumber = bus.busNumber,
                busDisplayName = bus.displayName,
                routeId = routeId,
                alertType = alertType,
                label = label,
                createdAtMs = nowMs,
                expiresAtMs = nowMs + TransitConfig.DRIVER_ALERT_EXPIRY_MS
            )
            val result = transitRepository.postDriverAlert(alert)
            _uiState.update { state ->
                if (result.isSuccess) {
                    state.copy(
                        isActionInProgress = false,
                        activeDriverAlert = alert,
                        actionMessage = "$label alert sent to commuters (90 min)."
                    )
                } else {
                    state.copy(
                        isActionInProgress = false,
                        actionMessage = result.exceptionOrNull()?.message
                            ?: "Unable to send alert. Check internet connection."
                    )
                }
            }
        }
    }

    fun clearDriverAlert() {
        val bus = _uiState.value.assignedBus ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true, actionMessage = null) }
            val result = transitRepository.clearDriverAlert(bus.busId)
            _uiState.update { state ->
                if (result.isSuccess) {
                    state.copy(
                        isActionInProgress = false,
                        activeDriverAlert = null,
                        actionMessage = "Active alert cleared."
                    )
                } else {
                    state.copy(
                        isActionInProgress = false,
                        actionMessage = result.exceptionOrNull()?.message
                            ?: "Unable to clear alert. Check internet connection."
                    )
                }
            }
        }
    }

    fun logout() {
        _uiState.update {
            StaffUiState(selectedRole = it.selectedRole)
        }
    }

    companion object {
        fun factory(transitRepository: TransitRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StaffViewModel(transitRepository) as T
                }
            }
    }
}
