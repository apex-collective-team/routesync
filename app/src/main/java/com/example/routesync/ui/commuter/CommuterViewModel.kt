package com.example.routesync.ui.commuter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.data.local.dao.TripWithBusAndRoute
import com.example.routesync.data.local.entity.ReminderEntity
import com.example.routesync.data.local.entity.StopEntity
import com.example.routesync.data.local.entity.StopTimeEntity
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.data.repository.TransitRepository
import com.example.routesync.domain.alarm.ReminderScheduler
import com.example.routesync.domain.alarm.ReminderToggleResult
import com.example.routesync.domain.engine.ArrivalWindowCalculator
import com.example.routesync.domain.engine.BusPositionInterpolator
import com.example.routesync.domain.engine.PositionState
import com.example.routesync.domain.engine.TripCalculationInput
import com.example.routesync.domain.model.ActiveDriverAlert
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.BusTripUi
import com.example.routesync.domain.model.RouteOverview
import com.example.routesync.domain.model.RoutePath
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.domain.model.StopTimetableItem
import com.example.routesync.domain.model.StopTimetableRow
import com.example.routesync.domain.model.TrackedBusUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime

class CommuterViewModel(
    private val transitRepository: TransitRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val _selectedRouteId = MutableStateFlow<String?>(null)
    private val _selectedDirection = MutableStateFlow(TripEntity.DIRECTION_TO_CAMPUS)
    private val _selectedFromStop = MutableStateFlow<StopPoint?>(null)
    private val _selectedToStop = MutableStateFlow<StopPoint?>(null)
    private val _draftFromStopId = MutableStateFlow<String?>(null)
    private val _selectedBoardingStopId = MutableStateFlow<String?>(null)
    private val _selectedBoardingStopName = MutableStateFlow<String?>(null)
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

        // Restore last remembered direction & route once on startup
        viewModelScope.launch {
            val savedDir = transitRepository.lastDirection.first()
            _selectedDirection.value = savedDir
        }
        viewModelScope.launch {
            val savedRouteId = transitRepository.lastRouteId.first()
            if (_selectedRouteId.value == null && !savedRouteId.isNullOrEmpty()) {
                _selectedRouteId.value = savedRouteId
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
            if (fav.routeId.startsWith(STOP_PAIR_FAV_PREFIX)) {
                SavedFavouriteUi(
                    favId = fav.favId,
                    routeId = fav.routeId,
                    routeCode = "STOPS",
                    routeName = "Bus Stop Route",
                    direction = fav.direction,
                    label = fav.direction
                )
            } else {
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
        }

        RoutesAndFavourites(routes = overviews, savedFavourites = favUis)
    }

    private data class RouteSelection(
        val routeId: String,
        val direction: String,
        val boardingStopId: String?,
        val boardingStopName: String?,
        val fromStop: StopPoint?,
        val toStop: StopPoint?,
        val draftFromStopId: String?
    )

    private val stopPairFlow: Flow<Triple<StopPoint?, StopPoint?, String?>> = combine(
        _selectedFromStop,
        _selectedToStop,
        _draftFromStopId
    ) { fromStop, toStop, draftFromId ->
        Triple(fromStop, toStop, draftFromId)
    }

    private val routeSelectionFlow: Flow<RouteSelection> = combine(
        _selectedRouteId,
        _selectedDirection,
        _selectedBoardingStopId,
        _selectedBoardingStopName,
        stopPairFlow
    ) { routeId, direction, stopId, stopName, stopPair ->
        RouteSelection(
            routeId = routeId.orEmpty(),
            direction = direction,
            boardingStopId = stopId,
            boardingStopName = stopName,
            fromStop = stopPair.first,
            toStop = stopPair.second,
            draftFromStopId = stopPair.third
        )
    }

    private val globalCatalogFlow: Flow<Pair<List<StopPoint>, List<RoutePath>>> = combine(
        transitRepository.getAllStopPoints(),
        transitRepository.getRoutePaths()
    ) { allStops, routePaths ->
        allStops to routePaths
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val routeCatalogFlow: Flow<RouteCatalogSnapshot> = combine(
        routesFlow,
        routeSelectionFlow
    ) { routesAndFavs, selection ->
        val activeRouteId = if (selection.routeId.isNotEmpty()) {
            selection.routeId
        } else {
            routesAndFavs.routes.firstOrNull()?.routeId.orEmpty()
        }
        RouteQueryKey(
            routes = routesAndFavs.routes,
            savedFavourites = routesAndFavs.savedFavourites,
            routeId = activeRouteId,
            direction = selection.direction,
            boardingStopId = selection.boardingStopId,
            boardingStopName = selection.boardingStopName,
            fromStop = selection.fromStop,
            toStop = selection.toStop,
            draftFromStopId = selection.draftFromStopId
        )
    }.flatMapLatest { key ->
        if (key.routes.isEmpty() || key.routeId.isEmpty()) {
            flowOf(RouteCatalogSnapshot(key = key, isEmptyCatalog = true))
        } else {
            val activeFromStopId = key.fromStop?.stopId
            val activeToStopId = key.toStop?.stopId
            val isStopPairMode = activeFromStopId != null && activeToStopId != null
            val hasAnyCustomStop = activeFromStopId != null || activeToStopId != null

            val isFavFlow = when {
                isStopPairMode -> transitRepository.isFavourite(
                    stopPairFavRouteId(activeFromStopId, activeToStopId),
                    stopPairFavDirection(key.fromStop, key.toStop)
                )
                hasAnyCustomStop -> flowOf(false)
                else -> transitRepository.isFavourite(key.routeId, key.direction)
            }

            val tripInputsFlow = if (isStopPairMode) {
                transitRepository.getTripCalculationInputsBetweenStops(activeFromStopId, activeToStopId)
            } else {
                transitRepository.getTripCalculationInputs(key.routeId, key.direction, key.boardingStopId)
            }

            val draftFromId = key.draftFromStopId ?: activeFromStopId
            val reachableToFlow = if (draftFromId != null) {
                transitRepository.getReachableDestinationStops(draftFromId)
            } else {
                transitRepository.getAllStopPoints()
            }

            combine(
                transitRepository.getStopsForRoute(key.routeId, key.direction),
                tripInputsFlow,
                isFavFlow,
                reachableToFlow
            ) { stops, tripInputs, isFav, reachableToStops ->
                RouteCatalogSnapshot(
                    key = key,
                    isEmptyCatalog = false,
                    stops = stops,
                    tripInputs = tripInputs,
                    isFavourite = isFav,
                    reachableToStops = reachableToStops,
                    draftFromStopId = draftFromId
                )
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val timetableRawFlow: Flow<TimetableRawSnapshot?> = _timetableStop.flatMapLatest { tappedStop ->
        if (tappedStop == null) {
            flowOf(null)
        } else {
            combine(
                transitRepository.getTimetableForStop(tappedStop.stopId),
                transitRepository.getStopTimesForTripsAtStop(tappedStop.stopId),
                transitRepository.getAllStops(),
                transitRepository.getAllReminders()
            ) { rows, tripStopTimes, allStops, reminders ->
                TimetableRawSnapshot(
                    tappedStop = tappedStop,
                    rows = rows,
                    tripStopTimes = tripStopTimes,
                    allStops = allStops,
                    reminders = reminders
                )
            }
        }
    }

    val uiState: StateFlow<CommuterUiState> = combine(
        routeCatalogFlow,
        globalCatalogFlow,
        timetableRawFlow,
        combine(_trackedTripId, _activeAlerts, _clockSeconds, ::Triple)
    ) { catalog, globalCatalog, timetableRaw, liveState ->
        val key = catalog.key
        if (catalog.isEmptyCatalog) {
            return@combine CommuterUiState(
                isLoading = false,
                routes = key.routes,
                savedFavourites = key.savedFavourites
            )
        }

        val (trackedId, activeAlerts, nowSeconds) = liveState
        val (allStops, routePaths) = globalCatalog
        val nowMs = System.currentTimeMillis()
        val unexpiredAlerts = activeAlerts.filterValues { !it.isExpired(nowMs) }

        val activeFromStopId = key.fromStop?.stopId
        val activeToStopId = key.toStop?.stopId
        val isStopPairMode = activeFromStopId != null && activeToStopId != null

        val matchedBoardingStop = key.boardingStopId?.let { bId ->
            catalog.stops.firstOrNull { it.stopId == bId }
        }
        val effectiveBoardingStopId = if (isStopPairMode) activeFromStopId else matchedBoardingStop?.stopId
        val effectiveBoardingStopName = if (isStopPairMode) key.fromStop.name else matchedBoardingStop?.name

        val calcResult = ArrivalWindowCalculator.calculate(
            trips = catalog.tripInputs,
            nowSeconds = nowSeconds,
            activeAlerts = unexpiredAlerts
        )

        val trackedTrip = trackedId?.let { id ->
            calcResult.trips.firstOrNull { it.tripId == id }
        }

        val trackedBusUi = trackedTrip?.let { trip ->
            val stopsById = allStops.associateBy { it.stopId }
            val enrichedTripStops = trip.stopTimes.map { st ->
                val matched = stopsById[st.stopId]
                if (matched != null && (st.name.isBlank() || (st.latitude == 0.0 && st.longitude == 0.0))) {
                    st.copy(
                        name = matched.name,
                        latitude = matched.latitude,
                        longitude = matched.longitude,
                        landmark = matched.landmark
                    )
                } else {
                    st
                }
            }.filter { it.latitude != 0.0 || it.longitude != 0.0 }
            val stopsForTrip = enrichedTripStops.ifEmpty {
                catalog.stops.filter { it.latitude != 0.0 || it.longitude != 0.0 }
            }
            val segmentShapes = transitRepository.getRouteSegmentShapes()
            val pos = BusPositionInterpolator.interpolate(
                stops = stopsForTrip,
                currentTimeSeconds = nowSeconds,
                segmentShapes = segmentShapes
            )
            val anchoredStop = effectiveBoardingStopId?.let { bId ->
                stopsForTrip.firstOrNull { it.stopId == bId }
            }
            val etaToBoardingMin: Int?
            val passedBoardingMin: Int?
            if (anchoredStop != null) {
                val bSec = anchoredStop.arrivalMinutes * 60
                val bWindowEnd = bSec + TransitConfig.ARRIVAL_WINDOW_HALF_SECONDS
                if (nowSeconds <= bWindowEnd) {
                    etaToBoardingMin = TimeFormatUtils.remainingMinutes(bSec, nowSeconds)
                    passedBoardingMin = null
                } else {
                    etaToBoardingMin = null
                    passedBoardingMin = ((nowSeconds - bSec + 30) / 60).coerceAtLeast(1)
                }
            } else {
                etaToBoardingMin = null
                passedBoardingMin = null
            }

            pos?.let { positionState ->
                TrackedBusUi(
                    tripId = trip.tripId,
                    busId = trip.busId,
                    busDisplayName = trip.busDisplayName,
                    busNumber = trip.busNumber,
                    trackerHashId = trip.trackerHashId,
                    routeId = trip.routeId,
                    direction = trip.direction,
                    routeCode = trip.routeCode,
                    positionState = positionState,
                    routeStops = stopsForTrip,
                    routeShapePoints = transitRepository.buildRouteShapePoints(stopsForTrip, segmentShapes),
                    boardingStopName = anchoredStop?.name,
                    etaToBoardingStopMinutes = etaToBoardingMin,
                    passedBoardingStopMinutes = passedBoardingMin
                )
            }
        }

        val timetableItems = timetableRaw?.let { raw ->
            buildTimetableItems(raw, unexpiredAlerts, nowSeconds, nowMs)
        }.orEmpty()

        CommuterUiState(
            isLoading = false,
            routes = key.routes,
            savedFavourites = key.savedFavourites,
            selectedRouteId = key.routeId,
            selectedDirection = key.direction,
            stops = catalog.stops,
            routePaths = routePaths,
            allStops = allStops,
            selectedFromStop = key.fromStop,
            selectedToStop = key.toStop,
            draftFromStopId = catalog.draftFromStopId,
            reachableToStops = catalog.reachableToStops,
            selectedBoardingStopId = effectiveBoardingStopId,
            selectedBoardingStopName = effectiveBoardingStopName,
            trips = calcResult.trips,
            nextBusSummary = calcResult.nextBusSummary,
            isFavourite = catalog.isFavourite,
            trackedTripId = trackedId,
            trackedBus = trackedBusUi,
            activeAlerts = unexpiredAlerts,
            timetableStop = timetableRaw?.tappedStop,
            timetableRows = timetableItems,
            isTimetableLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CommuterUiState(isLoading = true)
    )

    private fun buildTimetableItems(
        raw: TimetableRawSnapshot,
        alerts: Map<String, ActiveDriverAlert>,
        nowSeconds: Int,
        nowMs: Long
    ): List<StopTimetableItem> {
        val stopsById = raw.allStops.associateBy { it.stopId }
        val stopTimesByTrip = raw.tripStopTimes.groupBy { it.tripId }
        val activeReminderKeys = raw.reminders
            .filter { it.isEnabled }
            .map { it.tripId to it.stopId }
            .toSet()
        val standShortName = TimeFormatUtils.shortStopName(raw.tappedStop.name)
        val segmentShapes = transitRepository.getRouteSegmentShapes()

        return raw.rows.map { row ->
            val orderedStopPoints = stopTimesByTrip[row.tripId]
                .orEmpty()
                .sortedBy { it.stopOrder }
                .map { st ->
                    val stopEntity = stopsById[st.stopId]
                    StopPoint(
                        stopId = st.stopId,
                        name = stopEntity?.name.orEmpty(),
                        latitude = stopEntity?.latitude ?: 0.0,
                        longitude = stopEntity?.longitude ?: 0.0,
                        landmark = stopEntity?.landmark.orEmpty(),
                        stopOrder = st.stopOrder,
                        arrivalMinutes = st.arrivalMinutes
                    )
                }

            val originStop = orderedStopPoints.firstOrNull()
            val destStop = orderedStopPoints.lastOrNull()
            val originName = originStop?.name.orEmpty()
            val destName = destStop?.name.orEmpty()
            val originDepartureMinutes = originStop?.arrivalMinutes ?: row.arrivalMinutes
            val originDepartureSec = originDepartureMinutes * 60
            val destArrivalMinutes = destStop?.arrivalMinutes ?: row.arrivalMinutes
            val downstreamStops = orderedStopPoints.filter { it.stopOrder > row.stopOrder }

            val scheduledSec = row.arrivalMinutes * 60
            val windowEnd = scheduledSec + TransitConfig.ARRIVAL_WINDOW_HALF_SECONDS
            val alert = alerts[row.busId]?.takeIf { !it.isExpired(nowMs) }

            val status = when {
                alert != null -> BusStatus.DELAYED
                nowSeconds > windowEnd -> BusStatus.DEPARTED
                nowSeconds >= scheduledSec - TransitConfig.ARRIVAL_WINDOW_HALF_SECONDS -> BusStatus.NEXT_WINDOW
                nowSeconds >= originDepartureSec -> BusStatus.EN_ROUTE
                else -> BusStatus.UPCOMING
            }

            val countdownText = if (nowSeconds < originDepartureSec) {
                val minsUntil = TimeFormatUtils.remainingMinutes(scheduledSec, nowSeconds)
                "In ${TimeFormatUtils.formatDurationCompact(minsUntil)}"
            } else {
                TimeFormatUtils.formatCountdown(row.arrivalMinutes, nowSeconds)
            }

            val posState = BusPositionInterpolator.interpolate(
                stops = orderedStopPoints,
                currentTimeSeconds = nowSeconds,
                segmentShapes = segmentShapes
            )
            val livePositionText = when (posState) {
                is PositionState.AtOrigin ->
                    "At Origin • Departs ${TimeFormatUtils.minutesTo12Hour(originDepartureMinutes)}"
                is PositionState.EnRoute ->
                    "En Route • near ${TimeFormatUtils.shortStopName(posState.prevStopName)}"
                is PositionState.Completed ->
                    "Completed at ${TimeFormatUtils.shortStopName(posState.destStopName)}"
                null -> ""
            }

            val routeEndpointLabel = if (originName.isNotBlank() && destName.isNotBlank()) {
                "${TimeFormatUtils.shortStopName(originName)} → ${TimeFormatUtils.shortStopName(destName)}"
            } else {
                row.routeName
            }

            val formattedWindow = TimeFormatUtils.formatArrivalWindow(row.arrivalMinutes)
            val standArrivalLabel = "$formattedWindow at $standShortName"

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
                formattedArrivalTime = formattedWindow,
                status = status,
                countdownText = countdownText,
                stopOrder = row.stopOrder,
                stopId = row.stopId,
                stopName = row.stopName,
                originStopName = originName,
                destinationStopName = destName,
                routeEndpointLabel = routeEndpointLabel,
                standArrivalLabel = standArrivalLabel,
                livePositionText = livePositionText,
                downstreamStops = downstreamStops,
                destinationArrivalMinutes = destArrivalMinutes,
                isReminded = (row.tripId to raw.tappedStop.stopId) in activeReminderKeys
            )
        }.sortedWith(
            compareBy<StopTimetableItem> { it.status == BusStatus.DEPARTED }
                .thenBy { it.arrivalMinutes }
        )
    }

    fun selectRoute(routeId: String) {
        _selectedRouteId.value = routeId
        _selectedFromStop.value = null
        _selectedToStop.value = null
        _draftFromStopId.value = null
        _trackedTripId.value = null
        viewModelScope.launch {
            transitRepository.setLastRouteId(routeId)
        }
    }

    fun selectFavourite(routeId: String, direction: String) {
        if (routeId.startsWith(STOP_PAIR_FAV_PREFIX)) {
            val parts = routeId.removePrefix(STOP_PAIR_FAV_PREFIX).split("->")
            val fromId = parts.getOrNull(0)
            val toId = parts.getOrNull(1)
            val allStops = uiState.value.allStops
            val fromStop = allStops.firstOrNull { it.stopId == fromId }
            val toStop = allStops.firstOrNull { it.stopId == toId }
            if (fromStop != null && toStop != null) {
                selectFromToStops(fromStop, toStop)
            }
            return
        }
        _selectedRouteId.value = routeId
        _selectedDirection.value = direction
        _selectedFromStop.value = null
        _selectedToStop.value = null
        _draftFromStopId.value = null
        _trackedTripId.value = null
        viewModelScope.launch {
            transitRepository.setLastRouteId(routeId)
            transitRepository.setLastDirection(direction)
        }
    }

    fun swapDirection() {
        val currentFrom = _selectedFromStop.value
        val currentTo = _selectedToStop.value
        if (currentFrom != null && currentTo != null) {
            _selectedFromStop.value = currentTo
            _selectedToStop.value = currentFrom
            _draftFromStopId.value = currentTo.stopId
            _trackedTripId.value = null
            return
        }
        val newDir = if (_selectedDirection.value == TripEntity.DIRECTION_TO_CAMPUS) {
            TripEntity.DIRECTION_FROM_CAMPUS
        } else {
            TripEntity.DIRECTION_TO_CAMPUS
        }
        _selectedDirection.value = newDir
        _trackedTripId.value = null
        viewModelScope.launch {
            transitRepository.setLastDirection(newDir)
        }
    }

    fun setDraftFromStop(stopId: String?) {
        _draftFromStopId.value = stopId
    }

    fun selectFromStop(stop: StopPoint) {
        _selectedFromStop.value = stop
        _draftFromStopId.value = stop.stopId
        if (_selectedToStop.value?.stopId == stop.stopId) {
            _selectedToStop.value = null
        }
        _trackedTripId.value = null
    }

    fun selectToStop(stop: StopPoint) {
        _selectedToStop.value = stop
        if (_selectedFromStop.value?.stopId == stop.stopId) {
            _selectedFromStop.value = null
        }
        _trackedTripId.value = null
    }

    fun selectFromToStops(fromStop: StopPoint, toStop: StopPoint) {
        _selectedFromStop.value = fromStop
        _selectedToStop.value = toStop
        _draftFromStopId.value = fromStop.stopId
        _trackedTripId.value = null
    }

    fun clearFromToStops() {
        _selectedFromStop.value = null
        _selectedToStop.value = null
        _draftFromStopId.value = null
        _trackedTripId.value = null
    }

    fun selectBoardingStop(stopId: String?, stopName: String? = null) {
        _selectedBoardingStopId.value = stopId
        _selectedBoardingStopName.value = stopName
    }

    fun clearBoardingStop() {
        _selectedBoardingStopId.value = null
        _selectedBoardingStopName.value = null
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

    /**
     * Switches both active routeId and direction to match a trip selected in the
     * Bus Stand Timetable sheet, anchors the commuter view to that tapped boarding stop,
     * starts live tracking, and closes the sheet.
     */
    fun trackTripFromTimetable(item: StopTimetableItem) {
        _selectedRouteId.value = item.routeId
        _selectedDirection.value = item.direction
        _selectedBoardingStopId.value = item.stopId
        _selectedBoardingStopName.value = item.stopName
        _trackedTripId.value = item.tripId
        _timetableStop.value = null
        viewModelScope.launch {
            transitRepository.setLastRouteId(item.routeId)
            transitRepository.setLastDirection(item.direction)
        }
    }

    fun tickSimulation() {
        _clockSeconds.value = TimeFormatUtils.toSecondsFromMidnight(LocalTime.now())
    }

    suspend fun syncScheduleNow(): Boolean {
        return transitRepository.syncScheduleIfNeeded(force = false)
    }

    fun toggleFavourite() {
        val fromStop = uiState.value.selectedFromStop
        val toStop = uiState.value.selectedToStop
        val currentFav = uiState.value.isFavourite

        if (fromStop != null && toStop != null) {
            val favRouteId = stopPairFavRouteId(fromStop.stopId, toStop.stopId)
            val favDir = stopPairFavDirection(fromStop, toStop)
            viewModelScope.launch {
                transitRepository.setFavourite(favRouteId, favDir, !currentFav)
            }
            return
        }

        if (fromStop != null || toStop != null) return

        val routeId = uiState.value.selectedRouteId
        val direction = uiState.value.selectedDirection
        if (routeId.isEmpty()) return
        viewModelScope.launch {
            transitRepository.setFavourite(routeId, direction, !currentFav)
        }
    }

    suspend fun toggleReminder(trip: BusTripUi, stopName: String): ReminderToggleResult {
        val state = uiState.value
        val currentStops = state.stops
        val stopId = state.selectedBoardingStopId
            ?: state.selectedFromStop?.stopId
            ?: trip.stopTimes.firstOrNull()?.stopId
            ?: currentStops.firstOrNull()?.stopId
            ?: "origin"
        val resolvedStopName = currentStops.firstOrNull { it.stopId == stopId }?.name?.takeIf { it.isNotBlank() }
            ?: state.allStops.firstOrNull { it.stopId == stopId }?.name?.takeIf { it.isNotBlank() }
            ?: trip.stopTimes.firstOrNull { it.stopId == stopId }?.name?.takeIf { it.isNotBlank() }
            ?: trip.targetStopName.takeIf { it.isNotBlank() }
            ?: stopName
        return reminderScheduler.toggleReminder(trip, stopId, resolvedStopName)
    }

    suspend fun toggleStopReminder(item: StopTimetableItem): ReminderToggleResult {
        val tripUi = BusTripUi(
            tripId = item.tripId,
            busId = item.busId,
            busNumber = item.busNumber,
            busDisplayName = item.busDisplayName,
            routeId = item.routeId,
            routeName = item.routeName,
            routeCode = item.routeCode,
            direction = item.direction,
            departureMinutes = item.arrivalMinutes,
            targetStopArrivalMinutes = item.arrivalMinutes,
            destinationArrivalMinutes = item.destinationArrivalMinutes,
            originStopName = item.originStopName,
            destinationStopName = item.destinationStopName,
            targetStopName = item.stopName,
            isTargetOrigin = false,
            windowStartMinutes = item.arrivalMinutes - 2,
            windowEndMinutes = item.arrivalMinutes + 2,
            windowFormatted = item.formattedArrivalTime,
            status = item.status,
            statusLabel = "",
            countdownText = item.countdownText,
            trackerHashId = ""
        )
        return reminderScheduler.toggleReminder(tripUi, item.stopId, item.stopName)
    }

    companion object {
        private const val STOP_PAIR_FAV_PREFIX = "stop_pair:"

        private fun stopPairFavRouteId(fromStopId: String, toStopId: String): String =
            "$STOP_PAIR_FAV_PREFIX$fromStopId->$toStopId"

        private fun stopPairFavDirection(fromStop: StopPoint, toStop: StopPoint): String =
            "${TimeFormatUtils.shortStopName(fromStop.name)} → ${TimeFormatUtils.shortStopName(toStop.name)}"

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

private data class RouteQueryKey(
    val routes: List<RouteOverview>,
    val savedFavourites: List<SavedFavouriteUi>,
    val routeId: String,
    val direction: String,
    val boardingStopId: String?,
    val boardingStopName: String?,
    val fromStop: StopPoint?,
    val toStop: StopPoint?,
    val draftFromStopId: String?
)

private data class RouteCatalogSnapshot(
    val key: RouteQueryKey,
    val isEmptyCatalog: Boolean,
    val stops: List<StopPoint> = emptyList(),
    val tripInputs: List<TripCalculationInput> = emptyList(),
    val isFavourite: Boolean = false,
    val reachableToStops: List<StopPoint> = emptyList(),
    val draftFromStopId: String? = null
)

private data class TimetableRawSnapshot(
    val tappedStop: StopPoint,
    val rows: List<StopTimetableRow>,
    val tripStopTimes: List<StopTimeEntity>,
    val allStops: List<StopEntity>,
    val reminders: List<ReminderEntity>
)
