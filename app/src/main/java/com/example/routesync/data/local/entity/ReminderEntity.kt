package com.example.routesync.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val reminderId: Long = 0L,
    val tripId: String,
    val stopId: String,
    val busDisplayName: String,
    val stopName: String,
    val scheduledMinutes: Int,
    val triggerEpochMs: Long,
    val requestCode: Int,
    val isEnabled: Boolean = true
)
