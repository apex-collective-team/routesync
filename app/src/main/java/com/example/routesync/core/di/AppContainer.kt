package com.example.routesync.core.di

import android.content.Context
import com.example.routesync.data.local.AppDatabase
import com.example.routesync.data.local.SeedDataLoader
import com.example.routesync.data.local.dao.StaffDao
import com.example.routesync.data.local.dao.TransitDao
import com.example.routesync.data.local.dao.UserPrefsDao
import com.example.routesync.data.prefs.AppPreferences
import com.example.routesync.data.remote.FirestoreSyncManager
import com.example.routesync.data.repository.TransitRepository
import com.example.routesync.domain.alarm.ReminderScheduler

/**
 * Manual Dependency Injection container initialized in [com.example.routesync.RouteSyncApplication].
 * Acts as the single source for lazy singletons across the app (Database, Preferences, Repository, Alarms).
 */
class AppContainer(private val context: Context) {

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(context)
    }

    val transitDao: TransitDao by lazy {
        database.transitDao()
    }

    val userPrefsDao: UserPrefsDao by lazy {
        database.userPrefsDao()
    }

    val staffDao: StaffDao by lazy {
        database.staffDao()
    }

    val appPreferences: AppPreferences by lazy {
        AppPreferences(context)
    }

    val seedDataLoader: SeedDataLoader by lazy {
        SeedDataLoader(
            context = context,
            transitDao = transitDao,
            appPreferences = appPreferences
        )
    }

    val firestoreSyncManager: FirestoreSyncManager by lazy {
        FirestoreSyncManager(
            transitDao = transitDao,
            staffDao = staffDao,
            appPreferences = appPreferences
        )
    }

    val transitRepository: TransitRepository by lazy {
        TransitRepository(
            transitDao = transitDao,
            userPrefsDao = userPrefsDao,
            staffDao = staffDao,
            appPreferences = appPreferences,
            seedDataLoader = seedDataLoader,
            firestoreSyncManager = firestoreSyncManager
        )
    }

    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(
            context = context,
            transitRepository = transitRepository
        )
    }

    suspend fun seedDatabaseIfEmpty(): Boolean {
        return seedDataLoader.seedIfDatabaseEmpty()
    }
}
