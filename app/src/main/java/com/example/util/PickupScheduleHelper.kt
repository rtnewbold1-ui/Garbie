package com.example.util

import com.example.data.model.PickupFrequency
import com.example.data.model.PickupZone
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class PickupCountdown(
    val nextDateMillis: Long,
    val daysUntil: Int,
    val label: String,
    val isToday: Boolean,
    val isSetOutNight: Boolean
)

object PickupScheduleHelper {

    val dayOrder: List<Pair<Int, String>> = listOf(
        Calendar.MONDAY to "Mon",
        Calendar.TUESDAY to "Tue",
        Calendar.WEDNESDAY to "Wed",
        Calendar.THURSDAY to "Thu",
        Calendar.FRIDAY to "Fri",
        Calendar.SATURDAY to "Sat",
        Calendar.SUNDAY to "Sun"
    )

    val radiusOptionsMeters: List<Pair<Long, String>> = listOf(
        100L to "330 ft",
        200L to "650 ft",
        400L to "¼ mi",
        800L to "½ mi",
        1600L to "1 mi"
    )

    fun dayName(dayOfWeek: Int, short: Boolean = true): String {
        val full = when (dayOfWeek) {
            Calendar.SUNDAY -> "Sunday"
            Calendar.MONDAY -> "Monday"
            Calendar.TUESDAY -> "Tuesday"
            Calendar.WEDNESDAY -> "Wednesday"
            Calendar.THURSDAY -> "Thursday"
            Calendar.FRIDAY -> "Friday"
            Calendar.SATURDAY -> "Saturday"
            else -> "Monday"
        }
        return if (short) full.take(3) else full
    }

    fun formatScheduleSummary(zone: PickupZone): String {
        val day = dayName(zone.dayOfWeek, short = false)
        val freq = zone.frequencyEnum
        val base = when (freq) {
            PickupFrequency.WEEKLY -> "Every $day"
            PickupFrequency.BIWEEKLY -> "Every other $day"
            PickupFrequency.MONTHLY_FIRST -> "1st $day of month"
            PickupFrequency.MONTHLY_SECOND -> "2nd $day of month"
            PickupFrequency.MONTHLY_THIRD -> "3rd $day of month"
            PickupFrequency.MONTHLY_FOURTH -> "4th $day of month"
            PickupFrequency.MONTHLY_LAST -> "Last $day of month"
        }
        return if (zone.timeWindow.isNotBlank()) "$base • ${zone.timeWindow}" else base
    }

    fun computeCountdown(
        zone: PickupZone,
        nowMillis: Long = System.currentTimeMillis()
    ): PickupCountdown {
        val today = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val targetDow = zone.dayOfWeek.coerceIn(Calendar.SUNDAY, Calendar.SATURDAY)
        val anchorMillis = zone.createdAt?.toDate()?.time ?: nowMillis

        var bestMillis = today.timeInMillis
        var bestDays = 0

        for (offset in 0..65) {
            val candidate = (today.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            if (candidate.get(Calendar.DAY_OF_WEEK) != targetDow) continue
            if (matchesFrequency(candidate, zone.frequencyEnum, anchorMillis)) {
                bestMillis = candidate.timeInMillis
                bestDays = offset
                break
            }
        }

        val dateFmt = SimpleDateFormat("MMM d", Locale.US)
        val dateStr = dateFmt.format(bestMillis)
        val shortDay = dayName(targetDow, short = true)
        val label = when (bestDays) {
            0 -> "Today ($shortDay)"
            1 -> "Tomorrow ($shortDay) • Set out tonight"
            in 2..6 -> "In $bestDays days ($shortDay, $dateStr)"
            else -> "$shortDay, $dateStr (in $bestDays days)"
        }

        return PickupCountdown(
            nextDateMillis = bestMillis,
            daysUntil = bestDays,
            label = label,
            isToday = bestDays == 0,
            isSetOutNight = bestDays == 1
        )
    }

    private fun matchesFrequency(
        candidate: Calendar,
        frequency: PickupFrequency,
        anchorMillis: Long
    ): Boolean {
        return when (frequency) {
            PickupFrequency.WEEKLY -> true
            PickupFrequency.BIWEEKLY -> {
                val anchorCal = Calendar.getInstance().apply {
                    timeInMillis = anchorMillis
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val diffDays = Math.round((candidate.timeInMillis - anchorCal.timeInMillis) / 86_400_000.0).toInt()
                val weeksApart = Math.floorDiv(diffDays, 7)
                weeksApart % 2 == 0
            }
            PickupFrequency.MONTHLY_FIRST -> candidate.get(Calendar.DAY_OF_WEEK_IN_MONTH) == 1
            PickupFrequency.MONTHLY_SECOND -> candidate.get(Calendar.DAY_OF_WEEK_IN_MONTH) == 2
            PickupFrequency.MONTHLY_THIRD -> candidate.get(Calendar.DAY_OF_WEEK_IN_MONTH) == 3
            PickupFrequency.MONTHLY_FOURTH -> candidate.get(Calendar.DAY_OF_WEEK_IN_MONTH) == 4
            PickupFrequency.MONTHLY_LAST -> {
                val nextWeek = (candidate.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, 7)
                }
                nextWeek.get(Calendar.MONTH) != candidate.get(Calendar.MONTH)
            }
        }
    }
}
