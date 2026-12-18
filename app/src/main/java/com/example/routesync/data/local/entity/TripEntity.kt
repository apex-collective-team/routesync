package com.example.routesync.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "trips",
    foreignKeys = [
        ForeignKey(
            entity = BusEntity::class,
            parentColumns = ["busId"],
            childColumns = ["busId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RouteEntity::class,
            parentColumns = ["routeId"],
            childColumns = ["routeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["busId"]),
        Index(value = ["routeId"])
    ]
)
data class TripEntity(
    @PrimaryKey
    val tripId: String,
    val busId: String,
    val routeId: String,
    val direction: String, // TO_CAMPUS or FROM_CAMPUS
    val departureMinutes: Int,
    val isActive: Boolean = true
) {
    companion object {
        const val DIRECTION_TO_CAMPUS = "TO_CAMPUS"
        const val DIRECTION_FROM_CAMPUS = "FROM_CAMPUS"
    }
}
