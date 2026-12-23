package com.example.service

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.data.model.PinDrop
import com.example.data.repository.GarbieRepository
import com.example.util.ProximityAlertNotifier
import com.example.util.ProximityAlertSettings
import com.example.util.ProximityAlertTracker
import com.example.util.ProximityPrefs
import com.example.util.hasLocationPermission
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

private const val TAG = "ProximityRadarService"

/**
 * User-initiated foreground location service that watches marked spots while active and posts
 * high-priority sticker notifications when nearing them (no background location permission needed).
 */
class ProximityRadarService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var fusedClient: FusedLocationProviderClient
    private val tracker = ProximityAlertTracker()

    private var privateJob: Job? = null
    private var publicJob: Job? = null
    private var privatePins: List<PinDrop> = emptyList()
    private var publicPins: List<PinDrop> = emptyList()
    private var lastLat: Double? = null
    private var lastLng: Double? = null
    private var settings: ProximityAlertSettings = ProximityAlertSettings()
    private var locationStarted = false

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return
            lastLat = loc.latitude
            lastLng = loc.longitude
            evaluateNow()
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        ProximityAlertNotifier.ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ProximityAlertNotifier.ACTION_STOP_RADAR, ACTION_STOP -> {
                val updated = ProximityPrefs.load(this).copy(enabled = false)
                ProximityPrefs.save(this, updated)
                stopRadar()
                return START_NOT_STICKY
            }
            ACTION_RESET_COOLDOWNS -> {
                tracker.reset()
                evaluateNow()
                return START_STICKY
            }
            ACTION_UPDATE_SETTINGS -> {
                settings = ProximityPrefs.load(this)
                if (!settings.enabled) {
                    stopRadar()
                    return START_NOT_STICKY
                }
                updateTrackingNotification()
                evaluateNow()
                return START_STICKY
            }
        }

        settings = ProximityPrefs.load(this)
        if (!hasLocationPermission(this)) {
            Log.w(TAG, "Missing location permission; stopping ProximityRadarService.")
            stopRadar()
            return START_NOT_STICKY
        }

        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            Log.w(TAG, "User not signed in; stopping ProximityRadarService.")
            stopRadar()
            return START_NOT_STICKY
        }

        val notification = ProximityAlertNotifier.buildTrackingNotification(
            context = this,
            statusText = buildStatusText(),
            stopServiceIntent = stopIntent(this)
        )
        val started = runCatching {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                ProximityAlertNotifier.TRACKING_NOTIFICATION_ID,
                notification,
                fgsType
            )
            true
        }.onFailure { err ->
            Log.e(TAG, "Could not start foreground location service: ${err.message}", err)
        }.getOrDefault(false)

        if (!started) {
            stopRadar()
            return START_NOT_STICKY
        }

        _isRunning.value = true
        subscribeToPins(uid)
        startLocationUpdates()
        return START_STICKY
    }

    private fun subscribeToPins(uid: String) {
        if (privateJob != null && publicJob != null) return
        val repository = GarbieRepository(applicationContext)

        privateJob = serviceScope.launch {
            repository.observePrivateDrops(uid)
                .catch { err -> Log.w(TAG, "Private drops stream error: ${err.message}") }
                .collect { pins ->
                    privatePins = pins
                    updateTrackingNotification()
                    evaluateNow()
                }
        }
        publicJob = serviceScope.launch {
            repository.observePublicPickups()
                .catch { err -> Log.w(TAG, "Public pickups stream error: ${err.message}") }
                .collect { pins ->
                    publicPins = pins
                    updateTrackingNotification()
                    evaluateNow()
                }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        if (locationStarted || !hasLocationPermission(this)) return
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000L)
            .setMinUpdateIntervalMillis(3_000L)
            .setMinUpdateDistanceMeters(8f)
            .build()
        runCatching {
            fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
            locationStarted = true
        }.onFailure { err ->
            Log.e(TAG, "Failed requesting location updates: ${err.message}", err)
        }
    }

    private fun evaluateNow() {
        val lat = lastLat ?: return
        val lng = lastLng ?: return
        val allPins = privatePins + publicPins
        val hits = tracker.evaluate(lat, lng, allPins, settings)
        hits.forEach { hit ->
            ProximityAlertNotifier.postProximityAlert(this, hit)
        }
    }

    private fun buildStatusText(): String {
        val count = (privatePins + publicPins).size
        val radiusLabel = settings.radiusOption.label
        val stickerLabel = when {
            settings.selectedStickers.isEmpty() -> "all stickers"
            settings.selectedStickers.size == 1 -> settings.selectedStickers.first().label
            else -> "${settings.selectedStickers.size} sticker types"
        }
        return if (count > 0) {
            "Watching $count spots ($stickerLabel) within $radiusLabel"
        } else {
            "Ready within $radiusLabel • waiting for marked spots"
        }
    }

    private fun updateTrackingNotification() {
        if (!_isRunning.value) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val notification = ProximityAlertNotifier.buildTrackingNotification(
            context = this,
            statusText = buildStatusText(),
            stopServiceIntent = stopIntent(this)
        )
        runCatching {
            manager.notify(ProximityAlertNotifier.TRACKING_NOTIFICATION_ID, notification)
        }
    }

    private fun stopRadar() {
        if (locationStarted) {
            runCatching { fusedClient.removeLocationUpdates(locationCallback) }
            locationStarted = false
        }
        privateJob?.cancel()
        publicJob?.cancel()
        privateJob = null
        publicJob = null
        _isRunning.value = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (locationStarted) {
            runCatching { fusedClient.removeLocationUpdates(locationCallback) }
            locationStarted = false
        }
        serviceScope.cancel()
        _isRunning.value = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.example.service.action.START_RADAR"
        const val ACTION_STOP = "com.example.service.action.STOP_RADAR"
        const val ACTION_UPDATE_SETTINGS = "com.example.service.action.UPDATE_RADAR_SETTINGS"
        const val ACTION_RESET_COOLDOWNS = "com.example.service.action.RESET_RADAR_COOLDOWNS"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context.applicationContext, ProximityRadarService::class.java).apply {
                action = ACTION_START
            }
            runCatching {
                ContextCompat.startForegroundService(context.applicationContext, intent)
            }.onFailure { err ->
                Log.e(TAG, "Unable to launch ProximityRadarService: ${err.message}", err)
            }
        }

        fun stop(context: Context) {
            val intent = stopIntent(context.applicationContext)
            runCatching {
                context.applicationContext.startService(intent)
            }
        }

        fun notifySettingsChanged(context: Context) {
            if (!_isRunning.value) return
            val intent = Intent(context.applicationContext, ProximityRadarService::class.java).apply {
                action = ACTION_UPDATE_SETTINGS
            }
            runCatching {
                context.applicationContext.startService(intent)
            }
        }

        fun resetCooldowns(context: Context) {
            if (!_isRunning.value) return
            val intent = Intent(context.applicationContext, ProximityRadarService::class.java).apply {
                action = ACTION_RESET_COOLDOWNS
            }
            runCatching {
                context.applicationContext.startService(intent)
            }
        }

        private fun stopIntent(context: Context): Intent =
            Intent(context.applicationContext, ProximityRadarService::class.java).apply {
                action = ProximityAlertNotifier.ACTION_STOP_RADAR
            }
    }
}
