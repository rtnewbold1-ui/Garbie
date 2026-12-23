package com.example

import com.example.data.model.PickupFrequency
import com.example.data.model.PickupZone
import com.example.data.model.PickupZoneType
import com.example.util.PickupScheduleHelper
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class PickupScheduleHelperTest {

    private fun calAt(year: Int, monthZeroBased: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            set(year, monthZeroBased, day, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `weekly pickup returns today when weekday matches`() {
        val tuesday = calAt(2026, Calendar.DECEMBER, 22) // Tuesday
        val zone = PickupZone(
            id = "z1",
            name = "Elm St Trash",
            zoneType = PickupZoneType.TRASH.name,
            frequency = PickupFrequency.WEEKLY.name,
            dayOfWeek = Calendar.TUESDAY,
            timeWindow = "6 AM"
        )
        val cd = PickupScheduleHelper.computeCountdown(zone, nowMillis = tuesday)
        assertTrue(cd.isToday)
        assertFalse(cd.isSetOutNight)
        assertEquals(0, cd.daysUntil)
        assertTrue(cd.label.contains("Today"))
    }

    @Test
    fun `weekly pickup flags set-out night when pickup is tomorrow`() {
        val monday = calAt(2026, Calendar.DECEMBER, 21) // Monday
        val zone = PickupZone(
            id = "z2",
            name = "Oak St Recycling",
            zoneType = PickupZoneType.RECYCLING.name,
            frequency = PickupFrequency.WEEKLY.name,
            dayOfWeek = Calendar.TUESDAY
        )
        val cd = PickupScheduleHelper.computeCountdown(zone, nowMillis = monday)
        assertFalse(cd.isToday)
        assertTrue(cd.isSetOutNight)
        assertEquals(1, cd.daysUntil)
        assertTrue(cd.label.contains("Set out tonight"))
    }

    @Test
    fun `biweekly pickup skips alternating week from anchor timestamp`() {
        val anchorTuesday = calAt(2026, Calendar.DECEMBER, 1) // Tuesday
        val nextTuesday = calAt(2026, Calendar.DECEMBER, 8) // 1 week later (off week)
        val zone = PickupZone(
            id = "z3",
            name = "Maple Bulk",
            zoneType = PickupZoneType.BULK.name,
            frequency = PickupFrequency.BIWEEKLY.name,
            dayOfWeek = Calendar.TUESDAY,
            createdAt = Timestamp(Date(anchorTuesday))
        )
        val cd = PickupScheduleHelper.computeCountdown(zone, nowMillis = nextTuesday)
        assertEquals(7, cd.daysUntil)
        assertFalse(cd.isToday)
    }

    @Test
    fun `monthly first monday computes next month occurrence correctly`() {
        // Dec 15, 2026 is Tuesday -> 1st Monday of Jan 2027 is Jan 4, 2027 (20 days later)
        val midDec = calAt(2026, Calendar.DECEMBER, 15)
        val zone = PickupZone(
            id = "z4",
            name = "Downtown Bulk",
            zoneType = PickupZoneType.BULK.name,
            frequency = PickupFrequency.MONTHLY_FIRST.name,
            dayOfWeek = Calendar.MONDAY
        )
        val cd = PickupScheduleHelper.computeCountdown(zone, nowMillis = midDec)
        assertEquals(20, cd.daysUntil)
        val nextCal = Calendar.getInstance().apply { timeInMillis = cd.nextDateMillis }
        assertEquals(Calendar.MONDAY, nextCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(1, nextCal.get(Calendar.DAY_OF_WEEK_IN_MONTH))
        assertEquals(Calendar.JANUARY, nextCal.get(Calendar.MONTH))
    }

    @Test
    fun `monthly last thursday finds last thursday of december 2026`() {
        // Dec 15, 2026 -> Last Thursday of Dec 2026 is Dec 31, 2026 (16 days later)
        val midDec = calAt(2026, Calendar.DECEMBER, 15)
        val zone = PickupZone(
            id = "z5",
            name = "Yard Waste Zone",
            zoneType = PickupZoneType.YARD_WASTE.name,
            frequency = PickupFrequency.MONTHLY_LAST.name,
            dayOfWeek = Calendar.THURSDAY
        )
        val cd = PickupScheduleHelper.computeCountdown(zone, nowMillis = midDec)
        assertEquals(16, cd.daysUntil)
        val nextCal = Calendar.getInstance().apply { timeInMillis = cd.nextDateMillis }
        assertEquals(31, nextCal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `formatScheduleSummary includes frequency, weekday, and time window`() {
        val zone = PickupZone(
            id = "z6",
            name = "Alley Bulk",
            zoneType = PickupZoneType.BULK.name,
            frequency = PickupFrequency.MONTHLY_FIRST.name,
            dayOfWeek = Calendar.SUNDAY,
            timeWindow = "Set out Sat night"
        )
        assertEquals(
            "1st Sunday of month • Set out Sat night",
            PickupScheduleHelper.formatScheduleSummary(zone)
        )
    }
}
