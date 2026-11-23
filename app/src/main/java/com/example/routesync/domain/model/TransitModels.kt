package com.example.routesync.domain.model

/**
 * Tap-a-Stop Bus Stand Timetable model returned by the TransitDao JOIN query.
 * Represents an individual scheduled bus arrival passing through a specific bus stop.
 */
data class StopTimetableRow(
    val tripId: String,
    val routeId: String,
    val routeName: String,
    val routeCode: String,
    val busId: String,
    val busNumber: String,
    val busDisplayName: String,
    val direction: String,
    val arrivalMinutes: Int,
    val stopOrder: Int,
    val stopId: String,
    val stopName: String
)
