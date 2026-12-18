package com.example.routesync.data.remote

import android.util.Log
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.data.local.dao.StaffDao
import com.example.routesync.data.local.dao.TransitDao
import com.example.routesync.data.local.entity.BusEntity
import com.example.routesync.data.local.entity.StaffAccountEntity
import com.example.routesync.data.local.entity.StopTimeEntity
import com.example.routesync.data.local.entity.TripEntity
import com.example.routesync.data.prefs.AppPreferences
import com.example.routesync.domain.model.ActiveDriverAlert
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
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
 * Outcome of an admin catalog or fleet mutation (saved locally to Room and optionally synced to Firestore).
 */
data class AdminSyncOutcome(
    val localSaved: Boolean,
    val cloudSynced: Boolean,
    val newVersion: Long? = null,
    val message: String
)

/**
 * Offline-tolerant Firebase Firestore sync manager.
 * Performs lightweight startup version checks, streams 90-min auto-expiring driver alerts,
 * handles staff authentication with automatic Room fallback, and publishes Admin mutations.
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
     * Only downloads catalog collections if `force` is true or `remoteVersion > localDataStoreVersion`.
     * Preserves local Favourites and Reminders via TransitDao.replaceTransitCatalog.
     */
    suspend fun syncIfNeeded(force: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext false
        try {
            val localVersion = appPreferences.scheduleVersion.first()
            val effectiveLocalVersion = maxOf(localVersion, TransitConfig.LOCAL_SEED_VERSION)
            val metaSnap = withTimeoutOrNull(SYNC_TIMEOUT_MS) {
                db.collection(COL_META).document(DOC_SCHEDULE_META).get().awaitResult()
            } ?: return@withContext false

            if (!metaSnap.exists()) return@withContext false

            val meta = metaSnap.toObject(ScheduleMetaDto::class.java) ?: return@withContext false
            if (!force && meta.scheduleVersion <= effectiveLocalVersion) {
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
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Schedule sync skipped (offline or unavailable): ${e.message}")
            false
        }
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

    /**
     * One-tap Super Admin utility: uploads current local Room catalog & staff accounts
     * to Firestore in chunked batches and ensures `meta/schedule_meta` exists.
     */
    suspend fun syncLocalSeedToCloud(updatedBy: String): Result<Long> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firestore unavailable"))
        try {
            val routes = transitDao.getAllRoutesSync()
            val stops = transitDao.getAllStopsSync()
            val buses = transitDao.getAllBusesSync()
            val trips = transitDao.getAllTripsSync()
            val allStopTimes = transitDao.getAllStopTimesSync().groupBy { it.tripId }
            val staffAccounts = staffDao.getAllStaffAccountsSync()

            val operations = buildList<Pair<DocumentReference, Any>> {
                routes.forEach { add(db.collection(COL_ROUTES).document(it.routeId) to RouteDto.fromEntity(it)) }
                stops.forEach { add(db.collection(COL_STOPS).document(it.stopId) to StopDto.fromEntity(it)) }
                buses.forEach { add(db.collection(COL_BUSES).document(it.busId) to BusDto.fromEntity(it)) }
                trips.forEach { trip ->
                    val tripStops = allStopTimes[trip.tripId].orEmpty()
                    add(db.collection(COL_TRIPS).document(trip.tripId) to TripDto.fromEntity(trip, tripStops))
                }
                staffAccounts.forEach {
                    add(db.collection(COL_STAFF_ACCOUNTS).document(it.staffId) to StaffAccountDto.fromEntity(it))
                }
            }

            operations.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) -> batch.set(ref, payload) }
                withTimeoutOrNull(CLOUD_SEED_TIMEOUT_MS) {
                    batch.commit().awaitResult()
                    true
                } ?: throw IllegalStateException("Timed out uploading catalog to Firestore.")
            }

            val currentRemote = withTimeoutOrNull(AUTH_TIMEOUT_MS) {
                db.collection(COL_META).document(DOC_SCHEDULE_META).get().awaitResult()
            }?.toObject(ScheduleMetaDto::class.java)?.scheduleVersion ?: 0L
            val localVersion = appPreferences.scheduleVersion.first()
            val targetVersion = maxOf(1L, localVersion, currentRemote)

            val metaDto = ScheduleMetaDto(
                scheduleVersion = targetVersion,
                updatedAtMs = System.currentTimeMillis(),
                updatedBy = updatedBy
            )
            withTimeoutOrNull(WRITE_TIMEOUT_MS) {
                db.collection(COL_META).document(DOC_SCHEDULE_META).set(metaDto).awaitResult()
                true
            } ?: throw IllegalStateException("Timed out writing schedule_meta.")

            appPreferences.setScheduleVersion(targetVersion)
            Result.success(targetVersion)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to sync local seed to cloud", e)
            Result.failure(e)
        }
    }

    /**
     * Bus Admin: Saves or updates a trip and its stop-by-stop timings locally first,
     * then publishes to Firestore and bumps `meta/schedule_meta.scheduleVersion` by +1.
     */
    suspend fun saveTripWithStopTimes(
        trip: TripEntity,
        stopTimes: List<StopTimeEntity>,
        updatedBy: String
    ): AdminSyncOutcome = withContext(Dispatchers.IO) {
        transitDao.upsertTripWithStopTimes(trip, stopTimes)

        val db = firestore ?: return@withContext AdminSyncOutcome(
            localSaved = true,
            cloudSynced = false,
            message = "Saved locally (Firestore unavailable)."
        )

        try {
            val dto = TripDto.fromEntity(trip, stopTimes)
            withTimeoutOrNull(WRITE_TIMEOUT_MS) {
                db.collection(COL_TRIPS).document(trip.tripId).set(dto).awaitResult()
                true
            } ?: throw IllegalStateException("Timed out publishing trip to Firestore.")

            val newVersion = bumpScheduleVersion(db, updatedBy)
            AdminSyncOutcome(
                localSaved = true,
                cloudSynced = true,
                newVersion = newVersion,
                message = "Published to cloud (v$newVersion)."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Trip saved locally but cloud publish failed", e)
            AdminSyncOutcome(
                localSaved = true,
                cloudSynced = false,
                message = "Saved locally. Cloud sync pending: ${e.message}"
            )
        }
    }

    /**
     * Bus Admin: Deletes a trip locally and in Firestore, bumping `scheduleVersion` by +1.
     */
    suspend fun deleteTrip(tripId: String, updatedBy: String): AdminSyncOutcome = withContext(Dispatchers.IO) {
        transitDao.deleteTripById(tripId)

        val db = firestore ?: return@withContext AdminSyncOutcome(
            localSaved = true,
            cloudSynced = false,
            message = "Deleted locally (Firestore unavailable)."
        )

        try {
            withTimeoutOrNull(WRITE_TIMEOUT_MS) {
                db.collection(COL_TRIPS).document(tripId).delete().awaitResult()
                true
            } ?: throw IllegalStateException("Timed out deleting trip from Firestore.")

            val newVersion = bumpScheduleVersion(db, updatedBy)
            AdminSyncOutcome(
                localSaved = true,
                cloudSynced = true,
                newVersion = newVersion,
                message = "Deleted & published (v$newVersion)."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Trip deleted locally but cloud delete failed", e)
            AdminSyncOutcome(
                localSaved = true,
                cloudSynced = false,
                message = "Deleted locally. Cloud sync pending: ${e.message}"
            )
        }
    }

    /**
     * Super Admin: Registers or updates a bus (including `trackerHashId`) locally and in Firestore,
     * bumping `scheduleVersion` so commuters & Bus Admins receive fleet updates.
     */
    suspend fun saveBus(bus: BusEntity, updatedBy: String): AdminSyncOutcome = withContext(Dispatchers.IO) {
        transitDao.insertBus(bus)

        val db = firestore ?: return@withContext AdminSyncOutcome(
            localSaved = true,
            cloudSynced = false,
            message = "Bus saved locally (Firestore unavailable)."
        )

        try {
            val dto = BusDto.fromEntity(bus)
            withTimeoutOrNull(WRITE_TIMEOUT_MS) {
                db.collection(COL_BUSES).document(bus.busId).set(dto).awaitResult()
                true
            } ?: throw IllegalStateException("Timed out saving bus to Firestore.")

            val newVersion = bumpScheduleVersion(db, updatedBy)
            AdminSyncOutcome(
                localSaved = true,
                cloudSynced = true,
                newVersion = newVersion,
                message = "Bus synced to cloud (v$newVersion)."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Bus saved locally but cloud sync failed", e)
            AdminSyncOutcome(
                localSaved = true,
                cloudSynced = false,
                message = "Bus saved locally. Cloud sync pending: ${e.message}"
            )
        }
    }

    /**
     * Super Admin: Deletes a bus locally and in Firestore, bumping `scheduleVersion`.
     */
    suspend fun deleteBus(busId: String, updatedBy: String): AdminSyncOutcome = withContext(Dispatchers.IO) {
        transitDao.deleteBusById(busId)

        val db = firestore ?: return@withContext AdminSyncOutcome(
            localSaved = true,
            cloudSynced = false,
            message = "Bus removed locally (Firestore unavailable)."
        )

        try {
            withTimeoutOrNull(WRITE_TIMEOUT_MS) {
                db.collection(COL_BUSES).document(busId).delete().awaitResult()
                true
            } ?: throw IllegalStateException("Timed out deleting bus from Firestore.")

            val newVersion = bumpScheduleVersion(db, updatedBy)
            AdminSyncOutcome(
                localSaved = true,
                cloudSynced = true,
                newVersion = newVersion,
                message = "Bus removed & synced (v$newVersion)."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Bus removed locally but cloud sync failed", e)
            AdminSyncOutcome(
                localSaved = true,
                cloudSynced = false,
                message = "Bus removed locally. Cloud sync pending: ${e.message}"
            )
        }
    }

    /**
     * Super Admin: Creates or updates a Driver / Bus Admin account locally and in Firestore.
     */
    suspend fun saveStaffAccount(account: StaffAccountEntity): AdminSyncOutcome = withContext(Dispatchers.IO) {
        staffDao.insertStaffAccount(account)

        val db = firestore ?: return@withContext AdminSyncOutcome(
            localSaved = true,
            cloudSynced = false,
            message = "Account saved locally (Firestore unavailable)."
        )

        try {
            val dto = StaffAccountDto.fromEntity(account)
            withTimeoutOrNull(WRITE_TIMEOUT_MS) {
                db.collection(COL_STAFF_ACCOUNTS).document(account.staffId).set(dto).awaitResult()
                true
            } ?: throw IllegalStateException("Timed out saving staff account to Firestore.")

            AdminSyncOutcome(
                localSaved = true,
                cloudSynced = true,
                message = "Staff account synced to cloud."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Staff saved locally but cloud sync failed", e)
            AdminSyncOutcome(
                localSaved = true,
                cloudSynced = false,
                message = "Account saved locally. Cloud sync pending: ${e.message}"
            )
        }
    }

    /**
     * Super Admin: Deletes a Driver / Bus Admin account locally and in Firestore.
     */
    suspend fun deleteStaffAccount(staffId: String): AdminSyncOutcome = withContext(Dispatchers.IO) {
        staffDao.deleteStaffAccountById(staffId)

        val db = firestore ?: return@withContext AdminSyncOutcome(
            localSaved = true,
            cloudSynced = false,
            message = "Account deleted locally (Firestore unavailable)."
        )

        try {
            withTimeoutOrNull(WRITE_TIMEOUT_MS) {
                db.collection(COL_STAFF_ACCOUNTS).document(staffId).delete().awaitResult()
                true
            } ?: throw IllegalStateException("Timed out deleting staff account from Firestore.")

            AdminSyncOutcome(
                localSaved = true,
                cloudSynced = true,
                message = "Staff account removed from cloud."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Staff deleted locally but cloud delete failed", e)
            AdminSyncOutcome(
                localSaved = true,
                cloudSynced = false,
                message = "Account removed locally. Cloud sync pending: ${e.message}"
            )
        }
    }

    private suspend fun bumpScheduleVersion(db: FirebaseFirestore, updatedBy: String): Long {
        val currentRemote = withTimeoutOrNull(AUTH_TIMEOUT_MS) {
            db.collection(COL_META).document(DOC_SCHEDULE_META).get().awaitResult()
        }?.toObject(ScheduleMetaDto::class.java)?.scheduleVersion ?: 0L
        val localVersion = appPreferences.scheduleVersion.first()
        val nextVersion = maxOf(currentRemote, localVersion) + 1L

        val metaDto = ScheduleMetaDto(
            scheduleVersion = nextVersion,
            updatedAtMs = System.currentTimeMillis(),
            updatedBy = updatedBy
        )
        withTimeoutOrNull(WRITE_TIMEOUT_MS) {
            db.collection(COL_META).document(DOC_SCHEDULE_META).set(metaDto).awaitResult()
            true
        } ?: throw IllegalStateException("Timed out bumping schedule_version.")

        appPreferences.setScheduleVersion(nextVersion)
        return nextVersion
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
        private const val CLOUD_SEED_TIMEOUT_MS = 25_000L
        private const val AUTH_TIMEOUT_MS = 8_000L
        private const val WRITE_TIMEOUT_MS = 15_000L
        private const val BATCH_CHUNK_SIZE = 400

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
