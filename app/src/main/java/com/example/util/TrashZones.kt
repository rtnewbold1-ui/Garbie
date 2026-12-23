package com.example.util

import android.content.Context
import android.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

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
 *
 * Carbondale, IL: official City REFUSE2022 ArcGIS polygons, Mon-Thu
 * (no Friday), 6 polygons. exact=true.
 *
 * Murray, KY: APPROXIMATE polygons (exact=false), Mon-Fri, derived by
 * Voronoi-dissolving points sampled along the City's official
 * SanitationRoutes_2026 route lines (GFL, eff. 2026-04-01). Dashed
 * outline + "(approx)" label, same as Paducah.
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
    val label: String,
    val minLat: Double,
    val maxLat: Double,
    val minLon: Double,
    val maxLon: Double
)

object TrashZones {

    @Volatile
    private var cached: List<TrashZonePolygon>? = null

    fun load(context: Context): List<TrashZonePolygon> {
        cached?.let { return it }
        return synchronized(this) {
            cached?.let { return@synchronized it }
            val zones = runCatching { parse(context) }.getOrDefault(emptyList())
            // Only cache success: a transient parse failure must not
            // hide zones for the rest of the process lifetime.
            if (zones.isNotEmpty()) cached = zones
            zones
        }
    }

    private fun parse(context: Context): List<TrashZonePolygon> {
        // Combined Metropolis + Carbondale (exact), Paducah + Murray (approximate).
        val text = context.assets.open("trash-zones.geojson")
            .bufferedReader().use { it.readText() }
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
          // One malformed feature must not kill the whole zone layer.
          runCatching {
            val feature = features.getJSONObject(i)
            val props = feature.optJSONObject("properties") ?: JSONObject()
            val geometry = feature.optJSONObject("geometry") ?: return@runCatching
            val day = props.optString("day", "Trash")
            val area = props.optString("area", "")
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
                labelPoint = pointOnSurface(zone.rings),
                showLabel = largestByAreaDay[zone.area to zone.day] === zone,
                label = labelFor(zone.area, zone.day, zone.exact),
                minLat = zone.rings.first().minOf { it.latitude },
                maxLat = zone.rings.first().maxOf { it.latitude },
                minLon = zone.rings.first().minOf { it.longitude },
                maxLon = zone.rings.first().maxOf { it.longitude }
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

    /**
     * Pole-of-inaccessibility approximation: the inside point farthest
     * from every edge (holes included). A plain centroid/vertex average
     * lands OUTSIDE concave zones (Metropolis Monday/Wednesday), so we
     * grid-search the bounding box, then hill-climb to refine.
     * Verified offline against the bundled GeoJSON: all 18 area+day
     * label points fall inside their polygons.
     */
    private fun pointOnSurface(rings: List<List<GeoPoint>>): GeoPoint {
        val outer = rings.first()
        val minLon = outer.minOf { it.longitude }
        val maxLon = outer.maxOf { it.longitude }
        val minLat = outer.minOf { it.latitude }
        val maxLat = outer.maxOf { it.latitude }

        fun clearance(lon: Double, lat: Double): Double {
            if (!pointInRing(lon, lat, outer)) return -1.0
            for (hole in rings.drop(1)) {
                if (pointInRing(lon, lat, hole)) return -1.0
            }
            var best = Double.MAX_VALUE
            for (ring in rings) {
                for (i in ring.indices) {
                    val d = segmentDistance(lon, lat, ring[i], ring[(i + 1) % ring.size])
                    if (d < best) best = d
                }
            }
            return best
        }

        var bestLon = (minLon + maxLon) / 2
        var bestLat = (minLat + maxLat) / 2
        var bestScore = -1.0
        val grid = 32
        for (i in 0..grid) {
            for (j in 0..grid) {
                val lon = minLon + (maxLon - minLon) * i / grid
                val lat = minLat + (maxLat - minLat) * j / grid
                val score = clearance(lon, lat)
                if (score > bestScore) {
                    bestScore = score; bestLon = lon; bestLat = lat
                }
            }
        }
        var step = max(maxLon - minLon, maxLat - minLat) / grid
        while (step > 1e-7) {
            var improved = false
            for ((dx, dy) in listOf(
                step to 0.0, -step to 0.0, 0.0 to step, 0.0 to -step,
                step to step, step to -step, -step to step, -step to -step
            )) {
                val score = clearance(bestLon + dx, bestLat + dy)
                if (score > bestScore) {
                    bestScore = score; bestLon += dx; bestLat += dy; improved = true
                }
            }
            if (!improved) step /= 2
        }
        return GeoPoint(bestLat, bestLon)
    }

    private fun pointInRing(lon: Double, lat: Double, ring: List<GeoPoint>): Boolean {
        var inside = false
        for (i in ring.indices) {
            val a = ring[i]
            val b = ring[(i + 1) % ring.size]
            if ((a.latitude > lat) != (b.latitude > lat) &&
                lon < (b.longitude - a.longitude) * (lat - a.latitude) /
                    (b.latitude - a.latitude) + a.longitude
            ) inside = !inside
        }
        return inside
    }

    private fun segmentDistance(lon: Double, lat: Double, a: GeoPoint, b: GeoPoint): Double {
        val dx = b.longitude - a.longitude
        val dy = b.latitude - a.latitude
        val lenSq = dx * dx + dy * dy
        val t = if (lenSq == 0.0) 0.0 else
            min(1.0, max(0.0, ((lon - a.longitude) * dx + (lat - a.latitude) * dy) / lenSq))
        return hypot(lon - (a.longitude + t * dx), lat - (a.latitude + t * dy))
    }
}
