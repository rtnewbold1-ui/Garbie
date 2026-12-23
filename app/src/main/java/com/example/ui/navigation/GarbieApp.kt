package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.PinDraft
import com.example.data.repository.GarbieRepository
import com.example.service.ProximityRadarService
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.DropsScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.StashScreen
import com.example.ui.viewmodel.GarbieViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class GarbieTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    SCAN("scan", R.string.nav_scan, Icons.Rounded.PhotoCamera, Icons.Outlined.PhotoCamera, "nav_scan"),
    STASH("stash", R.string.nav_stash, Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, "nav_stash"),
    DROPS("drops", R.string.nav_drops, Icons.Rounded.LocationOn, Icons.Outlined.LocationOn, "nav_drops"),
    GUIDE("guide", R.string.nav_guide, Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_guide")
}

@Composable
fun GarbieApp(
    openDropsTick: Int = 0,
    focusPinKey: String? = null,
    onConsumeFocusPin: () -> Unit = {}
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedGarbieShell(
                userId = uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty(),
                userPhotoUrl = user.photoUrl?.toString(),
                openDropsTick = openDropsTick,
                focusPinKey = focusPinKey,
                onConsumeFocusPin = onConsumeFocusPin
            )
        }
    }
}

@Composable
private fun AuthenticatedGarbieShell(
    userId: String,
    userDisplayName: String,
    userEmail: String,
    userPhotoUrl: String?,
    openDropsTick: Int = 0,
    focusPinKey: String? = null,
    onConsumeFocusPin: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val posterLabel = remember(userDisplayName) {
        userDisplayName.trim()
            .substringBefore(" ")
            .substringBefore("@")
            .ifBlank { "Garbie Hunter" }
            .take(60)
    }
    val repository = remember(context) { GarbieRepository(context.applicationContext) }
    val viewModel: GarbieViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                GarbieViewModel(
                    userId = userId,
                    posterLabel = posterLabel,
                    repository = repository
                )
            }
        }
    )

    var currentTab by remember { mutableStateOf(GarbieTab.SCAN) }

    LaunchedEffect(openDropsTick) {
        if (openDropsTick > 0) {
            currentTab = GarbieTab.DROPS
        }
    }

    BackHandler(enabled = currentTab != GarbieTab.SCAN) {
        currentTab = GarbieTab.SCAN
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp
                    ) {
                        GarbieTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        GarbieTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        GarbieTab.SCAN -> ScanScreen(
                            viewModel = viewModel,
                            onPinTreasure = { draft: PinDraft ->
                                viewModel.requestPinDraft(draft)
                                currentTab = GarbieTab.DROPS
                            }
                        )
                        GarbieTab.STASH -> StashScreen(
                            viewModel = viewModel,
                            userDisplayName = userDisplayName,
                            userEmail = userEmail,
                            userPhotoUrl = userPhotoUrl,
                            onGoToScan = { currentTab = GarbieTab.SCAN },
                            onPinFind = { draft: PinDraft ->
                                viewModel.requestPinDraft(draft)
                                currentTab = GarbieTab.DROPS
                            },
                            onSignOut = {
                                ProximityRadarService.stop(context)
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            }
                        )
                        GarbieTab.DROPS -> DropsScreen(
                            viewModel = viewModel,
                            focusPinKey = focusPinKey,
                            onConsumeFocusPin = onConsumeFocusPin
                        )
                        GarbieTab.GUIDE -> GuideScreen()
                    }
                }
            }
        }
    }
}
