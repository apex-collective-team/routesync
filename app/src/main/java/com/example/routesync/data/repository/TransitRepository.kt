package com.example.routesync.data.repository

import com.example.routesync.data.local.SeedDataLoader
import com.example.routesync.data.local.dao.StaffDao
import com.example.routesync.data.local.dao.TransitDao
import com.example.routesync.data.local.dao.TripWithBusAndRoute
import com.example.routesync.data.local.dao.UserPrefsDao
import com.example.routesync.data.local.entity.BusEntity
import com.example.routesync.data.local.entity.FavouriteEntity
import com.example.routesync.data.local.entity.ReminderEntity
import com.example.routesync.data.local.entity.RouteEntity
import com.example.routesync.data.local.entity.StaffAccountEntity
import com.example.routesync.data.local.entity.StopEntity
import com.example.routesync.data.local.entity.StopTimeEntity
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.data.prefs.AppPreferences
import com.example.routesync.data.remote.AdminSyncOutcome
import com.example.routesync.data.remote.FirestoreSyncManager
import com.example.routesync.domain.engine.TripCalculationInput
import com.example.routesync.domain.model.ActiveDriverAlert
import com.example.routesync.domain.model.RouteCoordinate
import com.example.routesync.domain.model.RoutePath
import com.example.routesync.domain.model.StopPoint
import com.example.routesync.domain.model.StopTimetableRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class TransitRepository(
    private val transitDao: TransitDao,
    private val userPrefsDao: UserPrefsDao,
    private val staffDao: StaffDao,
    private val appPreferences: AppPreferences,
    private val seedDataLoader: SeedDataLoader,
    private val firestoreSyncManager: FirestoreSyncManager
) {
    // --- Routes ---
    fun getAllRoutes(): Flow<List<RouteEntity>> = transitDao.getAllRoutes()

    fun getRouteById(routeId: String): Flow<RouteEntity?> = transitDao.getRouteById(routeId)

    // --- Stops ---
    fun getAllStops(): Flow<List<StopEntity>> = transitDao.getAllStops()

    fun getAllStopPoints(): Flow<List<StopPoint>> =
        transitDao.getAllStops().map { list -> list.map { it.toStopPoint() } }

    fun getReachableDestinationStops(fromStopId: String): Flow<List<StopPoint>> =
        transitDao.getReachableDestinationStops(fromStopId).map { list -> list.map { it.toStopPoint() } }

    fun getStopsForRoute(routeId: String, direction: String): Flow<List<StopPoint>> {
        return transitDao.getStopsForRoute(routeId, direction).map { list ->
            list.map { it.toStopPoint() }
        }
    }

    /** Returns one ordered stop shape for every active route and direction. */
    fun getRoutePaths(): Flow<List<RoutePath>> = combine(
        transitDao.getAllRoutes(),
        transitDao.getAllActiveTrips(),
        transitDao.getAllStopTimes(),
        transitDao.getAllStops()
    ) { routes, trips, stopTimes, stops ->
        val routesById = routes.associateBy { it.routeId }
        val stopsById = stops.associateBy { it.stopId }
        val stopTimesByTrip = stopTimes.groupBy { it.tripId }
        val segmentShapes = seedDataLoader.loadRouteSegmentShapes()

        trips.groupBy { it.routeId to it.direction }
            .mapNotNull { (key, routeTrips) ->
                val representativeTrip = routeTrips.firstOrNull() ?: return@mapNotNull null
                val pathStops = stopTimesByTrip[representativeTrip.tripId]
                    .orEmpty()
                    .sortedBy { it.stopOrder }
                    .mapNotNull { stopTime ->
                        stopsById[stopTime.stopId]?.toStopPoint()?.copy(
                            stopOrder = stopTime.stopOrder,
                            arrivalMinutes = stopTime.arrivalMinutes
                        )
                    }
                if (pathStops.size < 2) return@mapNotNull null

                RoutePath(
                    routeId = key.first,
                    direction = key.second,
                    routeCode = routesById[key.first]?.routeCode.orEmpty(),
                    stops = pathStops,
                    shapePoints = buildRouteShapePoints(pathStops, segmentShapes)
                )
            }
    }

    fun getRouteSegmentShapes(): Map<String, List<RouteCoordinate>> =
        seedDataLoader.loadRouteSegmentShapes()

    fun buildRouteShapePoints(
        stops: List<StopPoint>,
        segmentShapes: Map<String, List<RouteCoordinate>> = seedDataLoader.loadRouteSegmentShapes()
    ): List<RouteCoordinate> {
        val validStops = stops.filter { it.latitude != 0.0 || it.longitude != 0.0 }
        if (validStops.size < 2) return emptyList()
        val combined = ArrayList<RouteCoordinate>()
        for (i in 0 until validStops.size - 1) {
            val from = validStops[i]
            val to = validStops[i + 1]
            val seg = segmentShapes["${from.stopId}->${to.stopId}"]
                ?: listOf(
                    RouteCoordinate(from.latitude, from.longitude),
                    RouteCoordinate(to.latitude, to.longitude)
                )
            if (combined.isEmpty()) {
                combined.addAll(seg)
            } else {
                // Skip first point if it matches the previous segment's end
                for (j in 1 until seg.size) {
                    combined.add(seg[j])
                }
            }
        }
        return combined
    }

    private fun StopEntity.toStopPoint() = StopPoint(
        stopId = stopId,
        name = name,
        latitude = latitude,
        longitude = longitude,
        landmark = landmark
    )

    // --- Buses ---
    fun getAllBuses(): Flow<List<BusEntity>> = transitDao.getAllBuses()

    suspend fun getBusByIdSync(busId: String): BusEntity? = transitDao.getBusByIdSync(busId)

    suspend fun getPrimaryRouteIdForBusSync(busId: String): String? =
        transitDao.getPrimaryRouteIdForBusSync(busId)

    // --- Trips with details for ArrivalWindowCalculator ---
    fun getTripCalculationInputs(
        routeId: String,
        direction: String,
        targetStopId: String? = null
    ): Flow<List<TripCalculationInput>> {
        return combine(
            transitDao.getTripsWithBusAndRoute(routeId, direction),
            transitDao.getStopTimesForRoute(routeId, direction),
            transitDao.getAllStops(),
            userPrefsDao.getAllReminders()
        ) { tripsWithBus, allStopTimes, allStops, reminders ->
            mapTripsToCalculationInputs(tripsWithBus, allStopTimes, allStops, reminders, targetStopId)
        }
    }

    fun getTripCalculationInputsBetweenStops(
        fromStopId: String,
        toStopId: String
    ): Flow<List<TripCalculationInput>> {
        return combine(
            transitDao.getTripsBetweenStops(fromStopId, toStopId),
            transitDao.getStopTimesForTripsBetweenStops(fromStopId, toStopId),
            transitDao.getAllStops(),
            userPrefsDao.getAllReminders()
        ) { tripsWithBus, allStopTimes, allStops, reminders ->
            mapTripsToCalculationInputs(tripsWithBus, allStopTimes, allStops, reminders, fromStopId)
        }
    }

    private fun mapTripsToCalculationInputs(
        tripsWithBus: List<TripWithBusAndRoute>,
        allStopTimes: List<StopTimeEntity>,
        allStops: List<StopEntity>,
        reminders: List<ReminderEntity>,
        targetStopId: String?
    ): List<TripCalculationInput> {
        val stopTimesByTrip = allStopTimes.groupBy { it.tripId }
        val stopsById = allStops.associateBy { it.stopId }
        val activeReminders = reminders.filter { it.isEnabled }
        val reminderKeys = activeReminders.map { it.tripId to it.stopId }.toSet()

        return tripsWithBus.map { trip ->
            val tripStops = stopTimesByTrip[trip.tripId].orEmpty().sortedBy { it.stopOrder }
            val targetStop = if (targetStopId != null) {
                tripStops.firstOrNull { it.stopId == targetStopId }
            } else {
                tripStops.firstOrNull()
            }
            val resolvedTargetStopId = targetStop?.stopId
            val targetMinutes = targetStop?.arrivalMinutes ?: trip.departureMinutes
            val isReminded = if (targetStopId != null && resolvedTargetStopId != null) {
                (trip.tripId to resolvedTargetStopId) in reminderKeys
            } else {
                val originStopId = tripStops.firstOrNull()?.stopId ?: "origin"
                (trip.tripId to originStopId) in reminderKeys ||
                    activeReminders.any { it.tripId == trip.tripId }
            }

            TripCalculationInput(
                tripId = trip.tripId,
                busId = trip.busId,
                busNumber = trip.busNumber,
                busDisplayName = trip.busDisplayName,
                routeId = trip.routeId,
                routeName = trip.routeName,
                routeCode = trip.routeCode,
                direction = trip.direction,
                departureMinutes = trip.departureMinutes,
                targetStopArrivalMinutes = targetMinutes,
                targetStopId = resolvedTargetStopId,
                trackerHashId = trip.trackerHashId,
                stopTimes = tripStops.map { st ->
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
                },
                isReminded = isReminded
            )
        }
    }

    // --- Tap-a-Stop Bus Stand Timetable ---
    fun getTimetableForStop(stopId: String): Flow<List<StopTimetableRow>> {
        return transitDao.getTimetableForStop(stopId)
    }

    fun getStopTimesForTripsAtStop(stopId: String): Flow<List<StopTimeEntity>> {
        return transitDao.getStopTimesForTripsAtStop(stopId)
    }

    // --- Favourites ---
    fun getAllFavourites(): Flow<List<FavouriteEntity>> = userPrefsDao.getAllFavourites()

    fun isFavourite(routeId: String, direction: String): Flow<Boolean> =
        userPrefsDao.isFavourite(routeId, direction)

    suspend fun setFavourite(routeId: String, direction: String, isFav: Boolean) {
        if (isFav) {
            userPrefsDao.insertFavourite(FavouriteEntity(routeId = routeId, direction = direction))
        } else {
            userPrefsDao.deleteFavourite(routeId, direction)
        }
    }

    // --- Reminders ---
    fun getAllReminders(): Flow<List<ReminderEntity>> = userPrefsDao.getAllReminders()

    fun getActiveReminders(): Flow<List<ReminderEntity>> = userPrefsDao.getActiveReminders()

    suspend fun getActiveRemindersSync(): List<ReminderEntity> = userPrefsDao.getActiveRemindersSync()

    fun getReminder(tripId: String, stopId: String): Flow<ReminderEntity?> =
        userPrefsDao.getReminderByTripAndStop(tripId, stopId)

    suspend fun getReminderSync(tripId: String, stopId: String): ReminderEntity? =
        userPrefsDao.getReminderByTripAndStopSync(tripId, stopId)

    suspend fun saveReminder(reminder: ReminderEntity): Long = userPrefsDao.insertReminder(reminder)

    suspend fun deleteReminder(reminderId: Long) = userPrefsDao.deleteReminderById(reminderId)

    suspend fun deleteReminder(tripId: String, stopId: String) =
        userPrefsDao.deleteReminderByTripAndStop(tripId, stopId)

    // --- Staff Accounts ---
    fun getAllStaffAccounts(): Flow<List<StaffAccountEntity>> = staffDao.getAllStaffAccounts()

    fun getStaffAccount(staffId: String, pin: String): Flow<StaffAccountEntity?> =
        staffDao.getStaffAccount(staffId, pin)

    fun getDriverAccount(busNumber: String, pin: String): Flow<StaffAccountEntity?> =
        staffDao.getDriverByBusNumber(busNumber, pin)

    suspend fun authenticateDriver(busNumber: String, pin: String): StaffAccountEntity? =
        firestoreSyncManager.authenticateDriver(busNumber, pin)

    suspend fun authenticateStaff(
        staffId: String,
        pin: String,
        expectedRole: String
    ): StaffAccountEntity? = firestoreSyncManager.authenticateStaff(staffId, pin, expectedRole)

    // --- Admin Trip & Fleet Queries ---
    fun getTripsWithBusAndRoute(routeId: String, direction: String): Flow<List<TripWithBusAndRoute>> =
        transitDao.getTripsWithBusAndRoute(routeId, direction)

    fun getStopTimesForRoute(routeId: String, direction: String): Flow<List<StopTimeEntity>> =
        transitDao.getStopTimesForRoute(routeId, direction)

    // --- Remote Sync & Live Driver Alerts ---
    suspend fun syncScheduleIfNeeded(force: Boolean = false): Boolean {
        if (!force) {
            seedDataLoader.seedIfDatabaseEmpty()
        }
        return firestoreSyncManager.syncIfNeeded(force)
    }

    fun observeActiveDriverAlerts(): Flow<List<ActiveDriverAlert>> =
        firestoreSyncManager.observeActiveDriverAlerts()

    suspend fun postDriverAlert(alert: ActiveDriverAlert): Result<Unit> =
        firestoreSyncManager.postDriverAlert(alert)

    suspend fun clearDriverAlert(busId: String): Result<Unit> =
        firestoreSyncManager.clearDriverAlert(busId)

    // --- Admin Mutations (Room Mirror + Firestore + Version Bump) ---
    suspend fun syncLocalSeedToCloud(updatedBy: String): Result<Long> =
        firestoreSyncManager.syncLocalSeedToCloud(updatedBy)

    suspend fun saveTripWithStopTimes(
        trip: TripEntity,
        stopTimes: List<StopTimeEntity>,
        updatedBy: String
    ): AdminSyncOutcome = firestoreSyncManager.saveTripWithStopTimes(trip, stopTimes, updatedBy)

    suspend fun deleteTrip(tripId: String, updatedBy: String): AdminSyncOutcome =
        firestoreSyncManager.deleteTrip(tripId, updatedBy)

    suspend fun saveBus(bus: BusEntity, updatedBy: String): AdminSyncOutcome =
        firestoreSyncManager.saveBus(bus, updatedBy)

    suspend fun deleteBus(busId: String, updatedBy: String): AdminSyncOutcome =
        firestoreSyncManager.deleteBus(busId, updatedBy)

    suspend fun saveStaffAccount(account: StaffAccountEntity): AdminSyncOutcome =
        firestoreSyncManager.saveStaffAccount(account)

    suspend fun deleteStaffAccount(staffId: String): AdminSyncOutcome =
        firestoreSyncManager.deleteStaffAccount(staffId)

    // --- Preferences ---
    val scheduleVersion: Flow<Long> = appPreferences.scheduleVersion
    val lastRouteId: Flow<String?> = appPreferences.lastRouteId
    val lastDirection: Flow<String> = appPreferences.lastDirection

    suspend fun setLastRouteId(routeId: String) = appPreferences.setLastRouteId(routeId)
    suspend fun setLastDirection(direction: String) = appPreferences.setLastDirection(direction)

    // --- Database Seeding ---
    suspend fun seedDatabaseIfEmpty(): Boolean = seedDataLoader.seedIfDatabaseEmpty()
}
