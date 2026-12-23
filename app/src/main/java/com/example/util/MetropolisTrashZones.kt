package com.example.util

import android.content.Context

/**
 * Backward-compatible alias. Zones now cover Metropolis (exact, official)
 * plus Paducah (approximate); see [TrashZones].
 */
object MetropolisTrashZones {
    fun load(context: Context): List<TrashZonePolygon> = TrashZones.load(context)
}
