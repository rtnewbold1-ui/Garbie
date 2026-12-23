package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.model.DropType
import com.example.data.model.FindCategory
import com.example.data.model.MapSticker
import com.example.data.model.PickupFrequency
import com.example.data.model.PickupZone
import com.example.data.model.PickupZoneType
import com.example.data.model.PinDrop
import com.example.data.model.PinStatus
import com.example.data.model.PinVisibility
import com.example.ui.components.AlleyMapCard
import com.example.ui.theme.GarbieTheme
import com.example.util.GeoCoords
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class AlleyMapCrashTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `render AlleyMapCard inside LazyColumn with pins, location, and style switches`() {
        val samplePins = listOf(
            PinDrop(
                id = "p1",
                userId = "u1",
                title = "Oak Dresser",
                category = FindCategory.FURNITURE.name,
                sticker = MapSticker.FURNITURE.name,
                dropType = DropType.RETURN_LATER.name,
                visibility = PinVisibility.PRIVATE.name,
                status = PinStatus.AVAILABLE.name,
                latitude = 37.7749,
                longitude = -122.4194
            ),
            PinDrop(
                id = "p2",
                userId = "u2",
                title = "Brass Lamp",
                category = FindCategory.LIGHTING.name,
                sticker = MapSticker.LAMP.name,
                dropType = DropType.FREE_PICKUP.name,
                visibility = PinVisibility.PUBLIC.name,
                status = PinStatus.AVAILABLE.name,
                latitude = 37.7755,
                longitude = -122.4180
            )
        )
        val sampleZones = listOf(
            PickupZone(
                id = "z1",
                userId = "u1",
                name = "Oak St Bulk Zone",
                zoneType = PickupZoneType.BULK.name,
                frequency = PickupFrequency.MONTHLY_FIRST.name,
                dayOfWeek = Calendar.MONDAY,
                latitude = 37.7751,
                longitude = -122.4188,
                radiusMeters = 400L
            )
        )

        var droppedSticker: MapSticker? = null
        var droppedStickerType: DropType? = null
        var detailedPinRequested = false
        var detailedPinType: DropType? = null
        var addZoneRequested = false

        composeRule.setContent {
            GarbieTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item {
                            AlleyMapCard(
                                pins = samplePins,
                                pickupZones = sampleZones,
                                userLocation = GeoCoords(37.7750, -122.4190),
                                selectedPinKey = "PUBLIC_p2",
                                onSelectPin = {},
                                onDropSticker = { sticker, dropType, _, _ ->
                                    droppedSticker = sticker
                                    droppedStickerType = dropType
                                },
                                onDropDetailedPin = { dropType, _, _ ->
                                    detailedPinRequested = true
                                    detailedPinType = dropType
                                },
                                onAddZoneAtCoords = { _, _ ->
                                    addZoneRequested = true
                                },
                                onRequestGps = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_style_street").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_style_aerial").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_style_alley_focus").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_alley_highlight").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_pickup_zones").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_pickup_zones").performClick()
        composeRule.waitForIdle()

        // Open honeycomb menu & drop a sticker instantly (no title required)
        composeRule.onNodeWithTag("drop_at_map_center_pill").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("honeycomb_sticker_hot_bin").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(MapSticker.HOT_BIN, droppedSticker)
        org.junit.Assert.assertEquals(DropType.RETURN_LATER, droppedStickerType)

        // Re-open honeycomb, switch to Free Pickup, and select Detailed Pin
        composeRule.onNodeWithTag("drop_at_map_center_pill").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("honeycomb_mode_free_pickup").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("honeycomb_detailed_pin").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(detailedPinRequested)
        org.junit.Assert.assertEquals(DropType.FREE_PICKUP, detailedPinType)

        // Re-open honeycomb and choose Set Trash / Bulk Pickup Zone Here
        composeRule.onNodeWithTag("drop_at_map_center_pill").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("honeycomb_add_pickup_zone").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertTrue(addZoneRequested)
    }
}
