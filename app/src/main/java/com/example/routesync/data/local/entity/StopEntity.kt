package com.example.routesync.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stops")
data class StopEntity(
    @PrimaryKey
    val stopId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val landmark: String
)
