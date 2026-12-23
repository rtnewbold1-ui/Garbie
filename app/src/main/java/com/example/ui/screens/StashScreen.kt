package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DropType
import com.example.data.model.FindCategory
import com.example.data.model.FindCondition
import com.example.data.model.FindRarity
import com.example.data.model.FindStatus
import com.example.data.model.PinDraft
import com.example.data.model.ScanSummary
import com.example.data.model.StashFind
import com.example.ui.components.RarityBadge
import com.example.ui.components.SellPlatformSheet
import com.example.ui.components.StatusPill
import com.example.ui.components.VerdictBadge
import com.example.ui.components.categoryIcon
import com.example.ui.theme.DumpsterGreen
import com.example.ui.theme.DumpsterGreenDeep
import com.example.ui.theme.GarbiePink
import com.example.ui.theme.GarbiePinkBright
import com.example.ui.theme.GarbiePinkDeep
import com.example.ui.theme.RecycleLimeBright
import com.example.ui.theme.SparkleGold
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.GarbieViewModel
import com.example.util.formatUsdRange
import com.example.util.toListingDraft
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StashScreen(
    viewModel: GarbieViewModel,
    userDisplayName: String,
    userEmail: String,
    userPhotoUrl: String?,
    onGoToScan: () -> Unit,
    onPinFind: (PinDraft) -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val findsState by viewModel.findsState.collectAsStateWithLifecycle()
    val scansState by viewModel.scansState.collectAsStateWithLifecycle()
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.stashSearchQuery.collectAsStateWithLifecycle()

    var editingFind by remember { mutableStateOf<StashFind?>(null) }
    var sellingFind by remember { mutableStateOf<StashFind?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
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
                            text = stringResource(R.string.stash_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.stash_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showHistorySheet = true },
                            modifier = Modifier.testTag("scan_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = stringResource(R.string.action_history),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = { showAccountDialog = true },
                            modifier = Modifier.testTag("account_button")
                        ) {
                            if (!userPhotoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = userPhotoUrl,
                                    contentDescription = stringResource(R.string.action_account),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, GarbiePink, CircleShape)
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_garbie_portrait),
                                    contentDescription = stringResource(R.string.action_account),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, GarbiePink, CircleShape)
                                )
                            }
                        }
                    }
                }
            }

            when (val state = findsState) {
                is DataUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = GarbiePink)
                        }
                    }
                }

                is DataUiState.Error -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                is DataUiState.Success -> {
                    val allFinds = state.data
                    val totalEstMid = allFinds.filter { it.statusEnum != FindStatus.SOLD }
                        .sumOf { it.midpointEstimate }
                    val soldTotal = allFinds.filter { it.statusEnum == FindStatus.SOLD }
                        .sumOf { it.soldPriceUsd ?: it.midpointEstimate }

                    item {
                        StashMetricsBanner(
                            totalItems = allFinds.size,
                            activeEstUsd = totalEstMid,
                            earnedSoldUsd = soldTotal
                        )
                    }

                    if (allFinds.isNotEmpty()) {
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.setStashSearchQuery(it) },
                                placeholder = { Text(stringResource(R.string.stash_search_hint)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = GarbiePink
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.setStashSearchQuery("") }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear search"
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("stash_search_input")
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = statusFilter == null,
                                    onClick = { viewModel.setStatusFilter(null) },
                                    label = { Text(stringResource(R.string.stash_filter_all)) },
                                    modifier = Modifier.testTag("filter_chip_all")
                                )
                                FindStatus.entries.forEach { st ->
                                    FilterChip(
                                        selected = statusFilter == st,
                                        onClick = {
                                            viewModel.setStatusFilter(if (statusFilter == st) null else st)
                                        },
                                        label = { Text(st.label) },
                                        modifier = Modifier.testTag("filter_chip_${st.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    val filtered = allFinds.filter { item ->
                        val matchesStatus = statusFilter == null || item.statusEnum == statusFilter
                        val q = searchQuery.trim()
                        val matchesQuery = q.isEmpty() ||
                            item.name.contains(q, ignoreCase = true) ||
                            item.categoryEnum.label.contains(q, ignoreCase = true) ||
                            item.notes.contains(q, ignoreCase = true)
                        matchesStatus && matchesQuery
                    }

                    if (allFinds.isEmpty()) {
                        item {
                            EmptyStashCard(onGoToScan = onGoToScan)
                        }
                    } else if (filtered.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No finds match that filter yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(24.dp)
                                )
                            }
                        }
                    } else {
                        items(
                            items = filtered,
                            key = { it.id }
                        ) { find ->
                            StashFindCard(
                                find = find,
                                onClick = { editingFind = find },
                                onSellClick = { sellingFind = find }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddSheet = true },
            containerColor = GarbiePink,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .border(2.dp, SparkleGold, CircleShape)
                .testTag("add_manual_find_fab")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.action_add_manual)
            )
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            FindEditorSheet(
                title = "Add Manual Find",
                existing = null,
                onDismiss = { showAddSheet = false },
                onSaveNew = { name, cat, minUsd, maxUsd, rarity, cond, status, notes ->
                    viewModel.addManualFind(
                        name = name,
                        category = cat,
                        minUsd = minUsd,
                        maxUsd = maxUsd,
                        rarity = rarity,
                        condition = cond,
                        status = status,
                        notes = notes,
                        onComplete = { showAddSheet = false }
                    )
                },
                onUpdateExisting = { _, _, _, _, _, _, _, _, _ -> },
                onPin = null,
                onSell = null,
                onDelete = null
            )
        }
    }

    val targetEdit = editingFind
    if (targetEdit != null) {
        ModalBottomSheet(
            onDismissRequest = { editingFind = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            FindEditorSheet(
                title = "Edit Find",
                existing = targetEdit,
                onDismiss = { editingFind = null },
                onSaveNew = { _, _, _, _, _, _, _, _ -> },
                onUpdateExisting = { id, name, cat, minUsd, maxUsd, soldUsd, cond, status, notes ->
                    viewModel.updateFind(
                        findId = id,
                        name = name,
                        category = cat,
                        minUsd = minUsd,
                        maxUsd = maxUsd,
                        soldPriceUsd = soldUsd,
                        condition = cond,
                        status = status,
                        notes = notes,
                        onComplete = { editingFind = null }
                    )
                },
                onPin = {
                    val item = targetEdit
                    editingFind = null
                    onPinFind(
                        PinDraft(
                            title = item.name,
                            category = item.categoryEnum,
                            estimatedMinUsd = item.estimatedMinUsd,
                            estimatedMaxUsd = item.estimatedMaxUsd,
                            notes = item.notes,
                            suggestedType = DropType.FREE_PICKUP
                        )
                    )
                },
                onSell = {
                    val item = targetEdit
                    editingFind = null
                    sellingFind = item
                },
                onDelete = {
                    viewModel.deleteFind(targetEdit)
                    editingFind = null
                }
            )
        }
    }

    val targetSell = sellingFind
    if (targetSell != null) {
        ModalBottomSheet(
            onDismissRequest = { sellingFind = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            SellPlatformSheet(
                draft = targetSell.toListingDraft(),
                onMarkListed = if (targetSell.statusEnum != FindStatus.LISTED && targetSell.statusEnum != FindStatus.SOLD) {
                    {
                        viewModel.updateFind(
                            findId = targetSell.id,
                            name = targetSell.name,
                            category = targetSell.categoryEnum,
                            minUsd = targetSell.estimatedMinUsd,
                            maxUsd = targetSell.estimatedMaxUsd,
                            soldPriceUsd = targetSell.soldPriceUsd,
                            condition = targetSell.conditionEnum,
                            status = FindStatus.LISTED,
                            notes = targetSell.notes,
                            onComplete = {}
                        )
                    }
                } else null,
                onDismiss = { sellingFind = null }
            )
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            ScanHistorySheet(
                scansState = scansState,
                onDeleteScan = { viewModel.deleteScanSummary(it) }
            )
        }
    }

    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text("Hunter Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_garbie_portrait),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(2.dp, GarbiePink, CircleShape)
                        )
                        Column {
                            Text(
                                text = userDisplayName.ifBlank { "Garbie Hunter" },
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (userEmail.isNotBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Text(
                        text = "Your saved finds and scan logs sync privately to your Google account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAccountDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_sign_out))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun StashMetricsBanner(
    totalItems: Int,
    activeEstUsd: Long,
    earnedSoldUsd: Long
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = GarbiePink,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(2.5.dp, Color.White, RoundedCornerShape(26.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(GarbiePinkBright, GarbiePink, GarbiePinkDeep)
                    )
                )
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricColumn(label = "EST. STASH", value = "$$activeEstUsd", accent = SparkleGold)
                MetricColumn(label = "SOLD", value = "$$earnedSoldUsd", accent = RecycleLimeBright)
                MetricColumn(label = "FINDS", value = "$totalItems", accent = Color.White)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Image(
                painter = painterResource(id = R.drawable.img_garbie_dumpster),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .shadow(4.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .border(2.dp, Color.White, RoundedCornerShape(16.dp))
            )
        }
    }
}

@Composable
private fun MetricColumn(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = accent,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EmptyStashCard(onGoToScan: () -> Unit) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_garbie_dumpster),
                contentDescription = stringResource(R.string.cd_empty_stash),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(180.dp)
                    .shadow(8.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .border(3.dp, GarbiePink, RoundedCornerShape(24.dp))
            )
            Text(
                text = stringResource(R.string.stash_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.stash_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onGoToScan,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DumpsterGreenDeep),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_stash_scan_button")
            ) {
                Text("Scan a Curb Pile", color = Color.White)
            }
        }
    }
}

@Composable
private fun StashFindCard(
    find: StashFind,
    onClick: () -> Unit,
    onSellClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("stash_find_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(find.categoryEnum),
                    contentDescription = find.categoryEnum.label,
                    tint = GarbiePink,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = find.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${find.categoryEnum.label} • ${find.conditionEnum.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(status = find.statusEnum)
                    RarityBadge(rarity = find.rarityEnum)
                }
                if (find.notes.isNotBlank()) {
                    Text(
                        text = find.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                val priceLabel = if (find.statusEnum == FindStatus.SOLD && find.soldPriceUsd != null) {
                    "$${find.soldPriceUsd}"
                } else {
                    formatUsdRange(find.estimatedMinUsd, find.estimatedMaxUsd)
                }
                Text(
                    text = priceLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DumpsterGreen
                )
                if (find.statusEnum == FindStatus.SOLD && find.soldPriceUsd != null) {
                    Text(
                        text = "SOLD",
                        style = MaterialTheme.typography.labelSmall,
                        color = GarbiePink
                    )
                } else {
                    IconButton(
                        onClick = onSellClick,
                        modifier = Modifier.testTag("sell_find_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = "Sell ${find.name}",
                            tint = GarbiePink
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FindEditorSheet(
    title: String,
    existing: StashFind?,
    onDismiss: () -> Unit,
    onSaveNew: (String, FindCategory, Long, Long, FindRarity, FindCondition, FindStatus, String) -> Unit,
    onUpdateExisting: (String, String, FindCategory, Long, Long, Long?, FindCondition, FindStatus, String) -> Unit,
    onPin: (() -> Unit)?,
    onSell: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember(existing) { mutableStateOf(existing?.categoryEnum ?: FindCategory.OTHER) }
    var minStr by remember(existing) { mutableStateOf(existing?.estimatedMinUsd?.toString() ?: "20") }
    var maxStr by remember(existing) { mutableStateOf(existing?.estimatedMaxUsd?.toString() ?: "60") }
    var soldStr by remember(existing) { mutableStateOf(existing?.soldPriceUsd?.toString().orEmpty()) }
    var rarity by remember(existing) { mutableStateOf(existing?.rarityEnum ?: FindRarity.UNCOMMON) }
    var condition by remember(existing) { mutableStateOf(existing?.conditionEnum ?: FindCondition.GOOD) }
    var status by remember(existing) { mutableStateOf(existing?.statusEnum ?: FindStatus.SPOTTED) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, style = MaterialTheme.typography.headlineSmall, color = GarbiePink)
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_find_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete find",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        if (existing != null && (existing.brandClue.isNotBlank() || existing.flipTip.isNotBlank())) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (existing.brandClue.isNotBlank()) {
                        Text(
                            text = "Clue: ${existing.brandClue}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (existing.flipTip.isNotBlank()) {
                        Text(
                            text = "Tip: ${existing.flipTip}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (onPin != null || onSell != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onPin != null) {
                    OutlinedButton(
                        onClick = onPin,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.5.dp, DumpsterGreen),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DumpsterGreenDeep),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("drop_pin_from_find_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddLocationAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Drop Pin")
                    }
                }
                if (onSell != null) {
                    Button(
                        onClick = onSell,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GarbiePink),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sell_from_find_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sell / List")
                    }
                }
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it; validationError = null },
            label = { Text("Item name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = minStr,
                onValueChange = { minStr = it.filter(Char::isDigit) },
                label = { Text("Min $") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = maxStr,
                onValueChange = { maxStr = it.filter(Char::isDigit) },
                label = { Text("Max $") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Text("Status", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FindStatus.entries.forEach { st ->
                FilterChip(
                    selected = status == st,
                    onClick = { status = st },
                    label = { Text(st.label) }
                )
            }
        }

        if (status == FindStatus.SOLD) {
            OutlinedTextField(
                value = soldStr,
                onValueChange = { soldStr = it.filter(Char::isDigit) },
                label = { Text("Sold price ($)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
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

        Text("Condition", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FindCondition.entries.forEach { cond ->
                FilterChip(
                    selected = condition == cond,
                    onClick = { condition = cond },
                    label = { Text(cond.label) }
                )
            }
        }

        if (existing == null) {
            Text("Rarity", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FindRarity.entries.forEach { r ->
                    FilterChip(
                        selected = rarity == r,
                        onClick = { rarity = r },
                        label = { Text(r.label) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it.take(600) },
            label = { Text("Field notes (street, buyer, repairs)") },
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
                .padding(bottom = 20.dp),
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
                    if (trimmed.isEmpty()) {
                        validationError = "Please enter an item name."
                        return@Button
                    }
                    val minVal = minStr.toLongOrNull() ?: 0L
                    val maxVal = maxOf(minVal, maxStr.toLongOrNull() ?: minVal)
                    val soldVal = soldStr.toLongOrNull()
                    if (existing == null) {
                        onSaveNew(trimmed, category, minVal, maxVal, rarity, condition, status, notes)
                    } else {
                        onUpdateExisting(existing.id, trimmed, category, minVal, maxVal, soldVal, condition, status, notes)
                    }
                },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("save_editor_button")
            ) {
                Text("Save")
            }
        }
    }
}

@Composable
private fun ScanHistorySheet(
    scansState: DataUiState<List<ScanSummary>>,
    onDeleteScan: (String) -> Unit
) {
    val formatter = remember { SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Recent Scans",
            style = MaterialTheme.typography.headlineSmall,
            color = GarbiePink
        )
        when (scansState) {
            is DataUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator(color = GarbiePink) }
            }

            is DataUiState.Error -> {
                Text(
                    text = scansState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            is DataUiState.Success -> {
                if (scansState.data.isEmpty()) {
                    Text(
                        text = "Completed photo scans will appear here automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(scansState.data, key = { it.id }) { scan ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            VerdictBadge(verdict = scan.verdictEnum)
                                            Text(
                                                text = formatUsdRange(scan.totalMinUsd, scan.totalMaxUsd),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = DumpsterGreen
                                            )
                                        }
                                        Text(
                                            text = scan.pileHeadline,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        val stamp = scan.createdAt?.toDate()?.let { formatter.format(it) }.orEmpty()
                                        Text(
                                            text = "${scan.treasureCount} gems${if (stamp.isNotBlank()) " • $stamp" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteScan(scan.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete scan summary",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
