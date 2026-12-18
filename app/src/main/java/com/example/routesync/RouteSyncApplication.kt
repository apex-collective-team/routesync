package com.example.routesync

import android.app.Application
import android.util.Log
import com.example.routesync.core.di.AppContainer
import com.example.routesync.core.util.OsmdroidConfigHelper
import com.example.routesync.domain.alarm.ReminderBroadcastReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RouteSyncApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderBroadcastReceiver.ensureNotificationChannel(this)
        warmUpAsync()
    }

    private fun warmUpAsync() {
        appScope.launch {
            runCatching { OsmdroidConfigHelper.ensureInitialized(this@RouteSyncApplication) }
                .onFailure { Log.w("RouteSyncApplication", "Failed to pre-init OSMdroid", it) }
            try {
                container.seedDatabaseIfEmpty()
                container.seedDataLoader.loadRouteSegmentShapes()
            } catch (e: Exception) {
                Log.e("RouteSyncApplication", "Failed to seed Room database asynchronously", e)
            }
        }
    }
}
