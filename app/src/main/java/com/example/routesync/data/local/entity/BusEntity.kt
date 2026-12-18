package com.example.routesync.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "buses")
data class BusEntity(
    @PrimaryKey
    val busId: String,
    val busNumber: String,
    val displayName: String,
    val trackerHashId: String,
    val isActive: Boolean = true
)
