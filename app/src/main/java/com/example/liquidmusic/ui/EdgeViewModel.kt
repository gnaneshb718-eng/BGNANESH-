package com.example.liquidmusic.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.liquidmusic.AppFilterSettings
import com.example.liquidmusic.AppTriggerMode
import com.example.liquidmusic.EdgeCatalog
import com.example.liquidmusic.EdgeEffectMode
import com.example.liquidmusic.EdgeMediaListenerService
import com.example.liquidmusic.EdgeService
import com.example.liquidmusic.EdgeStateHub
import com.example.liquidmusic.InstalledAppInfo
import com.example.liquidmusic.InstalledAppsProvider
import com.example.liquidmusic.LightingConfig
import com.example.liquidmusic.LightingPreset
import com.example.liquidmusic.LightingRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EdgeTab {
    STUDIO,
    APPS,
    CUSTOMIZE,
    PRESETS,
}

data class OverlayPermissionState(
    val canDrawOverlays: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val hasMediaListenerAccess: Boolean = false,
)

data class EdgeUiState(
    val activeConfig: LightingConfig = LightingConfig(),
    val appFilter: AppFilterSettings = AppFilterSettings(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = true,
    val playingPackages: Set<String> = emptySet(),
    val savedPresets: List<LightingPreset> = emptyList(),
    val builtInPresets: List<LightingPreset> = EdgeCatalog.builtInPresets,
    val inAppPreviewEnabled: Boolean = true,
    val isServiceRunning: Boolean = false,
    val permissions: OverlayPermissionState = OverlayPermissionState(),
    val selectedTab: EdgeTab = EdgeTab.STUDIO,
    val showPermissionSheet: Boolean = false,
    val showSavePresetDialog: Boolean = false,
) {
    val activePresetName: String?
        get() {
            val id = activeConfig.activePresetId ?: return null
            return builtInPresets.firstOrNull { it.id == id }?.name
                ?: savedPresets.firstOrNull { it.id == id }?.name
        }

    val activeMusicPackage: String?
        get() = appFilter.matchingPlayingPackage(playingPackages)

    val activeMusicAppLabel: String?
        get() {
            val pkg = activeMusicPackage ?: return null
            return installedApps.firstOrNull { it.packageName == pkg }?.label ?: pkg
        }
}

sealed interface EdgeUiMessage {
    data class Applied(val name: String) : EdgeUiMessage
    data class Saved(val name: String) : EdgeUiMessage
    data class Deleted(val name: String) : EdgeUiMessage
}

class EdgeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LightingRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(EdgeUiState())
    val uiState: StateFlow<EdgeUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<EdgeUiMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<EdgeUiMessage> = _messages.asSharedFlow()

    init {
        refreshPermissions()
        loadInstalledApps()

        viewModelScope.launch {
            combine(
                repository.activeConfigFlow,
                repository.appFilterFlow,
                repository.savedPresetsFlow,
                repository.inAppPreviewFlow,
                EdgeStateHub.isServiceRunning,
            ) { config, appFilter, saved, previewEnabled, serviceRunning ->
                EdgeStateHub.updateConfig(config)
                EdgeStateHub.updateAppFilter(appFilter)
                _uiState.update { current ->
                    current.copy(
                        activeConfig = config,
                        appFilter = appFilter,
                        savedPresets = saved,
                        inAppPreviewEnabled = previewEnabled,
                        isServiceRunning = serviceRunning,
                    )
                }
            }.collect {}
        }

        viewModelScope.launch {
            EdgeStateHub.playingPackages.collect { playing ->
                _uiState.update { it.copy(playingPackages = playing) }
            }
        }
    }

    fun selectTab(tab: EdgeTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val ctx = getApplication<Application>()
            val apps = runCatching { InstalledAppsProvider.loadApps(ctx) }.getOrDefault(emptyList())
            val musicPackages = apps.filter { it.isMusicApp }.map { it.packageName }.toSet()
            if (musicPackages.isNotEmpty()) {
                repository.seedDefaultMusicAppsIfNeeded(musicPackages)
            }
            _uiState.update { it.copy(installedApps = apps, isLoadingApps = false) }
        }
    }

    fun refreshPermissions() {
        val ctx = getApplication<Application>()
        val overlayGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(ctx)
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val mediaGranted = EdgeMediaListenerService.isEnabled(ctx)
        _uiState.update {
            it.copy(
                permissions = OverlayPermissionState(
                    canDrawOverlays = overlayGranted,
                    hasNotificationPermission = notifGranted,
                    hasMediaListenerAccess = mediaGranted,
                ),
            )
        }
    }

    fun onToggleSystemOverlay(enable: Boolean) {
        refreshPermissions()
        val ctx = getApplication<Application>()
        if (!enable) {
            EdgeService.stop(ctx)
            _uiState.update { it.copy(isServiceRunning = false) }
            return
        }

        val perms = _uiState.value.permissions
        val needsMedia = _uiState.value.appFilter.triggerMode == AppTriggerMode.MUSIC_ONLY &&
            !perms.hasMediaListenerAccess
        if (!perms.canDrawOverlays || needsMedia) {
            _uiState.update { it.copy(showPermissionSheet = true) }
            return
        }

        startOverlayService()
    }

    fun startOverlayService() {
        refreshPermissions()
        if (!_uiState.value.permissions.canDrawOverlays) {
            _uiState.update { it.copy(showPermissionSheet = true) }
            return
        }
        val ctx = getApplication<Application>()
        EdgeStateHub.updateConfig(_uiState.value.activeConfig)
        EdgeStateHub.updateAppFilter(_uiState.value.appFilter)
        EdgeService.start(ctx)
        _uiState.update { it.copy(showPermissionSheet = false) }
    }

    fun dismissPermissionSheet() {
        _uiState.update { it.copy(showPermissionSheet = false) }
    }

    fun openPermissionSheet() {
        refreshPermissions()
        _uiState.update { it.copy(showPermissionSheet = true) }
    }

    fun setTriggerMode(mode: AppTriggerMode) {
        updateAppFilter { it.copy(triggerMode = mode) }
    }

    fun toggleAppEnabled(packageName: String, enabled: Boolean) {
        updateAppFilter { current ->
            val next = if (enabled) {
                current.enabledPackages + packageName
            } else {
                current.enabledPackages - packageName
            }
            current.copy(
                enabledPackages = next,
                hasInitializedDefaults = true,
            )
        }
    }

    fun setAppsEnabledBatch(packageNames: Collection<String>, enabled: Boolean) {
        updateAppFilter { current ->
            val next = if (enabled) {
                current.enabledPackages + packageNames
            } else {
                current.enabledPackages - packageNames.toSet()
            }
            current.copy(
                enabledPackages = next,
                hasInitializedDefaults = true,
            )
        }
    }

    fun setAppCustomColor(packageName: String, colorArgb: Long?) {
        updateAppFilter { current ->
            val nextColors = current.appCustomColors.toMutableMap().apply {
                if (colorArgb == null) remove(packageName) else put(packageName, colorArgb)
            }
            current.copy(appCustomColors = nextColors)
        }
    }

    private fun updateAppFilter(transform: (AppFilterSettings) -> AppFilterSettings) {
        val updated = transform(_uiState.value.appFilter)
        _uiState.update { it.copy(appFilter = updated) }
        viewModelScope.launch {
            repository.saveAppFilter(updated)
        }
    }

    fun setInAppPreviewEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setInAppPreviewEnabled(enabled)
        }
    }

    fun previewConfig(transform: (LightingConfig) -> LightingConfig) {
        val updated = transform(_uiState.value.activeConfig).copy(activePresetId = null)
        EdgeStateHub.updateConfig(updated)
        _uiState.update { it.copy(activeConfig = updated) }
    }

    fun commitCurrentConfig() {
        val config = _uiState.value.activeConfig
        viewModelScope.launch {
            repository.saveActiveConfig(config)
        }
    }

    fun updateAndPersistConfig(transform: (LightingConfig) -> LightingConfig) {
        val updated = transform(_uiState.value.activeConfig).copy(activePresetId = null)
        _uiState.update { it.copy(activeConfig = updated) }
        viewModelScope.launch {
            repository.saveActiveConfig(updated)
        }
    }

    fun selectEffectMode(mode: EdgeEffectMode) {
        updateAndPersistConfig { it.copy(effectMode = mode) }
    }

    fun selectPalette(paletteId: String) {
        updateAndPersistConfig { it.copy(paletteId = paletteId) }
    }

    fun selectCustomStartColor(colorArgb: Long) {
        updateAndPersistConfig {
            it.copy(
                paletteId = LightingConfig.CUSTOM_PALETTE_ID,
                customStartColor = colorArgb,
            )
        }
    }

    fun selectCustomEndColor(colorArgb: Long) {
        updateAndPersistConfig {
            it.copy(
                paletteId = LightingConfig.CUSTOM_PALETTE_ID,
                customEndColor = colorArgb,
            )
        }
    }

    fun applyPreset(preset: LightingPreset) {
        val applied = preset.config.copy(activePresetId = preset.id)
        _uiState.update { it.copy(activeConfig = applied) }
        viewModelScope.launch {
            repository.saveActiveConfig(applied)
            _messages.emit(EdgeUiMessage.Applied(preset.name))
        }
    }

    fun openSavePresetDialog() {
        _uiState.update { it.copy(showSavePresetDialog = true) }
    }

    fun dismissSavePresetDialog() {
        _uiState.update { it.copy(showSavePresetDialog = false) }
    }

    fun saveCurrentAsPreset(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val snapshot = _uiState.value.activeConfig
        _uiState.update { it.copy(showSavePresetDialog = false) }
        viewModelScope.launch {
            val saved = repository.saveCustomPreset(trimmed, snapshot)
            _messages.emit(EdgeUiMessage.Saved(saved.name))
        }
    }

    fun deletePreset(preset: LightingPreset) {
        if (preset.isBuiltIn) return
        viewModelScope.launch {
            repository.deleteCustomPreset(preset.id)
            _messages.emit(EdgeUiMessage.Deleted(preset.name))
        }
    }

    fun resetToDefault() {
        val defaults = LightingConfig()
        _uiState.update { it.copy(activeConfig = defaults) }
        viewModelScope.launch {
            repository.resetToDefault()
        }
    }
}
