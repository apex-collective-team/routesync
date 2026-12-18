package com.example.routesync.data.local

import android.content.Context
import android.util.Log
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.data.local.dao.TransitDao
import com.example.routesync.data.local.entity.BusEntity
import com.example.routesync.data.local.entity.RouteEntity
import com.example.routesync.data.local.entity.StaffAccountEntity
import com.example.routesync.data.local.entity.StopEntity
import com.example.routesync.data.local.entity.StopTimeEntity
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.data.prefs.AppPreferences
import com.example.routesync.domain.model.RouteCoordinate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

class SeedDataLoader(
    private val context: Context,
    private val transitDao: TransitDao,
    private val appPreferences: AppPreferences
) {
    private val seedMutex = Mutex()

    companion object {
        private const val TAG = "SeedDataLoader"
        private const val SEED_FILE = "seed_routes.json"
        private const val ROUTE_SHAPES_FILE = "route_shapes.json"
    }

    private val shapesLock = Any()

    @Volatile
    private var cachedSegmentShapes: Map<String, List<RouteCoordinate>>? = null

    /**
     * Loads precomputed road-snapped coordinates keyed by "fromStopId->toStopId"
     * from assets/route_shapes.json. Purely local so Firestore sync is unaffected.
     */
    fun loadRouteSegmentShapes(): Map<String, List<RouteCoordinate>> {
        cachedSegmentShapes?.let { return it }
        synchronized(shapesLock) {
            cachedSegmentShapes?.let { return it }
            val loaded = runCatching {
                val jsonText = context.assets.open(ROUTE_SHAPES_FILE).bufferedReader().use { it.readText() }
                val segmentsObj = JSONObject(jsonText).optJSONObject("segments") ?: return@runCatching emptyMap()
                buildMap<String, List<RouteCoordinate>> {
                    val keys = segmentsObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val arr = segmentsObj.optJSONArray(key) ?: continue
                        val points = ArrayList<RouteCoordinate>(arr.length())
                        for (i in 0 until arr.length()) {
                            val pair = arr.optJSONArray(i) ?: continue
                            if (pair.length() >= 2) {
                                points.add(RouteCoordinate(pair.getDouble(0), pair.getDouble(1)))
                            }
                        }
                        if (points.size >= 2) {
                            put(key, points)
                        }
                    }
                }
            }.getOrElse { e ->
                Log.w(TAG, "Failed to load $ROUTE_SHAPES_FILE; falling back to straight segments", e)
                emptyMap()
            }
            cachedSegmentShapes = loaded
            return loaded
        }
    }

    private data class ParsedSeedCatalog(
        val version: Long,
        val routes: List<RouteEntity>,
        val stops: List<StopEntity>,
        val buses: List<BusEntity>,
        val trips: List<TripEntity>,
        val stopTimes: List<StopTimeEntity>,
        val staffAccounts: List<StaffAccountEntity>
    )

    /**
     * Idempotently seeds Room database from assets/seed_routes.json.
     * If routes are already present, verifies stop_times are non-empty and applies
     * non-destructive stop/seed updates without wiping favourites or reminders.
     * Guaranteed to run strictly on Dispatchers.IO.
     *
     * @return true if database was newly seeded, false if skipped or repaired in place.
     */
    suspend fun seedIfDatabaseEmpty(): Boolean = withContext(Dispatchers.IO) {
        seedMutex.withLock {
            val existingRouteCount = transitDao.getRouteCount()
            if (existingRouteCount > 0) {
                val stopTimeCount = transitDao.getStopTimeCount()
                val appliedSeedVersion = appPreferences.localSeedVersion.first()
                if (stopTimeCount == 0 || appliedSeedVersion < TransitConfig.LOCAL_SEED_VERSION) {
                    refreshOrRepairSeedCatalog(
                        replaceExistingSeedStopTimes = (stopTimeCount == 0 || appliedSeedVersion < TransitConfig.LOCAL_SEED_VERSION)
                    )
                } else {
                    Log.d(TAG, "Room database already contains $existingRouteCount routes. Seeding skipped.")
                }
                return@withContext false
            }
            forceSeedLocked()
            return@withContext true
        }
    }

    /**
     * Safely updates stop metadata/coordinates in place (no ON DELETE CASCADE) and ensures
     * seed stop_times are populated if empty or upgraded, without wiping favourites or reminders.
     */
    private suspend fun refreshOrRepairSeedCatalog(replaceExistingSeedStopTimes: Boolean) {
        runCatching {
            val jsonString = context.assets.open(SEED_FILE).bufferedReader().use { it.readText() }
            val catalog = parseSeedCatalog(JSONObject(jsonString))
            val stopTimesByTrip = catalog.stopTimes.groupBy { it.tripId }

            transitDao.repairSeedCatalogWithoutCascade(
                routes = catalog.routes,
                stops = catalog.stops,
                buses = catalog.buses,
                trips = catalog.trips,
                stopTimesByTrip = stopTimesByTrip,
                replaceExistingSeedStopTimes = replaceExistingSeedStopTimes
            )

            appPreferences.setLocalSeedVersion(catalog.version)
            val currentScheduleVersion = appPreferences.scheduleVersion.first()
            val targetScheduleVersion = maxOf(
                currentScheduleVersion,
                catalog.version,
                TransitConfig.LOCAL_SEED_VERSION
            )
            if (currentScheduleVersion < targetScheduleVersion) {
                appPreferences.setScheduleVersion(targetScheduleVersion)
            }
            Log.i(
                TAG,
                "Safely refreshed ${catalog.stops.size} stops and verified ${catalog.stopTimes.size} " +
                    "seed stop_times at local seed v${catalog.version}."
            )
        }.onFailure { e ->
            Log.w(TAG, "Failed to refresh/repair seed catalog from $SEED_FILE: ${e.message}")
        }
    }

    private fun parseSeedCatalog(root: JSONObject): ParsedSeedCatalog {
        val version = root.optLong("schemaVersion", TransitConfig.LOCAL_SEED_VERSION)

        val routesJson = root.getJSONArray("routes")
        val routes = ArrayList<RouteEntity>(routesJson.length())
        for (i in 0 until routesJson.length()) {
            val obj = routesJson.getJSONObject(i)
            routes.add(
                RouteEntity(
                    routeId = obj.getString("routeId"),
                    routeCode = obj.getString("routeCode"),
                    name = obj.getString("name"),
                    outboundLabel = obj.getString("outboundLabel"),
                    inboundLabel = obj.getString("inboundLabel"),
                    corridorTag = obj.optString("corridorTag", "Vamanjoor Corridor"),
                    isActive = obj.optBoolean("isActive", true)
                )
            )
        }

        val stopsJson = root.getJSONArray("stops")
        val stops = ArrayList<StopEntity>(stopsJson.length())
        for (i in 0 until stopsJson.length()) {
            val obj = stopsJson.getJSONObject(i)
            stops.add(
                StopEntity(
                    stopId = obj.getString("stopId"),
                    name = obj.getString("name"),
                    latitude = obj.getDouble("latitude"),
                    longitude = obj.getDouble("longitude"),
                    landmark = obj.optString("landmark", "")
                )
            )
        }

        val busesJson = root.getJSONArray("buses")
        val buses = ArrayList<BusEntity>(busesJson.length())
        for (i in 0 until busesJson.length()) {
            val obj = busesJson.getJSONObject(i)
            buses.add(
                BusEntity(
                    busId = obj.getString("busId"),
                    busNumber = obj.getString("busNumber"),
                    displayName = obj.getString("displayName"),
                    trackerHashId = obj.getString("trackerHashId"),
                    isActive = obj.optBoolean("isActive", true)
                )
            )
        }

        val tripsJson = root.getJSONArray("trips")
        val trips = ArrayList<TripEntity>(tripsJson.length())
        val stopTimes = ArrayList<StopTimeEntity>()

        for (i in 0 until tripsJson.length()) {
            val obj = tripsJson.getJSONObject(i)
            val tripId = obj.getString("tripId")
            trips.add(
                TripEntity(
                    tripId = tripId,
                    busId = obj.getString("busId"),
                    routeId = obj.getString("routeId"),
                    direction = obj.getString("direction"),
                    departureMinutes = obj.getInt("departureMinutes"),
                    isActive = obj.optBoolean("isActive", true)
                )
            )

            if (obj.has("stopTimes")) {
                val stopTimesJson = obj.getJSONArray("stopTimes")
                for (j in 0 until stopTimesJson.length()) {
                    val stObj = stopTimesJson.getJSONObject(j)
                    stopTimes.add(
                        StopTimeEntity(
                            tripId = tripId,
                            stopId = stObj.getString("stopId"),
                            stopOrder = stObj.getInt("stopOrder"),
                            arrivalMinutes = stObj.getInt("arrivalMinutes")
                        )
                    )
                }
            }
        }

        val staffAccounts = ArrayList<StaffAccountEntity>()
        if (root.has("staff_accounts")) {
            val staffJson = root.getJSONArray("staff_accounts")
            for (i in 0 until staffJson.length()) {
                val obj = staffJson.getJSONObject(i)
                staffAccounts.add(
                    StaffAccountEntity(
                        staffId = obj.getString("staffId"),
                        pin = obj.getString("pin"),
                        role = obj.getString("role"),
                        assignedBusId = if (obj.isNull("assignedBusId")) null else obj.getString("assignedBusId"),
                        displayName = obj.getString("displayName"),
                        isActive = obj.optBoolean("isActive", true)
                    )
                )
            }
        }

        return ParsedSeedCatalog(
            version = version,
            routes = routes,
            stops = stops,
            buses = buses,
            trips = trips,
            stopTimes = stopTimes,
            staffAccounts = staffAccounts
        )
    }

    /**
     * Parses assets/seed_routes.json with built-in org.json and replaces the transit catalog atomically.
     */
    suspend fun forceSeed(): Unit = withContext(Dispatchers.IO) {
        seedMutex.withLock {
            forceSeedLocked()
        }
    }

    private suspend fun forceSeedLocked() {
        val startTime = System.currentTimeMillis()
        try {
            val jsonString = context.assets.open(SEED_FILE).bufferedReader().use { it.readText() }
            val catalog = parseSeedCatalog(JSONObject(jsonString))

            // Atomic database replacement (never touches favourites or reminders)
            transitDao.replaceTransitCatalog(
                routes = catalog.routes,
                stops = catalog.stops,
                buses = catalog.buses,
                trips = catalog.trips,
                stopTimes = catalog.stopTimes,
                staffAccounts = catalog.staffAccounts
            )

            // Update schedule and seed versions in DataStore
            val effectiveVersion = maxOf(catalog.version, TransitConfig.LOCAL_SEED_VERSION)
            appPreferences.setScheduleVersion(effectiveVersion)
            appPreferences.setLocalSeedVersion(catalog.version)

            val durationMs = System.currentTimeMillis() - startTime
            Log.i(
                TAG,
                "Seeded Room database successfully in ${durationMs}ms: " +
                    "${catalog.routes.size} routes, ${catalog.stops.size} stops, ${catalog.buses.size} buses, " +
                    "${catalog.trips.size} trips, ${catalog.stopTimes.size} stop_times, " +
                    "${catalog.staffAccounts.size} staff accounts."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to seed Room database from $SEED_FILE", e)
            throw e
        }
    }
}
