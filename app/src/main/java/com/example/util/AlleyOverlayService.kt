package com.example.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs

data class AlleyWay(
    val id: Long,
    val name: String,
    val isAlley: Boolean,
    val points: List<GeoPoint>
)

data class MappedBinSpot(
    val id: Long,
    val label: String,
    val isRecycling: Boolean,
    val point: GeoPoint,
    val scheduleHint: String = ""
)

data class AlleyOverlayData(
    val alleys: List<AlleyWay>,
    val serviceLanes: List<AlleyWay>,
    val bins: List<MappedBinSpot>
) {
    val totalAlleys: Int get() = alleys.size
    val totalServiceLanes: Int get() = serviceLanes.size
    val totalBins: Int get() = bins.size
    val scheduledBinCount: Int get() = bins.count { it.scheduleHint.isNotBlank() }
}

object AlleyOverlayService {

    private val endpoints = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter"
    )

    private val cache = object : LinkedHashMap<String, AlleyOverlayData>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AlleyOverlayData>?): Boolean =
            size > 16
    }

    suspend fun fetchForBounds(bounds: BoundingBox): Result<AlleyOverlayData> = withContext(Dispatchers.IO) {
        val latSpan = abs(bounds.latNorth - bounds.latSouth)
        val lonSpan = abs(bounds.lonEast - bounds.lonWest)
        if (latSpan > 0.08 || lonSpan > 0.08) {
            return@withContext Result.failure(
                IllegalStateException("Zoom in closer (street level) to highlight alleys.")
            )
        }

        // Pad slightly so edges stay filled when panning a bit
        val south = (bounds.latSouth - 0.001).coerceIn(-89.0, 89.0)
        val north = (bounds.latNorth + 0.001).coerceIn(-89.0, 89.0)
        val west = (bounds.lonWest - 0.001).coerceIn(-179.0, 179.0)
        val east = (bounds.lonEast + 0.001).coerceIn(-179.0, 179.0)

        val cacheKey = "${round3(south)}_${round3(west)}_${round3(north)}_${round3(east)}"
        synchronized(cache) {
            cache[cacheKey]?.let { return@withContext Result.success(it) }
        }

        val query = """
            [out:json][timeout:12];
            (
              way["service"="alley"]($south,$west,$north,$east);
              way["highway"="service"]["service"!="parking_aisle"]["service"!="driveway"]($south,$west,$north,$east);
              node["amenity"="waste_disposal"]($south,$west,$north,$east);
              node["amenity"="waste_transfer_station"]($south,$west,$north,$east);
              node["amenity"="recycling"]($south,$west,$north,$east);
              node["collection_times"]($south,$west,$north,$east);
              way["amenity"="waste_disposal"]($south,$west,$north,$east);
              way["amenity"="waste_transfer_station"]($south,$west,$north,$east);
              way["amenity"="recycling"]($south,$west,$north,$east);
            );
            out geom center 400;
        """.trimIndent()

        var lastError: Exception? = null
        for (endpoint in endpoints) {
            try {
                val jsonText = postOverpassQuery(endpoint, query)
                val parsed = parseOverpassJson(jsonText)
                synchronized(cache) { cache[cacheKey] = parsed }
                return@withContext Result.success(parsed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }
        Result.failure(lastError ?: IllegalStateException("Could not load alley detail right now."))
    }

    private fun postOverpassQuery(endpoint: String, query: String): String {
        val url = URL(endpoint)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 9000
            readTimeout = 14000
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            setRequestProperty("User-Agent", "GarbieTreasureHunter/4.0 (Android)")
        }
        try {
            val encodedBody = "data=" + URLEncoder.encode(query, "UTF-8")
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(encodedBody) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            if (code !in 200..299) {
                throw IllegalStateException("Overpass HTTP $code")
            }
            return body
        } finally {
            conn.disconnect()
        }
    }

    private fun parseOverpassJson(raw: String): AlleyOverlayData {
        val root = JSONObject(raw)
        val elements = root.optJSONArray("elements") ?: return AlleyOverlayData(emptyList(), emptyList(), emptyList())

        val alleys = mutableListOf<AlleyWay>()
        val serviceLanes = mutableListOf<AlleyWay>()
        val bins = mutableListOf<MappedBinSpot>()

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val type = el.optString("type")
            val id = el.optLong("id")
            val tags = el.optJSONObject("tags")
            val amenity = tags?.optString("amenity").orEmpty()
            val name = tags?.optString("name").orEmpty()

            val collectionTimes = tags?.optString("collection_times").orEmpty()
            val openingHours = tags?.optString("opening_hours").orEmpty()
            val scheduleHint = collectionTimes.ifBlank { openingHours }.trim().take(80)

            if (amenity == "waste_disposal" || amenity == "waste_transfer_station" || amenity == "recycling" || collectionTimes.isNotBlank()) {
                val lat: Double
                val lon: Double
                if (type == "node") {
                    lat = el.optDouble("lat", Double.NaN)
                    lon = el.optDouble("lon", Double.NaN)
                } else {
                    val center = el.optJSONObject("center")
                    lat = center?.optDouble("lat", Double.NaN) ?: Double.NaN
                    lon = center?.optDouble("lon", Double.NaN) ?: Double.NaN
                }
                if (!lat.isNaN() && !lon.isNaN()) {
                    val label = name.ifBlank {
                        when (amenity) {
                            "recycling" -> "Recycling Station"
                            "waste_transfer_station" -> "Transfer Station"
                            else -> "Dumpster / Waste Bin"
                        }
                    }
                    bins.add(
                        MappedBinSpot(
                            id = id,
                            label = label,
                            isRecycling = amenity == "recycling",
                            point = GeoPoint(lat, lon),
                            scheduleHint = scheduleHint
                        )
                    )
                }
                continue
            }

            if (type == "way") {
                val geom = el.optJSONArray("geometry") ?: continue
                val pts = ArrayList<GeoPoint>(geom.length())
                for (j in 0 until geom.length()) {
                    val p = geom.optJSONObject(j) ?: continue
                    val lat = p.optDouble("lat", Double.NaN)
                    val lon = p.optDouble("lon", Double.NaN)
                    if (!lat.isNaN() && !lon.isNaN()) {
                        pts.add(GeoPoint(lat, lon))
                    }
                }
                if (pts.size < 2) continue
                val serviceTag = tags?.optString("service").orEmpty()
                val isAlley = serviceTag == "alley"
                val way = AlleyWay(
                    id = id,
                    name = name.ifBlank { if (isAlley) "Alley" else "Service Lane" },
                    isAlley = isAlley,
                    points = pts
                )
                if (isAlley) alleys.add(way) else serviceLanes.add(way)
            }
        }
        return AlleyOverlayData(alleys = alleys, serviceLanes = serviceLanes, bins = bins)
    }

    private fun round3(v: Double): Int = (v * 500.0).toInt()
}
