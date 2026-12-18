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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed class ReminderToggleResult {
    data class Scheduled(
        val message: String,
        val isTomorrow: Boolean,
        val usedExactAlarm: Boolean = true,
        val triggerEpochMs: Long = 0L
    ) : ReminderToggleResult()
    data class Cancelled(val message: String) : ReminderToggleResult()
    data class Error(val message: String) : ReminderToggleResult()
}

class ReminderScheduler(
    private val context: Context,
    private val transitRepository: TransitRepository
) {
    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        val am = alarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    suspend fun toggleReminder(
        trip: BusTripUi,
        stopId: String,
        stopName: String,
        leadMinutes: Int = TransitConfig.DEFAULT_REMINDER_LEAD_MINUTES
    ): ReminderToggleResult {
        return try {
            val existing = transitRepository.getReminderSync(trip.tripId, stopId)
            if (existing != null && existing.isEnabled) {
                // Cancel existing reminder for this trip & stop
                cancelAlarm(existing.requestCode)
                transitRepository.deleteReminder(existing.reminderId)
                ReminderToggleResult.Cancelled("Reminder cancelled for ${trip.busDisplayName}")
            } else {
                // Schedule new reminder anchored to this stop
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
        ReminderBroadcastReceiver.ensureNotificationChannel(context)

        val nowMs = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        val targetMinutes = trip.targetStopArrivalMinutes
        val today = LocalDate.now(zoneId)
        val scheduledTodayMs = today
            .atStartOfDay(zoneId)
            .plusMinutes(targetMinutes.toLong())
            .toInstant()
            .toEpochMilli()
        val windowEndMs = scheduledTodayMs + (TransitConfig.ARRIVAL_WINDOW_HALF_SECONDS * 1000L)

        var isTomorrow = false
        var isImmediate = false
        val triggerMs: Long

        if (nowMs > windowEndMs) {
            // Bus has already departed today; schedule for tomorrow's run
            isTomorrow = true
            val scheduledTomorrowMs = today.plusDays(1)
                .atStartOfDay(zoneId)
                .plusMinutes(targetMinutes.toLong())
                .toInstant()
                .toEpochMilli()
            triggerMs = scheduledTomorrowMs - (leadMinutes * 60_000L)
        } else {
            val normalTriggerMs = scheduledTodayMs - (leadMinutes * 60_000L)
            if (normalTriggerMs <= nowMs) {
                // Trip departs sooner than the default lead time (or is arriving now): fire shortly instead of dropping
                isImmediate = true
                triggerMs = nowMs + IMMEDIATE_TRIGGER_DELAY_MS
            } else {
                triggerMs = normalTriggerMs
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

        val usedExactAlarm = scheduleAlarmSafely(triggerMs, pendingIntent)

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

        val triggerTimeFormatted = Instant.ofEpochMilli(triggerMs)
            .atZone(zoneId)
            .toLocalTime()
            .format(TIME_FORMATTER)

        val confirmMessage = when {
            isTomorrow -> "Reminder set for tomorrow at $triggerTimeFormatted (${TimeFormatUtils.minutesTo12Hour(targetMinutes)} bus)"
            isImmediate -> "Bus departs soon — reminder set for $triggerTimeFormatted"
            else -> "Reminder set for $triggerTimeFormatted (${leadMinutes}m before ${trip.windowFormatted})"
        }

        return ReminderToggleResult.Scheduled(
            message = confirmMessage,
            isTomorrow = isTomorrow,
            usedExactAlarm = usedExactAlarm,
            triggerEpochMs = triggerMs
        )
    }

    /**
     * Schedules the wakeup alarm using exact timing when permitted, falling back safely to
     * [AlarmManager.setAndAllowWhileIdle] when exact alarm permission is denied.
     *
     * @return true if an exact alarm was scheduled, false if inexact fallback was used.
     */
    fun scheduleAlarmSafely(triggerMs: Long, pendingIntent: PendingIntent): Boolean {
        val am = alarmManager ?: return false
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
                    true
                } else {
                    Log.w("RouteSync", "Exact alarm permission denied; falling back to setAndAllowWhileIdle")
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
                    false
                }
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
                true
            }
        } catch (e: SecurityException) {
            Log.w("RouteSync", "SecurityException scheduling exact alarm, falling back to setAndAllowWhileIdle: ${e.message}")
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
            false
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

    companion object {
        private const val IMMEDIATE_TRIGGER_DELAY_MS = 3_000L
        private val TIME_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("hh:mm a", Locale.US)
    }
}
