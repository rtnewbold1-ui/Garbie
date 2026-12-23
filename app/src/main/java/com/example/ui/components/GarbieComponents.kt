package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DetectedTreasure
import com.example.data.model.FindCategory
import com.example.data.model.FindRarity
import com.example.data.model.FindStatus
import com.example.data.model.PileVerdict
import com.example.ui.theme.DumpsterGreen
import com.example.ui.theme.DumpsterGreenDeep
import com.example.ui.theme.GarbiePink
import com.example.ui.theme.GarbiePinkBright
import com.example.ui.theme.GarbiePinkSoft
import com.example.ui.theme.PacificoFontFamily
import com.example.ui.theme.RecycleLime
import com.example.ui.theme.RecycleLimeBright
import com.example.ui.theme.RecycleLimeSoft
import com.example.ui.theme.SparkleGold
import com.example.ui.theme.SparkleGoldSoft
import kotlin.math.roundToInt

/**
 * Glossy script "Garbie" logo with recycling icon tucked playfully inside,
 * inspired directly by the collector doll box header.
 */
@Composable
fun GarbieWordmark(
    fontSize: TextUnit = 32.sp,
    modifier: Modifier = Modifier,
    lightBackground: Boolean = false
) {
    val textColor = if (lightBackground) GarbiePink else Color.White
    val outlineGlow = if (lightBackground) Color(0xFFFFD6E8) else GarbiePink
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "G",
            fontFamily = PacificoFontFamily,
            fontSize = fontSize,
            color = textColor,
            modifier = Modifier.padding(bottom = 2.dp)
        )
        Box(
            modifier = Modifier
                .size((fontSize.value * 0.85f).dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(RecycleLimeBright, DumpsterGreen)
                    )
                )
                .border(2.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Recycling,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size((fontSize.value * 0.56f).dp)
            )
        }
        Text(
            text = "rbie",
            fontFamily = PacificoFontFamily,
            fontSize = fontSize,
            color = textColor,
            modifier = Modifier.padding(bottom = 2.dp)
        )
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = if (lightBackground) SparkleGold else RecycleLimeBright,
            modifier = Modifier
                .size((fontSize.value * 0.5f).dp)
                .offset(y = (-6).dp)
        )
    }
}

/**
 * Collector-box stitched green banner ribbon: "DUMPSTER DIVING • TREASURE HUNTER".
 */
@Composable
fun CollectorBannerRibbon(
    text: String,
    modifier: Modifier = Modifier,
    tiltDegrees: Float = -1.5f
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = DumpsterGreenDeep,
        shadowElevation = 4.dp,
        modifier = modifier
            .rotate(tiltDegrees)
            .border(1.5.dp, RecycleLimeBright, RoundedCornerShape(10.dp))
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

/**
 * Circular stitched green sticker badge echoing the doll box's motto stamp.
 */
@Composable
fun DashedStickerBadge(
    topText: String,
    bottomText: String,
    modifier: Modifier = Modifier
) {
    val strokeColor = Color.White
    Box(
        modifier = modifier
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(RecycleLimeBright, RecycleLime, DumpsterGreen)
                )
            )
            .drawBehind {
                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                drawCircle(
                    color = strokeColor.copy(alpha = 0.92f),
                    radius = (size.minDimension / 2f) - 10f,
                    style = Stroke(width = 3.5f, pathEffect = dash)
                )
            }
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Recycling,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = topText,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = bottomText,
                style = MaterialTheme.typography.labelSmall,
                color = SparkleGoldSoft,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

fun categoryIcon(category: FindCategory): ImageVector = when (category) {
    FindCategory.FURNITURE -> Icons.Rounded.Chair
    FindCategory.ELECTRONICS -> Icons.Rounded.Memory
    FindCategory.LIGHTING -> Icons.Rounded.Lightbulb
    FindCategory.TOOLS -> Icons.Rounded.Construction
    FindCategory.DECOR -> Icons.Rounded.Palette
    FindCategory.AUDIO_MEDIA -> Icons.Rounded.Headphones
    FindCategory.SPORTS -> Icons.Rounded.SportsBasketball
    FindCategory.BOOKS -> Icons.Rounded.AutoStories
    FindCategory.FASHION -> Icons.Rounded.Checkroom
    FindCategory.OTHER -> Icons.Rounded.Diamond
}

@Composable
fun RarityBadge(rarity: FindRarity, modifier: Modifier = Modifier) {
    val (bg, fg) = when (rarity) {
        FindRarity.GRAIL -> GarbiePink to SparkleGold
        FindRarity.RARE -> GarbiePinkSoft to GarbiePink
        FindRarity.UNCOMMON -> RecycleLimeSoft to DumpsterGreenDeep
        FindRarity.COMMON -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = rarity.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun StatusPill(status: FindStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        FindStatus.SOLD -> DumpsterGreen to Color.White
        FindStatus.LISTED -> SparkleGoldSoft to Color(0xFF5D3B00)
        FindStatus.GRABBED -> RecycleLimeSoft to DumpsterGreenDeep
        FindStatus.SPOTTED -> GarbiePinkSoft to GarbiePink
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun VerdictBadge(verdict: PileVerdict, modifier: Modifier = Modifier) {
    val (bg, fg) = when (verdict) {
        PileVerdict.STOP_NOW -> SparkleGold to Color(0xFF331F00)
        PileVerdict.WORTH_CHECKING -> RecycleLimeBright to DumpsterGreenDeep
        PileVerdict.SKIP_IT -> Color(0xFFFFD6E1) to Color(0xFF8C0D38)
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        modifier = modifier
            .border(1.5.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(999.dp))
    ) {
        Text(
            text = verdict.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun InteractiveTreasureOverlay(
    bitmap: Bitmap,
    treasures: List<DetectedTreasure>,
    selectedTreasureId: String?,
    isScanning: Boolean,
    onSelectTreasure: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ratio = (bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat())
        .coerceIn(0.65f, 1.85f)

    val infiniteTransition = rememberInfiniteTransition(label = "scan_anim")
    val scanLineY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_line_y"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clip(RoundedCornerShape(26.dp))
            .border(3.dp, Color.White, RoundedCornerShape(26.dp))
            .shadow(8.dp, RoundedCornerShape(26.dp))
            .background(Color(0xFF210D18))
    ) {
        val density = LocalDensity.current
        val boxWidthPx = with(density) { maxWidth.toPx() }
        val boxHeightPx = with(density) { maxHeight.toPx() }

        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Scanned pile photo with treasure markers",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        if (isScanning) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val y = size.height * scanLineY
                drawRect(color = Color(0x402E091A))
                val beamHeight = 76f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            GarbiePinkBright.copy(alpha = 0.55f),
                            SparkleGold,
                            RecycleLimeBright.copy(alpha = 0.45f),
                            Color.Transparent
                        ),
                        startY = y - beamHeight,
                        endY = y + beamHeight
                    ),
                    topLeft = Offset(0f, y - beamHeight),
                    size = Size(size.width, beamHeight * 2f)
                )
            }
        } else if (treasures.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                treasures.forEach { item ->
                    val isSelected = item.id == selectedTreasureId
                    val left = item.box.leftFraction * size.width
                    val top = item.box.topFraction * size.height
                    val right = item.box.rightFraction * size.width
                    val bottom = item.box.bottomFraction * size.height
                    val rectW = (right - left).coerceAtLeast(18f)
                    val rectH = (bottom - top).coerceAtLeast(18f)

                    if (isSelected) {
                        drawRoundRect(
                            color = GarbiePinkBright.copy(alpha = 0.24f),
                            topLeft = Offset(left, top),
                            size = Size(rectW, rectH),
                            cornerRadius = CornerRadius(20f, 20f)
                        )
                    }
                    drawRoundRect(
                        color = if (isSelected) GarbiePinkBright else Color(0xEEFFFFFF),
                        topLeft = Offset(left, top),
                        size = Size(rectW, rectH),
                        cornerRadius = CornerRadius(20f, 20f),
                        style = Stroke(width = if (isSelected) 7f else 3.5f)
                    )
                }
            }

            treasures.forEachIndexed { index, item ->
                val isSelected = item.id == selectedTreasureId
                val pinBg by animateColorAsState(
                    targetValue = if (isSelected) GarbiePink else DumpsterGreen,
                    label = "pin_bg"
                )

                val pxX = (item.box.centerXFraction * boxWidthPx).roundToInt()
                val pxY = (item.box.centerYFraction * boxHeightPx).roundToInt()
                val touchHalf = with(density) { 24.dp.toPx().roundToInt() }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (pxX - touchHalf).coerceIn(0, (boxWidthPx - touchHalf * 2).toInt().coerceAtLeast(0)),
                                y = (pxY - touchHalf).coerceIn(0, (boxHeightPx - touchHalf * 2).toInt().coerceAtLeast(0))
                            )
                        }
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clickable { onSelectTreasure(item.id) }
                        .testTag("treasure_pin_${index + 1}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 36.dp else 30.dp)
                            .shadow(if (isSelected) 10.dp else 5.dp, CircleShape)
                            .clip(CircleShape)
                            .background(pinBg)
                            .border(2.5.dp, if (isSelected) SparkleGold else Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
