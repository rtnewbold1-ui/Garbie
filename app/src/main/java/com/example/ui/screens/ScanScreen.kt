package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DetectedTreasure
import com.example.data.model.DropType
import com.example.data.model.PinDraft
import com.example.ui.components.CollectorBannerRibbon
import com.example.ui.components.GarbieWordmark
import com.example.ui.components.InteractiveTreasureOverlay
import com.example.ui.components.RarityBadge
import com.example.ui.components.SellPlatformSheet
import com.example.ui.components.VerdictBadge
import com.example.ui.components.categoryIcon
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.DumpsterGreen
import com.example.ui.theme.DumpsterGreenDeep
import com.example.ui.theme.GarbiePink
import com.example.ui.theme.GarbiePinkBright
import com.example.ui.theme.GarbiePinkDeep
import com.example.ui.theme.RecycleLimeBright
import com.example.ui.theme.SparkleGold
import com.example.ui.viewmodel.GarbieViewModel
import com.example.ui.viewmodel.ScanUiState
import com.example.util.ListingDraft
import com.example.util.createCameraCaptureUri
import com.example.util.decodeBitmapFromUri
import com.example.util.decodeSampleDrawable
import com.example.util.formatUsdRange
import com.example.util.toListingDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    viewModel: GarbieViewModel,
    onPinTreasure: (PinDraft) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val selectedTreasureId by viewModel.selectedTreasureId.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedTreasureIds.collectAsStateWithLifecycle()
    val savingIds by viewModel.savingTreasureIds.collectAsStateWithLifecycle()

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var sellingDraft by remember { mutableStateOf<ListingDraft?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) { decodeBitmapFromUri(context, uri) }
                if (bitmap != null) {
                    viewModel.analyzePhoto(bitmap)
                } else {
                    Toast.makeText(context, "Couldn't open that image.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = pendingCameraUri
        if (success && capturedUri != null) {
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) { decodeBitmapFromUri(context, capturedUri) }
                if (bitmap != null) {
                    viewModel.analyzePhoto(bitmap)
                } else {
                    Toast.makeText(context, "Couldn't read captured photo.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun launchCamera() {
        runCatching {
            val uri = createCameraCaptureUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }.onFailure {
            Toast.makeText(context, "Camera unavailable on this device. Try Choose Photo.", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchGallery() {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun scanSamplePile() {
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                decodeSampleDrawable(context, R.drawable.img_sample_curb)
            }
            if (bitmap != null) {
                viewModel.analyzePhoto(bitmap)
            }
        }
    }

    LaunchedEffect(selectedTreasureId, scanState) {
        val current = scanState
        if (current is ScanUiState.Success && selectedTreasureId != null) {
            val idx = current.result.treasures.indexOfFirst { it.id == selectedTreasureId }
            if (idx >= 0) {
                listState.animateScrollToItem(
                    index = (idx + 3)
                        .coerceAtMost(listState.layoutInfo.totalItemsCount - 1)
                        .coerceAtLeast(0)
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Iconic Garbie collector-box header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        GarbieWordmark(fontSize = 30.sp, lightBackground = true)
                        Text(
                            text = stringResource(R.string.scan_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (scanState !is ScanUiState.Idle) {
                        FilledTonalButton(
                            onClick = { viewModel.clearScan() },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("new_scan_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.action_new_scan))
                        }
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_garbie_portrait),
                            contentDescription = "Garbie mascot portrait",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .shadow(6.dp, CircleShape)
                                .clip(CircleShape)
                                .border(2.5.dp, GarbiePink, CircleShape)
                        )
                    }
                }
            }

            when (val state = scanState) {
                is ScanUiState.Idle -> {
                    item {
                        IdleCaptureHero(
                            onTakePhoto = ::launchCamera,
                            onChoosePhoto = ::launchGallery,
                            onTrySample = ::scanSamplePile
                        )
                    }
                    item {
                        SampleCurbPreviewCard(onTrySample = ::scanSamplePile)
                    }
                    item {
                        QuickSpottingTipsStrip()
                    }
                }

                is ScanUiState.Analyzing -> {
                    item {
                        InteractiveTreasureOverlay(
                            bitmap = state.bitmap,
                            treasures = emptyList(),
                            selectedTreasureId = null,
                            isScanning = true,
                            onSelectTreasure = {}
                        )
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = GarbiePink,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(30.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.scan_analyzing_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.scan_analyzing_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                is ScanUiState.Error -> {
                    if (state.bitmap != null) {
                        item {
                            InteractiveTreasureOverlay(
                                bitmap = state.bitmap,
                                treasures = emptyList(),
                                selectedTreasureId = null,
                                isScanning = false,
                                onSelectTreasure = {}
                            )
                        }
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = "Scan couldn't finish",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (state.bitmap != null) {
                                        Button(
                                            onClick = { viewModel.analyzePhoto(state.bitmap) },
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.testTag("retry_scan_button")
                                        ) {
                                            Text(text = stringResource(R.string.action_retry))
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = ::launchGallery,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(text = stringResource(R.string.action_pick_photo))
                                    }
                                }
                            }
                        }
                    }
                }

                is ScanUiState.Success -> {
                    val result = state.result
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            InteractiveTreasureOverlay(
                                bitmap = state.bitmap,
                                treasures = result.treasures,
                                selectedTreasureId = selectedTreasureId,
                                isScanning = false,
                                onSelectTreasure = { id -> viewModel.selectTreasure(id) }
                            )

                            // Hot-pink & emerald collector verdict card
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = GarbiePink,
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(2.5.dp, Color.White, RoundedCornerShape(24.dp))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(GarbiePinkBright, GarbiePink, GarbiePinkDeep)
                                            )
                                        )
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        VerdictBadge(verdict = result.verdict)
                                        if (result.treasures.isNotEmpty()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = DumpsterGreenDeep
                                            ) {
                                                Text(
                                                    text = "EST. ${formatUsdRange(result.totalMinUsd, result.totalMaxUsd)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = SparkleGold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = result.pileHeadline,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White
                                    )
                                    if (result.summary.isNotBlank()) {
                                        Text(
                                            text = result.summary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.92f)
                                        )
                                    }
                                    if (result.safetyWarnings.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color(0x44000000),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.WarningAmber,
                                                    contentDescription = null,
                                                    tint = SparkleGold,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = result.safetyWarnings.joinToString(" • "),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${result.treasures.size} Treasure${if (result.treasures.size == 1) "" else "s"} Spotted",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            val allSaved = result.treasures.isNotEmpty() &&
                                result.treasures.all { it.id in savedIds }
                            if (result.treasures.isNotEmpty()) {
                                FilledTonalButton(
                                    onClick = { viewModel.saveAllTreasures(result.treasures) },
                                    enabled = !allSaved,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = DumpsterGreenDeep
                                    ),
                                    modifier = Modifier.testTag("save_all_button")
                                ) {
                                    Icon(
                                        imageVector = if (allSaved) Icons.Rounded.CheckCircle else Icons.Rounded.BookmarkAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = if (allSaved) stringResource(R.string.action_saved) else stringResource(R.string.action_save_all))
                                }
                            }
                        }
                    }

                    if (result.treasures.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.scan_empty_treasures),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = result.treasures,
                            key = { _, item -> item.id }
                        ) { index, item ->
                            DetectedTreasureCard(
                                index = index + 1,
                                treasure = item,
                                isSelected = item.id == selectedTreasureId,
                                isSaved = item.id in savedIds,
                                isSaving = item.id in savingIds,
                                onSelect = { viewModel.selectTreasure(item.id) },
                                onSave = { viewModel.saveTreasureToStash(item) },
                                onPin = {
                                    onPinTreasure(
                                        PinDraft(
                                            title = item.name,
                                            category = item.category,
                                            estimatedMinUsd = item.estimatedMinUsd,
                                            estimatedMaxUsd = item.estimatedMaxUsd,
                                            notes = item.whyValuable.take(400),
                                            suggestedType = DropType.RETURN_LATER
                                        )
                                    )
                                },
                                onSell = { sellingDraft = item.toListingDraft() }
                            )
                        }
                    }

                    if (result.skipItemsNote.isNotBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "SKIP:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GarbiePink,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = result.skipItemsNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }
    }

    val activeSellDraft = sellingDraft
    if (activeSellDraft != null) {
        ModalBottomSheet(
            onDismissRequest = { sellingDraft = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            SellPlatformSheet(
                draft = activeSellDraft,
                onDismiss = { sellingDraft = null }
            )
        }
    }
}

@Composable
private fun IdleCaptureHero(
    onTakePhoto: () -> Unit,
    onChoosePhoto: () -> Unit,
    onTrySample: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = GarbiePink,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(3.dp, Color.White, RoundedCornerShape(28.dp))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(GarbiePinkBright, GarbiePink, GarbiePinkDeep)
                    )
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    CollectorBannerRibbon(
                        text = "Instant Pile Appraisal",
                        tiltDegrees = -1.2f
                    )
                    Text(
                        text = "Snap a pile, spot the gold!",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(SparkleGold.copy(alpha = 0.25f))
                        .border(2.dp, SparkleGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = SparkleGold,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onTakePhoto,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RecycleLimeBright,
                        contentColor = DumpsterGreenDeep
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("take_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_take_photo),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                FilledTonalButton(
                    onClick = onChoosePhoto,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White.copy(alpha = 0.92f),
                        contentColor = GarbiePinkDeep
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("choose_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_pick_photo),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            OutlinedButton(
                onClick = onTrySample,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("try_sample_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = SparkleGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.action_try_sample))
            }
        }
    }
}

@Composable
private fun SampleCurbPreviewCard(onTrySample: () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTrySample)
            .testTag("sample_preview_card")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_sample_curb),
                    contentDescription = stringResource(R.string.cd_sample_curb),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = DumpsterGreenDeep.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .border(1.5.dp, RecycleLimeBright, RoundedCornerShape(999.dp))
                ) {
                    Text(
                        text = "DEMO PILE • TAP TO SCAN",
                        style = MaterialTheme.typography.labelSmall,
                        color = SparkleGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "No dumpster nearby right now?",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.scan_sample_caption),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = GarbiePink,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickSpottingTipsStrip() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MiniTipCard(
            icon = Icons.Rounded.Lightbulb,
            title = "Bright Light",
            text = "Step back so silhouettes show",
            accentBg = MaterialTheme.colorScheme.tertiaryContainer,
            accentTint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.weight(1f)
        )
        MiniTipCard(
            icon = Icons.Rounded.TipsAndUpdates,
            title = "Maker Clues",
            text = "Always peek under bases",
            accentBg = MaterialTheme.colorScheme.secondaryContainer,
            accentTint = DumpsterGreen,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MiniTipCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    text: String,
    accentBg: Color,
    accentTint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DetectedTreasureCard(
    index: Int,
    treasure: DetectedTreasure,
    isSelected: Boolean,
    isSaved: Boolean,
    isSaving: Boolean,
    onSelect: () -> Unit,
    onSave: () -> Unit,
    onPin: () -> Unit,
    onSell: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 2.5.dp else 1.5.dp,
            color = if (isSelected) GarbiePink else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("treasure_card_$index")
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) GarbiePink else DumpsterGreen)
                            .border(2.dp, if (isSelected) SparkleGold else Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$index",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Column {
                        Text(
                            text = treasure.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(treasure.category),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${treasure.category.label} • ${treasure.condition.label} • ${treasure.confidencePercent}% conf",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatUsdRange(treasure.estimatedMinUsd, treasure.estimatedMaxUsd),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DumpsterGreen
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    RarityBadge(rarity = treasure.rarity)
                }
            }

            if (treasure.whyValuable.isNotBlank()) {
                Text(
                    text = treasure.whyValuable,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            AnimatedVisibility(
                visible = isSelected,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (treasure.brandClue.isNotBlank()) {
                        InfoLineChip(label = "LOOK FOR", value = treasure.brandClue)
                    }
                    if (treasure.flipTip.isNotBlank()) {
                        InfoLineChip(label = "FLIP TIP", value = treasure.flipTip)
                    }
                    if (treasure.safetyNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CoralSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = CoralAlert,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = treasure.safetyNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoralAlert
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSell,
                    modifier = Modifier.testTag("sell_treasure_button_$index")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = stringResource(R.string.action_sell),
                        tint = GarbiePink
                    )
                }
                OutlinedButton(
                    onClick = onPin,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.5.dp, DumpsterGreen),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DumpsterGreenDeep),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("pin_treasure_button_$index")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddLocationAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_pin_it))
                }
                Button(
                    onClick = onSave,
                    enabled = !isSaved && !isSaving,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSaved) DumpsterGreen else GarbiePink
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("save_treasure_button_$index")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isSaved -> stringResource(R.string.action_saved)
                            isSaving -> "Saving..."
                            else -> stringResource(R.string.action_save_find)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoLineChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = GarbiePink
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
