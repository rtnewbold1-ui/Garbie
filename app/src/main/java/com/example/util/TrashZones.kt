package com.example.util

import android.content.Context
import android.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import kotlin.math.abs

/**
 * Trash pickup day zones bundled as assets/trash-zones.geojson.
 *
 * Metropolis, IL: official City of Metropolis ArcGIS polygons
 * ("Metropolis Trash Pickup Days" feature service), Mon-Fri, 7 polygons
 * (Friday x3: main zone + 2 pockets). exact=true.
 *
 * Paducah, KY: APPROXIMATE polygons (exact=false), Tue-Fri, derived by
 * Voronoi-dissolving the City of Paducah's official TrashPickupZones2023
 * address points (19,128 points). Boundaries between days are interpolated,
 * NOT official route polygons. Drawn with a dashed outline and an
 * "(approx)" label so they are not mistaken for official zones.
 */
data class TrashZonePolygon(
    val day: String,
    val area: String,
    val exact: Boolean,
    val color: Int,
    /** Outer ring first, then any hole rings. */
    val rings: List<List<GeoPoint>>,
    val labelPoint: GeoPoint,
    val showLabel: Boolean,
    /** Text drawn on the map, e.g. "Tuesday" or "Paducah Tue (approx)". */
    val label: String
)

object TrashZones {

    @Volatile
    private var cached: List<TrashZonePolygon>? = null

    fun load(context: Context): List<TrashZonePolygon> {
        cached?.let { return it }
        val zones = runCatching { parse(context) }.getOrDefault(emptyList())
        cached = zones
        return zones
    }

    private fun parse(context: Context): List<TrashZonePolygon> {
        // Combined Metropolis (exact) + Paducah (approximate) zones.
        // Fall back to the older Metropolis-only asset if needed.
        val text = runCatching {
            context.assets.open("trash-zones.geojson").bufferedReader().use { it.readText() }
        }.getOrElse {
            context.assets.open("metropolis-trash-zones.geojson").bufferedReader().use { it.readText() }
        }
        val features = JSONObject(text).getJSONArray("features")

        data class Raw(
            val day: String,
            val area: String,
            val exact: Boolean,
            val color: Int,
            val rings: List<List<GeoPoint>>,
            val size: Double
        )

        val raw = mutableListOf<Raw>()
        for (i in 0 until features.length()) {
            val feature = features.getJSONObject(i)
            val props = feature.optJSONObject("properties") ?: JSONObject()
            val geometry = feature.optJSONObject("geometry") ?: continue
            val day = props.optString("day", "Trash")
            val area = props.optString("area", "")
            // Older Metropolis-only asset has no exact flag; it is official.
            val exact = props.optBoolean("exact", true)
            val color = runCatching { Color.parseColor(props.optString("color")) }
                .getOrDefault(Color.GRAY)

            // Polygon: coordinates = [ring, hole...]
            // MultiPolygon: coordinates = [[ring, hole...], [ring...], ...]
            val polygons: List<JSONArray> = when (geometry.optString("type")) {
                "Polygon" -> listOfNotNull(geometry.optJSONArray("coordinates"))
                "MultiPolygon" -> {
                    val multi = geometry.optJSONArray("coordinates") ?: JSONArray()
                    (0 until multi.length()).mapNotNull { multi.optJSONArray(it) }
                }
                else -> emptyList()
            }

            for (ringsJson in polygons) {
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
                raw.add(
                    Raw(
                        day = day,
                        area = area,
                        exact = exact,
                        color = color,
                        rings = rings,
                        size = ringArea(rings.first())
                    )
                )
            }
        }

        // Label each area+day once, on its largest polygon
        // (Metropolis Friday has 3 pieces; Paducah Tue/Fri are multi-part).
        val largestByAreaDay = raw.groupBy { it.area to it.day }
            .mapValues { (_, list) -> list.maxByOrNull { it.size } }
        return raw.map { zone ->
            TrashZonePolygon(
                day = zone.day,
                area = zone.area,
                exact = zone.exact,
                color = zone.color,
                rings = zone.rings,
                labelPoint = centroid(zone.rings.first()),
                showLabel = largestByAreaDay[zone.area to zone.day] === zone,
                label = labelFor(zone.area, zone.day, zone.exact)
            )
        }
    }

    private fun labelFor(area: String, day: String, exact: Boolean): String {
        if (exact) return day
        val town = area.substringBefore(",").trim()
        val shortDay = day.take(3)
        return if (town.isEmpty()) "$shortDay (approx)" else "$town $shortDay (approx)"
    }

    /** Shoelace area in square degrees; only used to rank polygon sizes. */
    private fun ringArea(ring: List<GeoPoint>): Double {
        var sum = 0.0
        for (i in ring.indices) {
            val a = ring[i]
            val b = ring[(i + 1) % ring.size]
            sum += a.longitude * b.latitude - b.longitude * a.latitude
        }
        return abs(sum) / 2.0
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
