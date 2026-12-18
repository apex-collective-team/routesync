package com.example.routesync.core.util

import android.content.Context
import android.util.Log
import com.example.routesync.R
import org.osmdroid.config.Configuration
import java.io.File

/**
 * Ensures OSMdroid global configuration (custom User-Agent and app-private tile cache)
 * is initialized before any MapView instance is constructed.
 */
object OsmdroidConfigHelper {

    @Volatile
    private var initialized = false

    fun ensureInitialized(context: Context) {
        val appContext = context.applicationContext ?: context
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            runCatching {
                val osmConfig = Configuration.getInstance()
                val prefs = appContext.getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
                osmConfig.load(appContext, prefs)

                val appName = runCatching { appContext.getString(R.string.app_name) }
                    .getOrDefault("RouteSync")
                osmConfig.userAgentValue = "$appName/1.0 (${appContext.packageName})"

                val tileCacheDir = File(appContext.cacheDir, "osmdroid")
                if (!tileCacheDir.exists()) {
                    tileCacheDir.mkdirs()
                }
                osmConfig.osmdroidBasePath = tileCacheDir
                osmConfig.osmdroidTileCache = tileCacheDir
                initialized = true
            }.onFailure { e ->
                Log.w("RouteSync", "Failed to initialize OSMdroid configuration", e)
            }
        }
    }
}
