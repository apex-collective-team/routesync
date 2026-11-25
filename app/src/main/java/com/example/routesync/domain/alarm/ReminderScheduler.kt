package com.example.routesync.domain.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.routesync.core.config.TransitConfig
import com.example.routesync.core.util.TimeFormatUtils
import com.example.routesync.data.local.entity.ReminderEntity
import com.example.routesync.data.repository.TransitRepository
import com.example.routesync.domain.model.BusTripUi
import java.time.LocalDate
import java.time.ZoneId

sealed class ReminderToggleResult {
    data class Scheduled(val message: String, val isTomorrow: Boolean) : ReminderToggleResult()
    data class Cancelled(val message: String) : ReminderToggleResult()
    data class Error(val message: String) : ReminderToggleResult()
}

class ReminderScheduler(
    private val context: Context,
    private val transitRepository: TransitRepository
) {
    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    suspend fun toggleReminder(
        trip: BusTripUi,
        stopId: String,
        stopName: String,
        leadMinutes: Int = TransitConfig.DEFAULT_REMINDER_LEAD_MINUTES
    ): ReminderToggleResult {
        return try {
            val existing = transitRepository.getReminderSync(trip.tripId, stopId)
            if (existing != null && existing.isEnabled) {
                // Cancel existing reminder
                cancelAlarm(existing.requestCode)
                transitRepository.deleteReminder(trip.tripId, stopId)
                ReminderToggleResult.Cancelled("Reminder cancelled for ${trip.busDisplayName}")
            } else {
                // Schedule new reminder
                scheduleReminder(trip, stopId, stopName, leadMinutes)
            }
        } catch (e: Exception) {
            Log.e("RouteSync", "Failed to toggle reminder: ${e.message}", e)
            ReminderToggleResult.Error("Could not schedule reminder: ${e.message}")
        }
    }

    private suspend fun scheduleReminder(
        trip: BusTripUi,
        stopId: String,
        stopName: String,
        leadMinutes: Int
    ): ReminderToggleResult {
        val nowMs = System.currentTimeMillis()
        val targetMinutes = trip.targetStopArrivalMinutes
        val todayMidnightMs = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val scheduledTodayMs = todayMidnightMs + targetMinutes * 60 * 1000L

        var isTomorrow = false
        val triggerMs: Long

        if (scheduledTodayMs < nowMs) {
            // Bus has already departed today; schedule for tomorrow's run
            isTomorrow = true
            val tomorrowMidnightMs = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val scheduledTomorrowMs = tomorrowMidnightMs + targetMinutes * 60 * 1000L
            triggerMs = scheduledTomorrowMs - (leadMinutes * 60 * 1000L)
        } else {
            val normalTriggerMs = scheduledTodayMs - (leadMinutes * 60 * 1000L)
            triggerMs = if (normalTriggerMs <= nowMs) {
                // Bus departs within the lead window, fire in 3 seconds
                nowMs + 3_000L
            } else {
                normalTriggerMs
            }
        }

        val requestCode = (trip.tripId.hashCode() xor stopId.hashCode()) and 0x7FFFFFFF

        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_FIRE_REMINDER
            putExtra(ReminderBroadcastReceiver.EXTRA_TRIP_ID, trip.tripId)
            putExtra(ReminderBroadcastReceiver.EXTRA_STOP_ID, stopId)
            putExtra(ReminderBroadcastReceiver.EXTRA_BUS_DISPLAY_NAME, trip.busDisplayName)
            putExtra(ReminderBroadcastReceiver.EXTRA_STOP_NAME, stopName)
            putExtra(ReminderBroadcastReceiver.EXTRA_ARRIVAL_WINDOW, trip.windowFormatted)
            putExtra(ReminderBroadcastReceiver.EXTRA_ROUTE_CODE, trip.routeCode)
            putExtra(ReminderBroadcastReceiver.EXTRA_REQUEST_CODE, requestCode)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleAlarmSafely(triggerMs, pendingIntent)

        val entity = ReminderEntity(
            tripId = trip.tripId,
            stopId = stopId,
            busDisplayName = trip.busDisplayName,
            stopName = stopName,
            scheduledMinutes = targetMinutes,
            triggerEpochMs = triggerMs,
            requestCode = requestCode,
            isEnabled = true
        )
        transitRepository.saveReminder(entity)

        val confirmMessage = if (isTomorrow) {
            "Reminder set for tomorrow at ${TimeFormatUtils.minutesTo12Hour(targetMinutes)}"
        } else if (triggerMs - nowMs <= 10_000L) {
            "Bus arriving soon! Reminder set for ${trip.busDisplayName}"
        } else {
            "Reminder set for ${leadMinutes}m before departure (${trip.windowFormatted})"
        }

        return ReminderToggleResult.Scheduled(confirmMessage, isTomorrow)
    }

    fun scheduleAlarmSafely(triggerMs: Long, pendingIntent: PendingIntent) {
        val am = alarmManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
                }
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
            }
        } catch (e: SecurityException) {
            Log.w("RouteSync", "SecurityException scheduling exact alarm, falling back to setAndAllowWhileIdle: ${e.message}")
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
        }
    }

    fun cancelAlarm(requestCode: Int) {
        val am = alarmManager ?: return
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ReminderBroadcastReceiver.ACTION_FIRE_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            am.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
