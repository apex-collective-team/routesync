package com.example.routesync.data.remote

import android.util.Log
import com.example.routesync.data.local.dao.StaffDao
import com.example.routesync.data.local.dao.TransitDao
import com.example.routesync.data.local.entity.StaffAccountEntity
import com.example.routesync.data.prefs.AppPreferences
import com.example.routesync.domain.model.ActiveDriverAlert
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Offline-tolerant Firebase Firestore sync manager.
 * Performs lightweight startup version checks, streams 90-min auto-expiring driver alerts,
 * and handles staff authentication with automatic Room fallback.
 */
class FirestoreSyncManager(
    private val transitDao: TransitDao,
    private val staffDao: StaffDao,
    private val appPreferences: AppPreferences
) {
    private val firestore: FirebaseFirestore? by lazy {
        runCatching { Firebase.firestore }
            .onFailure { Log.w(TAG, "FirebaseFirestore unavailable", it) }
            .getOrNull()
    }

    /**
     * Checks `meta/schedule_meta.scheduleVersion` (1 tiny read).
     * Only downloads catalog collections if remoteVersion > localDataStoreVersion.
     * Preserves local Favourites and Reminders via TransitDao.replaceTransitCatalog.
     */
    suspend fun syncIfNeeded(): Boolean = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext false
        runCatching {
            val localVersion = appPreferences.scheduleVersion.first()
            val metaSnap = withTimeoutOrNull(SYNC_TIMEOUT_MS) {
                db.collection(COL_META).document(DOC_SCHEDULE_META).get().awaitResult()
            } ?: return@withContext false

            if (!metaSnap.exists()) return@withContext false

            val meta = metaSnap.toObject(ScheduleMetaDto::class.java) ?: return@withContext false
            if (meta.scheduleVersion <= localVersion) {
                return@withContext false
            }

            val routesSnap = withTimeoutOrNull(SYNC_TIMEOUT_MS) {
                db.collection(COL_ROUTES).get().awaitResult()
            } ?: return@withContext false
            val stopsSnap = withTimeoutOrNull(SYNC_TIMEOUT_MS) {
                db.collection(COL_STOPS).get().awaitResult()
            } ?: return@withContext false
            val busesSnap = withTimeoutOrNull(SYNC_TIMEOUT_MS) {
                db.collection(COL_BUSES).get().awaitResult()
            } ?: return@withContext false
            val tripsSnap = withTimeoutOrNull(SYNC_TIMEOUT_MS) {
                db.collection(COL_TRIPS).get().awaitResult()
            } ?: return@withContext false
            val staffSnap = withTimeoutOrNull(SYNC_TIMEOUT_MS) {
                db.collection(COL_STAFF_ACCOUNTS).get().awaitResult()
            }

            val routes = routesSnap.documents.mapNotNull { doc ->
                doc.toObject(RouteDto::class.java)?.let { dto ->
                    if (dto.routeId.isEmpty()) dto.copy(routeId = doc.id) else dto
                }?.toEntity()
            }
            val stops = stopsSnap.documents.mapNotNull { doc ->
                doc.toObject(StopDto::class.java)?.let { dto ->
                    if (dto.stopId.isEmpty()) dto.copy(stopId = doc.id) else dto
                }?.toEntity()
            }
            val buses = busesSnap.documents.mapNotNull { doc ->
                doc.toObject(BusDto::class.java)?.let { dto ->
                    if (dto.busId.isEmpty()) dto.copy(busId = doc.id) else dto
                }?.toEntity()
            }
            val tripDtos = tripsSnap.documents.mapNotNull { doc ->
                doc.toObject(TripDto::class.java)?.let { dto ->
                    if (dto.tripId.isEmpty()) dto.copy(tripId = doc.id) else dto
                }
            }
            val trips = tripDtos.map { it.toTripEntity() }
            val stopTimes = tripDtos.flatMap { it.toStopTimeEntities() }
            val staffAccounts = staffSnap?.documents?.mapNotNull { doc ->
                doc.toObject(StaffAccountDto::class.java)?.let { dto ->
                    if (dto.staffId.isEmpty()) dto.copy(staffId = doc.id) else dto
                }?.toEntity()
            }

            if (routes.isNotEmpty() && stops.isNotEmpty() && buses.isNotEmpty()) {
                transitDao.replaceTransitCatalog(
                    routes = routes,
                    stops = stops,
                    buses = buses,
                    trips = trips,
                    stopTimes = stopTimes,
                    staffAccounts = staffAccounts
                )
                appPreferences.setScheduleVersion(meta.scheduleVersion)
                true
            } else {
                false
            }
        }.onFailure { e ->
            Log.w(TAG, "Schedule sync skipped (offline or unavailable): ${e.message}")
        }.getOrDefault(false)
    }

    /**
     * Streams active, unexpired driver alerts from Firestore `driver_alerts`.
     * Enforces 90-minute auto-expiry strictly on the client without Cloud Functions.
     */
    fun observeActiveDriverAlerts(): Flow<List<ActiveDriverAlert>> = callbackFlow {
        val db = firestore
        if (db == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val registration = db.collection(COL_DRIVER_ALERTS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Driver alerts listener error: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val nowMs = System.currentTimeMillis()
                val alerts = snapshot?.documents
                    ?.mapNotNull { doc ->
                        doc.toObject(DriverAlertDto::class.java)?.let { dto ->
                            if (dto.busId.isEmpty()) dto.copy(busId = doc.id) else dto
                        }?.toDomain()
                    }
                    ?.filter { !it.isExpired(nowMs) }
                    .orEmpty()
                trySend(alerts)
            }

        awaitClose {
            registration.remove()
        }
    }

    /**
     * Publishes or overwrites a driver alert at `driver_alerts/{busId}`.
     */
    suspend fun postDriverAlert(alert: ActiveDriverAlert): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firestore unavailable"))
        runCatching {
            val dto = DriverAlertDto.fromDomain(alert)
            withTimeoutOrNull(WRITE_TIMEOUT_MS) {
                db.collection(COL_DRIVER_ALERTS)
                    .document(alert.busId)
                    .set(dto)
                    .awaitResult()
                true
            } ?: throw IllegalStateException("Timed out posting alert. Check your internet connection.")
            Unit
        }.onFailure { e ->
            Log.w(TAG, "Failed to post driver alert", e)
        }
    }

    /**
     * Clears the active alert for `busId` from `driver_alerts/{busId}`.
     */
    suspend fun clearDriverAlert(busId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firestore unavailable"))
        runCatching {
            withTimeoutOrNull(WRITE_TIMEOUT_MS) {
                db.collection(COL_DRIVER_ALERTS)
                    .document(busId)
                    .delete()
                    .awaitResult()
                true
            } ?: throw IllegalStateException("Timed out clearing alert. Check your internet connection.")
            Unit
        }.onFailure { e ->
            Log.w(TAG, "Failed to clear driver alert", e)
        }
    }

    /**
     * Authenticates a Driver by Bus Number + 4-digit PIN.
     * Checks Firestore `staff_accounts` first (when online), falling back to local Room `StaffDao`.
     */
    suspend fun authenticateDriver(busNumber: String, pin: String): StaffAccountEntity? =
        withContext(Dispatchers.IO) {
            val normalizedBusNo = busNumber.trim()
            val normalizedPin = pin.trim()
            if (normalizedBusNo.isEmpty() || normalizedPin.isEmpty()) return@withContext null

            val localBus = transitDao.getBusByNumberSync(normalizedBusNo)
            val remoteMatch = runCatching {
                val db = firestore ?: return@runCatching null
                val busId = localBus?.busId ?: withTimeoutOrNull(AUTH_TIMEOUT_MS) {
                    db.collection(COL_BUSES)
                        .whereEqualTo("busNumber", normalizedBusNo)
                        .limit(1)
                        .get()
                        .awaitResult()
                        .documents
                        .firstOrNull()
                        ?.id
                } ?: return@runCatching null

                val staffSnap = withTimeoutOrNull(AUTH_TIMEOUT_MS) {
                    db.collection(COL_STAFF_ACCOUNTS)
                        .whereEqualTo("role", StaffAccountEntity.ROLE_DRIVER)
                        .whereEqualTo("assignedBusId", busId)
                        .whereEqualTo("pin", normalizedPin)
                        .limit(1)
                        .get()
                        .awaitResult()
                }
                val doc = staffSnap?.documents?.firstOrNull() ?: return@runCatching null
                val dto = doc.toObject(StaffAccountDto::class.java)?.let {
                    if (it.staffId.isEmpty()) it.copy(staffId = doc.id) else it
                }
                dto?.takeIf { it.isActive }?.toEntity()?.also { entity ->
                    staffDao.insertStaffAccount(entity)
                }
            }.onFailure { e ->
                Log.w(TAG, "Remote driver auth failed, using local fallback: ${e.message}")
            }.getOrNull()

            remoteMatch ?: staffDao.getDriverByBusNumberSync(normalizedBusNo, normalizedPin)
        }

    /**
     * Authenticates a Bus Admin or Super Admin by Staff ID + PIN.
     * Checks Firestore `staff_accounts` first (when online), falling back to local Room `StaffDao`.
     */
    suspend fun authenticateStaff(
        staffId: String,
        pin: String,
        expectedRole: String
    ): StaffAccountEntity? = withContext(Dispatchers.IO) {
        val normalizedId = staffId.trim()
        val normalizedPin = pin.trim()
        if (normalizedId.isEmpty() || normalizedPin.isEmpty()) return@withContext null

        val remoteMatch = runCatching {
            val db = firestore ?: return@runCatching null
            val doc = withTimeoutOrNull(AUTH_TIMEOUT_MS) {
                db.collection(COL_STAFF_ACCOUNTS)
                    .document(normalizedId)
                    .get()
                    .awaitResult()
            } ?: return@runCatching null

            if (!doc.exists()) return@runCatching null
            val dto = doc.toObject(StaffAccountDto::class.java)?.let {
                if (it.staffId.isEmpty()) it.copy(staffId = doc.id) else it
            }
            dto?.takeIf {
                it.isActive && it.pin == normalizedPin && it.role == expectedRole
            }?.toEntity()?.also { entity ->
                staffDao.insertStaffAccount(entity)
            }
        }.onFailure { e ->
            Log.w(TAG, "Remote staff auth failed, using local fallback: ${e.message}")
        }.getOrNull()

        remoteMatch ?: staffDao.getStaffAccountSync(normalizedId, normalizedPin)
            ?.takeIf { it.role == expectedRole }
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exception ->
            if (cont.isActive) cont.resumeWithException(exception)
        }
        addOnCanceledListener {
            cont.cancel()
        }
    }

    companion object {
        private const val TAG = "RouteSync"
        private const val SYNC_TIMEOUT_MS = 12_000L
        private const val AUTH_TIMEOUT_MS = 8_000L
        private const val WRITE_TIMEOUT_MS = 15_000L

        const val COL_META = "meta"
        const val DOC_SCHEDULE_META = "schedule_meta"
        const val COL_DRIVER_ALERTS = "driver_alerts"
        const val COL_ROUTES = "routes"
        const val COL_STOPS = "stops"
        const val COL_BUSES = "buses"
        const val COL_TRIPS = "trips"
        const val COL_STAFF_ACCOUNTS = "staff_accounts"
    }
}
