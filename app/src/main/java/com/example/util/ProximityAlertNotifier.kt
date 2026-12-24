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
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import java.io.File
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object ProximityAlertNotifier {
    const val CHANNEL_ALERTS = "garbie_proximity_alerts"
    const val CHANNEL_ALERTS_CRUMMING = "garbie_alerts_crumming_v1"
    const val CHANNEL_ALERTS_CHIME = "garbie_alerts_chime_v1"
    const val CHANNEL_ALERTS_MUTE = "garbie_alerts_mute_v1"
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

        // Per-sound channels: Android locks a channel's sound at creation,
        // so each picker choice gets its own channel. Crumming plays via
        // MediaPlayer from the exact bundled clip (see playAlertSound),
        // so its channel itself is silent to avoid double audio.
        listOf(
            Triple(CHANNEL_ALERTS_CRUMMING, "Nearby Treasure Alerts (Crumming)", null as Uri?),
            Triple(CHANNEL_ALERTS_CHIME, "Nearby Treasure Alerts (Chime)",
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)),
            Triple(CHANNEL_ALERTS_MUTE, "Nearby Treasure Alerts (Mute)", null as Uri?)
        ).forEach { (id, name, soundUri) ->
            manager.createNotificationChannel(
                NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Live alerts when you near marked pins or free curb pickups"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 200, 100, 200)
                    if (soundUri != null) {
                        setSound(soundUri, AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                    } else {
                        setSound(null, null)
                    }
                }
            )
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

    /** Exact Richard-chosen clip, bundled base64 in assets (GitHub text push
     *  cannot carry binary); decoded once to internal storage, byte-identical. */
    private fun crummingFile(context: Context): File? = runCatching {
        val out = File(context.filesDir, "alert-crumming.mp3")
        if (!out.exists() || out.length() == 0L) {
            val b64 = context.assets.open("alert-crumming.mp3.b64")
                .bufferedReader().use { it.readText() }
            out.writeBytes(Base64.decode(b64, Base64.DEFAULT))
        }
        out
    }.getOrNull()

    fun playAlertSound(context: Context, option: AlertSoundOption) {
        // Vibrate for every choice, mute included.
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 200, 100, 200), -1))
        }
        when (option) {
            AlertSoundOption.MUTE -> Unit
            AlertSoundOption.CHIME -> runCatching {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
                    .startTone(ToneGenerator.TONE_PROP_BEEP, 350)
            }
            AlertSoundOption.CRUMMING -> runCatching {
                val file = crummingFile(context) ?: return@runCatching
                MediaPlayer().apply {
                    setAudioAttributes(AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build())
                    setDataSource(file.absolutePath)
                    setOnCompletionListener { it.release() }
                    setOnErrorListener { mp, _, _ -> mp.release(); true }
                    prepare()
                    start()
                }
            }
        }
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
        ensureChannels(context)
        val soundOption = ProximityPrefs.load(context).alertSound
        playAlertSound(context, soundOption)
        if (!hasNotificationPermission(context)) return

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

        val notification = NotificationCompat.Builder(context, when (soundOption) {
                AlertSoundOption.CRUMMING -> CHANNEL_ALERTS_CRUMMING
                AlertSoundOption.CHIME -> CHANNEL_ALERTS_CHIME
                AlertSoundOption.MUTE -> CHANNEL_ALERTS_MUTE
            })
            .setSmallIcon(R.drawable.ic_stat_radar)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVibrate(longArrayOf(0, 200, 100, 200))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                (hit.key.hashCode() and 0x7FFFFFFF).coerceAtLeast(5000),
                notification
            )
        }
    }
}
