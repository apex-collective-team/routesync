package com.example.routesync.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.data.local.entity.TripEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "routesync_user_prefs")

class AppPreferences(private val context: Context) {

    private object PreferencesKeys {
        val SCHEDULE_VERSION = longPreferencesKey("schedule_version")
        val LOCAL_SEED_VERSION = longPreferencesKey("local_seed_version")
        val LAST_ROUTE_ID = stringPreferencesKey("last_route_id")
        val LAST_DIRECTION = stringPreferencesKey("last_direction")
    }

    val scheduleVersion: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.SCHEDULE_VERSION] ?: TransitConfig.LOCAL_SEED_VERSION
    }

    val localSeedVersion: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LOCAL_SEED_VERSION] ?: 0L
    }

    val lastRouteId: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LAST_ROUTE_ID]
    }

    val lastDirection: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.LAST_DIRECTION] ?: TripEntity.DIRECTION_TO_CAMPUS
    }

    suspend fun setScheduleVersion(version: Long) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SCHEDULE_VERSION] = version
        }
    }

    suspend fun setLocalSeedVersion(version: Long) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LOCAL_SEED_VERSION] = version
        }
    }

    suspend fun setLastRouteId(routeId: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_ROUTE_ID] = routeId
        }
    }

    suspend fun setLastDirection(direction: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_DIRECTION] = direction
        }
    }
}
