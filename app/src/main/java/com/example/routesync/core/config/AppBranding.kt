package com.example.routesync.core.config

/**
 * Single source of truth for app branding, corridor names, and share message phrasing.
 * To rebrand the app, update values here and in [res/values/strings.xml].
 */
object AppBranding {
    const val TAGLINE = "Live Campus & City Transit Assistant"
    const val CORRIDOR_TITLE = "Vamanjoor Corridor"

    /**
     * Formats WhatsApp / native share message for a bus arrival window.
     * Keeps brand phrasing centralized and easily customizable.
     */
    fun formatShareMessage(
        busDisplayName: String,
        routeCode: String,
        stopName: String,
        arrivalWindow: String
    ): String {
        return "Catching the $busDisplayName (Route $routeCode) at $stopName. Expected arrival window: $arrivalWindow. Tracked via RouteSync."
    }
}
