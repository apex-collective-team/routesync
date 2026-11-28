package com.example.routesync.core.config

/**
 * Centralized domain constants and tuning parameters for RouteSync.
 * Modifying these values tunes transit engine behaviors across the entire app.
 */
object TransitConfig {
    /** Half-window duration in seconds for Smart Arrival Engine (± 2.5 minutes = 150 seconds). */
    const val ARRIVAL_WINDOW_HALF_SECONDS: Long = 150L

    /** Driver emergency alert auto-expiry on the client (90 minutes in milliseconds). */
    const val DRIVER_ALERT_EXPIRY_MS: Long = 90L * 60 * 1000L

    /** Minimum allowed remaining duration when adjusting a driver alert (5 minutes). */
    const val MIN_DRIVER_ALERT_DURATION_MS: Long = 5L * 60 * 1000L

    /** Maximum allowed remaining duration when adjusting a driver alert (180 minutes). */
    const val MAX_DRIVER_ALERT_DURATION_MS: Long = 180L * 60 * 1000L

    /** Map simulation position update interval (2000 milliseconds). */
    const val SIMULATION_TICK_MS: Long = 2000L

    /** Default map center latitude (Vamanjoor Corridor / SJEC Gate on NH169). */
    const val DEFAULT_MAP_LAT: Double = 12.9112

    /** Default map center longitude (Vamanjoor Corridor / SJEC Gate on NH169). */
    const val DEFAULT_MAP_LNG: Double = 74.8973

    /** Default initial map zoom level. */
    const val DEFAULT_MAP_ZOOM: Double = 13.5

    /** Compact (default) height fraction of the OSMdroid map in commuter view (24% of screen). */
    const val MAP_COLLAPSED_HEIGHT_FRACTION: Float = 0.24f

    /** Medium height fraction when tapping the map (40% of screen). */
    const val MAP_MEDIUM_HEIGHT_FRACTION: Float = 0.40f

    /** Expanded height fraction of the OSMdroid map in commuter view. */
    const val MAP_EXPANDED_HEIGHT_FRACTION: Float = 0.88f

    /** Height in dp of the collapsed map bar when the map is hidden. */
    const val MAP_HIDDEN_STRIP_HEIGHT_DP: Int = 48

    /** Baseline version for seed catalog in assets/seed_routes.json. */
    const val LOCAL_SEED_VERSION: Long = 4L

    /** Default reminder lead time in minutes before scheduled arrival (10 minutes). */
    const val DEFAULT_REMINDER_LEAD_MINUTES: Int = 10

    /** Notification Channel ID for departure reminders. */
    const val NOTIFICATION_CHANNEL_ID: String = "transit_reminders"

    /** Notification Channel user-visible name. */
    const val NOTIFICATION_CHANNEL_NAME: String = "Bus Departure Reminders"
}
