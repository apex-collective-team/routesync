package com.example.routesync.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "routes")
data class RouteEntity(
    @PrimaryKey
    val routeId: String,
    val routeCode: String,
    val name: String,
    val outboundLabel: String,
    val inboundLabel: String,
    val corridorTag: String,
    val isActive: Boolean = true
)
