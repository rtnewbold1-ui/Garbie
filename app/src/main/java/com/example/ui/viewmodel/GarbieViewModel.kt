package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.TreasureScannerService
import com.example.data.model.DetectedTreasure
import com.example.data.model.DropType
import com.example.data.model.FindCategory
import com.example.data.model.FindCondition
import com.example.data.model.FindRarity
import com.example.data.model.FindStatus
import com.example.data.model.MapSticker
import com.example.data.model.PickupFrequency
import com.example.data.model.PickupZone
import com.example.data.model.PickupZoneType
import com.example.data.model.PileScanResult
import com.example.data.model.PinDraft
import com.example.data.model.PinDrop
import com.example.data.model.PinStatus
import com.example.data.model.ScanSummary
import com.example.data.model.StashFind
import com.example.data.repository.GarbieRepository
import com.example.service.ProximityRadarService
import com.example.util.AlertRadiusOption
import com.example.util.GeoCoords
import com.example.util.AlertSoundOption
import com.example.util.ProximityAlertSettings
import com.example.util.ProximityAlertTracker
import com.example.util.ProximityHit
import com.example.util.ProximityPrefs
import com.example.util.fetchCurrentLocation
import com.example.util.hasLocationPermission
import com.example.util.observeLocationUpdates
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "GarbieViewModel"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data class Analyzing(val bitmap: Bitmap) : ScanUiState
    data class Success(val bitmap: Bitmap, val result: PileScanResult) : ScanUiState
    data class Error(val bitmap: Bitmap?, val message: String) : ScanUiState
}

class GarbieViewModel(
    val userId: String,
    val posterLabel: String,
    private val repository: GarbieRepository,
    private val scannerService: TreasureScannerService = TreasureScannerService()
) : ViewModel() {

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    private val _selectedTreasureId = MutableStateFlow<String?>(null)
    val selectedTreasureId: StateFlow<String?> = _selectedTreasureId.asStateFlow()

    private val _savedTreasureIds = MutableStateFlow<Set<String>>(emptySet())
    val savedTreasureIds: StateFlow<Set<String>> = _savedTreasureIds.asStateFlow()

    private val _savingTreasureIds = MutableStateFlow<Set<String>>(emptySet())
    val savingTreasureIds: StateFlow<Set<String>> = _savingTreasureIds.asStateFlow()

    private val _statusFilter = MutableStateFlow<FindStatus?>(null)
    val statusFilter: StateFlow<FindStatus?> = _statusFilter.asStateFlow()

    private val _stashSearchQuery = MutableStateFlow("")
    val stashSearchQuery: StateFlow<String> = _stashSearchQuery.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>()
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private val _currentLocation = MutableStateFlow<GeoCoords?>(null)
    val currentLocation: StateFlow<GeoCoords?> = _currentLocation.asStateFlow()

    private val _isLocating = MutableStateFlow(false)
    val isLocating: StateFlow<Boolean> = _isLocating.asStateFlow()

    private val _locationError = MutableStateFlow<String?>(null)
    val locationError: StateFlow<String?> = _locationError.asStateFlow()

    private val _pendingPinDraft = MutableStateFlow<PinDraft?>(null)
    val pendingPinDraft: StateFlow<PinDraft?> = _pendingPinDraft.asStateFlow()

    private val _alertSettings = MutableStateFlow(ProximityAlertSettings())
    val alertSettings: StateFlow<ProximityAlertSettings> = _alertSettings.asStateFlow()

    private val _nearestAlertHit = MutableStateFlow<ProximityHit?>(null)
    val nearestAlertHit: StateFlow<ProximityHit?> = _nearestAlertHit.asStateFlow()

    private val inAppTracker = ProximityAlertTracker()
    private var liveLocationJob: Job? = null
    private var alertSettingsLoaded = false

    val isAlertServiceRunning: StateFlow<Boolean> = ProximityRadarService.isRunning

    val findsState: StateFlow<DataUiState<List<StashFind>>> = repository.observeFinds(userId)
        .map<List<StashFind>, DataUiState<List<StashFind>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DataUiState.Error(rootError.message ?: "Failed to load your saved stash."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val scansState: StateFlow<DataUiState<List<ScanSummary>>> = repository.observeScans(userId)
        .map<List<ScanSummary>, DataUiState<List<ScanSummary>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DataUiState.Error(rootError.message ?: "Failed to load scan history."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val privateDropsState: StateFlow<DataUiState<List<PinDrop>>> = repository.observePrivateDrops(userId)
        .map<List<PinDrop>, DataUiState<List<PinDrop>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DataUiState.Error(rootError.message ?: "Failed to load your saved pins."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val publicPickupsState: StateFlow<DataUiState<List<PinDrop>>> = repository.observePublicPickups()
        .map<List<PinDrop>, DataUiState<List<PinDrop>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DataUiState.Error(rootError.message ?: "Failed to load community pickups."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val pickupZonesState: StateFlow<DataUiState<List<PickupZone>>> = repository.observePickupZones(userId)
        .map<List<PickupZone>, DataUiState<List<PickupZone>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DataUiState.Error(rootError.message ?: "Failed to load pickup zones."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    fun analyzePhoto(bitmap: Bitmap) {
        viewModelScope.launch {
            _scanState.value = ScanUiState.Analyzing(bitmap)
            _selectedTreasureId.value = null
            _savedTreasureIds.value = emptySet()
            try {
                val result = scannerService.scanPile(bitmap)
                _scanState.value = ScanUiState.Success(bitmap, result)
                _selectedTreasureId.value = result.treasures.firstOrNull()?.id

                // Log lightweight scan summary to Firestore (non-blocking UX if denied/offline)
                repository.saveScanSummary(result).onFailure { err ->
                    Log.w(TAG, "Could not log scan summary: ${err.message}")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Treasure scan timed out", e)
                _scanState.value = ScanUiState.Error(
                    bitmap = bitmap,
                    message = "Scan timed out. Check your connection and tap Retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Treasure scan failed", e)
                _scanState.value = ScanUiState.Error(
                    bitmap = bitmap,
                    message = e.localizedMessage ?: "Could not analyze this photo. Please try again."
                )
            }
        }
    }

    fun selectTreasure(treasureId: String?) {
        _selectedTreasureId.value = treasureId
    }

    fun clearScan() {
        _scanState.value = ScanUiState.Idle
        _selectedTreasureId.value = null
        _savedTreasureIds.value = emptySet()
    }

    fun saveTreasureToStash(treasure: DetectedTreasure, initialStatus: FindStatus = FindStatus.SPOTTED) {
        if (treasure.id in _savedTreasureIds.value || treasure.id in _savingTreasureIds.value) return
        viewModelScope.launch {
            _savingTreasureIds.value = _savingTreasureIds.value + treasure.id
            val result = repository.saveDetectedTreasure(treasure, initialStatus)
            _savingTreasureIds.value = _savingTreasureIds.value - treasure.id
            result.onSuccess {
                _savedTreasureIds.value = _savedTreasureIds.value + treasure.id
                _snackbarMessages.emit("Saved \"${treasure.name}\" to Stash")
            }.onFailure { err ->
                _snackbarMessages.emit(err.localizedMessage ?: "Could not save item.")
            }
        }
    }

    fun saveAllTreasures(treasures: List<DetectedTreasure>) {
        val unsaved = treasures.filter { it.id !in _savedTreasureIds.value && it.id !in _savingTreasureIds.value }
        if (unsaved.isEmpty()) return
        viewModelScope.launch {
            var savedCount = 0
            unsaved.forEach { item ->
                _savingTreasureIds.value = _savingTreasureIds.value + item.id
                val res = repository.saveDetectedTreasure(item, FindStatus.SPOTTED)
                _savingTreasureIds.value = _savingTreasureIds.value - item.id
                if (res.isSuccess) {
                    savedCount++
                    _savedTreasureIds.value = _savedTreasureIds.value + item.id
                }
            }
            if (savedCount > 0) {
                _snackbarMessages.emit("Saved $savedCount treasure${if (savedCount == 1) "" else "s"} to Stash")
            } else {
                _snackbarMessages.emit("Could not save items. Please try again.")
            }
        }
    }

    fun setStatusFilter(status: FindStatus?) {
        _statusFilter.value = status
    }

    fun setStashSearchQuery(query: String) {
        _stashSearchQuery.value = query
    }

    fun addManualFind(
        name: String,
        category: FindCategory,
        minUsd: Long,
        maxUsd: Long,
        rarity: FindRarity,
        condition: FindCondition,
        status: FindStatus,
        notes: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            repository.addManualFind(
                name = name,
                category = category,
                estimatedMinUsd = minUsd,
                estimatedMaxUsd = maxUsd,
                rarity = rarity,
                condition = condition,
                status = status,
                notes = notes
            ).onSuccess {
                _snackbarMessages.emit("Added \"$name\" to Stash")
                onComplete()
            }.onFailure { err ->
                _snackbarMessages.emit(err.localizedMessage ?: "Failed to add item.")
            }
        }
    }

    fun updateFind(
        findId: String,
        name: String,
        category: FindCategory,
        minUsd: Long,
        maxUsd: Long,
        soldPriceUsd: Long?,
        condition: FindCondition,
        status: FindStatus,
        notes: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            repository.updateFind(
                findId = findId,
                name = name,
                category = category,
                estimatedMinUsd = minUsd,
                estimatedMaxUsd = maxUsd,
                soldPriceUsd = soldPriceUsd,
                condition = condition,
                status = status,
                notes = notes
            ).onSuccess {
                _snackbarMessages.emit("Updated \"$name\"")
                onComplete()
            }.onFailure { err ->
                _snackbarMessages.emit(err.localizedMessage ?: "Failed to update item.")
            }
        }
    }

    fun deleteFind(find: StashFind) {
        viewModelScope.launch {
            repository.deleteFind(find.id)
                .onSuccess {
                    _snackbarMessages.emit("Removed \"${find.name}\"")
                }
                .onFailure { err ->
                    _snackbarMessages.emit(err.localizedMessage ?: "Failed to remove item.")
                }
        }
    }

    fun deleteScanSummary(scanId: String) {
        viewModelScope.launch {
            repository.deleteScanSummary(scanId)
                .onSuccess {
                    _snackbarMessages.emit("Deleted scan log")
                }
                .onFailure { err ->
                    _snackbarMessages.emit(err.localizedMessage ?: "Failed to delete scan log.")
                }
        }
    }

    fun refreshLocation(context: Context) {
        if (_isLocating.value) return
        viewModelScope.launch {
            _isLocating.value = true
            _locationError.value = null
            fetchCurrentLocation(context)
                .onSuccess { coords ->
                    _currentLocation.value = coords
                    evaluateInAppProximity(coords)
                }
                .onFailure { err ->
                    _locationError.value = err.localizedMessage ?: "Unable to fetch GPS location."
                }
            _isLocating.value = false
        }
    }

    fun syncAlertSettings(context: Context) {
        val loaded = ProximityPrefs.load(context)
        if (!alertSettingsLoaded || loaded != _alertSettings.value) {
            alertSettingsLoaded = true
            _alertSettings.value = loaded
        }
        if (loaded.enabled && hasLocationPermission(context)) {
            startLiveLocationTracking(context)
            if (!ProximityRadarService.isRunning.value) {
                ProximityRadarService.start(context)
            }
        }
        _currentLocation.value?.let { evaluateInAppProximity(it) }
    }

    fun setAlertsEnabled(context: Context, enabled: Boolean) {
        val updated = _alertSettings.value.copy(enabled = enabled)
        _alertSettings.value = updated
        ProximityPrefs.save(context, updated)
        if (enabled) {
            if (hasLocationPermission(context)) {
                startLiveLocationTracking(context)
                ProximityRadarService.start(context)
                viewModelScope.launch {
                    _snackbarMessages.emit("Live spot alerts ON (${updated.radiusOption.label} radius)")
                }
            }
        } else {
            stopLiveLocationTracking()
            ProximityRadarService.stop(context)
            _nearestAlertHit.value = null
            inAppTracker.reset()
            viewModelScope.launch {
                _snackbarMessages.emit("Live spot alerts paused")
            }
        }
    }

    fun setAlertRadius(context: Context, radius: AlertRadiusOption) {
        val updated = _alertSettings.value.copy(radiusOption = radius)
        _alertSettings.value = updated
        ProximityPrefs.save(context, updated)
        ProximityRadarService.notifySettingsChanged(context)
        _currentLocation.value?.let { evaluateInAppProximity(it) }
    }

    fun setAlertModes(context: Context, privateDrops: Boolean, publicPickups: Boolean) {
        val updated = _alertSettings.value.copy(
            alertPrivateDrops = privateDrops,
            alertPublicPickups = publicPickups
        )
        _alertSettings.value = updated
        ProximityPrefs.save(context, updated)
        ProximityRadarService.notifySettingsChanged(context)
        _currentLocation.value?.let { evaluateInAppProximity(it) }
    }

    fun toggleAlertSticker(context: Context, sticker: MapSticker?) {
        val current = _alertSettings.value.selectedStickers
        val next = if (sticker == null) {
            emptySet()
        } else if (sticker in current) {
            current - sticker
        } else {
            current + sticker
        }
        val updated = _alertSettings.value.copy(selectedStickers = next)
        _alertSettings.value = updated
        ProximityPrefs.save(context, updated)
        ProximityRadarService.notifySettingsChanged(context)
        _currentLocation.value?.let { evaluateInAppProximity(it) }
    }

    fun setAlertSound(context: Context, sound: AlertSoundOption) {
        val updated = _alertSettings.value.copy(alertSound = sound)
        _alertSettings.value = updated
        ProximityPrefs.save(context, updated)
        ProximityRadarService.notifySettingsChanged(context)
        // Preview the pick (also the mute vibrate) like the web picker.
        com.example.util.ProximityAlertNotifier.playAlertSound(context, sound)
    }

    fun resetAlertCooldowns(context: Context) {
        inAppTracker.reset()
        ProximityRadarService.resetCooldowns(context)
        _currentLocation.value?.let { evaluateInAppProximity(it) }
        viewModelScope.launch {
            _snackbarMessages.emit("Alert cooldowns cleared — checking nearby spots")
        }
    }

    fun startLiveLocationTracking(context: Context) {
        if (liveLocationJob?.isActive == true || !hasLocationPermission(context)) return
        val appCtx = context.applicationContext
        liveLocationJob = viewModelScope.launch {
            observeLocationUpdates(appCtx)
                .catch { err -> Log.w(TAG, "Live location stream ended: ${err.message}") }
                .collect { coords ->
                    _currentLocation.value = coords
                    evaluateInAppProximity(coords)
                }
        }
    }

    fun stopLiveLocationTracking() {
        liveLocationJob?.cancel()
        liveLocationJob = null
    }

    fun evaluateInAppProximity(coords: GeoCoords? = _currentLocation.value) {
        val loc = coords ?: return
        val priv = (privateDropsState.value as? DataUiState.Success)?.data.orEmpty()
        val pub = (publicPickupsState.value as? DataUiState.Success)?.data.orEmpty()
        val all = priv + pub
        val settings = _alertSettings.value
        _nearestAlertHit.value = inAppTracker.findNearestEligible(
            userLat = loc.latitude,
            userLng = loc.longitude,
            pins = all,
            settings = settings
        )
    }

    override fun onCleared() {
        stopLiveLocationTracking()
        super.onCleared()
    }

    fun requestPinDraft(draft: PinDraft) {
        _pendingPinDraft.value = draft
    }

    fun clearPinDraft() {
        _pendingPinDraft.value = null
    }

    fun dropPin(
        title: String,
        category: FindCategory,
        sticker: MapSticker = MapSticker.GEM,
        dropType: DropType,
        latitude: Double,
        longitude: Double,
        locationHint: String,
        notes: String,
        estimatedMinUsd: Long,
        estimatedMaxUsd: Long,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            repository.createPinDrop(
                title = title,
                category = category,
                sticker = sticker,
                dropType = dropType,
                latitude = latitude,
                longitude = longitude,
                locationHint = locationHint,
                notes = notes,
                estimatedMinUsd = estimatedMinUsd,
                estimatedMaxUsd = estimatedMaxUsd,
                posterLabel = posterLabel
            ).onSuccess {
                val msg = if (dropType == DropType.FREE_PICKUP) {
                    "Listed \"$title\" for free pickup!"
                } else {
                    "Dropped private pin for \"$title\""
                }
                _snackbarMessages.emit(msg)
                onComplete()
            }.onFailure { err ->
                _snackbarMessages.emit(err.localizedMessage ?: "Could not drop pin.")
            }
        }
    }

    fun claimPickup(pin: PinDrop) {
        viewModelScope.launch {
            repository.claimPickup(pin.id)
                .onSuccess { _snackbarMessages.emit("Claimed \"${pin.title}\" — go grab it!") }
                .onFailure { err -> _snackbarMessages.emit(err.localizedMessage ?: "Could not claim pickup.") }
        }
    }

    fun unclaimPickup(pin: PinDrop) {
        viewModelScope.launch {
            repository.unclaimPickup(pin.id)
                .onSuccess { _snackbarMessages.emit("Released claim on \"${pin.title}\"") }
                .onFailure { err -> _snackbarMessages.emit(err.localizedMessage ?: "Could not release claim.") }
        }
    }

    fun markPinPickedUp(pin: PinDrop) {
        viewModelScope.launch {
            repository.updatePinStatus(pin, PinStatus.PICKED_UP)
                .onSuccess { _snackbarMessages.emit("Marked \"${pin.title}\" picked up!") }
                .onFailure { err -> _snackbarMessages.emit(err.localizedMessage ?: "Could not update pin status.") }
        }
    }

    fun reopenPin(pin: PinDrop) {
        viewModelScope.launch {
            repository.updatePinStatus(pin, PinStatus.AVAILABLE)
                .onSuccess { _snackbarMessages.emit("Reopened \"${pin.title}\"") }
                .onFailure { err -> _snackbarMessages.emit(err.localizedMessage ?: "Could not update pin status.") }
        }
    }

    fun deletePin(pin: PinDrop) {
        viewModelScope.launch {
            repository.deletePin(pin)
                .onSuccess { _snackbarMessages.emit("Removed pin \"${pin.title}\"") }
                .onFailure { err -> _snackbarMessages.emit(err.localizedMessage ?: "Could not delete pin.") }
        }
    }

    fun savePickupZone(
        existingId: String?,
        name: String,
        zoneType: PickupZoneType,
        frequency: PickupFrequency,
        dayOfWeek: Int,
        timeWindow: String,
        notes: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Long,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            repository.savePickupZone(
                existingId = existingId,
                name = name,
                zoneType = zoneType,
                frequency = frequency,
                dayOfWeek = dayOfWeek,
                timeWindow = timeWindow,
                notes = notes,
                latitude = latitude,
                longitude = longitude,
                radiusMeters = radiusMeters
            ).onSuccess {
                _snackbarMessages.emit(
                    if (existingId.isNullOrBlank()) "Added pickup zone \"$name\"" else "Updated zone \"$name\""
                )
                onComplete()
            }.onFailure { err ->
                _snackbarMessages.emit(err.localizedMessage ?: "Could not save pickup zone.")
            }
        }
    }

    fun deletePickupZone(zone: PickupZone) {
        viewModelScope.launch {
            repository.deletePickupZone(zone.id)
                .onSuccess { _snackbarMessages.emit("Removed zone \"${zone.name}\"") }
                .onFailure { err -> _snackbarMessages.emit(err.localizedMessage ?: "Could not delete zone.") }
        }
    }
}
