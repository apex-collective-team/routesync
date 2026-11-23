package com.example.routesync

import android.app.Application
import android.util.Log
import com.example.routesync.core.di.AppContainer
import org.osmdroid.config.Configuration
import java.io.File

class RouteSyncApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        initOsmdroid()
    }

    private fun initOsmdroid() {
        try {
            val osmConfig = Configuration.getInstance()
            osmConfig.userAgentValue = packageName
            val basePath = File(cacheDir, "osmdroid")
            val tileCache = File(basePath, "tiles")
            osmConfig.osmdroidBasePath = basePath
            osmConfig.osmdroidTileCache = tileCache
        } catch (e: Exception) {
            Log.w("RouteSyncApplication", "Failed to initialize OSMdroid configuration", e)
        }
    }
}
