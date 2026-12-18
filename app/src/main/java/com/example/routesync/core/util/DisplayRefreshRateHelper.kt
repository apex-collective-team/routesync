package com.example.routesync.core.util

import android.app.Activity
import android.os.Build
import android.util.Log
import android.view.Display

/**
 * Requests the highest supported display refresh rate (e.g. 120Hz) matching the current
 * physical resolution so Compose animations and map scrolling run at native high refresh rate.
 */
object DisplayRefreshRateHelper {

    fun enableHighRefreshRate(activity: Activity) {
        runCatching {
            val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display ?: @Suppress("DEPRECATION") activity.windowManager.defaultDisplay
            } else {
                @Suppress("DEPRECATION")
                activity.windowManager.defaultDisplay
            }
            if (display == null) return

            val currentMode = display.mode
            val bestMode = display.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: return

            if (bestMode.modeId != currentMode.modeId && bestMode.refreshRate > currentMode.refreshRate) {
                val params = activity.window.attributes
                params.preferredDisplayModeId = bestMode.modeId
                activity.window.attributes = params
            }

            // preferredDisplayModeId is available to this project's SDK and requests the
            // highest native cadence without relying on newer View frame-rate APIs.
        }.onFailure { e ->
            Log.w("RouteSync", "Unable to set preferred high refresh rate display mode", e)
        }
    }
}
