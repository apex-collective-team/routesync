package com.example.routesync.domain.alarm

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.routesync.RouteSyncApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? RouteSyncApplication
        val container = app?.container
        val repository = container?.transitRepository
        val reminderScheduler = container?.reminderScheduler

        if (repository == null || reminderScheduler == null) {
            pendingResult.finish()
            return
        }

        ReminderBroadcastReceiver.ensureNotificationChannel(context)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val nowMs = System.currentTimeMillis()
                val activeReminders = repository.getActiveRemindersSync()

                for (reminder in activeReminders) {
                    if (reminder.triggerEpochMs > nowMs) {
                        val alarmIntent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
                            action = ReminderBroadcastReceiver.ACTION_FIRE_REMINDER
                            putExtra(ReminderBroadcastReceiver.EXTRA_TRIP_ID, reminder.tripId)
                            putExtra(ReminderBroadcastReceiver.EXTRA_STOP_ID, reminder.stopId)
                            putExtra(ReminderBroadcastReceiver.EXTRA_BUS_DISPLAY_NAME, reminder.busDisplayName)
                            putExtra(ReminderBroadcastReceiver.EXTRA_STOP_NAME, reminder.stopName)
                            putExtra(ReminderBroadcastReceiver.EXTRA_REQUEST_CODE, reminder.requestCode)
                        }

                        val pendingIntent = PendingIntent.getBroadcast(
                            context,
                            reminder.requestCode,
                            alarmIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )

                        reminderScheduler.scheduleAlarmSafely(reminder.triggerEpochMs, pendingIntent)
                    } else {
                        // Expired while phone was powered off
                        repository.deleteReminder(reminder.reminderId)
                    }
                }
            } catch (e: Exception) {
                Log.w("RouteSync", "Error restoring reminders in BootCompletedReceiver: ${e.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
