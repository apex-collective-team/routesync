package com.example.routesync.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "staff_accounts")
data class StaffAccountEntity(
    @PrimaryKey
    val staffId: String,
    val pin: String,
    val role: String, // DRIVER, BUS_ADMIN, SUPER_ADMIN
    val assignedBusId: String? = null,
    val displayName: String,
    val isActive: Boolean = true
) {
    companion object {
        const val ROLE_DRIVER = "DRIVER"
        const val ROLE_BUS_ADMIN = "BUS_ADMIN"
        const val ROLE_SUPER_ADMIN = "SUPER_ADMIN"
    }
}
