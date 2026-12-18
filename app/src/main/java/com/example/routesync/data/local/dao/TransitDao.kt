package com.example.routesync.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.routesync.data.local.entity.BusEntity
import com.example.routesync.data.local.entity.RouteEntity
import com.example.routesync.data.local.entity.StaffAccountEntity
import com.example.routesync.data.local.entity.StopEntity
import com.example.routesync.data.local.entity.StopTimeEntity
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.domain.model.StopTimetableRow
import kotlinx.coroutines.flow.Flow

data class TripWithBusAndRoute(
    val tripId: String,
    val busId: String,
    val busNumber: String,
    val busDisplayName: String,
    val trackerHashId: String,
    val routeId: String,
    val routeName: String,
    val routeCode: String,
    val direction: String,
    val departureMinutes: Int
)

@Dao
interface TransitDao {

    // --- Route Queries ---
    @Query("SELECT * FROM routes WHERE isActive = 1 ORDER BY routeCode ASC")
    fun getAllRoutes(): Flow<List<RouteEntity>>

    @Query("SELECT * FROM routes ORDER BY routeCode ASC")
    suspend fun getAllRoutesSync(): List<RouteEntity>

    @Query("SELECT * FROM routes WHERE routeId = :routeId LIMIT 1")
    fun getRouteById(routeId: String): Flow<RouteEntity?>

    @Query("SELECT * FROM routes WHERE routeId = :routeId LIMIT 1")
    suspend fun getRouteByIdSync(routeId: String): RouteEntity?

    @Query("SELECT COUNT(*) FROM routes")
    fun getRouteCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM routes")
    suspend fun getRouteCount(): Int

    // --- Stop Queries ---
    @Query("SELECT * FROM stops ORDER BY name ASC")
    fun getAllStops(): Flow<List<StopEntity>>

    @Query("SELECT * FROM stops ORDER BY name ASC")
    suspend fun getAllStopsSync(): List<StopEntity>

    @Query("SELECT * FROM stops WHERE stopId = :stopId LIMIT 1")
    fun getStopById(stopId: String): Flow<StopEntity?>

    @Query("SELECT COUNT(*) FROM stops")
    fun getStopCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM stops")
    suspend fun getStopCount(): Int

    @Query("""
        SELECT s.* FROM stops s
        INNER JOIN stop_times st ON s.stopId = st.stopId
        INNER JOIN trips t ON st.tripId = t.tripId
        WHERE t.routeId = :routeId AND t.direction = :direction
        GROUP BY s.stopId
        ORDER BY MIN(st.stopOrder) ASC
    """)
    fun getStopsForRoute(routeId: String, direction: String): Flow<List<StopEntity>>

    // --- Bus Queries ---
    @Query("SELECT * FROM buses WHERE isActive = 1 ORDER BY busNumber ASC")
    fun getAllBuses(): Flow<List<BusEntity>>

    @Query("SELECT * FROM buses ORDER BY busNumber ASC")
    suspend fun getAllBusesSync(): List<BusEntity>

    @Query("SELECT * FROM buses WHERE busId = :busId LIMIT 1")
    fun getBusById(busId: String): Flow<BusEntity?>

    @Query("SELECT * FROM buses WHERE busId = :busId LIMIT 1")
    suspend fun getBusByIdSync(busId: String): BusEntity?

    @Query("SELECT * FROM buses WHERE LOWER(busNumber) = LOWER(:busNumber) LIMIT 1")
    suspend fun getBusByNumberSync(busNumber: String): BusEntity?

    @Query("SELECT routeId FROM trips WHERE busId = :busId AND isActive = 1 LIMIT 1")
    suspend fun getPrimaryRouteIdForBusSync(busId: String): String?

    @Query("SELECT COUNT(*) FROM buses")
    fun getBusCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM buses")
    suspend fun getBusCount(): Int

    // --- Trip Queries ---
    @Query("SELECT * FROM trips WHERE routeId = :routeId AND direction = :direction AND isActive = 1 ORDER BY departureMinutes ASC")
    fun getTripsForRoute(routeId: String, direction: String): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE isActive = 1 ORDER BY routeId, direction, departureMinutes ASC")
    fun getAllActiveTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE tripId = :tripId LIMIT 1")
    fun getTripById(tripId: String): Flow<TripEntity?>

    @Query("SELECT * FROM trips ORDER BY departureMinutes ASC")
    suspend fun getAllTripsSync(): List<TripEntity>

    @Query("SELECT * FROM stop_times ORDER BY tripId, stopOrder ASC")
    suspend fun getAllStopTimesSync(): List<StopTimeEntity>

    @Query("SELECT * FROM stop_times ORDER BY tripId, stopOrder ASC")
    fun getAllStopTimes(): Flow<List<StopTimeEntity>>

    @Query("SELECT COUNT(*) FROM trips")
    fun getTripCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM trips")
    suspend fun getTripCount(): Int

    @Query("""
        SELECT 
            t.tripId,
            t.busId,
            b.busNumber,
            b.displayName AS busDisplayName,
            b.trackerHashId,
            t.routeId,
            r.name AS routeName,
            r.routeCode,
            t.direction,
            t.departureMinutes
        FROM trips t
        INNER JOIN buses b ON t.busId = b.busId
        INNER JOIN routes r ON t.routeId = r.routeId
        WHERE t.routeId = :routeId AND t.direction = :direction AND t.isActive = 1
        ORDER BY t.departureMinutes ASC
    """)
    fun getTripsWithBusAndRoute(routeId: String, direction: String): Flow<List<TripWithBusAndRoute>>

    @Query("""
        SELECT 
            t.tripId,
            t.busId,
            b.busNumber,
            b.displayName AS busDisplayName,
            b.trackerHashId,
            t.routeId,
            r.name AS routeName,
            r.routeCode,
            t.direction,
            t.departureMinutes
        FROM trips t
        INNER JOIN buses b ON t.busId = b.busId
        INNER JOIN routes r ON t.routeId = r.routeId
        INNER JOIN stop_times stFrom ON t.tripId = stFrom.tripId AND stFrom.stopId = :fromStopId
        INNER JOIN stop_times stTo ON t.tripId = stTo.tripId AND stTo.stopId = :toStopId
        WHERE t.isActive = 1 AND r.isActive = 1 AND b.isActive = 1
          AND stFrom.stopOrder < stTo.stopOrder
          AND NOT (
              :fromStopId = 'stop_kulshekar' AND :toStopId = 'stop_sjec'
              AND t.routeId IN ('route_02', 'route_04')
          )
        ORDER BY stFrom.arrivalMinutes ASC
    """)
    fun getTripsBetweenStops(fromStopId: String, toStopId: String): Flow<List<TripWithBusAndRoute>>

    @Query("""
        SELECT DISTINCT s.* FROM stops s
        INNER JOIN stop_times stTo ON s.stopId = stTo.stopId
        INNER JOIN stop_times stFrom ON stTo.tripId = stFrom.tripId
        INNER JOIN trips t ON stTo.tripId = t.tripId
        WHERE stFrom.stopId = :fromStopId
          AND stTo.stopOrder > stFrom.stopOrder
          AND t.isActive = 1
        ORDER BY s.name ASC
    """)
    fun getReachableDestinationStops(fromStopId: String): Flow<List<StopEntity>>

    // --- StopTime Queries ---
    @Query("SELECT * FROM stop_times WHERE tripId = :tripId ORDER BY stopOrder ASC")
    fun getStopTimesForTrip(tripId: String): Flow<List<StopTimeEntity>>

    @Query("SELECT * FROM stop_times WHERE tripId = :tripId ORDER BY stopOrder ASC")
    suspend fun getStopTimesForTripSync(tripId: String): List<StopTimeEntity>

    @Query("SELECT COUNT(*) FROM stop_times")
    suspend fun getStopTimeCount(): Int

    @Query("""
        SELECT * FROM stop_times
        WHERE tripId IN (SELECT DISTINCT tripId FROM stop_times WHERE stopId = :stopId)
        ORDER BY tripId, stopOrder ASC
    """)
    fun getStopTimesForTripsAtStop(stopId: String): Flow<List<StopTimeEntity>>

    @Query("""
        SELECT st.* FROM stop_times st
        INNER JOIN trips t ON st.tripId = t.tripId
        WHERE t.routeId = :routeId AND t.direction = :direction
        ORDER BY st.tripId, st.stopOrder ASC
    """)
    fun getStopTimesForRoute(routeId: String, direction: String): Flow<List<StopTimeEntity>>

    @Query("""
        SELECT st.* FROM stop_times st
        WHERE st.tripId IN (
            SELECT t.tripId FROM trips t
            INNER JOIN stop_times stFrom ON t.tripId = stFrom.tripId AND stFrom.stopId = :fromStopId
            INNER JOIN stop_times stTo ON t.tripId = stTo.tripId AND stTo.stopId = :toStopId
            WHERE t.isActive = 1 AND stFrom.stopOrder < stTo.stopOrder
            AND NOT (
                :fromStopId = 'stop_kulshekar' AND :toStopId = 'stop_sjec'
                AND t.routeId IN ('route_02', 'route_04')
            )
        )
        ORDER BY st.tripId, st.stopOrder ASC
    """)
    fun getStopTimesForTripsBetweenStops(fromStopId: String, toStopId: String): Flow<List<StopTimeEntity>>

    // --- Tap-a-Stop Bus Stand Timetable JOIN Query ---
    @Query("""
        SELECT 
            t.tripId,
            t.routeId,
            r.name AS routeName,
            r.routeCode,
            t.busId,
            b.busNumber,
            b.displayName AS busDisplayName,
            t.direction,
            st.arrivalMinutes,
            st.stopOrder,
            s.stopId,
            s.name AS stopName
        FROM stop_times st
        INNER JOIN trips t ON st.tripId = t.tripId
        INNER JOIN routes r ON t.routeId = r.routeId
        INNER JOIN buses b ON t.busId = b.busId
        INNER JOIN stops s ON st.stopId = s.stopId
        WHERE st.stopId = :stopId AND t.isActive = 1 AND r.isActive = 1 AND b.isActive = 1
        ORDER BY st.arrivalMinutes ASC
    """)
    fun getTimetableForStop(stopId: String): Flow<List<StopTimetableRow>>

    // --- Insert / Safe Upsert Operations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutes(routes: List<RouteEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRoutesIgnore(routes: List<RouteEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStops(stops: List<StopEntity>)

    @Query("""
        UPDATE stops
        SET name = :name, latitude = :latitude, longitude = :longitude, landmark = :landmark
        WHERE stopId = :stopId
    """)
    suspend fun updateStopDetails(
        stopId: String,
        name: String,
        latitude: Double,
        longitude: Double,
        landmark: String
    )

    /**
     * Safely updates existing stops in place and inserts any new stops without DELETE + ON DELETE CASCADE.
     */
    @Transaction
    suspend fun upsertStopsSafely(stops: List<StopEntity>) {
        stops.forEach { stop ->
            updateStopDetails(
                stopId = stop.stopId,
                name = stop.name,
                latitude = stop.latitude,
                longitude = stop.longitude,
                landmark = stop.landmark
            )
        }
        insertStops(stops)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBuses(buses: List<BusEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBusesIgnore(buses: List<BusEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrips(trips: List<TripEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTripsIgnore(trips: List<TripEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStopTimes(stopTimes: List<StopTimeEntity>)

    @Query("SELECT COUNT(*) FROM stop_times WHERE tripId = :tripId")
    suspend fun getStopTimeCountForTrip(tripId: String): Int

    /**
     * Repairs or updates stop_times for seed trips without affecting custom trips, favourites, or reminders.
     */
    @Transaction
    suspend fun repairSeedCatalogWithoutCascade(
        routes: List<RouteEntity>,
        stops: List<StopEntity>,
        buses: List<BusEntity>,
        trips: List<TripEntity>,
        stopTimesByTrip: Map<String, List<StopTimeEntity>>,
        replaceExistingSeedStopTimes: Boolean
    ) {
        insertRoutesIgnore(routes)
        upsertStopsSafely(stops)
        insertBusesIgnore(buses)
        insertTripsIgnore(trips)

        stopTimesByTrip.forEach { (tripId, tripStopTimes) ->
            if (replaceExistingSeedStopTimes || getStopTimeCountForTrip(tripId) == 0) {
                deleteStopTimesForTrip(tripId)
                insertStopTimes(tripStopTimes)
            }
        }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaffAccounts(accounts: List<StaffAccountEntity>)

    // --- Admin Single-Record Operations ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBus(bus: BusEntity)

    @Query("DELETE FROM buses WHERE busId = :busId")
    suspend fun deleteBusById(busId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrip(trip: TripEntity)

    @Query("DELETE FROM trips WHERE tripId = :tripId")
    suspend fun deleteTripById(tripId: String)

    @Query("DELETE FROM stop_times WHERE tripId = :tripId")
    suspend fun deleteStopTimesForTrip(tripId: String)

    @Transaction
    suspend fun upsertTripWithStopTimes(trip: TripEntity, stopTimes: List<StopTimeEntity>) {
        insertTrip(trip)
        deleteStopTimesForTrip(trip.tripId)
        insertStopTimes(stopTimes)
    }

    // --- Clear Catalog (NEVER touches favourites or reminders!) ---
    @Query("DELETE FROM stop_times")
    suspend fun clearStopTimes()

    @Query("DELETE FROM trips")
    suspend fun clearTrips()

    @Query("DELETE FROM buses")
    suspend fun clearBuses()

    @Query("DELETE FROM stops")
    suspend fun clearStops()

    @Query("DELETE FROM routes")
    suspend fun clearRoutes()

    @Transaction
    suspend fun clearTransitCatalog() {
        clearStopTimes()
        clearTrips()
        clearBuses()
        clearStops()
        clearRoutes()
    }

    /**
     * Replaces the transit catalog atomically.
     * Guaranteed to NEVER touch user data in `favourites` or `reminders`.
     */
    @Transaction
    suspend fun replaceTransitCatalog(
        routes: List<RouteEntity>,
        stops: List<StopEntity>,
        buses: List<BusEntity>,
        trips: List<TripEntity>,
        stopTimes: List<StopTimeEntity>,
        staffAccounts: List<StaffAccountEntity>? = null
    ) {
        clearTransitCatalog()
        insertRoutes(routes)
        insertStops(stops)
        insertBuses(buses)
        insertTrips(trips)
        insertStopTimes(stopTimes)
        if (!staffAccounts.isNullOrEmpty()) {
            insertStaffAccounts(staffAccounts)
        }
    }
}
