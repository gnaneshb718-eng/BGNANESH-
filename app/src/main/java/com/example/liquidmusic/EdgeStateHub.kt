package com.example.liquidmusic

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared in-process reactive bridge allowing the UI, EdgeMediaListenerService,
 * and running EdgeService to synchronize lighting parameters, app filters,
 * and live music playback state with zero restart flicker.
 */
object EdgeStateHub {
    private val _activeConfig = MutableStateFlow(LightingConfig())
    val activeConfig: StateFlow<LightingConfig> = _activeConfig.asStateFlow()

    private val _appFilter = MutableStateFlow(AppFilterSettings())
    val appFilter: StateFlow<AppFilterSettings> = _appFilter.asStateFlow()

    private val _playingPackages = MutableStateFlow<Set<String>>(emptySet())
    val playingPackages: StateFlow<Set<String>> = _playingPackages.asStateFlow()

    private val _isMediaListenerConnected = MutableStateFlow(false)
    val isMediaListenerConnected: StateFlow<Boolean> = _isMediaListenerConnected.asStateFlow()

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    fun updateConfig(config: LightingConfig) {
        _activeConfig.value = config
    }

    fun updateAppFilter(filter: AppFilterSettings) {
        _appFilter.value = filter
    }

    fun updatePlayingPackages(packages: Set<String>) {
        _playingPackages.value = packages
    }

    fun setMediaListenerConnected(connected: Boolean) {
        _isMediaListenerConnected.value = connected
    }

    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }
}
