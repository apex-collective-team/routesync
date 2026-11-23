package com.example.routesync.data.local

import android.content.Context
import android.util.Log
import com.example.routesync.data.local.dao.TransitDao
import com.example.routesync.data.local.entity.BusEntity
import com.example.routesync.data.local.entity.RouteEntity
import com.example.routesync.data.local.entity.StaffAccountEntity
import com.example.routesync.data.local.entity.StopEntity
import com.example.routesync.data.local.entity.StopTimeEntity
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.data.prefs.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class SeedDataLoader(
    private val context: Context,
    private val transitDao: TransitDao,
    private val appPreferences: AppPreferences
) {
    companion object {
        private const val TAG = "SeedDataLoader"
        private const val SEED_FILE = "seed_routes.json"
    }

    /**
     * Idempotently seeds Room database from assets/seed_routes.json.
     * If routes are already present, seeding is safely skipped.
     * Guaranteed to run strictly on Dispatchers.IO.
     *
     * @return true if database was newly seeded, false if skipped.
     */
    suspend fun seedIfDatabaseEmpty(): Boolean = withContext(Dispatchers.IO) {
        val existingRouteCount = transitDao.getRouteCount()
        if (existingRouteCount > 0) {
            Log.d(TAG, "Room database already contains $existingRouteCount routes. Seeding skipped.")
            return@withContext false
        }
        forceSeed()
        return@withContext true
    }

    /**
     * Parses assets/seed_routes.json with built-in org.json and replaces the transit catalog atomically.
     */
    suspend fun forceSeed(): Unit = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        try {
            val jsonString = context.assets.open(SEED_FILE).bufferedReader().use { it.readText() }
            val root = JSONObject(jsonString)

            val version = root.optLong("schemaVersion", 1L)

            // 1. Routes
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

            // 2. Stops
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

            // 3. Buses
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

            // 4. Trips & StopTimes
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

            // 5. Staff Accounts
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

            // Atomic database replacement (never touches favourites or reminders)
            transitDao.replaceTransitCatalog(
                routes = routes,
                stops = stops,
                buses = buses,
                trips = trips,
                stopTimes = stopTimes,
                staffAccounts = staffAccounts
            )

            // Update schedule version in DataStore
            appPreferences.setScheduleVersion(version)

            val durationMs = System.currentTimeMillis() - startTime
            Log.i(
                TAG,
                "Seeded Room database successfully in ${durationMs}ms: " +
                        "${routes.size} routes, ${stops.size} stops, ${buses.size} buses, " +
                        "${trips.size} trips, ${stopTimes.size} stop_times, ${staffAccounts.size} staff accounts."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to seed Room database from $SEED_FILE", e)
            throw e
        }
    }
}
