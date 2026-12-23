package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object ProximityAlertNotifier {
    const val CHANNEL_ALERTS = "garbie_proximity_alerts"
    const val CHANNEL_TRACKING = "garbie_radar_tracking"
    const val TRACKING_NOTIFICATION_ID = 4201
    const val EXTRA_OPEN_TAB = "com.example.OPEN_TAB"
    const val EXTRA_PIN_KEY = "com.example.PIN_KEY"
    const val TAB_DROPS = "drops"
    const val ACTION_STOP_RADAR = "com.example.action.STOP_PROXIMITY_RADAR"

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Nearby Treasure Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Live alerts when you near marked pins or free curb pickups"
            enableVibration(true)
        }

        val trackingChannel = NotificationChannel(
            CHANNEL_TRACKING,
            "Live Proximity Radar",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows while Garbie is watching for nearby marked spots"
            setShowBadge(false)
        }

        manager.createNotificationChannel(alertsChannel)
        manager.createNotificationChannel(trackingChannel)
    }

    fun buildTrackingNotification(
        context: Context,
        statusText: String,
        stopServiceIntent: Intent
    ): Notification {
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_DROPS)
        }
        val openPending = PendingIntent.getActivity(
            context,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPending = PendingIntent.getService(
            context,
            101,
            stopServiceIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_TRACKING)
            .setSmallIcon(R.drawable.ic_stat_radar)
            .setContentTitle("Garbie Live Spot Alerts")
            .setContentText(statusText)
            .setContentIntent(openPending)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    @SuppressLint("MissingPermission")
    fun postProximityAlert(context: Context, hit: ProximityHit) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val pin = hit.pin
        val sticker = pin.stickerEnum
        val modeLabel = if (pin.isPublic) "Free Pickup" else "Return Later"
        val title = "${sticker.emoji} ${sticker.label} nearby • ${pin.title}"
        val body = buildString {
            append("${hit.formattedDistance} ${hit.compass}")
            if (pin.locationHint.isNotBlank()) {
                append(" • ${pin.locationHint}")
            }
            append(" • $modeLabel")
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_DROPS)
            putExtra(EXTRA_PIN_KEY, hit.key)
        }
        val openPending = PendingIntent.getActivity(
            context,
            hit.key.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_radar)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                (hit.key.hashCode() and 0x7FFFFFFF).coerceAtLeast(5000),
                notification
            )
        }
    }
}
