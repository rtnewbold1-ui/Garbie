package com.example.util

import android.content.Context
import android.graphics.Color
import org.json.JSONObject
import org.osmdroid.util.GeoPoint

/**
 * Official City of Metropolis (IL) trash pickup day zones.
 *
 * Source: Metropolis ArcGIS "Metropolis Trash Pickup Days" feature service
 * (services2.arcgis.com/PG7ZBA0h04n90u64/.../Metropolis_Trash_Pickup_Days_WFL1),
 * bundled as assets/metropolis-trash-zones.geojson. 7 polygons:
 * Monday/Tuesday/Wednesday/Thursday x1, Friday x3 (main zone + 2 pockets).
 */
data class TrashZonePolygon(
    val day: String,
    val color: Int,
    /** Outer ring first, then any hole rings. */
    val rings: List<List<GeoPoint>>,
    val labelPoint: GeoPoint,
    val showLabel: Boolean
)

object MetropolisTrashZones {

    @Volatile
    private var cached: List<TrashZonePolygon>? = null

    fun load(context: Context): List<TrashZonePolygon> {
        cached?.let { return it }
        val zones = runCatching { parse(context) }.getOrDefault(emptyList())
        cached = zones
        return zones
    }

    private fun parse(context: Context): List<TrashZonePolygon> {
        val text = context.assets.open("metropolis-trash-zones.geojson")
            .bufferedReader().use { it.readText() }
        val features = JSONObject(text).getJSONArray("features")

        data class Raw(val day: String, val color: Int, val rings: List<List<GeoPoint>>, val area: Double)

        val raw = mutableListOf<Raw>()
        for (i in 0 until features.length()) {
            val feature = features.getJSONObject(i)
            val props = feature.optJSONObject("properties") ?: JSONObject()
            val geometry = feature.optJSONObject("geometry") ?: continue
            if (geometry.optString("type") != "Polygon") continue
            val ringsJson = geometry.optJSONArray("coordinates") ?: continue
            val rings = mutableListOf<List<GeoPoint>>()
            for (r in 0 until ringsJson.length()) {
                val ringJson = ringsJson.getJSONArray(r)
                val ring = mutableListOf<GeoPoint>()
                for (p in 0 until ringJson.length()) {
                    val coord = ringJson.getJSONArray(p)
                    // GeoJSON order is [longitude, latitude]
                    ring.add(GeoPoint(coord.getDouble(1), coord.getDouble(0)))
                }
                if (ring.size >= 3) rings.add(ring)
            }
            if (rings.isEmpty()) continue
            val color = runCatching { Color.parseColor(props.optString("color")) }
                .getOrDefault(Color.GRAY)
            raw.add(
                Raw(
                    day = props.optString("day", "Trash"),
                    color = color,
                    rings = rings,
                    area = props.optDouble("Shape__Area", 0.0)
                )
            )
        }

        // Label each day once, on its largest polygon (Friday has 3 pieces).
        val largestByDay = raw.groupBy { it.day }
            .mapValues { (_, list) -> list.maxByOrNull { it.area } }
        return raw.map { zone ->
            TrashZonePolygon(
                day = zone.day,
                color = zone.color,
                rings = zone.rings,
                labelPoint = centroid(zone.rings.first()),
                showLabel = largestByDay[zone.day] === zone
            )
        }
    }

    private fun centroid(ring: List<GeoPoint>): GeoPoint {
        var lat = 0.0
        var lng = 0.0
        for (point in ring) {
            lat += point.latitude
            lng += point.longitude
        }
        return GeoPoint(lat / ring.size, lng / ring.size)
    }
}
