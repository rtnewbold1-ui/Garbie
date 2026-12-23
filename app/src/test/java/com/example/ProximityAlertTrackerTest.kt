package com.example

import com.example.data.model.DropType
import com.example.data.model.FindCategory
import com.example.data.model.MapSticker
import com.example.data.model.PinDrop
import com.example.data.model.PinStatus
import com.example.data.model.PinVisibility
import com.example.util.AlertRadiusOption
import com.example.util.ProximityAlertSettings
import com.example.util.ProximityAlertTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProximityAlertTrackerTest {

    // ~0.0005 deg latitude ≈ 182 ft; ~0.003 deg latitude ≈ 1092 ft
    private val baseLat = 37.7749
    private val baseLng = -122.4194

    private fun pinAt(
        id: String,
        latOffset: Double,
        sticker: MapSticker = MapSticker.GEM,
        isPublic: Boolean = false,
        status: PinStatus = PinStatus.AVAILABLE
    ) = PinDrop(
        id = id,
        userId = "u1",
        title = "Spot $id",
        category = FindCategory.OTHER.name,
        sticker = sticker.name,
        dropType = if (isPublic) DropType.FREE_PICKUP.name else DropType.RETURN_LATER.name,
        visibility = if (isPublic) PinVisibility.PUBLIC.name else PinVisibility.PRIVATE.name,
        status = status.name,
        latitude = baseLat + latOffset,
        longitude = baseLng
    )

    @Test
    fun `triggers once on entry, suppresses jitter, and re-alerts after exit and cooldown`() {
        val tracker = ProximityAlertTracker(cooldownMillis = 60_000L, exitHysteresisFactor = 1.35)
        val settings = ProximityAlertSettings(enabled = true, radiusOption = AlertRadiusOption.FEET_500)
        val pins = listOf(pinAt("a", latOffset = 0.0005, sticker = MapSticker.FURNITURE))

        // First entry (~182 ft <= 500 ft)
        val first = tracker.evaluate(baseLat, baseLng, pins, settings, nowMillis = 1_000L)
        assertEquals(1, first.size)
        assertEquals("a", first[0].pin.id)

        // Still inside -> no duplicate alert
        val repeat = tracker.evaluate(baseLat, baseLng, pins, settings, nowMillis = 120_000L)
        assertTrue(repeat.isEmpty())

        // Jitter slightly past 500 ft (~580 ft < 675 ft hysteresis) -> still considered inside
        val jitter = tracker.evaluate(baseLat - 0.0011, baseLng, pins, settings, nowMillis = 130_000L)
        assertTrue(jitter.isEmpty())

        // Clearly leave zone (~1092 ft > 675 ft)
        val outside = tracker.evaluate(baseLat - 0.0025, baseLng, pins, settings, nowMillis = 140_000L)
        assertTrue(outside.isEmpty())

        // Re-enter after cooldown elapsed -> alerts again
        val reenter = tracker.evaluate(baseLat, baseLng, pins, settings, nowMillis = 150_000L)
        assertEquals(1, reenter.size)
    }

    @Test
    fun `respects sticker filter, mode filter, and excludes picked-up spots`() {
        val tracker = ProximityAlertTracker()
        val pins = listOf(
            pinAt("furniture", latOffset = 0.0004, sticker = MapSticker.FURNITURE, isPublic = false),
            pinAt("hotbin", latOffset = 0.0003, sticker = MapSticker.HOT_BIN, isPublic = true),
            pinAt("gone", latOffset = 0.0002, sticker = MapSticker.HOT_BIN, isPublic = true, status = PinStatus.PICKED_UP)
        )
        val settings = ProximityAlertSettings(
            enabled = true,
            radiusOption = AlertRadiusOption.FEET_500,
            alertPrivateDrops = false,
            alertPublicPickups = true,
            selectedStickers = setOf(MapSticker.HOT_BIN)
        )

        val hits = tracker.evaluate(baseLat, baseLng, pins, settings, nowMillis = 10_000L)
        assertEquals(listOf("hotbin"), hits.map { it.pin.id })
    }

    @Test
    fun `reset clears cooldowns and findNearestEligible ignores cooldown`() {
        val tracker = ProximityAlertTracker(cooldownMillis = 300_000L)
        val settings = ProximityAlertSettings(enabled = true, radiusOption = AlertRadiusOption.QUARTER_MILE)
        val pins = listOf(
            pinAt("far", latOffset = 0.0020, sticker = MapSticker.LAMP),
            pinAt("near", latOffset = 0.0004, sticker = MapSticker.TECH)
        )

        val first = tracker.evaluate(baseLat, baseLng, pins, settings, nowMillis = 1_000L)
        assertEquals(listOf("near", "far"), first.map { it.pin.id })

        // Even during cooldown, nearest banner still sees closest active spot
        val nearest = tracker.findNearestEligible(baseLat, baseLng, pins, settings)
        assertEquals("near", nearest?.pin?.id)

        // Reset allows immediate re-alert
        tracker.reset()
        val afterReset = tracker.evaluate(baseLat, baseLng, pins, settings, nowMillis = 2_000L)
        assertEquals(2, afterReset.size)

        // Disabled settings return null/empty
        val disabled = settings.copy(enabled = false)
        assertNull(tracker.findNearestEligible(baseLat, baseLng, pins, disabled))
    }
}
