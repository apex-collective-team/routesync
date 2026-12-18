package com.example.routesync.core.util

import android.content.Context
import android.content.Intent
import com.example.routesync.core.config.AppBranding

/**
 * Android native and WhatsApp share intent utility.
 * Formats standardized bus arrival window messages defined in [AppBranding].
 */
object ShareUtils {

    /**
     * Launches the system share chooser (WhatsApp, Messaging, etc.)
     * with the formatted arrival window text.
     */
    fun shareBusArrival(
        context: Context,
        busDisplayName: String,
        routeCode: String,
        stopName: String,
        arrivalWindow: String
    ) {
        val shareMessage = AppBranding.formatShareMessage(
            busDisplayName = busDisplayName,
            routeCode = routeCode,
            stopName = stopName,
            arrivalWindow = arrivalWindow
        )

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareMessage)
            type = "text/plain"
        }

        val shareIntent = Intent.createChooser(sendIntent, "Share Bus Timings").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(shareIntent)
    }
}
