package com.example.liquidmusic.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.liquidmusic.AppTriggerMode
import com.example.liquidmusic.EdgeMediaListenerService
import com.example.liquidmusic.withAppOverride
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextSecondary

private data class NavDestination(
    val tab: EdgeTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val Destinations = listOf(
    NavDestination(
        tab = EdgeTab.STUDIO,
        labelRes = R.string.nav_studio,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_studio",
    ),
    NavDestination(
        tab = EdgeTab.APPS,
        labelRes = R.string.nav_apps,
        selectedIcon = Icons.Rounded.GraphicEq,
        unselectedIcon = Icons.Outlined.GraphicEq,
        testTag = "nav_apps",
    ),
    NavDestination(
        tab = EdgeTab.CUSTOMIZE,
        labelRes = R.string.nav_customize,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_customize",
    ),
    NavDestination(
        tab = EdgeTab.PRESETS,
        labelRes = R.string.nav_presets,
        selectedIcon = Icons.Rounded.Palette,
        unselectedIcon = Icons.Outlined.Palette,
        testTag = "nav_presets",
    ),
)

@Composable
fun LiquidEdgeApp(
    viewModel: EdgeViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshPermissions()
    }

    val overlaySettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshPermissions()
    }

    // Re-check system overlay & notification permissions whenever user returns from Settings.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            val text = when (message) {
                is EdgeUiMessage.Applied -> context.getString(R.string.preset_applied_msg, message.name)
                is EdgeUiMessage.Saved -> context.getString(R.string.preset_saved_msg, message.name)
                is EdgeUiMessage.Deleted -> context.getString(R.string.preset_deleted_msg, message.name)
            }
            snackbarHostState.showSnackbar(text)
        }
    }

    // Handle Android back button on secondary tabs.
    BackHandler(enabled = uiState.selectedTab != EdgeTab.STUDIO) {
        viewModel.selectTab(EdgeTab.STUDIO)
    }

    val requestOverlayPermission = {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        )
        runCatching {
            overlaySettingsLauncher.launch(intent)
        }.onFailure {
            runCatching {
                overlaySettingsLauncher.launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
            }
        }
        Unit
    }

    val requestNotificationPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.refreshPermissions()
        }
    }

    val requestMediaListenerAccess = {
        runCatching {
            overlaySettingsLauncher.launch(EdgeMediaListenerService.createSettingsIntent())
        }
        Unit
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = SurfaceCard.copy(alpha = 0.96f),
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            Destinations.forEach { dest ->
                                val selected = uiState.selectedTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    modifier = Modifier.testTag(dest.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                            modifier = Modifier.size(22.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ObsidianBlack,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = SurfaceCard,
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            Destinations.forEach { dest ->
                                val selected = uiState.selectedTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    modifier = Modifier.testTag(dest.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ObsidianBlack,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                    ),
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    AnimatedContent(
                        targetState = uiState.selectedTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        modifier = Modifier.weight(1f),
                        label = "tabTransition",
                    ) { tab ->
                        when (tab) {
                            EdgeTab.STUDIO -> StudioScreen(
                                uiState = uiState,
                                onToggleOverlay = viewModel::onToggleSystemOverlay,
                                onToggleInAppPreview = viewModel::setInAppPreviewEnabled,
                                onSelectMode = viewModel::selectEffectMode,
                                onOpenPermissions = viewModel::openPermissionSheet,
                                onNavigateToApps = { viewModel.selectTab(EdgeTab.APPS) },
                                onNavigateToCustomize = { viewModel.selectTab(EdgeTab.CUSTOMIZE) },
                                onNavigateToPresets = { viewModel.selectTab(EdgeTab.PRESETS) },
                            )

                            EdgeTab.APPS -> AppsScreen(
                                uiState = uiState,
                                onSetTriggerMode = viewModel::setTriggerMode,
                                onToggleApp = viewModel::toggleAppEnabled,
                                onBatchToggleApps = viewModel::setAppsEnabledBatch,
                                onSetAppColor = viewModel::setAppCustomColor,
                                onRequestMediaAccess = requestMediaListenerAccess,
                            )

                            EdgeTab.CUSTOMIZE -> CustomizeScreen(
                                config = uiState.activeConfig,
                                onSelectMode = viewModel::selectEffectMode,
                                onSelectPalette = viewModel::selectPalette,
                                onSelectCustomStart = viewModel::selectCustomStartColor,
                                onSelectCustomEnd = viewModel::selectCustomEndColor,
                                onPreviewChange = viewModel::previewConfig,
                                onCommitChange = viewModel::commitCurrentConfig,
                                onReset = viewModel::resetToDefault,
                            )

                            EdgeTab.PRESETS -> PresetsScreen(
                                builtInPresets = uiState.builtInPresets,
                                savedPresets = uiState.savedPresets,
                                activePresetId = uiState.activeConfig.activePresetId,
                                onApplyPreset = viewModel::applyPreset,
                                onDeletePreset = viewModel::deletePreset,
                                onOpenSaveDialog = viewModel::openSavePresetDialog,
                            )
                        }
                    }
                }
            }
        }

        // Full-screen non-touchable live in-app preview edge border.
        // Uses active playing music app's signature color override when matched.
        if (uiState.inAppPreviewEnabled && !uiState.isServiceRunning) {
            val previewOverride = uiState.activeMusicPackage?.let {
                uiState.appFilter.appCustomColors[it]
            }
            EdgeBorderCanvas(
                config = uiState.activeConfig.withAppOverride(previewOverride),
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (uiState.showPermissionSheet) {
            PermissionSheet(
                permissions = uiState.permissions,
                showMediaStep = uiState.appFilter.triggerMode == AppTriggerMode.MUSIC_ONLY,
                onRequestOverlay = requestOverlayPermission,
                onRequestMediaAccess = requestMediaListenerAccess,
                onRequestNotification = requestNotificationPermission,
                onStartOverlay = viewModel::startOverlayService,
                onDismiss = viewModel::dismissPermissionSheet,
            )
        }

        if (uiState.showSavePresetDialog) {
            SavePresetDialog(
                onSave = viewModel::saveCurrentAsPreset,
                onDismiss = viewModel::dismissSavePresetDialog,
            )
        }
    }
}
