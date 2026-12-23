package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DropType
import com.example.data.model.MapSticker
import com.example.ui.theme.DumpsterGreen
import com.example.ui.theme.DumpsterGreenDeep
import com.example.ui.theme.GarbiePink
import com.example.ui.theme.GarbiePinkDeep
import com.example.ui.theme.RecycleLimeBright
import com.example.ui.theme.SparkleGold
import com.example.util.formatCoords
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private object PointyHexShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = size.width / 2f
        val ry = size.height / 2f
        val path = Path().apply {
            for (i in 0 until 6) {
                val angle = (-90.0 + i * 60.0) * PI / 180.0
                val x = cx + (rx * cos(angle)).toFloat()
                val y = cy + (ry * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        return Outline.Generic(path)
    }
}

private data class HexPlacement(
    val sticker: MapSticker,
    val x: Dp,
    val y: Dp
)

private fun MapSticker.shortHexLabel(): String = when (this) {
    MapSticker.GEM -> "Gem"
    MapSticker.FURNITURE -> "Furniture"
    MapSticker.LAMP -> "Lamp"
    MapSticker.TECH -> "Tech"
    MapSticker.TOOLS -> "Tools"
    MapSticker.HOT_BIN -> "Hot Bin"
    MapSticker.CURB_PILE -> "Curb Pile"
    MapSticker.FASHION -> "Fashion"
    MapSticker.BOOKS -> "Books"
    MapSticker.BIKE -> "Bike"
    MapSticker.NEEDS_TRUCK -> "Truck"
    MapSticker.QUICK_FLIP -> "Flip"
}

@Composable
fun HoneycombStickerDialog(
    latitude: Double,
    longitude: Double,
    onSelectSticker: (MapSticker, DropType) -> Unit,
    onSelectDetailedPin: (DropType) -> Unit,
    onSelectAddZone: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var selectedDropType by remember { mutableStateOf(DropType.RETURN_LATER) }
    val popScale = remember { Animatable(0.78f) }

    LaunchedEffect(Unit) {
        popScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    // 2 - 3 - 4 - 3 staggered honeycomb of all 12 themed stickers
    val hexW = 68.dp
    val hexH = 74.dp
    val dx = 72.dp
    val dy = 56.dp
    val canvasW = 292.dp
    val canvasH = 244.dp
    val originX = (canvasW - hexW) / 2f

    val placements = remember {
        listOf(
            // Row 0 (2 hexes)
            HexPlacement(MapSticker.HOT_BIN, originX - dx * 0.5f, 0.dp),
            HexPlacement(MapSticker.GEM, originX + dx * 0.5f, 0.dp),
            // Row 1 (3 hexes)
            HexPlacement(MapSticker.FURNITURE, originX - dx, dy),
            HexPlacement(MapSticker.LAMP, originX, dy),
            HexPlacement(MapSticker.TECH, originX + dx, dy),
            // Row 2 (4 hexes)
            HexPlacement(MapSticker.TOOLS, originX - dx * 1.5f, dy * 2f),
            HexPlacement(MapSticker.CURB_PILE, originX - dx * 0.5f, dy * 2f),
            HexPlacement(MapSticker.FASHION, originX + dx * 0.5f, dy * 2f),
            HexPlacement(MapSticker.BOOKS, originX + dx * 1.5f, dy * 2f),
            // Row 3 (3 hexes)
            HexPlacement(MapSticker.BIKE, originX - dx, dy * 3f),
            HexPlacement(MapSticker.NEEDS_TRUCK, originX, dy * 3f),
            HexPlacement(MapSticker.QUICK_FLIP, originX + dx, dy * 3f)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = DumpsterGreenDeep.copy(alpha = 0.96f),
            border = BorderStroke(2.5.dp, SparkleGold),
            shadowElevation = 16.dp,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .scale(popScale.value)
                .testTag("honeycomb_sticker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(DumpsterGreen, DumpsterGreenDeep)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Drop Sticker Here",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatCoords(latitude, longitude),
                            style = MaterialTheme.typography.labelSmall,
                            color = RecycleLimeBright
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("honeycomb_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close sticker menu",
                            tint = Color.White
                        )
                    }
                }

                // Private vs Public mode toggle for instant drops
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DropType.entries.forEach { type ->
                        val active = selectedDropType == type
                        Surface(
                            onClick = { selectedDropType = type },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) {
                                if (type == DropType.FREE_PICKUP) GarbiePink else RecycleLimeBright
                            } else {
                                Color.White.copy(alpha = 0.14f)
                            },
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) Color.White else Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("honeycomb_mode_${type.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = if (type == DropType.FREE_PICKUP) Icons.Rounded.Public else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (active && type == DropType.RETURN_LATER) DumpsterGreenDeep else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = type.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active && type == DropType.RETURN_LATER) DumpsterGreenDeep else Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Tap any sticker to drop instantly — no title needed",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )

                // Interlocking Staggered Honeycomb Grid
                Box(
                    modifier = Modifier
                        .width(canvasW)
                        .height(canvasH)
                ) {
                    placements.forEach { placement ->
                        StickerHexTile(
                            sticker = placement.sticker,
                            hexWidth = hexW,
                            hexHeight = hexH,
                            onClick = { onSelectSticker(placement.sticker, selectedDropType) },
                            modifier = Modifier.offset(x = placement.x, y = placement.y)
                        )
                    }
                }

                // Detailed Pin action (only option requiring a title)
                Button(
                    onClick = { onSelectDetailedPin(selectedDropType) },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GarbiePink,
                        contentColor = Color.White
                    ),
                    border = BorderStroke(2.dp, SparkleGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("honeycomb_detailed_pin")
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(PointyHexShape)
                            .background(SparkleGold),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditLocationAlt,
                            contentDescription = null,
                            tint = GarbiePinkDeep,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Detailed Pin (add title & notes)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (onSelectAddZone != null) {
                    Surface(
                        onClick = onSelectAddZone,
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, RecycleLimeBright.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("honeycomb_add_pickup_zone")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "📅 Set Trash / Bulk Pickup Zone Here",
                                style = MaterialTheme.typography.labelMedium,
                                color = RecycleLimeBright,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StickerHexTile(
    sticker: MapSticker,
    hexWidth: Dp,
    hexHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = Color(sticker.badgeColorHex)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = hexWidth, height = hexHeight)
            .shadow(elevation = 4.dp, shape = PointyHexShape, clip = false)
            .clip(PointyHexShape)
            .background(Color.White)
            .clickable(onClick = onClick)
            .testTag("honeycomb_sticker_${sticker.name.lowercase()}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
                .clip(PointyHexShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            bgColor.copy(alpha = 0.92f),
                            bgColor
                        )
                    )
                )
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Text(
                    text = sticker.emoji,
                    fontSize = 22.sp,
                    lineHeight = 24.sp
                )
                Text(
                    text = sticker.shortHexLabel(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
