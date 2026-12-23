package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PickupFrequency
import com.example.data.model.PickupZone
import com.example.data.model.PickupZoneType
import com.example.ui.theme.DumpsterGreen
import com.example.ui.theme.DumpsterGreenDeep
import com.example.ui.theme.GarbiePink
import com.example.ui.theme.GarbiePinkDeep
import com.example.ui.theme.GarbiePinkSoft
import com.example.ui.theme.RecycleLimeSoft
import com.example.ui.theme.SparkleGold
import com.example.ui.theme.SparkleGoldDeep
import com.example.ui.theme.SparkleGoldSoft
import com.example.util.GeoCoords
import com.example.util.MappedBinSpot
import com.example.util.PickupScheduleHelper
import java.util.Calendar
import java.util.Locale

@Composable
fun PickupZonesCard(
    zones: List<PickupZone>,
    osmScheduledSpots: List<MappedBinSpot>,
    onAddZone: () -> Unit,
    onEditZone: (PickupZone) -> Unit,
    onDeleteZone: (PickupZone) -> Unit,
    modifier: Modifier = Modifier
) {
    val sortedZones = remember(zones) {
        zones.map { it to PickupScheduleHelper.computeCountdown(it) }
            .sortedBy { it.second.daysUntil }
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(RecycleLimeSoft)
                            .border(1.5.dp, DumpsterGreen, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = DumpsterGreenDeep,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Pickup Zones & Schedules",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (zones.isEmpty()) "Trash, bulk & recycling days" else "${zones.size} zone${if (zones.size == 1) "" else "s"} mapped",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = onAddZone,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DumpsterGreenDeep),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("add_pickup_zone_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Zone")
                }
            }

            // Real public OpenStreetMap collection_times / opening_hours when available
            if (osmScheduledSpots.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SparkleGoldSoft,
                    border = BorderStroke(1.dp, SparkleGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = SparkleGoldDeep,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Public Map Schedules Nearby (${osmScheduledSpots.size})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = DumpsterGreenDeep
                            )
                        }
                        osmScheduledSpots.take(3).forEach { spot ->
                            Text(
                                text = "• ${spot.label}: ${spot.scheduleHint}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF28131E),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (sortedZones.isEmpty()) {
                Text(
                    text = "City pickup boundaries aren’t available in one universal feed—add your neighborhood’s trash, bulk, or recycling days here to shade them right on the map and catch set-out nights.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                sortedZones.forEach { (zone, countdown) ->
                    val zType = zone.zoneTypeEnum
                    val badgeColor = Color(zType.colorHex)
                    val radiusLabel = PickupScheduleHelper.radiusOptionsMeters
                        .firstOrNull { it.first == zone.radiusMeters }?.second
                        ?: "${zone.radiusMeters}m"

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (countdown.isToday || countdown.isSetOutNight) 2.dp else 1.dp,
                            color = when {
                                countdown.isToday -> GarbiePink
                                countdown.isSetOutNight -> SparkleGold
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pickup_zone_card_${zone.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor)
                                        .border(1.5.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(zType.emoji, fontSize = 17.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = zone.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${zType.shortLabel} • $radiusLabel • ${PickupScheduleHelper.formatScheduleSummary(zone)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onEditZone(zone) },
                                    modifier = Modifier.testTag("edit_zone_${zone.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit ${zone.name}",
                                        tint = DumpsterGreenDeep,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteZone(zone) },
                                    modifier = Modifier.testTag("delete_zone_${zone.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete ${zone.name}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = when {
                                        countdown.isToday -> GarbiePinkSoft
                                        countdown.isSetOutNight -> SparkleGoldSoft
                                        else -> RecycleLimeSoft
                                    }
                                ) {
                                    Text(
                                        text = countdown.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            countdown.isToday -> GarbiePinkDeep
                                            countdown.isSetOutNight -> SparkleGoldDeep
                                            else -> DumpsterGreenDeep
                                        },
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            if (zone.notes.isNotBlank()) {
                                Text(
                                    text = zone.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PickupZoneEditorSheet(
    editingZone: PickupZone?,
    initialCoords: GeoCoords?,
    currentLocation: GeoCoords?,
    onGrabGps: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        zoneType: PickupZoneType,
        frequency: PickupFrequency,
        dayOfWeek: Int,
        timeWindow: String,
        notes: String,
        lat: Double,
        lng: Double,
        radiusMeters: Long
    ) -> Unit
) {
    val seed = editingZone?.let { GeoCoords(it.latitude, it.longitude) } ?: initialCoords ?: currentLocation

    var name by remember(editingZone) { mutableStateOf(editingZone?.name.orEmpty()) }
    var zoneType by remember(editingZone) { mutableStateOf(editingZone?.zoneTypeEnum ?: PickupZoneType.TRASH) }
    var frequency by remember(editingZone) { mutableStateOf(editingZone?.frequencyEnum ?: PickupFrequency.WEEKLY) }
    var dayOfWeek by remember(editingZone) { mutableIntStateOf(editingZone?.dayOfWeek ?: Calendar.TUESDAY) }
    var timeWindow by remember(editingZone) { mutableStateOf(editingZone?.timeWindow.orEmpty()) }
    var radiusMeters by remember(editingZone) { mutableLongStateOf(editingZone?.radiusMeters ?: 200L) }
    var notes by remember(editingZone) { mutableStateOf(editingZone?.notes.orEmpty()) }
    var latStr by remember(editingZone, initialCoords) {
        mutableStateOf(seed?.let { String.format(Locale.US, "%.6f", it.latitude) }.orEmpty())
    }
    var lngStr by remember(editingZone, initialCoords) {
        mutableStateOf(seed?.let { String.format(Locale.US, "%.6f", it.longitude) }.orEmpty())
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (editingZone == null) "Add Pickup Zone & Schedule" else "Edit Pickup Zone",
            style = MaterialTheme.typography.headlineSmall,
            color = DumpsterGreenDeep
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(100); validationError = null },
            label = { Text("Zone name (e.g. Oak St Bulk Zone)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("zone_name_input")
        )

        Text("Pickup Type", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PickupZoneType.entries.forEach { type ->
                FilterChip(
                    selected = zoneType == type,
                    onClick = { zoneType = type },
                    label = { Text("${type.emoji} ${type.shortLabel}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(type.colorHex),
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("zone_type_${type.name.lowercase()}")
                )
            }
        }

        Text("Pickup Day", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PickupScheduleHelper.dayOrder.forEach { (dow, label) ->
                FilterChip(
                    selected = dayOfWeek == dow,
                    onClick = { dayOfWeek = dow },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GarbiePink,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("zone_day_${label.lowercase()}")
                )
            }
        }

        Text("Frequency", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PickupFrequency.entries.forEach { freq ->
                FilterChip(
                    selected = frequency == freq,
                    onClick = { frequency = freq },
                    label = { Text(freq.shortLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DumpsterGreenDeep,
                        selectedLabelColor = SparkleGold
                    ),
                    modifier = Modifier.testTag("zone_freq_${freq.name.lowercase()}")
                )
            }
        }

        OutlinedTextField(
            value = timeWindow,
            onValueChange = { timeWindow = it.take(60) },
            label = { Text("Time / set-out tip (e.g. 6 AM, set out Sun night)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Zone Radius on Map", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PickupScheduleHelper.radiusOptionsMeters.forEach { (meters, label) ->
                FilterChip(
                    selected = radiusMeters == meters,
                    onClick = { radiusMeters = meters },
                    label = { Text(label) },
                    modifier = Modifier.testTag("zone_radius_$meters")
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Zone Center GPS", style = MaterialTheme.typography.labelLarge)
                    TextButton(
                        onClick = {
                            if (currentLocation != null) {
                                latStr = String.format(Locale.US, "%.6f", currentLocation.latitude)
                                lngStr = String.format(Locale.US, "%.6f", currentLocation.longitude)
                            }
                            onGrabGps()
                        }
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Use My GPS")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = latStr,
                        onValueChange = { latStr = it; validationError = null },
                        label = { Text("Latitude") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngStr,
                        onValueChange = { lngStr = it; validationError = null },
                        label = { Text("Longitude") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it.take(400) },
            label = { Text("Notes (alley rules, best curb blocks, etc.)") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        if (validationError != null) {
            Text(
                text = validationError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    val trimmed = name.trim()
                    val lat = latStr.trim().toDoubleOrNull()
                    val lng = lngStr.trim().toDoubleOrNull()
                    when {
                        trimmed.isEmpty() -> validationError = "Please enter a name for this zone."
                        lat == null || lat !in -90.0..90.0 -> validationError = "Enter a valid latitude (-90 to 90)."
                        lng == null || lng !in -180.0..180.0 -> validationError = "Enter a valid longitude (-180 to 180)."
                        else -> onSave(
                            editingZone?.id,
                            trimmed,
                            zoneType,
                            frequency,
                            dayOfWeek,
                            timeWindow.trim(),
                            notes.trim(),
                            lat,
                            lng,
                            radiusMeters
                        )
                    }
                },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DumpsterGreenDeep),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("save_pickup_zone_button")
            ) {
                Text(if (editingZone == null) "Save Zone" else "Update Zone")
            }
        }
    }
}
