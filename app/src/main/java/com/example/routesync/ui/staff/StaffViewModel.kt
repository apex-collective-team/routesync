package com.example.routesync.ui.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.data.local.entity.BusEntity
import com.example.routesync.data.local.entity.RouteEntity
import com.example.routesync.data.local.entity.StaffAccountEntity
import com.example.routesync.data.local.entity.StopEntity
import com.example.routesync.data.local.entity.StopTimeEntity
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.data.repository.TransitRepository
import com.example.routesync.domain.model.ActiveDriverAlert
import com.example.routesync.domain.model.StopPoint
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class StaffRole(val entityRole: String) {
    DRIVER(StaffAccountEntity.ROLE_DRIVER),
    BUS_ADMIN(StaffAccountEntity.ROLE_BUS_ADMIN),
    SUPER_ADMIN(StaffAccountEntity.ROLE_SUPER_ADMIN)
}

data class AdminStopTiming(
    val stopId: String,
    val stopName: String,
    val stopOrder: Int,
    val arrivalMinutes: Int
)

data class AdminTripRow(
    val tripId: String,
    val busId: String,
    val busNumber: String,
    val busDisplayName: String,
    val routeId: String,
    val direction: String,
    val departureMinutes: Int,
    val stopTimes: List<AdminStopTiming>
)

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
    val actionMessage: String? = null,
    // Admin & Fleet Catalog State (Phase 09)
    val scheduleVersion: Long = TransitConfig.LOCAL_SEED_VERSION,
    val routes: List<RouteEntity> = emptyList(),
    val buses: List<BusEntity> = emptyList(),
    val allStops: List<StopEntity> = emptyList(),
    val staffAccounts: List<StaffAccountEntity> = emptyList(),
    val selectedAdminRouteId: String = "",
    val selectedAdminDirection: String = TripEntity.DIRECTION_TO_CAMPUS,
    val adminRouteStops: List<StopPoint> = emptyList(),
    val adminTrips: List<AdminTripRow> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class StaffViewModel(
    private val transitRepository: TransitRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StaffUiState())
    val uiState: StateFlow<StaffUiState> = _uiState.asStateFlow()

    private val _latestAlerts = MutableStateFlow<List<ActiveDriverAlert>>(emptyList())
    private val _adminRouteSelection = MutableStateFlow("" to TripEntity.DIRECTION_TO_CAMPUS)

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

        // Keep routes, buses, stops, staff accounts, and scheduleVersion synchronized for Admin portals
        viewModelScope.launch {
            combine(
                transitRepository.getAllRoutes(),
                transitRepository.getAllBuses(),
                transitRepository.getAllStops(),
                transitRepository.getAllStaffAccounts(),
                transitRepository.scheduleVersion
            ) { routes, buses, stops, staff, version ->
                AdminCatalogSnapshot(routes, buses, stops, staff, version)
            }.collect { snap ->
                val currentRouteId = _adminRouteSelection.value.first
                val effectiveRouteId = if (currentRouteId.isNotEmpty() && snap.routes.any { it.routeId == currentRouteId }) {
                    currentRouteId
                } else {
                    snap.routes.firstOrNull()?.routeId.orEmpty()
                }
                if (effectiveRouteId != currentRouteId) {
                    _adminRouteSelection.value = effectiveRouteId to _adminRouteSelection.value.second
                }
                _uiState.update { state ->
                    state.copy(
                        routes = snap.routes,
                        buses = snap.buses,
                        allStops = snap.stops,
                        staffAccounts = snap.staffAccounts,
                        scheduleVersion = snap.version,
                        selectedAdminRouteId = effectiveRouteId
                    )
                }
            }
        }

        // Reactive Bus Admin trip list & ordered stop list for the selected route/direction
        viewModelScope.launch {
            _adminRouteSelection.flatMapLatest { (routeId, direction) ->
                if (routeId.isEmpty()) {
                    flowOf(emptyList<StopPoint>() to emptyList<AdminTripRow>())
                } else {
                    combine(
                        transitRepository.getStopsForRoute(routeId, direction),
                        transitRepository.getTripsWithBusAndRoute(routeId, direction),
                        transitRepository.getStopTimesForRoute(routeId, direction),
                        transitRepository.getAllStops()
                    ) { routeStops, tripsWithBus, stopTimes, allStops ->
                        val stopNameById = allStops.associate { it.stopId to it.name }
                        val stopTimesByTrip = stopTimes.groupBy { it.tripId }

                        val rows = tripsWithBus.map { trip ->
                            val orderedStops = stopTimesByTrip[trip.tripId]
                                .orEmpty()
                                .sortedBy { it.stopOrder }
                                .map { st ->
                                    AdminStopTiming(
                                        stopId = st.stopId,
                                        stopName = stopNameById[st.stopId] ?: st.stopId,
                                        stopOrder = st.stopOrder,
                                        arrivalMinutes = st.arrivalMinutes
                                    )
                                }
                            AdminTripRow(
                                tripId = trip.tripId,
                                busId = trip.busId,
                                busNumber = trip.busNumber,
                                busDisplayName = trip.busDisplayName,
                                routeId = trip.routeId,
                                direction = trip.direction,
                                departureMinutes = trip.departureMinutes,
                                stopTimes = orderedStops
                            )
                        }
                        routeStops to rows
                    }
                }
            }.collect { (routeStops, tripRows) ->
                _uiState.update {
                    it.copy(
                        adminRouteStops = routeStops,
                        adminTrips = tripRows
                    )
                }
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

    // --- Driver Portal Actions (Phase 08) ---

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

    /**
     * Adjusts the active driver alert's expiry by [deltaMinutes], clamped between
     * 5 minutes and 180 minutes from now, immediately updating the UI badge and syncing to Firestore.
     */
    fun adjustAlertDuration(deltaMinutes: Int) {
        val currentAlert = _uiState.value.activeDriverAlert ?: return
        val nowMs = System.currentTimeMillis()
        if (currentAlert.isExpired(nowMs)) return

        val minExpiresAtMs = nowMs + TransitConfig.MIN_DRIVER_ALERT_DURATION_MS
        val maxExpiresAtMs = nowMs + TransitConfig.MAX_DRIVER_ALERT_DURATION_MS
        val adjustedExpiresAtMs = (currentAlert.expiresAtMs + deltaMinutes * 60_000L)
            .coerceIn(minExpiresAtMs, maxExpiresAtMs)
        val updatedAlert = currentAlert.copy(expiresAtMs = adjustedExpiresAtMs)

        _uiState.update {
            it.copy(
                activeDriverAlert = updatedAlert,
                isActionInProgress = true,
                actionMessage = null
            )
        }

        viewModelScope.launch {
            val result = transitRepository.postDriverAlert(updatedAlert)
            _uiState.update { state ->
                if (result.isSuccess) {
                    state.copy(isActionInProgress = false)
                } else {
                    state.copy(
                        isActionInProgress = false,
                        activeDriverAlert = currentAlert,
                        actionMessage = result.exceptionOrNull()?.message
                            ?: "Unable to update alert duration. Check internet connection."
                    )
                }
            }
        }
    }

    // --- Bus Admin Actions (Phase 09) ---

    fun selectAdminRoute(routeId: String) {
        _adminRouteSelection.value = routeId to _adminRouteSelection.value.second
        _uiState.update { it.copy(selectedAdminRouteId = routeId) }
    }

    fun swapAdminDirection() {
        val newDir = if (_adminRouteSelection.value.second == TripEntity.DIRECTION_TO_CAMPUS) {
            TripEntity.DIRECTION_FROM_CAMPUS
        } else {
            TripEntity.DIRECTION_TO_CAMPUS
        }
        _adminRouteSelection.value = _adminRouteSelection.value.first to newDir
        _uiState.update { it.copy(selectedAdminDirection = newDir) }
    }

    /**
     * Validates stop timings (strictly ascending) and saves & publishes the trip.
     * Returns an inline validation error message if invalid, or null if submitted.
     */
    fun saveAdminTrip(
        existingTripId: String?,
        busId: String,
        stopTimings: List<AdminStopTiming>,
        onSuccess: () -> Unit
    ): String? {
        if (busId.isBlank()) return "Please select a bus."
        if (stopTimings.size < 2) return "A trip must have at least 2 stops."

        val ordered = stopTimings.sortedBy { it.stopOrder }
        for (i in 1 until ordered.size) {
            val prev = ordered[i - 1]
            val curr = ordered[i]
            if (curr.arrivalMinutes <= prev.arrivalMinutes) {
                return "${curr.stopName} (${TimeFormatUtils.minutesTo12Hour(curr.arrivalMinutes)}) " +
                    "must be after ${prev.stopName} (${TimeFormatUtils.minutesTo12Hour(prev.arrivalMinutes)})."
            }
        }

        val routeId = _uiState.value.selectedAdminRouteId
        val direction = _uiState.value.selectedAdminDirection
        val updatedBy = _uiState.value.loggedInStaff?.staffId ?: "BUS_ADMIN"
        val tripId = existingTripId?.takeIf { it.isNotBlank() }
            ?: "trip_${routeId}_${UUID.randomUUID().toString().take(8)}"

        val tripEntity = TripEntity(
            tripId = tripId,
            busId = busId,
            routeId = routeId,
            direction = direction,
            departureMinutes = ordered.first().arrivalMinutes,
            isActive = true
        )
        val stopTimeEntities = ordered.mapIndexed { index, item ->
            StopTimeEntity(
                tripId = tripId,
                stopId = item.stopId,
                stopOrder = index + 1,
                arrivalMinutes = item.arrivalMinutes
            )
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true, actionMessage = null) }
            val outcome = transitRepository.saveTripWithStopTimes(tripEntity, stopTimeEntities, updatedBy)
            _uiState.update {
                it.copy(
                    isActionInProgress = false,
                    actionMessage = outcome.message
                )
            }
            onSuccess()
        }
        return null
    }

    fun deleteAdminTrip(tripId: String) {
        val updatedBy = _uiState.value.loggedInStaff?.staffId ?: "BUS_ADMIN"
        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true, actionMessage = null) }
            val outcome = transitRepository.deleteTrip(tripId, updatedBy)
            _uiState.update {
                it.copy(
                    isActionInProgress = false,
                    actionMessage = outcome.message
                )
            }
        }
    }

    // --- Super Admin Actions (Phase 09) ---

    fun syncLocalSeedToCloud() {
        val updatedBy = _uiState.value.loggedInStaff?.staffId ?: "SUPER_ADMIN"
        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true, actionMessage = null) }
            val result = transitRepository.syncLocalSeedToCloud(updatedBy)
            _uiState.update { state ->
                if (result.isSuccess) {
                    val ver = result.getOrNull() ?: 1L
                    state.copy(
                        isActionInProgress = false,
                        actionMessage = "Local catalog synced to cloud (v$ver)."
                    )
                } else {
                    state.copy(
                        isActionInProgress = false,
                        actionMessage = result.exceptionOrNull()?.message
                            ?: "Failed to sync catalog to Firestore."
                    )
                }
            }
        }
    }

    fun saveBus(
        existingBusId: String?,
        busNumber: String,
        displayName: String,
        trackerHashId: String,
        onSuccess: () -> Unit
    ): String? {
        val cleanNumber = busNumber.trim()
        val cleanName = displayName.trim()
        val cleanTracker = trackerHashId.trim()

        if (cleanNumber.isEmpty()) return "Bus number cannot be empty."
        if (cleanName.isEmpty()) return "Bus display name cannot be empty."
        if (cleanTracker.isEmpty()) return "Tracker Hash ID cannot be empty."

        val duplicateTracker = _uiState.value.buses.any {
            it.trackerHashId.equals(cleanTracker, ignoreCase = true) && it.busId != existingBusId
        }
        if (duplicateTracker) return "Tracker Hash ID '$cleanTracker' is already assigned to another bus."

        val busId = existingBusId?.takeIf { it.isNotBlank() }
            ?: "bus_${UUID.randomUUID().toString().take(8)}"
        val bus = BusEntity(
            busId = busId,
            busNumber = cleanNumber,
            displayName = cleanName,
            trackerHashId = cleanTracker,
            isActive = true
        )
        val updatedBy = _uiState.value.loggedInStaff?.staffId ?: "SUPER_ADMIN"

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true, actionMessage = null) }
            val outcome = transitRepository.saveBus(bus, updatedBy)
            _uiState.update {
                it.copy(
                    isActionInProgress = false,
                    actionMessage = outcome.message
                )
            }
            onSuccess()
        }
        return null
    }

    fun deleteBus(busId: String) {
        val updatedBy = _uiState.value.loggedInStaff?.staffId ?: "SUPER_ADMIN"
        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true, actionMessage = null) }
            val outcome = transitRepository.deleteBus(busId, updatedBy)
            _uiState.update {
                it.copy(
                    isActionInProgress = false,
                    actionMessage = outcome.message
                )
            }
        }
    }

    fun saveStaffAccount(
        staffId: String,
        displayName: String,
        role: String,
        assignedBusId: String?,
        pin: String,
        onSuccess: () -> Unit
    ): String? {
        val cleanId = staffId.trim()
        val cleanName = displayName.trim()
        val cleanPin = pin.trim()

        if (cleanId.isEmpty()) return "Staff ID cannot be empty."
        if (cleanName.isEmpty()) return "Display name cannot be empty."
        if (cleanPin.length != 4 || cleanPin.any { !it.isDigit() }) {
            return "PIN must be exactly 4 digits."
        }
        if (role == StaffAccountEntity.ROLE_DRIVER && assignedBusId.isNullOrBlank()) {
            return "Please assign a bus to this Driver account."
        }

        val account = StaffAccountEntity(
            staffId = cleanId,
            pin = cleanPin,
            role = role,
            assignedBusId = if (role == StaffAccountEntity.ROLE_DRIVER) assignedBusId else null,
            displayName = cleanName,
            isActive = true
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true, actionMessage = null) }
            val outcome = transitRepository.saveStaffAccount(account)
            _uiState.update {
                it.copy(
                    isActionInProgress = false,
                    actionMessage = outcome.message
                )
            }
            onSuccess()
        }
        return null
    }

    fun deleteStaffAccount(staffId: String) {
        if (staffId == _uiState.value.loggedInStaff?.staffId) {
            _uiState.update { it.copy(actionMessage = "Cannot delete the currently signed-in account.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true, actionMessage = null) }
            val outcome = transitRepository.deleteStaffAccount(staffId)
            _uiState.update {
                it.copy(
                    isActionInProgress = false,
                    actionMessage = outcome.message
                )
            }
        }
    }

    fun logout() {
        _uiState.update { state ->
            StaffUiState(
                selectedRole = state.selectedRole,
                scheduleVersion = state.scheduleVersion,
                routes = state.routes,
                buses = state.buses,
                allStops = state.allStops,
                staffAccounts = state.staffAccounts,
                selectedAdminRouteId = state.selectedAdminRouteId,
                selectedAdminDirection = state.selectedAdminDirection,
                adminRouteStops = state.adminRouteStops,
                adminTrips = state.adminTrips
            )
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

private data class AdminCatalogSnapshot(
    val routes: List<RouteEntity>,
    val buses: List<BusEntity>,
    val stops: List<StopEntity>,
    val staffAccounts: List<StaffAccountEntity>,
    val version: Long
)
