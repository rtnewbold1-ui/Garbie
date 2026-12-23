package com.example.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.DropType
import com.example.data.model.MapSticker
import com.example.data.model.PickupZone
import com.example.data.model.PinDrop
import com.example.data.model.PinStatus
import com.example.ui.theme.DumpsterGreen
import com.example.ui.theme.DumpsterGreenDeep
import com.example.ui.theme.GarbiePink
import com.example.ui.theme.GarbiePinkBright
import com.example.ui.theme.RecycleLimeBright
import com.example.ui.theme.SparkleGold
import com.example.util.AlleyOverlayData
import com.example.util.AlleyOverlayService
import com.example.util.GeoCoords
import com.example.util.MappedBinSpot
import com.example.util.TrashZones
import com.example.util.TrashZonePolygon
import com.example.util.PickupScheduleHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay
import java.io.File
import kotlin.math.hypot
import android.graphics.Color as AndroidColor

enum class AlleyMapStyle(val label: String) {
    ALLEY_FOCUS("Alley Focus"),
    STREET("Street"),
    AERIAL("Aerial")
}

private val EsriWorldImagery: OnlineTileSourceBase = object : XYTileSource(
    "EsriWorldImagery",
    0,
    19,
    256,
    ".jpg",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/")
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        return "$baseUrl$z/$y/$x"
    }
}

private fun ensureOsmConfigured(context: Context) {
    val appCtx = context.applicationContext
    val config = Configuration.getInstance()
    runCatching {
        val prefs = appCtx.getSharedPreferences("garbie_osmdroid_prefs", Context.MODE_PRIVATE)
        config.load(appCtx, prefs)
    }
    config.userAgentValue = "GarbieTreasureHunter/4.0 (Android)"
    val osmRoot = File(appCtx.cacheDir, "osmdroid").apply { mkdirs() }
    config.osmdroidBasePath = osmRoot
    config.osmdroidTileCache = File(osmRoot, "tiles").apply { mkdirs() }
}

private fun applyAlleyFocusFilter(mapView: MapView, enabled: Boolean) {
    runCatching {
        val tilesOverlay = mapView.overlayManager?.tilesOverlay ?: return
        if (!enabled) {
            tilesOverlay.setColorFilter(null)
            return
        }
        val saturation = ColorMatrix().apply { setSaturation(0.32f) }
        val contrast = ColorMatrix(
            floatArrayOf(
                0.94f, 0f, 0f, 0f, 10f,
                0f, 0.94f, 0f, 0f, 10f,
                0f, 0f, 0.94f, 0f, 12f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        saturation.postConcat(contrast)
        tilesOverlay.setColorFilter(ColorMatrixColorFilter(saturation))
    }
}

/**
 * Single custom Canvas Overlay for alleys, service lanes, dumpsters/recycling bins, user GPS dot,
 * and numbered treasure/pickup pins. Avoids osmdroid's Marker/Polyline/InfoWindow XML inflation
 * (which can NPE on MapViewRepository.mMapView when hosted inside Jetpack Compose).
 */
private class AlleyAndPinsOverlay(
    private val density: Float,
    private val onSelectPin: (String) -> Unit,
    private val onLongPressCoords: (Double, Double) -> Unit
) : Overlay() {

    var alleyData: AlleyOverlayData? = null
    var showAlleys: Boolean = true
    var pickupZones: List<PickupZone> = emptyList()
    var trashZones: List<TrashZonePolygon> = emptyList()
    var showTrashZones: Boolean = true
    var showPickupZones: Boolean = true
    var userLocation: GeoCoords? = null
    var pins: List<PinDrop> = emptyList()
    var selectedPinKey: String? = null

    private val reusablePoint = Point()
    private val reusablePath = Path()
    private val reusableRect = RectF()

    private val serviceLanePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(215, 119, 188, 31) // RecycleLime
        style = Paint.Style.STROKE
        strokeWidth = 3.2f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val alleyHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(225, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 6.5f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val alleyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(245, 232, 44, 124) // GarbiePink
        style = Paint.Style.STROKE
        strokeWidth = 4.0f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(95, 0, 0, 0)
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }

    private val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }

    private val zoneFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val zoneStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.4f * density
        pathEffect = DashPathEffect(floatArrayOf(8f * density, 5f * density), 0f)
    }

    private val zoneLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 9.5f * density
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }

    private val trashZoneFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val trashZoneStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
        strokeJoin = Paint.Join.ROUND
    }

    // Hoisted: allocated once, not per polygon per frame.
    private val pickupZoneDash = DashPathEffect(floatArrayOf(8f * density, 5f * density), 0f)
    private val trashZoneDash = DashPathEffect(floatArrayOf(10f * density, 7f * density), 0f)

    private val trashZoneLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 11f * density
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }

    override fun draw(canvas: Canvas?, mapView: MapView?, shadow: Boolean) {
        if (shadow || canvas == null || mapView == null) return
        val proj = mapView.projection ?: return

        // 0a. Trash pickup day zones: Metropolis exact/official, Paducah approximate
        // (same color code; Paducah dashed edges + "(approx)" labels)
        if (showTrashZones && trashZones.isNotEmpty() && mapView.zoomLevelDouble >= 11.0) {
            drawTrashZones(canvas, proj, mapView)
        }

        // 0. Shaded Trash / Bulk / Recycling Pickup Zones (under alleys & stickers)
        if (showPickupZones && pickupZones.isNotEmpty()) {
            for (zone in pickupZones) {
                val centerGeo = GeoPoint(zone.latitude, zone.longitude)
                proj.toPixels(centerGeo, reusablePoint)
                val cx = reusablePoint.x.toFloat()
                val cy = reusablePoint.y.toFloat()
                val rawRadiusPx = runCatching {
                    proj.metersToPixels(zone.radiusMeters.toFloat(), zone.latitude, mapView.zoomLevelDouble)
                }.getOrDefault(36f * density)
                val radiusPx = rawRadiusPx.coerceAtLeast(22f * density)
                val baseColor = zone.zoneTypeEnum.colorHex.toInt()

                zoneFillPaint.color = AndroidColor.argb(
                    42,
                    AndroidColor.red(baseColor),
                    AndroidColor.green(baseColor),
                    AndroidColor.blue(baseColor)
                )
                canvas.drawCircle(cx, cy, radiusPx, zoneFillPaint)

                zoneStrokePaint.color = AndroidColor.argb(
                    215,
                    AndroidColor.red(baseColor),
                    AndroidColor.green(baseColor),
                    AndroidColor.blue(baseColor)
                )
                canvas.drawCircle(cx, cy, radiusPx, zoneStrokePaint)

                val dayTag = PickupScheduleHelper.dayName(zone.dayOfWeek, short = true)
                val pillText = "${zone.zoneTypeEnum.emoji} ${zone.zoneTypeEnum.shortLabel} • $dayTag"
                val textWidth = zoneLabelPaint.measureText(pillText)
                val padH = 6f * density
                val pillH = 16f * density
                val pillY = (cy - radiusPx).coerceAtLeast(18f * density)
                reusableRect.set(cx - textWidth / 2f - padH, pillY - pillH / 2f, cx + textWidth / 2f + padH, pillY + pillH / 2f)
                fillPaint.color = AndroidColor.argb(235, 255, 255, 255)
                canvas.drawRoundRect(reusableRect, pillH / 2f, pillH / 2f, fillPaint)
                zoneStrokePaint.pathEffect = null
                zoneStrokePaint.strokeWidth = 1.4f * density
                canvas.drawRoundRect(reusableRect, pillH / 2f, pillH / 2f, zoneStrokePaint)
                zoneStrokePaint.pathEffect = pickupZoneDash
                zoneStrokePaint.strokeWidth = 2.4f * density
                zoneLabelPaint.color = baseColor
                val textY = pillY - (zoneLabelPaint.descent() + zoneLabelPaint.ascent()) / 2f
                canvas.drawText(pillText, cx, textY, zoneLabelPaint)
            }
        }

        // 1. Service lanes & back alleys
        val data = alleyData
        if (showAlleys && data != null) {
            for (lane in data.serviceLanes) {
                drawPolylinePath(canvas, proj, lane.points, serviceLanePaint)
            }
            for (alley in data.alleys) {
                drawPolylinePath(canvas, proj, alley.points, alleyHaloPaint)
                drawPolylinePath(canvas, proj, alley.points, alleyPaint)
            }
            // 2. Mapped dumpsters & recycling stations (gold halo if real OSM schedule exists)
            val binRadius = 5.5f * density
            val binStroke = 1.6f * density
            for (bin in data.bins) {
                proj.toPixels(bin.point, reusablePoint)
                val cx = reusablePoint.x.toFloat()
                val cy = reusablePoint.y.toFloat()
                if (bin.scheduleHint.isNotBlank()) {
                    fillPaint.color = AndroidColor.argb(190, 255, 208, 38)
                    canvas.drawCircle(cx, cy, binRadius + 3.2f * density, fillPaint)
                }
                fillPaint.color = AndroidColor.WHITE
                canvas.drawCircle(cx, cy, binRadius, fillPaint)
                fillPaint.color = if (bin.isRecycling) {
                    AndroidColor.parseColor("#77BC1F")
                } else {
                    AndroidColor.parseColor("#02511B")
                }
                canvas.drawCircle(cx, cy, binRadius - binStroke, fillPaint)
            }
        }

        // 3. User GPS dot
        val loc = userLocation
        if (loc != null) {
            proj.toPixels(GeoPoint(loc.latitude, loc.longitude), reusablePoint)
            val cx = reusablePoint.x.toFloat()
            val cy = reusablePoint.y.toFloat()
            fillPaint.color = AndroidColor.argb(75, 155, 230, 59)
            canvas.drawCircle(cx, cy, 16f * density, fillPaint)
            fillPaint.color = AndroidColor.parseColor("#02511B")
            canvas.drawCircle(cx, cy, 9f * density, fillPaint)
            fillPaint.color = AndroidColor.parseColor("#9BE63B")
            canvas.drawCircle(cx, cy, 6.5f * density, fillPaint)
            fillPaint.color = AndroidColor.WHITE
            canvas.drawCircle(cx, cy, 2.5f * density, fillPaint)
        }

        // 4. Numbered Treasure / Pickup Pins (draw selected last so it stays on top)
        val selectedIndex = pins.indexOfFirst { "${it.visibility}_${it.id}" == selectedPinKey }
        for (i in pins.indices) {
            if (i == selectedIndex) continue
            drawPin(canvas, proj, pins[i], i + 1, isSelected = false)
        }
        if (selectedIndex >= 0) {
            drawPin(canvas, proj, pins[selectedIndex], selectedIndex + 1, isSelected = true)
        }
    }

    private fun drawTrashZones(canvas: Canvas, proj: org.osmdroid.views.Projection, mapView: MapView) {
        // Viewport culling: skip zones entirely off-screen (e.g. Paducah
        // while looking at Metropolis) instead of projecting ~1,600 points.
        val box = runCatching { mapView.boundingBox }.getOrNull()
        fun visible(zone: TrashZonePolygon): Boolean =
            box == null || (zone.maxLat >= box.latSouth && zone.minLat <= box.latNorth &&
                zone.maxLon >= box.lonWest && zone.minLon <= box.lonEast)
        for (zone in trashZones) {
            if (!visible(zone)) continue
            reusablePath.reset()
            reusablePath.fillType = Path.FillType.EVEN_ODD
            for (ring in zone.rings) {
                if (ring.size < 3) continue
                proj.toPixels(ring[0], reusablePoint)
                reusablePath.moveTo(reusablePoint.x.toFloat(), reusablePoint.y.toFloat())
                for (i in 1 until ring.size) {
                    proj.toPixels(ring[i], reusablePoint)
                    reusablePath.lineTo(reusablePoint.x.toFloat(), reusablePoint.y.toFloat())
                }
                reusablePath.close()
            }
            // Same color code for every area (Metropolis + Paducah): same day
            // colors and fill alpha. Approximate zones keep a dashed outline
            // at the edges, since their boundaries are interpolated.
            trashZoneFillPaint.color = AndroidColor.argb(
                100,
                AndroidColor.red(zone.color),
                AndroidColor.green(zone.color),
                AndroidColor.blue(zone.color)
            )
            canvas.drawPath(reusablePath, trashZoneFillPaint)
            trashZoneStrokePaint.color = AndroidColor.argb(
                200,
                AndroidColor.red(zone.color),
                AndroidColor.green(zone.color),
                AndroidColor.blue(zone.color)
            )
            trashZoneStrokePaint.pathEffect =
                if (zone.exact) null else trashZoneDash
            canvas.drawPath(reusablePath, trashZoneStrokePaint)
            trashZoneStrokePaint.pathEffect = null
            reusablePath.fillType = Path.FillType.WINDING
        }
        // Day labels (largest polygon per area+day only, set at load time)
        for (zone in trashZones) {
            if (!zone.showLabel || !visible(zone)) continue
            proj.toPixels(zone.labelPoint, reusablePoint)
            val cx = reusablePoint.x.toFloat()
            val cy = reusablePoint.y.toFloat()
            val textWidth = trashZoneLabelPaint.measureText(zone.label)
            val padH = 7f * density
            val pillH = 18f * density
            reusableRect.set(cx - textWidth / 2f - padH, cy - pillH / 2f, cx + textWidth / 2f + padH, cy + pillH / 2f)
            fillPaint.color = AndroidColor.argb(225, 255, 255, 255)
            canvas.drawRoundRect(reusableRect, pillH / 2f, pillH / 2f, fillPaint)
            trashZoneStrokePaint.color = AndroidColor.argb(
                220,
                AndroidColor.red(zone.color),
                AndroidColor.green(zone.color),
                AndroidColor.blue(zone.color)
            )
            canvas.drawRoundRect(reusableRect, pillH / 2f, pillH / 2f, trashZoneStrokePaint)
            trashZoneLabelPaint.color = AndroidColor.argb(255, 33, 33, 33)
            val textY = cy - (trashZoneLabelPaint.descent() + trashZoneLabelPaint.ascent()) / 2f
            canvas.drawText(zone.label, cx, textY, trashZoneLabelPaint)
        }
    }

    private fun drawPolylinePath(
        canvas: Canvas,
        proj: org.osmdroid.views.Projection,
        points: List<GeoPoint>,
        paint: Paint
    ) {
        if (points.size < 2) return
        reusablePath.reset()
        proj.toPixels(points[0], reusablePoint)
        reusablePath.moveTo(reusablePoint.x.toFloat(), reusablePoint.y.toFloat())
        for (i in 1 until points.size) {
            proj.toPixels(points[i], reusablePoint)
            reusablePath.lineTo(reusablePoint.x.toFloat(), reusablePoint.y.toFloat())
        }
        canvas.drawPath(reusablePath, paint)
    }

    private fun drawPin(
        canvas: Canvas,
        proj: org.osmdroid.views.Projection,
        pin: PinDrop,
        number: Int,
        isSelected: Boolean
    ) {
        proj.toPixels(GeoPoint(pin.latitude, pin.longitude), reusablePoint)
        val cx = reusablePoint.x.toFloat()
        val cy = reusablePoint.y.toFloat()
        val sticker = pin.stickerEnum
        val isPickedUp = pin.statusEnum == PinStatus.PICKED_UP
        val radius = (if (isSelected) 20f else 16.5f) * density
        val ringWidth = (if (isSelected) 3.0f else 2.6f) * density

        // Drop shadow for die-cut sticker depth
        canvas.drawCircle(cx, cy + 2.5f * density, radius, shadowPaint)

        // Selection golden sparkle glow
        if (isSelected) {
            fillPaint.color = AndroidColor.argb(115, 255, 208, 38)
            canvas.drawCircle(cx, cy, radius + 5f * density, fillPaint)
            fillPaint.color = AndroidColor.parseColor("#FFD026")
            canvas.drawCircle(cx, cy, radius + 1.5f * density, fillPaint)
        }

        // Glossy white die-cut sticker outline
        fillPaint.color = AndroidColor.WHITE
        canvas.drawCircle(cx, cy, radius, fillPaint)

        // Sticker color fill
        fillPaint.color = if (isPickedUp) {
            AndroidColor.parseColor("#757575")
        } else {
            sticker.badgeColorHex.toInt()
        }
        canvas.drawCircle(cx, cy, radius - ringWidth, fillPaint)

        // Centered themed sticker emoji
        emojiPaint.textSize = (if (isSelected) 17.5f else 14f) * density
        emojiPaint.alpha = if (isPickedUp) 165 else 255
        val emojiY = cy - (emojiPaint.descent() + emojiPaint.ascent()) / 2f
        canvas.drawText(sticker.emoji, cx, emojiY, emojiPaint)

        // Corner number chip so map stickers match card numbers
        val chipRadius = 7.2f * density
        val chipX = cx + radius * 0.72f
        val chipY = cy + radius * 0.68f
        fillPaint.color = AndroidColor.WHITE
        canvas.drawCircle(chipX, chipY, chipRadius + 1.3f * density, fillPaint)
        fillPaint.color = when {
            isPickedUp -> AndroidColor.parseColor("#757575")
            pin.isPublic -> AndroidColor.parseColor("#E82C7C")
            else -> AndroidColor.parseColor("#02511B")
        }
        canvas.drawCircle(chipX, chipY, chipRadius, fillPaint)

        val label = number.toString()
        textPaint.textSize = (if (label.length > 1) 7.5f else 8.8f) * density
        val textY = chipY - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, chipX, textY, textPaint)
    }

    override fun onSingleTapConfirmed(e: MotionEvent?, mapView: MapView?): Boolean {
        if (e == null || mapView == null) return false
        val proj = mapView.projection ?: return false
        val hitRadius = 28f * density
        var closestKey: String? = null
        var closestDist = Float.MAX_VALUE
        for (pin in pins) {
            proj.toPixels(GeoPoint(pin.latitude, pin.longitude), reusablePoint)
            val dist = hypot(e.x - reusablePoint.x, e.y - reusablePoint.y)
            if (dist <= hitRadius && dist < closestDist) {
                closestDist = dist
                closestKey = "${pin.visibility}_${pin.id}"
            }
        }
        if (closestKey != null) {
            onSelectPin(closestKey)
            return true
        }
        return false
    }

    override fun onLongPress(e: MotionEvent?, mapView: MapView?): Boolean {
        if (e == null || mapView == null) return false
        val proj = mapView.projection ?: return false
        val geo = proj.fromPixels(e.x.toInt(), e.y.toInt()) ?: return false
        onLongPressCoords(geo.latitude, geo.longitude)
        return true
    }
}

@Composable
fun AlleyMapCard(
    pins: List<PinDrop>,
    pickupZones: List<PickupZone> = emptyList(),
    userLocation: GeoCoords?,
    selectedPinKey: String?,
    onSelectPin: (String) -> Unit,
    onDropSticker: (MapSticker, DropType, Double, Double) -> Unit = { _, _, _, _ -> },
    onDropDetailedPin: (DropType, Double, Double) -> Unit = { _, _, _ -> },
    onAddZoneAtCoords: (Double, Double) -> Unit = { _, _ -> },
    onOsmSchedulesFound: (List<MappedBinSpot>) -> Unit = {},
    onRequestGps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val density = context.resources.displayMetrics.density

    var mapStyle by remember { mutableStateOf(AlleyMapStyle.ALLEY_FOCUS) }
    var showAlleyHighlight by remember { mutableStateOf(true) }
    var showTrashZonesOverlay by remember { mutableStateOf(true) }
    var showPickupZonesOverlay by remember { mutableStateOf(true) }
    var alleyData by remember { mutableStateOf<AlleyOverlayData?>(null) }
    var isLoadingAlleys by remember { mutableStateOf(false) }
    var alleyStatusNote by remember { mutableStateOf<String?>(null) }
    var hasAutoCentered by remember { mutableStateOf(false) }
    var mapError by remember { mutableStateOf<String?>(null) }
    var honeycombCoords by remember { mutableStateOf<GeoCoords?>(null) }

    // Asset IO + JSON parse off the main thread; zones pop in when ready.
    val trashZones by produceState(initialValue = emptyList<TrashZonePolygon>(), context) {
        value = withContext(Dispatchers.IO) { TrashZones.load(context) }
    }

    val customOverlay = remember(density) {
        AlleyAndPinsOverlay(
            density = density,
            onSelectPin = { key -> onSelectPin(key) },
            onLongPressCoords = { lat, lng -> honeycombCoords = GeoCoords(lat, lng) }
        )
    }

    val mapView = remember(context) {
        runCatching {
            ensureOsmConfigured(context)
            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                isTilesScaledToDpi = true
                minZoomLevel = 3.0
                maxZoomLevel = 20.0
                zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                applyAlleyFocusFilter(this, true)
                setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN,
                        MotionEvent.ACTION_MOVE -> v.parent?.requestDisallowInterceptTouchEvent(true)
                        MotionEvent.ACTION_UP,
                        MotionEvent.ACTION_CANCEL -> v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                    false
                }
                controller.setZoom(4.2)
                controller.setCenter(GeoPoint(39.8283, -98.5795))
                overlays.add(customOverlay)
            }
        }.onFailure { err ->
            mapError = err.localizedMessage ?: "Map unavailable on this device."
        }.getOrNull()
    }

    fun fetchAlleysForMap(map: MapView) {
        if (!showAlleyHighlight) return
        if (map.width <= 0 || map.height <= 0) return
        val zoom = map.zoomLevelDouble
        if (zoom < 14.5) {
            alleyStatusNote = "Zoom in to highlight alleys"
            return
        }
        val box = runCatching { map.boundingBox }.getOrNull() ?: return
        if (box.latNorth <= box.latSouth || box.lonEast <= box.lonWest) return
        scope.launch {
            isLoadingAlleys = true
            alleyStatusNote = null
            AlleyOverlayService.fetchForBounds(box)
                .onSuccess { data ->
                    alleyData = data
                    onOsmSchedulesFound(data.bins.filter { it.scheduleHint.isNotBlank() })
                    alleyStatusNote = if (data.totalAlleys + data.totalServiceLanes + data.totalBins == 0) {
                        "No tagged alleys here"
                    } else null
                }
                .onFailure { err ->
                    alleyStatusNote = err.localizedMessage ?: "Alley overlay unavailable"
                }
            isLoadingAlleys = false
        }
    }

    fun centerOnUserOrPins(map: MapView) {
        runCatching {
            when {
                userLocation != null -> {
                    map.controller.setZoom(17.2)
                    map.controller.animateTo(GeoPoint(userLocation.latitude, userLocation.longitude))
                    hasAutoCentered = true
                }
                pins.isNotEmpty() -> {
                    if (pins.size == 1) {
                        map.controller.setZoom(17.0)
                        map.controller.animateTo(GeoPoint(pins[0].latitude, pins[0].longitude))
                    } else if (map.width > 0 && map.height > 0) {
                        val bbox = BoundingBox.fromGeoPoints(pins.map { GeoPoint(it.latitude, it.longitude) })
                        map.zoomToBoundingBox(bbox, true, 90)
                    } else {
                        map.controller.setZoom(15.5)
                        map.controller.setCenter(GeoPoint(pins[0].latitude, pins[0].longitude))
                    }
                    hasAutoCentered = true
                }
                else -> onRequestGps()
            }
        }
    }

    // Push state into single reusable overlay and invalidate canvas (no Marker/Polyline allocations!)
    LaunchedEffect(alleyData, showAlleyHighlight, pickupZones, showTrashZonesOverlay, showPickupZonesOverlay, trashZones, pins, userLocation, selectedPinKey, mapView) {
        customOverlay.alleyData = alleyData
        customOverlay.showAlleys = showAlleyHighlight
        customOverlay.pickupZones = pickupZones
        customOverlay.trashZones = trashZones
        customOverlay.showTrashZones = showTrashZonesOverlay
        customOverlay.showPickupZones = showPickupZonesOverlay
        customOverlay.pins = pins
        customOverlay.userLocation = userLocation
        customOverlay.selectedPinKey = selectedPinKey
        mapView?.invalidate()
    }

    // Center smoothly as soon as GPS lock arrives
    LaunchedEffect(userLocation, pins.size, mapView) {
        val map = mapView ?: return@LaunchedEffect
        if (!hasAutoCentered && (userLocation != null || pins.isNotEmpty())) {
            map.post {
                centerOnUserOrPins(map)
                map.postDelayed({ fetchAlleysForMap(map) }, 650L)
            }
        }
    }

    // Update tile layer style cleanly
    LaunchedEffect(mapStyle, mapView) {
        val map = mapView ?: return@LaunchedEffect
        runCatching {
            val source = when (mapStyle) {
                AlleyMapStyle.ALLEY_FOCUS -> TileSourceFactory.MAPNIK
                AlleyMapStyle.STREET -> TileSourceFactory.MAPNIK
                AlleyMapStyle.AERIAL -> EsriWorldImagery
            }
            map.setTileSource(source)
            applyAlleyFocusFilter(map, mapStyle == AlleyMapStyle.ALLEY_FOCUS)
            map.invalidate()
        }
    }

    // Tie onResume/onPause only to lifecycleOwner; detach strictly inside AndroidView.onRelease
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { mapView?.onResume() }
                Lifecycle.Event.ON_PAUSE -> runCatching { mapView?.onPause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val selectedPin = remember(pins, selectedPinKey) {
        pins.firstOrNull { "${it.visibility}_${it.id}" == selectedPinKey }
    }

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primaryContainer),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar: Title + Alley toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = GarbiePink,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Street & Alley Map",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { showTrashZonesOverlay = !showTrashZonesOverlay },
                        shape = RoundedCornerShape(999.dp),
                        color = if (showTrashZonesOverlay) DumpsterGreenDeep else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.testTag("toggle_trash_zones")
                    ) {
                        Text(
                            text = "Trash days",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (showTrashZonesOverlay) SparkleGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        onClick = { showPickupZonesOverlay = !showPickupZonesOverlay },
                        shape = RoundedCornerShape(999.dp),
                        color = if (showPickupZonesOverlay) DumpsterGreenDeep else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.testTag("toggle_pickup_zones")
                    ) {
                        Text(
                            text = if (pickupZones.isEmpty()) "Zones" else "Zones (${pickupZones.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (showPickupZonesOverlay) SparkleGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (showAlleyHighlight) GarbiePink else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .clickable {
                                showAlleyHighlight = !showAlleyHighlight
                                if (showAlleyHighlight) {
                                    mapView?.let { fetchAlleysForMap(it) }
                                }
                            }
                            .testTag("toggle_alley_highlight")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isLoadingAlleys) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            val countLabel = if (showAlleyHighlight && alleyData != null) {
                                val totalWays = alleyData!!.totalAlleys + alleyData!!.totalServiceLanes
                                "Alleys ($totalWays)"
                            } else {
                                "Alleys"
                            }
                            Text(
                                text = countLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (showAlleyHighlight) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Map Style Picker
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Layers,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                AlleyMapStyle.entries.forEach { style ->
                    val active = mapStyle == style
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) DumpsterGreenDeep else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .clickable { mapStyle = style }
                            .testTag("map_style_${style.name.lowercase()}")
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) SparkleGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Real Interactive OpenStreetMap Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(2.dp, DumpsterGreen, RoundedCornerShape(20.dp))
            ) {
                if (mapView == null || mapError != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mapError ?: "Unable to initialize street map.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                } else {
                    AndroidView(
                        factory = { mapView },
                        onRelease = { view ->
                            runCatching { view.onDetach() }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("real_alley_map_view")
                    )

                    // Selected pin quick chip at top-left
                    if (selectedPin != null) {
                        val sticker = selectedPin.stickerEnum
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.96f),
                            shadowElevation = 4.dp,
                            border = BorderStroke(1.5.dp, if (selectedPin.isPublic) GarbiePink else SparkleGold),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(sticker.badgeColorHex))
                                        .border(1.5.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = sticker.emoji, fontSize = 14.sp)
                                }
                                Column {
                                    Text(
                                        text = selectedPin.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF28131E),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${sticker.label} • " + if (selectedPin.isPublic) {
                                            "Free Pickup (${selectedPin.posterLabel})"
                                        } else {
                                            "Return Later"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selectedPin.isPublic) GarbiePink else DumpsterGreen,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }

                    // Right-side map controls
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        MapControlButton(
                            icon = Icons.Rounded.MyLocation,
                            contentDescription = "Center on my GPS location",
                            tint = DumpsterGreenDeep,
                            onClick = {
                                if (userLocation != null) {
                                    runCatching {
                                        mapView.controller.setZoom(17.5)
                                        mapView.controller.animateTo(GeoPoint(userLocation.latitude, userLocation.longitude))
                                        mapView.postDelayed({ fetchAlleysForMap(mapView) }, 500L)
                                    }
                                } else {
                                    onRequestGps()
                                }
                            }
                        )
                        MapControlButton(
                            icon = Icons.Rounded.Route,
                            contentDescription = "Highlight alleys in view",
                            tint = GarbiePink,
                            onClick = { fetchAlleysForMap(mapView) }
                        )
                        MapControlButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "Zoom in",
                            tint = DumpsterGreenDeep,
                            onClick = { runCatching { mapView.controller.zoomIn() } }
                        )
                        MapControlButton(
                            icon = Icons.Rounded.Remove,
                            contentDescription = "Zoom out",
                            tint = DumpsterGreenDeep,
                            onClick = { runCatching { mapView.controller.zoomOut() } }
                        )
                        if (pins.isNotEmpty()) {
                            MapControlButton(
                                icon = Icons.Rounded.CenterFocusStrong,
                                contentDescription = "Fit all pins",
                                tint = DumpsterGreenDeep,
                                onClick = { centerOnUserOrPins(mapView) }
                            )
                        }
                    }

                    // Bottom-left tip pill: opens Sticker Honeycomb menu at map center
                    Surface(
                        onClick = {
                            val center = runCatching { mapView.mapCenter }.getOrNull()
                            val lat = center?.latitude ?: userLocation?.latitude ?: 39.8283
                            val lng = center?.longitude ?: userLocation?.longitude ?: -98.5795
                            honeycombCoords = GeoCoords(lat, lng)
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = DumpsterGreenDeep.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .height(48.dp)
                            .testTag("drop_at_map_center_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddLocationAlt,
                                contentDescription = null,
                                tint = SparkleGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when {
                                    userLocation == null && pins.isEmpty() -> "Tap or long-press for stickers"
                                    !alleyStatusNote.isNullOrBlank() -> alleyStatusNote!!
                                    else -> "Long-press for sticker menu"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontSize = 10.sp
                            )
                        }
                    }

                    // Bottom-right attribution
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = if (mapStyle == AlleyMapStyle.AERIAL) "© Esri Imagery" else "© OpenStreetMap",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = Color(0xFF28131E),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Clear Legend for Alley Detail
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MapLineLegend(color = GarbiePinkBright, label = "Alley")
                MapLineLegend(color = RecycleLimeBright, label = "Service")
                MapDotLegend(color = DumpsterGreen, label = "Bin/Recycle")
                MapDotLegend(color = SparkleGold, label = "Zone/Sched")
                MapDotLegend(color = GarbiePink, label = "Pickup")
            }

            // Compact long-press hint (replaces old horizontal quick-stamp strip)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddLocationAlt,
                    contentDescription = null,
                    tint = GarbiePink,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Long-press any spot to pop open the Sticker Honeycomb or drop a detailed pin.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    val pendingCoords = honeycombCoords
    if (pendingCoords != null) {
        HoneycombStickerDialog(
            latitude = pendingCoords.latitude,
            longitude = pendingCoords.longitude,
            onSelectSticker = { sticker, dropType ->
                honeycombCoords = null
                onDropSticker(sticker, dropType, pendingCoords.latitude, pendingCoords.longitude)
            },
            onSelectDetailedPin = { dropType ->
                honeycombCoords = null
                onDropDetailedPin(dropType, pendingCoords.latitude, pendingCoords.longitude)
            },
            onSelectAddZone = {
                honeycombCoords = null
                onAddZoneAtCoords(pendingCoords.latitude, pendingCoords.longitude)
            },
            onDismiss = { honeycombCoords = null }
        )
    }
}

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.94f),
        shadowElevation = 4.dp,
        modifier = Modifier.size(48.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun MapLineLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MapDotLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, Color.White, CircleShape)
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
