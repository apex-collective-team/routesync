package com.example.routesync

import android.app.Application
import android.util.Log
import com.example.routesync.core.di.AppContainer
import com.example.routesync.core.util.OsmdroidConfigHelper
import com.example.routesync.domain.alarm.ReminderBroadcastReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RouteSyncApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderBroadcastReceiver.ensureNotificationChannel(this)
        OsmdroidConfigHelper.ensureInitialized(this)
        seedDatabaseAsync()
    }

    private fun seedDatabaseAsync() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                container.seedDatabaseIfEmpty()
            } catch (e: Exception) {
                Log.e("RouteSyncApplication", "Failed to seed Room database asynchronously", e)
            }
        }
    }
}
