package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DropType
import com.example.data.model.FindCategory
import com.example.data.model.MapSticker
import com.example.data.model.PickupZone
import com.example.data.model.PinDraft
import com.example.data.model.PinDrop
import com.example.data.model.PinStatus
import com.example.ui.components.AlleyMapCard
import com.example.ui.components.NearbyAlertBanner
import com.example.ui.components.PickupZoneEditorSheet
import com.example.ui.components.PickupZonesCard
import com.example.ui.components.ProximityAlertsCard
import com.example.ui.components.categoryIcon
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.DumpsterGreen
import com.example.ui.theme.DumpsterGreenDeep
import com.example.ui.theme.GarbiePink
import com.example.ui.theme.GarbiePinkDeep
import com.example.ui.theme.GarbiePinkSoft
import com.example.ui.theme.RecycleLimeBright
import com.example.ui.theme.RecycleLimeSoft
import com.example.ui.theme.SparkleGold
import com.example.ui.theme.SparkleGoldDeep
import com.example.ui.theme.SparkleGoldSoft
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.GarbieViewModel
import com.example.util.GeoCoords
import com.example.util.MappedBinSpot
import com.example.util.bearingDegrees
import com.example.util.compassLabel
import com.example.util.distanceMiles
import com.example.util.ProximityAlertNotifier
import com.example.util.formatCoords
import com.example.util.formatDistance
import com.example.util.formatUsdRange
import com.example.util.hasLocationPermission
import com.example.util.openMapsNavigation
import com.example.util.sharePin

private enum class DropsFilter(val label: String) {
    ALL("All"),
    RETURN_LATER("Return Later"),
    FREE_PICKUPS("Free Pickups"),
    AVAILABLE("Available")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropsScreen(
    viewModel: GarbieViewModel,
    focusPinKey: String? = null,
    onConsumeFocusPin: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val privateState by viewModel.privateDropsState.collectAsStateWithLifecycle()
    val publicState by viewModel.publicPickupsState.collectAsStateWithLifecycle()
    val pickupZonesState by viewModel.pickupZonesState.collectAsStateWithLifecycle()
    val currentLocation by viewModel.currentLocation.collectAsStateWithLifecycle()
    val isLocating by viewModel.isLocating.collectAsStateWithLifecycle()
    val locationError by viewModel.locationError.collectAsStateWithLifecycle()
    val pendingDraft by viewModel.pendingPinDraft.collectAsStateWithLifecycle()
    val alertSettings by viewModel.alertSettings.collectAsStateWithLifecycle()
    val isAlertServiceRunning by viewModel.isAlertServiceRunning.collectAsStateWithLifecycle()
    val nearestAlertHit by viewModel.nearestAlertHit.collectAsStateWithLifecycle()

    var hasPermission by remember { mutableStateOf(hasLocationPermission(context)) }
    var hasNotifPermission by remember { mutableStateOf(ProximityAlertNotifier.hasNotificationPermission(context)) }
    var permissionDenied by remember { mutableStateOf(false) }
    var pendingEnableAlerts by remember { mutableStateOf(false) }
    var showMap by remember { mutableStateOf(true) }
    var selectedFilter by remember { mutableStateOf(DropsFilter.ALL) }
    var selectedPinKey by remember { mutableStateOf<String?>(null) }
    var showComposer by remember { mutableStateOf(false) }
    var composerDraft by remember { mutableStateOf<PinDraft?>(null) }
    var pickedMapCoords by remember { mutableStateOf<GeoCoords?>(null) }
    var osmScheduledSpots by remember { mutableStateOf<List<MappedBinSpot>>(emptyList()) }
    var showZoneEditor by remember { mutableStateOf(false) }
    var editingZone by remember { mutableStateOf<PickupZone?>(null) }
    var pickedZoneCoords by remember { mutableStateOf<GeoCoords?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (pendingEnableAlerts) {
            pendingEnableAlerts = false
            viewModel.setAlertsEnabled(context, true)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasPermission = granted
        permissionDenied = !granted
        if (granted) {
            viewModel.refreshLocation(context)
            if (pendingEnableAlerts) {
                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    pendingEnableAlerts = false
                    viewModel.setAlertsEnabled(context, true)
                }
            }
        } else {
            pendingEnableAlerts = false
        }
    }

    LaunchedEffect(isAlertServiceRunning) {
        viewModel.syncAlertSettings(context)
        hasNotifPermission = ProximityAlertNotifier.hasNotificationPermission(context)
    }

    LaunchedEffect(focusPinKey) {
        if (!focusPinKey.isNullOrBlank()) {
            selectedPinKey = focusPinKey
            showMap = true
            onConsumeFocusPin()
        }
    }

    LaunchedEffect(privateState, publicState, alertSettings, currentLocation) {
        viewModel.evaluateInAppProximity()
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission && currentLocation == null) {
            viewModel.refreshLocation(context)
        }
    }

    LaunchedEffect(pendingDraft) {
        val draft = pendingDraft
        if (draft != null) {
            composerDraft = draft
            showComposer = true
            viewModel.clearPinDraft()
        }
    }

    fun requestEnableAlerts() {
        hasNotifPermission = ProximityAlertNotifier.hasNotificationPermission(context)
        if (!hasLocationPermission(context)) {
            pendingEnableAlerts = true
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
            return
        }
        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingEnableAlerts = true
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        viewModel.setAlertsEnabled(context, true)
    }

    fun requestGps() {
        if (hasLocationPermission(context)) {
            hasPermission = true
            viewModel.refreshLocation(context)
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val privatePins = (privateState as? DataUiState.Success)?.data.orEmpty()
    val publicPins = (publicState as? DataUiState.Success)?.data.orEmpty()
    val pickupZones = (pickupZonesState as? DataUiState.Success)?.data.orEmpty()
    val combinedPins = remember(privatePins, publicPins, selectedFilter, currentLocation) {
        val all = (privatePins + publicPins).filter { pin ->
            when (selectedFilter) {
                DropsFilter.ALL -> true
                DropsFilter.RETURN_LATER -> !pin.isPublic
                DropsFilter.FREE_PICKUPS -> pin.isPublic
                DropsFilter.AVAILABLE -> pin.statusEnum == PinStatus.AVAILABLE
            }
        }
        val loc = currentLocation
        if (loc != null) {
            all.sortedBy { distanceMiles(loc.latitude, loc.longitude, it.latitude, it.longitude) }
        } else {
            all.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    val isLoading = privateState is DataUiState.Loading && publicState is DataUiState.Loading
    val errorMsg = (privateState as? DataUiState.Error)?.message
        ?: (publicState as? DataUiState.Error)?.message

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.drops_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.drops_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(modifier = Modifier.padding(2.dp)) {
                            IconButton(
                                onClick = { showMap = true },
                                modifier = Modifier.testTag("toggle_map_view")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Map,
                                    contentDescription = "Street and alley map view",
                                    tint = if (showMap) GarbiePink else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { showMap = false },
                                modifier = Modifier.testTag("toggle_list_view")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ViewList,
                                    contentDescription = "List view",
                                    tint = if (!showMap) GarbiePink else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            val activeHit = nearestAlertHit
            if (activeHit != null) {
                item {
                    NearbyAlertBanner(
                        hit = activeHit,
                        onNavigate = {
                            openMapsNavigation(
                                context,
                                activeHit.pin.latitude,
                                activeHit.pin.longitude,
                                activeHit.pin.title
                            )
                        },
                        onViewOnMap = {
                            selectedPinKey = activeHit.key
                            showMap = true
                        }
                    )
                }
            }

            item {
                GpsStatusCard(
                    hasPermission = hasPermission,
                    permissionDenied = permissionDenied,
                    currentLocation = currentLocation,
                    isLocating = isLocating,
                    locationError = locationError,
                    privateCount = privatePins.size,
                    publicCount = publicPins.size,
                    onRequestOrRefresh = ::requestGps
                )
            }

            item {
                ProximityAlertsCard(
                    settings = alertSettings,
                    isServiceRunning = isAlertServiceRunning,
                    hasNotificationPermission = hasNotifPermission,
                    onToggleEnabled = { enable ->
                        if (enable) {
                            requestEnableAlerts()
                        } else {
                            viewModel.setAlertsEnabled(context, false)
                        }
                    },
                    onSelectRadius = { option -> viewModel.setAlertRadius(context, option) },
                    onTogglePrivate = { priv -> viewModel.setAlertModes(context, priv, alertSettings.alertPublicPickups) },
                    onTogglePublic = { pub -> viewModel.setAlertModes(context, alertSettings.alertPrivateDrops, pub) },
                    onToggleSticker = { sticker -> viewModel.toggleAlertSticker(context, sticker) },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onResetCooldowns = { viewModel.resetAlertCooldowns(context) },
                    onSelectSound = { option -> viewModel.setAlertSound(context, option) }
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DropsFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GarbiePink,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("drops_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (showMap) {
                item {
                    AlleyMapCard(
                        pins = combinedPins,
                        pickupZones = pickupZones,
                        userLocation = currentLocation,
                        selectedPinKey = selectedPinKey,
                        onSelectPin = { key ->
                            val tapped = combinedPins.firstOrNull { "${it.visibility}_${it.id}" == key }
                            val url = tapped?.let { sourceListingUrl(it.notes) }
                            if (selectedPinKey == key && url != null) {
                                openListing(context, url)
                            } else {
                                selectedPinKey = key
                            }
                        },
                        onDropSticker = { sticker, dropType, lat, lng ->
                            viewModel.dropPin(
                                title = sticker.label,
                                category = sticker.defaultCategory,
                                sticker = sticker,
                                dropType = dropType,
                                latitude = lat,
                                longitude = lng,
                                locationHint = "",
                                notes = "",
                                estimatedMinUsd = 0L,
                                estimatedMaxUsd = 0L,
                                onComplete = {}
                            )
                        },
                        onDropDetailedPin = { dropType, lat, lng ->
                            composerDraft = PinDraft(
                                title = "",
                                category = FindCategory.OTHER,
                                estimatedMinUsd = 0L,
                                estimatedMaxUsd = 0L,
                                suggestedType = dropType,
                                sticker = MapSticker.GEM
                            )
                            pickedMapCoords = GeoCoords(lat, lng)
                            showComposer = true
                        },
                        onAddZoneAtCoords = { lat, lng ->
                            editingZone = null
                            pickedZoneCoords = GeoCoords(lat, lng)
                            showZoneEditor = true
                        },
                        onOsmSchedulesFound = { spots ->
                            osmScheduledSpots = spots
                        },
                        onRequestGps = ::requestGps
                    )
                }
            }

            item {
                PickupZonesCard(
                    zones = pickupZones,
                    osmScheduledSpots = osmScheduledSpots,
                    onAddZone = {
                        editingZone = null
                        pickedZoneCoords = currentLocation
                        showZoneEditor = true
                    },
                    onEditZone = { zone ->
                        editingZone = zone
                        pickedZoneCoords = null
                        showZoneEditor = true
                    },
                    onDeleteZone = { zone -> viewModel.deletePickupZone(zone) }
                )
            }

            if (errorMsg != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(text = errorMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator(color = GarbiePink) }
                }
            } else if (combinedPins.isEmpty()) {
                item {
                    EmptyDropsCard(
                        onDropClick = {
                            composerDraft = null
                            showComposer = true
                        }
                    )
                }
            } else {
                itemsIndexed(
                    items = combinedPins,
                    key = { _, pin -> "${pin.visibility}_${pin.id}" }
                ) { index, pin ->
                    val pinKey = "${pin.visibility}_${pin.id}"
                    PinDropCard(
                        number = index + 1,
                        pin = pin,
                        currentUserId = viewModel.userId,
                        userLocation = currentLocation,
                        isSelected = selectedPinKey == pinKey,
                        onSelect = {
                            val url = sourceListingUrl(pin.notes)
                            if (url != null) openListing(context, url) else selectedPinKey = pinKey
                        },
                        onNavigate = {
                            openMapsNavigation(context, pin.latitude, pin.longitude, pin.title)
                        },
                        onShare = { sharePin(context, pin) },
                        onClaim = { viewModel.claimPickup(pin) },
                        onUnclaim = { viewModel.unclaimPickup(pin) },
                        onMarkPickedUp = { viewModel.markPinPickedUp(pin) },
                        onReopen = { viewModel.reopenPin(pin) },
                        onDelete = { viewModel.deletePin(pin) }
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                composerDraft = null
                showComposer = true
            },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AddLocationAlt,
                    contentDescription = null
                )
            },
            text = { Text(stringResource(R.string.action_drop_pin)) },
            containerColor = GarbiePink,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .border(2.dp, SparkleGold, CircleShape)
                .testTag("drop_pin_fab")
        )
    }

    if (showComposer) {
        ModalBottomSheet(
            onDismissRequest = {
                showComposer = false
                composerDraft = null
                pickedMapCoords = null
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            DropPinComposerSheet(
                draft = composerDraft,
                initialCoords = pickedMapCoords,
                currentLocation = currentLocation,
                isLocating = isLocating,
                locationError = locationError,
                onGrabGps = ::requestGps,
                onDismiss = {
                    showComposer = false
                    composerDraft = null
                    pickedMapCoords = null
                },
                onSubmit = { title, category, sticker, dropType, lat, lng, hint, notes, minUsd, maxUsd ->
                    viewModel.dropPin(
                        title = title,
                        category = category,
                        sticker = sticker,
                        dropType = dropType,
                        latitude = lat,
                        longitude = lng,
                        locationHint = hint,
                        notes = notes,
                        estimatedMinUsd = minUsd,
                        estimatedMaxUsd = maxUsd,
                        onComplete = {
                            showComposer = false
                            composerDraft = null
                            pickedMapCoords = null
                        }
                    )
                }
            )
        }
    }

    if (showZoneEditor) {
        ModalBottomSheet(
            onDismissRequest = {
                showZoneEditor = false
                editingZone = null
                pickedZoneCoords = null
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            PickupZoneEditorSheet(
                editingZone = editingZone,
                initialCoords = pickedZoneCoords,
                currentLocation = currentLocation,
                onGrabGps = ::requestGps,
                onDismiss = {
                    showZoneEditor = false
                    editingZone = null
                    pickedZoneCoords = null
                },
                onSave = { existingId, name, zoneType, frequency, dayOfWeek, timeWindow, notes, lat, lng, radiusMeters ->
                    viewModel.savePickupZone(
                        existingId = existingId,
                        name = name,
                        zoneType = zoneType,
                        frequency = frequency,
                        dayOfWeek = dayOfWeek,
                        timeWindow = timeWindow,
                        notes = notes,
                        latitude = lat,
                        longitude = lng,
                        radiusMeters = radiusMeters,
                        onComplete = {
                            showZoneEditor = false
                            editingZone = null
                            pickedZoneCoords = null
                        }
                    )
                }
            )
        }
    }
}

@Composable
private fun GpsStatusCard(
    hasPermission: Boolean,
    permissionDenied: Boolean,
    currentLocation: GeoCoords?,
    isLocating: Boolean,
    locationError: String?,
    privateCount: Int,
    publicCount: Int,
    onRequestOrRefresh: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DumpsterGreenDeep,
        shadowElevation = 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, RecycleLimeBright, RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(DumpsterGreen, DumpsterGreenDeep)
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(RecycleLimeBright.copy(alpha = 0.2f))
                            .border(1.5.dp, RecycleLimeBright, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLocating) {
                            CircularProgressIndicator(
                                color = SparkleGold,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (currentLocation != null) Icons.Rounded.GpsFixed else Icons.Rounded.GpsNotFixed,
                                contentDescription = null,
                                tint = if (currentLocation != null) RecycleLimeBright else SparkleGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = when {
                                isLocating -> "Acquiring GPS lock..."
                                currentLocation != null -> "GPS Locked"
                                permissionDenied -> "Location permission off"
                                !hasPermission -> "Enable GPS for live pins"
                                else -> "Ready to lock GPS"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                currentLocation != null -> {
                                    val acc = currentLocation.accuracyMeters?.let { " ±${it.toInt()}m" }.orEmpty()
                                    "${formatCoords(currentLocation.latitude, currentLocation.longitude)}$acc"
                                }
                                !locationError.isNullOrBlank() -> locationError
                                else -> "Drop pins offline or enter coordinates manually"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onRequestOrRefresh,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = RecycleLimeBright,
                        contentColor = DumpsterGreenDeep
                    ),
                    modifier = Modifier.testTag("gps_refresh_button")
                ) {
                    Icon(
                        imageVector = if (currentLocation != null) Icons.Rounded.Refresh else Icons.Rounded.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (hasPermission) "Sync" else "Enable")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "$privateCount RETURN LATER",
                        style = MaterialTheme.typography.labelSmall,
                        color = RecycleLimeBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "$publicCount FREE PICKUPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = SparkleGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}



@Composable
private fun EmptyDropsCard(onDropClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(GarbiePinkSoft)
                    .border(2.dp, GarbiePink, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = GarbiePink,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = stringResource(R.string.drops_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.drops_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onDropClick,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DumpsterGreenDeep),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_drop_pin), color = Color.White)
            }
        }
    }
}

@Composable
private fun PinDropCard(
    number: Int,
    pin: PinDrop,
    currentUserId: String,
    userLocation: GeoCoords?,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onNavigate: () -> Unit,
    onShare: () -> Unit,
    onClaim: () -> Unit,
    onUnclaim: () -> Unit,
    onMarkPickedUp: () -> Unit,
    onReopen: () -> Unit,
    onDelete: () -> Unit
) {
    val isOwner = pin.userId == currentUserId
    val isClaimedByMe = pin.claimedByUid == currentUserId
    val distLabel = remember(userLocation, pin.latitude, pin.longitude) {
        userLocation?.let { loc ->
            val mi = distanceMiles(loc.latitude, loc.longitude, pin.latitude, pin.longitude)
            val dir = compassLabel(bearingDegrees(loc.latitude, loc.longitude, pin.latitude, pin.longitude))
            "${formatDistance(mi)} $dir"
        }
    }

    val statusBg = when (pin.statusEnum) {
        PinStatus.AVAILABLE -> RecycleLimeSoft
        PinStatus.CLAIMED -> SparkleGoldSoft
        PinStatus.PICKED_UP -> CoralSoft
    }
    val statusFg = when (pin.statusEnum) {
        PinStatus.AVAILABLE -> DumpsterGreenDeep
        PinStatus.CLAIMED -> SparkleGoldDeep
        PinStatus.PICKED_UP -> CoralAlert
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else 1.5.dp,
            color = if (isSelected) GarbiePink else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("pin_drop_card_$number")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(pin.stickerEnum.badgeColorHex))
                                .border(2.dp, if (isSelected) SparkleGold else Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = pin.stickerEnum.emoji,
                                fontSize = 18.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (pin.isPublic) GarbiePink else DumpsterGreenDeep)
                                .border(1.5.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$number",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 9.sp
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (sourceListingUrl(pin.notes) != null) "${pin.title} ↗" else pin.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (pin.isPublic) Icons.Rounded.Public else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (pin.isPublic) GarbiePink else DumpsterGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (pin.isPublic) "Free Pickup • by ${pin.posterLabel}" else "Private Return-Later Pin",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(shape = RoundedCornerShape(999.dp), color = statusBg) {
                        Text(
                            text = pin.statusEnum.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (distLabel != null) {
                        Text(
                            text = distLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = DumpsterGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(pin.stickerEnum.badgeColorHex).copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color(pin.stickerEnum.badgeColorHex).copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(pin.stickerEnum.emoji, fontSize = 12.sp)
                        Text(
                            pin.stickerEnum.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(categoryIcon(pin.categoryEnum), contentDescription = null, modifier = Modifier.size(14.dp), tint = GarbiePink)
                        Text(pin.categoryEnum.label, style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (pin.estimatedMaxUsd > 0L) {
                    Text(
                        text = "Est. ${formatUsdRange(pin.estimatedMinUsd, pin.estimatedMaxUsd)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = DumpsterGreen
                    )
                }
            }

            if (pin.locationHint.isNotBlank()) {
                Text(
                    text = "Spot: ${pin.locationHint}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }
            if (pin.notes.isNotBlank()) {
                Text(
                    text = pin.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = formatCoords(pin.latitude, pin.longitude),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Action row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                sourceListingUrl(pin.notes)?.let { listingUrl ->
                    val cardContext = androidx.compose.ui.platform.LocalContext.current
                    FilledTonalButton(
                        onClick = { openListing(cardContext, listingUrl) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = SparkleGoldSoft, contentColor = DumpsterGreenDeep),
                        modifier = Modifier.height(48.dp).testTag("view_listing_button")
                    ) {
                        Text("🔗 View listing ↗")
                    }
                }

                Button(
                    onClick = onNavigate,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DumpsterGreenDeep),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Navigate")
                }

                if (pin.isPublic) {
                    when {
                        pin.statusEnum == PinStatus.AVAILABLE -> {
                            FilledTonalButton(
                                onClick = onClaim,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = GarbiePinkSoft,
                                    contentColor = GarbiePinkDeep
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Claim")
                            }
                        }
                        pin.statusEnum == PinStatus.CLAIMED && (isClaimedByMe || isOwner) -> {
                            FilledTonalButton(
                                onClick = onMarkPickedUp,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = RecycleLimeSoft,
                                    contentColor = DumpsterGreenDeep
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Picked Up")
                            }
                            if (isClaimedByMe) {
                                OutlinedButton(
                                    onClick = onUnclaim,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Release")
                                }
                            }
                        }
                    }
                } else {
                    if (pin.statusEnum != PinStatus.PICKED_UP) {
                        FilledTonalButton(
                            onClick = onMarkPickedUp,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = RecycleLimeSoft,
                                contentColor = DumpsterGreenDeep
                            ),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retrieved")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onReopen,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Reopen")
                        }
                    }
                }

                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share pin",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isOwner) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete pin",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DropPinComposerSheet(
    draft: PinDraft?,
    initialCoords: GeoCoords?,
    currentLocation: GeoCoords?,
    isLocating: Boolean,
    locationError: String?,
    onGrabGps: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        category: FindCategory,
        sticker: MapSticker,
        dropType: DropType,
        lat: Double,
        lng: Double,
        hint: String,
        notes: String,
        minUsd: Long,
        maxUsd: Long
    ) -> Unit
) {
    val seedCoords = initialCoords ?: currentLocation
    var dropType by remember(draft) { mutableStateOf(draft?.suggestedType ?: DropType.RETURN_LATER) }
    var title by remember(draft) { mutableStateOf(draft?.title.orEmpty()) }
    var category by remember(draft) { mutableStateOf(draft?.category ?: FindCategory.OTHER) }
    var selectedSticker by remember(draft) {
        mutableStateOf(draft?.sticker ?: MapSticker.forCategory(draft?.category ?: FindCategory.OTHER))
    }
    var minStr by remember(draft) { mutableStateOf(draft?.estimatedMinUsd?.toString() ?: "0") }
    var maxStr by remember(draft) { mutableStateOf(draft?.estimatedMaxUsd?.toString() ?: "0") }
    var hint by remember { mutableStateOf("") }
    var notes by remember(draft) { mutableStateOf(draft?.notes.orEmpty()) }
    var latStr by remember(initialCoords) {
        mutableStateOf(
            seedCoords?.let { String.format(java.util.Locale.US, "%.6f", it.latitude) }.orEmpty()
        )
    }
    var lngStr by remember(initialCoords) {
        mutableStateOf(
            seedCoords?.let { String.format(java.util.Locale.US, "%.6f", it.longitude) }.orEmpty()
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentLocation, initialCoords) {
        if (initialCoords == null && currentLocation != null && latStr.isBlank() && lngStr.isBlank()) {
            latStr = String.format(java.util.Locale.US, "%.6f", currentLocation.latitude)
            lngStr = String.format(java.util.Locale.US, "%.6f", currentLocation.longitude)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Drop Detailed Pin",
            style = MaterialTheme.typography.headlineSmall,
            color = GarbiePink
        )

        // Mode toggle: Private Return Later vs Public Free Pickup
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DropType.entries.forEach { type ->
                val active = dropType == type
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (active) {
                        if (type == DropType.FREE_PICKUP) GarbiePink else DumpsterGreenDeep
                    } else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = if (active) 2.dp else 1.dp,
                        color = if (active) SparkleGold else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { dropType = type }
                        .testTag("drop_type_${type.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (type == DropType.FREE_PICKUP) Icons.Rounded.Public else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = type.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (type == DropType.FREE_PICKUP) "Public curb alert" else "Private to you",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // GPS Capture row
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
                    Text(
                        text = "GPS Coordinates",
                        style = MaterialTheme.typography.labelLarge
                    )
                    TextButton(
                        onClick = {
                            if (currentLocation != null) {
                                latStr = String.format(java.util.Locale.US, "%.6f", currentLocation.latitude)
                                lngStr = String.format(java.util.Locale.US, "%.6f", currentLocation.longitude)
                            }
                            onGrabGps()
                        },
                        enabled = !isLocating
                    ) {
                        if (isLocating) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = GarbiePink)
                        } else {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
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
                if (!locationError.isNullOrBlank()) {
                    Text(
                        text = locationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(120); validationError = null },
            label = { Text("What's there? (e.g. Oak Dresser, Brass Lamp)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = hint,
            onValueChange = { hint = it.take(200) },
            label = { Text("Spot hint (alley side, cross street, no private apt #)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (dropType == DropType.FREE_PICKUP) {
            Text(
                text = "Privacy check: only your first name/display label and these notes appear publicly. Never share phone numbers or home addresses.",
                style = MaterialTheme.typography.bodySmall,
                color = GarbiePinkDeep
            )
        }

        Text("Spot Sticker", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MapSticker.entries.forEach { sticker ->
                val active = selectedSticker == sticker
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) Color(sticker.badgeColorHex).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (active) 2.5.dp else 1.dp,
                        color = if (active) SparkleGold else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable { selectedSticker = sticker }
                        .testTag("composer_sticker_${sticker.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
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

        Text("Category", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FindCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.label) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = minStr,
                onValueChange = { minStr = it.filter(Char::isDigit) },
                label = { Text("Est. Min $") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = maxStr,
                onValueChange = { maxStr = it.filter(Char::isDigit) },
                label = { Text("Est. Max $") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it.take(600) },
            label = { Text("Notes (size, needs truck, best pickup time)") },
            minLines = 2,
            maxLines = 4,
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
                    val trimmedTitle = title.trim()
                    val lat = latStr.trim().toDoubleOrNull()
                    val lng = lngStr.trim().toDoubleOrNull()
                    when {
                        trimmedTitle.isEmpty() -> validationError = "Please enter a title for this pin."
                        lat == null || lat !in -90.0..90.0 -> validationError = "Enter a valid latitude (-90 to 90) or tap Use My GPS."
                        lng == null || lng !in -180.0..180.0 -> validationError = "Enter a valid longitude (-180 to 180) or tap Use My GPS."
                        else -> {
                            val minVal = minStr.toLongOrNull() ?: 0L
                            val maxVal = maxOf(minVal, maxStr.toLongOrNull() ?: minVal)
                            onSubmit(
                                trimmedTitle,
                                category,
                                selectedSticker,
                                dropType,
                                lat,
                                lng,
                                hint.trim(),
                                notes.trim(),
                                minVal,
                                maxVal
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (dropType == DropType.FREE_PICKUP) GarbiePink else DumpsterGreenDeep
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("submit_pin_button")
            ) {
                Text(if (dropType == DropType.FREE_PICKUP) "List Pickup" else "Save Pin")
            }
        }
    }
}


/** Source listing URL embedded in notes by the hourly watch, if any. */
private fun sourceListingUrl(notes: String): String? =
    Regex("https?://[^\\s\"'<>]+").find(notes)?.value?.trimEnd('.', ',', ';', ')', '!', '?')

private fun openListing(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
