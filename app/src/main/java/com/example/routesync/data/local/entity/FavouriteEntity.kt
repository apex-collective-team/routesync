package com.example.routesync.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favourites")
data class FavouriteEntity(
    @PrimaryKey(autoGenerate = true)
    val favId: Long = 0L,
    val routeId: String,
    val direction: String,
    val stopId: String? = null,
    val createdAtMs: Long = System.currentTimeMillis()
)
