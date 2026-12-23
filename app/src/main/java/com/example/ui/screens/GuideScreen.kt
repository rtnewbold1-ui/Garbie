package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FindCategory
import com.example.ui.components.CollectorBannerRibbon
import com.example.ui.components.categoryIcon
import com.example.ui.theme.DumpsterGreen
import com.example.ui.theme.DumpsterGreenDeep
import com.example.ui.theme.GarbiePink
import com.example.ui.theme.GarbiePinkBright
import com.example.ui.theme.GarbiePinkDeep
import com.example.ui.theme.RecycleLimeBright
import com.example.ui.theme.SparkleGold
import kotlin.math.roundToInt

private data class SpotGuideEntry(
    val id: String,
    val category: FindCategory,
    val title: String,
    val typicalValue: String,
    val clues: String,
    val skipWarning: String
)

private enum class FlipPlatform(val label: String, val feePercent: Double) {
    LOCAL_CASH("Local Cash", 0.0),
    MARKETPLACE_SHIP("Local Ship", 0.10),
    AUCTION_ONLINE("Auction App", 0.1325),
    VINTAGE_MARKET("Vintage Site", 0.15)
}

private val spotGuides = listOf(
    SpotGuideEntry(
        id = "lighting",
        category = FindCategory.LIGHTING,
        title = "Mid-Century & Brass Lamps",
        typicalValue = "$40–$250+",
        clues = "Solid brass bases stay cool and resist magnets. Look for Stiffel, Laurel, Hubbell, or heavy ceramic glazes.",
        skipWarning = "Leave cracked glass shades unless the base itself is rare."
    ),
    SpotGuideEntry(
        id = "tools",
        category = FindCategory.TOOLS,
        title = "Vintage Hand Tools & Toolboxes",
        typicalValue = "$30–$180",
        clues = "USA-stamped Craftsman, Snap-on, Stanley planes, and red steel cantilevered boxes move fast locally.",
        skipWarning = "Surface rust cleans off easily; deeply pitted jaws or cracked housings lose value."
    ),
    SpotGuideEntry(
        id = "audio",
        category = FindCategory.AUDIO_MEDIA,
        title = "Turntables, Amps & Vinyl",
        typicalValue = "$25–$400+",
        clues = "Silver-face receivers (Pioneer, Marantz, Technics), heavy weighted speakers, and jazz/rock first-press vinyl.",
        skipWarning = "Avoid swollen particleboard speaker cabinets from water exposure."
    ),
    SpotGuideEntry(
        id = "furniture",
        category = FindCategory.FURNITURE,
        title = "Solid Wood & Designer Chairs",
        typicalValue = "$60–$350+",
        clues = "Dovetail drawer joints, walnut/teak grain, bentwood frames, and Danish markings stamped underneath.",
        skipWarning = "Pass immediately on upholstered pieces with damp smells or pest spots."
    ),
    SpotGuideEntry(
        id = "cameras",
        category = FindCategory.ELECTRONICS,
        title = "Film Cameras & Retro Games",
        typicalValue = "$35–$300+",
        clues = "Metal-body 35mm SLRs, Polaroid SX-70s, classic handheld consoles, and brass lenses sell even untested for parts.",
        skipWarning = "Check lens glass with a flashlight for heavy fungus or separation."
    )
)

// Straight off the Garbie collector doll box "Doll Includes" panel!
private val gearChecklistItems = listOf(
    "headlamp" to "Headlamp for evening & alley runs",
    "gloves" to "Cut-resistant work gloves on utility belt",
    "grabber" to "Reacher / grabber tool for deep bins",
    "flashlight" to "Bright pocket flashlight for maker stamps",
    "tote" to "Sturdy reusable canvas tote bag",
    "respect" to "Leave every spot cleaner & skip locked gates"
)

@Composable
fun GuideScreen(modifier: Modifier = Modifier) {
    var expandedGuideId by remember { mutableStateOf<String?>(spotGuides.first().id) }
    val checkedItems = remember { mutableStateMapOf<String, Boolean>() }

    var askPriceStr by remember { mutableStateOf("85") }
    var prepCostStr by remember { mutableStateOf("10") }
    var selectedPlatform by remember { mutableStateOf(FlipPlatform.LOCAL_CASH) }

    val askPrice = askPriceStr.toDoubleOrNull() ?: 0.0
    val prepCost = prepCostStr.toDoubleOrNull() ?: 0.0
    val feeAmount = (askPrice * selectedPlatform.feePercent)
    val netProfit = (askPrice - feeAmount - prepCost).roundToInt()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            item {
                Column {
                    Text(
                        text = stringResource(R.string.guide_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.guide_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Garbie Collector Kit Hero Banner
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = GarbiePink,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(3.dp, Color.White, RoundedCornerShape(26.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(GarbiePinkBright, GarbiePink, GarbiePinkDeep)
                                )
                            )
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_garbie_portrait),
                            contentDescription = stringResource(R.string.cd_guide_banner),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(86.dp)
                                .shadow(6.dp, CircleShape)
                                .clip(CircleShape)
                                .border(3.dp, Color.White, CircleShape)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CollectorBannerRibbon(
                                text = "Official Hunt Checklist",
                                tiltDegrees = -1.2f
                            )
                            Text(
                                text = "Spot treasure in 10 seconds flat!",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "Recycle • Reuse • Relove",
                                style = MaterialTheme.typography.labelSmall,
                                color = SparkleGold
                            )
                        }
                    }
                }
            }

            // Quick Flip Profit Calculator
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = null,
                                tint = GarbiePink
                            )
                            Text(
                                text = "Quick Flip Calculator",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = askPriceStr,
                                onValueChange = { askPriceStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Sell price ($)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_sell_price_input")
                            )
                            OutlinedTextField(
                                value = prepCostStr,
                                onValueChange = { prepCostStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Parts / Clean ($)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlipPlatform.entries.forEach { platform ->
                                FilterChip(
                                    selected = selectedPlatform == platform,
                                    onClick = { selectedPlatform = platform },
                                    label = { Text("${platform.label} (${(platform.feePercent * 100).roundToInt()}%)") }
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = DumpsterGreenDeep,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, RecycleLimeBright, RoundedCornerShape(18.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "EST. TAKE-HOME",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RecycleLimeBright
                                    )
                                    Text(
                                        text = "Fee: $${feeAmount.roundToInt()} • Prep: $${prepCost.roundToInt()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                                Text(
                                    text = if (netProfit >= 0) "$$netProfit" else "-$${-netProfit}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = SparkleGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Box-inspired Essential Gear Checklist
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = DumpsterGreen
                            )
                            Text(
                                text = "Essential Gear Kit",
                                style = MaterialTheme.typography.titleLarge,
                                color = DumpsterGreenDeep
                            )
                        }
                        gearChecklistItems.forEach { (key, label) ->
                            val isChecked = checkedItems[key] == true
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { checkedItems[key] = !isChecked }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checkedItems[key] = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = GarbiePink,
                                        uncheckedColor = DumpsterGreen
                                    )
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isChecked) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "High-Value Targets",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(spotGuides, key = { it.id }) { guide ->
                val isExpanded = expandedGuideId == guide.id
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = if (isExpanded) 2.dp else 1.5.dp,
                        color = if (isExpanded) GarbiePink else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            expandedGuideId = if (isExpanded) null else guide.id
                        }
                        .testTag("guide_card_${guide.id}")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIcon(guide.category),
                                    contentDescription = null,
                                    tint = GarbiePink,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = guide.title,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = guide.typicalValue,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DumpsterGreen
                                )
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (isExpanded) "Collapse" else "Expand",
                                tint = GarbiePink
                            )
                        }
                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = guide.clues,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Skip if: ${guide.skipWarning}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
