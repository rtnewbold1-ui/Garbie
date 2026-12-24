package com.example.util

import android.content.Context
import com.example.data.model.MapSticker
import com.example.data.model.PinDrop
import com.example.data.model.PinStatus

enum class AlertRadiusOption(val label: String, val miles: Double) {
    FEET_250("250 ft", 250.0 / 5280.0),
    FEET_500("500 ft", 500.0 / 5280.0),
    QUARTER_MILE("¼ mi", 0.25),
    HALF_MILE("½ mi", 0.5),
    ONE_MILE("1 mi", 1.0);

    companion object {
        fun fromRaw(raw: String?): AlertRadiusOption =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FEET_500
    }
}

enum class AlertSoundOption(val label: String) {
    CRUMMING("🤓 OMG I'M CRUMMING!"),
    CHIME("✨ Treasure chime"),
    MUTE("🔇 Mute (vibrate only)");

    companion object {
        fun fromRaw(raw: String?): AlertSoundOption =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CRUMMING
    }
}

data class ProximityAlertSettings(
    val enabled: Boolean = false,
    val radiusOption: AlertRadiusOption = AlertRadiusOption.FEET_500,
    val alertPrivateDrops: Boolean = true,
    val alertPublicPickups: Boolean = true,
    val selectedStickers: Set<MapSticker> = emptySet(), // empty = alert for all stickers
    val alertSound: AlertSoundOption = AlertSoundOption.CRUMMING
)

data class ProximityHit(
    val pin: PinDrop,
    val distanceMiles: Double,
    val bearingDeg: Double,
    val key: String
) {
    val compass: String get() = compassLabel(bearingDeg)
    val formattedDistance: String get() = formatDistance(distanceMiles)
}

/**
 * Stateful, pure-Kotlin proximity evaluator with exit hysteresis and cooldown so users
 * receive timely alerts when nearing marked spots without getting spammed while standing still.
 */
class ProximityAlertTracker(
    private val cooldownMillis: Long = 5 * 60_000L,
    private val exitHysteresisFactor: Double = 1.35
) {
    private val lastAlertedAt = mutableMapOf<String, Long>()
    private val currentlyInside = mutableSetOf<String>()

    fun evaluate(
        userLat: Double,
        userLng: Double,
        pins: List<PinDrop>,
        settings: ProximityAlertSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ProximityHit> {
        if (!settings.enabled) return emptyList()

        val triggerMiles = settings.radiusOption.miles
        val exitMiles = triggerMiles * exitHysteresisFactor
        val newHits = mutableListOf<ProximityHit>()
        val activeKeys = mutableSetOf<String>()

        for (pin in pins) {
            if (!isEligible(pin, settings)) continue
            val key = "${pin.visibility}_${pin.id}"
            activeKeys.add(key)

            val dist = distanceMiles(userLat, userLng, pin.latitude, pin.longitude)
            if (dist > exitMiles) {
                currentlyInside.remove(key)
                continue
            }

            if (dist <= triggerMiles) {
                val alreadyInside = key in currentlyInside
                val lastAt = lastAlertedAt[key]
                val cooldownPassed = lastAt == null || (nowMillis - lastAt) >= cooldownMillis
                if (!alreadyInside && cooldownPassed) {
                    currentlyInside.add(key)
                    lastAlertedAt[key] = nowMillis
                    val bearing = bearingDegrees(userLat, userLng, pin.latitude, pin.longitude)
                    newHits.add(
                        ProximityHit(
                            pin = pin,
                            distanceMiles = dist,
                            bearingDeg = bearing,
                            key = key
                        )
                    )
                } else {
                    currentlyInside.add(key)
                }
            }
        }

        currentlyInside.retainAll(activeKeys)
        return newHits.sortedBy { it.distanceMiles }
    }

    fun findNearestEligible(
        userLat: Double,
        userLng: Double,
        pins: List<PinDrop>,
        settings: ProximityAlertSettings
    ): ProximityHit? {
        if (!settings.enabled) return null
        val triggerMiles = settings.radiusOption.miles
        return pins.asSequence()
            .filter { isEligible(it, settings) }
            .map { pin ->
                ProximityHit(
                    pin = pin,
                    distanceMiles = distanceMiles(userLat, userLng, pin.latitude, pin.longitude),
                    bearingDeg = bearingDegrees(userLat, userLng, pin.latitude, pin.longitude),
                    key = "${pin.visibility}_${pin.id}"
                )
            }
            .filter { it.distanceMiles <= triggerMiles }
            .minByOrNull { it.distanceMiles }
    }

    fun reset() {
        lastAlertedAt.clear()
        currentlyInside.clear()
    }

    private fun isEligible(pin: PinDrop, settings: ProximityAlertSettings): Boolean {
        if (pin.id.isBlank()) return false
        if (pin.statusEnum == PinStatus.PICKED_UP) return false
        val typeMatch = if (pin.isPublic) settings.alertPublicPickups else settings.alertPrivateDrops
        if (!typeMatch) return false
        return settings.selectedStickers.isEmpty() || pin.stickerEnum in settings.selectedStickers
    }
}

object ProximityPrefs {
    private const val PREFS_NAME = "garbie_proximity_prefs"
    private const val KEY_ENABLED = "alerts_enabled"
    private const val KEY_RADIUS = "alert_radius"
    private const val KEY_PRIVATE = "alert_private"
    private const val KEY_PUBLIC = "alert_public"
    private const val KEY_STICKERS = "alert_stickers"
    private const val KEY_SOUND = "alert_sound"

    fun load(context: Context): ProximityAlertSettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawStickers = prefs.getStringSet(KEY_STICKERS, emptySet()).orEmpty()
        val parsedStickers = rawStickers.mapNotNull { raw ->
            MapSticker.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        }.toSet()
        return ProximityAlertSettings(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            radiusOption = AlertRadiusOption.fromRaw(prefs.getString(KEY_RADIUS, null)),
            alertPrivateDrops = prefs.getBoolean(KEY_PRIVATE, true),
            alertPublicPickups = prefs.getBoolean(KEY_PUBLIC, true),
            selectedStickers = parsedStickers,
            alertSound = AlertSoundOption.fromRaw(prefs.getString(KEY_SOUND, null))
        )
    }

    fun save(context: Context, settings: ProximityAlertSettings) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ENABLED, settings.enabled)
            .putString(KEY_RADIUS, settings.radiusOption.name)
            .putBoolean(KEY_PRIVATE, settings.alertPrivateDrops)
            .putBoolean(KEY_PUBLIC, settings.alertPublicPickups)
            .putStringSet(KEY_STICKERS, settings.selectedStickers.map { it.name }.toSet())
            .putString(KEY_SOUND, settings.alertSound.name)
            .apply()
    }
}
