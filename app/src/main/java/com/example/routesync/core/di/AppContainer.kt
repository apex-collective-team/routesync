package com.example.routesync.core.di

import android.content.Context

/**
 * Manual Dependency Injection container initialized in [com.example.routesync.RouteSyncApplication].
 * Acts as the single source for lazy singletons across the app (Database, Preferences, Repository, Alarms).
 */
class AppContainer(private val context: Context) {
    // Lazily injected components will be wired in Phase 02 through Phase 08.
}
