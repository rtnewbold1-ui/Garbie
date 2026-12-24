package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MapSticker
import com.example.ui.theme.DumpsterGreen
import com.example.ui.theme.DumpsterGreenDeep
import com.example.ui.theme.GarbiePink
import com.example.ui.theme.GarbiePinkDeep
import com.example.ui.theme.GarbiePinkSoft
import com.example.ui.theme.RecycleLimeBright
import com.example.ui.theme.RecycleLimeSoft
import com.example.ui.theme.SparkleGold
import com.example.ui.theme.SparkleGoldSoft
import com.example.util.AlertRadiusOption
import com.example.util.AlertSoundOption
import com.example.util.ProximityAlertSettings
import com.example.util.ProximityHit

@Composable
fun NearbyAlertBanner(
    hit: ProximityHit,
    onNavigate: () -> Unit,
    onViewOnMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pin = hit.pin
    val sticker = pin.stickerEnum
    Surface(
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 6.dp,
        border = BorderStroke(2.5.dp, SparkleGold),
        color = GarbiePink,
        modifier = modifier
            .fillMaxWidth()
            .testTag("nearby_alert_banner")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(GarbiePink, GarbiePinkDeep)
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color(sticker.badgeColorHex))
                        .border(2.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = sticker.emoji, fontSize = 22.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${sticker.label.uppercase()} NEARBY • ${hit.formattedDistance} ${hit.compass}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SparkleGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = pin.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = buildString {
                        append(if (pin.isPublic) "Free Pickup" else "Return Later")
                        if (pin.locationHint.isNotBlank()) append(" • ${pin.locationHint}")
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onNavigate,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RecycleLimeBright,
                        contentColor = DumpsterGreenDeep
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("nearby_alert_navigate")
                ) {
                    Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Navigate", fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    onClick = onViewOnMap,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White.copy(alpha = 0.94f),
                        contentColor = GarbiePinkDeep
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("nearby_alert_view_map")
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Highlight", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ProximityAlertsCard(
    settings: ProximityAlertSettings,
    isServiceRunning: Boolean,
    hasNotificationPermission: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectRadius: (AlertRadiusOption) -> Unit,
    onTogglePrivate: (Boolean) -> Unit,
    onTogglePublic: (Boolean) -> Unit,
    onToggleSticker: (MapSticker?) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onResetCooldowns: () -> Unit,
    onSelectSound: (AlertSoundOption) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(settings.enabled) }

    val statusText = when {
        !settings.enabled -> "Get pinged when nearing marked spots"
        !hasNotificationPermission -> "In-app banner ON • system alerts off"
        isServiceRunning -> "Live • watching within ${settings.radiusOption.label}"
        else -> "Enabled • waiting for GPS lock"
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (settings.enabled) 2.dp else 1.5.dp,
            color = if (settings.enabled) GarbiePink else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (settings.enabled) GarbiePinkSoft else MaterialTheme.colorScheme.surfaceContainer)
                        .border(
                            1.5.dp,
                            if (settings.enabled) GarbiePink else MaterialTheme.colorScheme.outlineVariant,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (settings.enabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        tint = if (settings.enabled) GarbiePink else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Nearby Alerts",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (settings.enabled && hasNotificationPermission) DumpsterGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Hide alert filters" else "Show alert filters",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Switch(
                    checked = settings.enabled,
                    onCheckedChange = { enable ->
                        if (enable) expanded = true
                        onToggleEnabled(enable)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = GarbiePink
                    ),
                    modifier = Modifier.testTag("toggle_proximity_alerts")
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (settings.enabled && !hasNotificationPermission) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SparkleGoldSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Enable notifications for lock-screen & shade alerts.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DumpsterGreenDeep,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                FilledTonalButton(
                                    onClick = onRequestNotificationPermission,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = DumpsterGreenDeep,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("grant_notifications_button")
                                ) {
                                    Text("Allow")
                                }
                            }
                        }
                    }

                    // Alert Radius picker
                    Text(
                        text = "Alert Distance",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = DumpsterGreenDeep
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AlertRadiusOption.entries.forEach { option ->
                            val selected = settings.radiusOption == option
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectRadius(option) },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DumpsterGreenDeep,
                                    selectedLabelColor = SparkleGold
                                ),
                                modifier = Modifier.testTag("alert_radius_${option.name.lowercase()}")
                            )
                        }
                    }

                    // Alert sound picker (default: nerdy crumming, like web)
                    Text(
                        text = "Alert Sound",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = DumpsterGreenDeep
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AlertSoundOption.entries.forEach { option ->
                            FilterChip(
                                selected = settings.alertSound == option,
                                onClick = { onSelectSound(option) },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GarbiePink,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("alert_sound_${option.name.lowercase()}")
                            )
                        }
                    }

                    // Pin type toggles
                    Text(
                        text = "Spot Types",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = DumpsterGreenDeep
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = settings.alertPrivateDrops,
                            onClick = { onTogglePrivate(!settings.alertPrivateDrops) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Return Later") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RecycleLimeSoft,
                                selectedLabelColor = DumpsterGreenDeep
                            ),
                            modifier = Modifier.testTag("alert_mode_private")
                        )
                        FilterChip(
                            selected = settings.alertPublicPickups,
                            onClick = { onTogglePublic(!settings.alertPublicPickups) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Free Pickups") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GarbiePinkSoft,
                                selectedLabelColor = GarbiePinkDeep
                            ),
                            modifier = Modifier.testTag("alert_mode_public")
                        )
                    }

                    // Sticker filter row
                    Text(
                        text = if (settings.selectedStickers.isEmpty()) {
                            "Stickers: Watching All"
                        } else {
                            "Stickers: ${settings.selectedStickers.size} Selected"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = DumpsterGreenDeep
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val allActive = settings.selectedStickers.isEmpty()
                        Surface(
                            onClick = { onToggleSticker(null) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (allActive) DumpsterGreenDeep else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.5.dp,
                                if (allActive) SparkleGold else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("alert_sticker_all")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = "All Stickers",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (allActive) SparkleGold else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        MapSticker.entries.forEach { sticker ->
                            val active = sticker in settings.selectedStickers
                            Surface(
                                onClick = { onToggleSticker(sticker) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) Color(sticker.badgeColorHex).copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) SparkleGold else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("alert_sticker_${sticker.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 8.dp, end = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                    Text(
                                        text = sticker.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Runs only while live alerts are switched on (no background location access required).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onResetCooldowns,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("reset_alert_cooldowns_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Re-alert")
                        }
                    }
                }
            }
        }
    }
}
