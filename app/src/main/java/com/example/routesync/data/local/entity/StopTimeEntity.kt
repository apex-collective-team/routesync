package com.example.routesync.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "stop_times",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["tripId"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StopEntity::class,
            parentColumns = ["stopId"],
            childColumns = ["stopId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["tripId"]),
        Index(value = ["stopId"])
    ]
)
data class StopTimeEntity(
    @PrimaryKey(autoGenerate = true)
    val stopTimeId: Long = 0L,
    val tripId: String,
    val stopId: String,
    val stopOrder: Int,
    val arrivalMinutes: Int
)
