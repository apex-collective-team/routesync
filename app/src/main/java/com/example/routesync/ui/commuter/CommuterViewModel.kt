package com.example.routesync.ui.commuter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.data.repository.TransitRepository
import com.example.routesync.domain.alarm.ReminderScheduler
import com.example.routesync.domain.alarm.ReminderToggleResult
import com.example.routesync.domain.engine.ArrivalWindowCalculator
import com.example.routesync.domain.engine.BusPositionInterpolator
import com.example.routesync.domain.model.ActiveDriverAlert
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.BusTripUi
import com.example.routesync.domain.model.RouteOverview
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.domain.model.StopTimetableItem
import com.example.routesync.domain.model.TrackedBusUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime

class CommuterViewModel(
    private val transitRepository: TransitRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val _selectedRouteId = MutableStateFlow<String?>(null)
    private val _selectedDirection = MutableStateFlow(TripEntity.DIRECTION_TO_CAMPUS)
    private val _selectedStopId = MutableStateFlow<String?>(null)
    private val _trackedTripId = MutableStateFlow<String?>(null)
    private val _activeAlerts = MutableStateFlow<Map<String, ActiveDriverAlert>>(emptyMap())
    private val _timetableStop = MutableStateFlow<StopPoint?>(null)
    private val _clockSeconds = MutableStateFlow(TimeFormatUtils.toSecondsFromMidnight(LocalTime.now()))

    init {
        // Ensure initial database seeding runs if empty, then silently check Firestore schedule_version
        viewModelScope.launch {
            transitRepository.seedDatabaseIfEmpty()
            transitRepository.syncScheduleIfNeeded()
        }

        // Observe live 90-minute auto-expiring driver alerts from Firestore
        viewModelScope.launch {
            transitRepository.observeActiveDriverAlerts().collect { alerts ->
                val nowMs = System.currentTimeMillis()
                _activeAlerts.value = alerts
                    .filter { !it.isExpired(nowMs) }
                    .associateBy { it.busId }
            }
        }

        // 15-second background clock ticker keeps arrival windows and status pills up-to-date while app is open
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                _clockSeconds.value = TimeFormatUtils.toSecondsFromMidnight(LocalTime.now())
                val nowMs = System.currentTimeMillis()
                val current = _activeAlerts.value
                if (current.values.any { it.isExpired(nowMs) }) {
                    _activeAlerts.value = current.filterValues { !it.isExpired(nowMs) }
                }
            }
        }

        // Restore last remembered direction & route
        viewModelScope.launch {
            transitRepository.lastDirection.collect { savedDir ->
                if (_selectedDirection.value != savedDir) {
                    _selectedDirection.value = savedDir
                }
            }
        }
        viewModelScope.launch {
            transitRepository.lastRouteId.collect { savedRouteId ->
                if (_selectedRouteId.value == null && !savedRouteId.isNullOrEmpty()) {
                    _selectedRouteId.value = savedRouteId
                }
            }
        }
    }

    // Pairs routes with user-saved favourites
    private data class RoutesAndFavourites(
        val routes: List<RouteOverview>,
        val savedFavourites: List<SavedFavouriteUi>
    )

    private val routesFlow: Flow<RoutesAndFavourites> = combine(
        transitRepository.getAllRoutes(),
        transitRepository.getAllFavourites()
    ) { routes, favourites ->
        val overviews = routes.map { route ->
            val isFav = favourites.any { it.routeId == route.routeId }
            RouteOverview(
                routeId = route.routeId,
                routeCode = route.routeCode,
                name = route.name,
                outboundLabel = route.outboundLabel,
                inboundLabel = route.inboundLabel,
                corridorTag = route.corridorTag,
                isFavourite = isFav
            )
        }

        val favUis = favourites.mapNotNull { fav ->
            val matchedRoute = overviews.firstOrNull { it.routeId == fav.routeId } ?: return@mapNotNull null
            val isToCampus = fav.direction == TripEntity.DIRECTION_TO_CAMPUS
            val dirLabel = if (isToCampus) "To Campus" else "From Campus"
            SavedFavouriteUi(
                favId = fav.favId,
                routeId = fav.routeId,
                routeCode = matchedRoute.routeCode,
                routeName = matchedRoute.name,
                direction = fav.direction,
                label = "${matchedRoute.routeCode} • $dirLabel"
            )
        }

        RoutesAndFavourites(routes = overviews, savedFavourites = favUis)
    }

    private data class RouteSelection(
        val routeId: String,
        val direction: String,
        val stopId: String?
    )

    private val routeSelectionFlow: Flow<RouteSelection> = combine(
        _selectedRouteId,
        _selectedDirection,
        _selectedStopId
    ) { routeId, direction, stopId ->
        RouteSelection(routeId = routeId.orEmpty(), direction = direction, stopId = stopId)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<CommuterUiState> = combine(
        routesFlow,
        routeSelectionFlow,
        _trackedTripId,
        _timetableStop,
        _clockSeconds
    ) { routesAndFavs, selection, trackedId, timetableStop, nowSeconds ->
        val activeRouteId = if (selection.routeId.isNotEmpty()) {
            selection.routeId
        } else {
            routesAndFavs.routes.firstOrNull()?.routeId.orEmpty()
        }

        MergedStateInputs(
            routes = routesAndFavs.routes,
            savedFavourites = routesAndFavs.savedFavourites,
            routeId = activeRouteId,
            direction = selection.direction,
            stopId = selection.stopId,
            trackedId = trackedId,
            timetableStop = timetableStop,
            nowSeconds = nowSeconds
        )
    }.flatMapLatest { inputs ->
        if (inputs.routes.isEmpty() || inputs.routeId.isEmpty()) {
            flow {
                emit(
                    CommuterUiState(
                        isLoading = false,
                        routes = inputs.routes,
                        savedFavourites = inputs.savedFavourites
                    )
                )
            }
        } else {
            val timetableFlow: Flow<List<StopTimetableItem>> = if (inputs.timetableStop != null) {
                transitRepository.getTimetableForStop(inputs.timetableStop.stopId).combine(
                    _activeAlerts
                ) { rows, alerts ->
                    rows.map { row ->
                        val scheduledSec = row.arrivalMinutes * 60
                        val windowEnd = scheduledSec + TransitConfig.ARRIVAL_WINDOW_HALF_SECONDS
                        val alert = alerts[row.busId]?.takeIf { !it.isExpired() }

                        val status = when {
                            alert != null -> BusStatus.DELAYED
                            inputs.nowSeconds > windowEnd -> BusStatus.DEPARTED
                            inputs.nowSeconds >= scheduledSec - TransitConfig.ARRIVAL_WINDOW_HALF_SECONDS -> BusStatus.NEXT_WINDOW
                            else -> BusStatus.UPCOMING
                        }

                        StopTimetableItem(
                            tripId = row.tripId,
                            routeId = row.routeId,
                            routeName = row.routeName,
                            routeCode = row.routeCode,
                            busId = row.busId,
                            busNumber = row.busNumber,
                            busDisplayName = row.busDisplayName,
                            direction = row.direction,
                            arrivalMinutes = row.arrivalMinutes,
                            formattedArrivalTime = TimeFormatUtils.formatArrivalWindow(row.arrivalMinutes),
                            status = status,
                            countdownText = TimeFormatUtils.formatCountdown(row.arrivalMinutes, inputs.nowSeconds),
                            stopOrder = row.stopOrder,
                            stopId = row.stopId,
                            stopName = row.stopName
                        )
                    }
                }
            } else {
                flow { emit(emptyList()) }
            }

            combine(
                transitRepository.getStopsForRoute(inputs.routeId, inputs.direction),
                transitRepository.getTripCalculationInputs(inputs.routeId, inputs.direction, inputs.stopId),
                transitRepository.isFavourite(inputs.routeId, inputs.direction),
                timetableFlow,
                _activeAlerts
            ) { stops, tripInputs, isFav, timetableItems, activeAlerts ->
                val nowMs = System.currentTimeMillis()
                val unexpiredAlerts = activeAlerts.filterValues { !it.isExpired(nowMs) }

                val calcResult = ArrivalWindowCalculator.calculate(
                    trips = tripInputs,
                    nowSeconds = inputs.nowSeconds,
                    activeAlerts = unexpiredAlerts
                )

                val trackedTrip = inputs.trackedId?.let { trackedId ->
                    calcResult.trips.firstOrNull { it.tripId == trackedId }
                }

                val trackedBusUi = trackedTrip?.let { trip ->
                    val stopsForTrip = trip.stopTimes.ifEmpty { stops }
                    val pos = BusPositionInterpolator.interpolate(stopsForTrip, inputs.nowSeconds)
                    pos?.let { positionState ->
                        TrackedBusUi(
                            tripId = trip.tripId,
                            busId = trip.busId,
                            busDisplayName = trip.busDisplayName,
                            busNumber = trip.busNumber,
                            trackerHashId = trip.trackerHashId,
                            routeCode = trip.routeCode,
                            positionState = positionState,
                            routeStops = stops
                        )
                    }
                }

                CommuterUiState(
                    isLoading = false,
                    routes = inputs.routes,
                    savedFavourites = inputs.savedFavourites,
                    selectedRouteId = inputs.routeId,
                    selectedDirection = inputs.direction,
                    stops = stops,
                    selectedStopId = inputs.stopId,
                    trips = calcResult.trips,
                    nextBusSummary = calcResult.nextBusSummary,
                    isFavourite = isFav,
                    trackedTripId = inputs.trackedId,
                    trackedBus = trackedBusUi,
                    activeAlerts = unexpiredAlerts,
                    timetableStop = inputs.timetableStop,
                    timetableRows = timetableItems,
                    isTimetableLoading = false
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CommuterUiState(isLoading = true)
    )

    fun selectRoute(routeId: String) {
        _selectedRouteId.value = routeId
        _selectedStopId.value = null
        _trackedTripId.value = null
        viewModelScope.launch {
            transitRepository.setLastRouteId(routeId)
        }
    }

    fun selectFavourite(routeId: String, direction: String) {
        _selectedRouteId.value = routeId
        _selectedDirection.value = direction
        _selectedStopId.value = null
        _trackedTripId.value = null
        viewModelScope.launch {
            transitRepository.setLastRouteId(routeId)
            transitRepository.setLastDirection(direction)
        }
    }

    fun swapDirection() {
        val newDir = if (_selectedDirection.value == TripEntity.DIRECTION_TO_CAMPUS) {
            TripEntity.DIRECTION_FROM_CAMPUS
        } else {
            TripEntity.DIRECTION_TO_CAMPUS
        }
        _selectedDirection.value = newDir
        _selectedStopId.value = null
        _trackedTripId.value = null
        viewModelScope.launch {
            transitRepository.setLastDirection(newDir)
        }
    }

    fun selectStop(stopId: String?) {
        _selectedStopId.value = stopId
    }

    fun openStopTimetable(stop: StopPoint) {
        _timetableStop.value = stop
    }

    fun closeStopTimetable() {
        _timetableStop.value = null
    }

    fun toggleTrackedBus(tripId: String) {
        _trackedTripId.value = if (_trackedTripId.value == tripId) null else tripId
    }

    fun stopTracking() {
        _trackedTripId.value = null
    }

    fun tickSimulation() {
        _clockSeconds.value = TimeFormatUtils.toSecondsFromMidnight(LocalTime.now())
    }

    suspend fun syncScheduleNow(): Boolean {
        return transitRepository.syncScheduleIfNeeded(force = false)
    }

    fun toggleFavourite() {
        val routeId = uiState.value.selectedRouteId
        val direction = uiState.value.selectedDirection
        if (routeId.isEmpty()) return
        val currentFav = uiState.value.isFavourite
        viewModelScope.launch {
            transitRepository.setFavourite(routeId, direction, !currentFav)
        }
    }

    suspend fun toggleReminder(trip: BusTripUi, stopName: String): ReminderToggleResult {
        val stopId = _selectedStopId.value ?: trip.stopTimes.firstOrNull()?.stopId ?: "origin"
        return reminderScheduler.toggleReminder(trip, stopId, stopName)
    }

    companion object {
        fun factory(
            transitRepository: TransitRepository,
            reminderScheduler: ReminderScheduler
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CommuterViewModel(transitRepository, reminderScheduler) as T
            }
        }
    }
}

private data class MergedStateInputs(
    val routes: List<RouteOverview>,
    val savedFavourites: List<SavedFavouriteUi>,
    val routeId: String,
    val direction: String,
    val stopId: String?,
    val trackedId: String?,
    val timetableStop: StopPoint?,
    val nowSeconds: Int
)
