package com.example.routesync.domain.alarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.routesync.MainActivity
import com.example.routesync.R
import com.example.routesync.RouteSyncApplication
import com.example.routesync.core.config.TransitConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE_REMINDER) return

        val tripId = intent.getStringExtra(EXTRA_TRIP_ID).orEmpty()
        val stopId = intent.getStringExtra(EXTRA_STOP_ID).orEmpty()
        val busDisplayName = intent.getStringExtra(EXTRA_BUS_DISPLAY_NAME) ?: "City Bus"
        val stopName = intent.getStringExtra(EXTRA_STOP_NAME) ?: "Campus Stop"
        val arrivalWindow = intent.getStringExtra(EXTRA_ARRIVAL_WINDOW).orEmpty()
        val routeCode = intent.getStringExtra(EXTRA_ROUTE_CODE).orEmpty()
        val requestCode = intent.getIntExtra(EXTRA_REQUEST_CODE, 0)

        // 1. Post local departure notification
        showNotification(context, busDisplayName, routeCode, stopName, arrivalWindow, requestCode)

        // 2. Mark reminder completed / delete from Room on Dispatchers.IO
        val pendingResult = goAsync()
        val app = context.applicationContext as? RouteSyncApplication
        val repository = app?.container?.transitRepository
        if (repository != null && tripId.isNotEmpty()) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    repository.deleteReminder(tripId, stopId)
                } catch (e: Exception) {
                    Log.w("RouteSync", "Failed to clean up fired reminder: ${e.message}")
                } finally {
                    pendingResult.finish()
                }
            }
        } else {
            pendingResult.finish()
        }
    }

    private fun showNotification(
        context: Context,
        busDisplayName: String,
        routeCode: String,
        stopName: String,
        arrivalWindow: String,
        notificationId: Int
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) {
                Log.w("RouteSync", "Skipping departure notification: POST_NOTIFICATIONS permission not granted.")
                return
            }
        }

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        ensureNotificationChannel(context)

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (routeCode.isNotBlank()) {
            "$busDisplayName (Route $routeCode)"
        } else {
            busDisplayName
        }

        val content = if (arrivalWindow.isNotBlank()) {
            "Arriving at $stopName around $arrivalWindow. Head to the stop now!"
        } else {
            "Arriving soon at $stopName. Head to the stop now!"
        }

        val notification = NotificationCompat.Builder(context, TransitConfig.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_brand_logo)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            notificationManager.notify(notificationId, notification)
        } catch (e: SecurityException) {
            Log.w("RouteSync", "SecurityException posting notification: ${e.message}")
        }
    }

    companion object {
        const val ACTION_FIRE_REMINDER = "com.example.routesync.ACTION_FIRE_REMINDER"
        const val EXTRA_TRIP_ID = "extra_trip_id"
        const val EXTRA_STOP_ID = "extra_stop_id"
        const val EXTRA_BUS_DISPLAY_NAME = "extra_bus_display_name"
        const val EXTRA_STOP_NAME = "extra_stop_name"
        const val EXTRA_ARRIVAL_WINDOW = "extra_arrival_window"
        const val EXTRA_ROUTE_CODE = "extra_route_code"
        const val EXTRA_REQUEST_CODE = "extra_request_code"

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val notificationManager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                val channel = NotificationChannel(
                    TransitConfig.NOTIFICATION_CHANNEL_ID,
                    TransitConfig.NOTIFICATION_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Offline departure notifications for buses along the Vamanjoor corridor"
                    enableVibration(true)
                }
                notificationManager.createNotificationChannel(channel)
            }
        }
    }
}
