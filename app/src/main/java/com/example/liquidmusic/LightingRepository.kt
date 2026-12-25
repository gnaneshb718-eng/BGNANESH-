package com.example.liquidmusic

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.edgeDataStore by preferencesDataStore(name = "liquid_edge_prefs")

class LightingRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_CONFIG = stringPreferencesKey("active_config_json")
        val SAVED_PRESETS = stringPreferencesKey("saved_presets_json")
        val IN_APP_PREVIEW = booleanPreferencesKey("in_app_preview_enabled")
        val APP_FILTER = stringPreferencesKey("app_filter_json")
    }

    val activeConfigFlow: Flow<LightingConfig> = context.edgeDataStore.data.map { prefs ->
        LightingJsonCodec.decodeConfig(prefs[Keys.ACTIVE_CONFIG])
    }

    val savedPresetsFlow: Flow<List<LightingPreset>> = context.edgeDataStore.data.map { prefs ->
        LightingJsonCodec.decodePresets(prefs[Keys.SAVED_PRESETS])
    }

    val inAppPreviewFlow: Flow<Boolean> = context.edgeDataStore.data.map { prefs ->
        prefs[Keys.IN_APP_PREVIEW] ?: true
    }

    val appFilterFlow: Flow<AppFilterSettings> = context.edgeDataStore.data.map { prefs ->
        LightingJsonCodec.decodeAppFilter(prefs[Keys.APP_FILTER])
    }

    suspend fun saveActiveConfig(config: LightingConfig) {
        EdgeStateHub.updateConfig(config)
        context.edgeDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_CONFIG] = LightingJsonCodec.encodeConfig(config)
        }
    }

    suspend fun setInAppPreviewEnabled(enabled: Boolean) {
        context.edgeDataStore.edit { prefs ->
            prefs[Keys.IN_APP_PREVIEW] = enabled
        }
    }

    suspend fun saveAppFilter(filter: AppFilterSettings) {
        EdgeStateHub.updateAppFilter(filter)
        context.edgeDataStore.edit { prefs ->
            prefs[Keys.APP_FILTER] = LightingJsonCodec.encodeAppFilter(filter)
        }
    }

    suspend fun seedDefaultMusicAppsIfNeeded(discoveredMusicPackages: Set<String>) {
        context.edgeDataStore.edit { prefs ->
            val current = LightingJsonCodec.decodeAppFilter(prefs[Keys.APP_FILTER])
            if (!current.hasInitializedDefaults) {
                val seeded = current.copy(
                    enabledPackages = discoveredMusicPackages,
                    hasInitializedDefaults = true,
                )
                prefs[Keys.APP_FILTER] = LightingJsonCodec.encodeAppFilter(seeded)
                EdgeStateHub.updateAppFilter(seeded)
            }
        }
    }

    suspend fun saveCustomPreset(name: String, config: LightingConfig): LightingPreset {
        val trimmed = name.trim()
        val id = "user_${System.currentTimeMillis()}"
        val subtitle = buildSubtitle(config)
        val presetConfig = config.copy(activePresetId = id)
        val newPreset = LightingPreset(
            id = id,
            name = trimmed,
            subtitle = subtitle,
            isBuiltIn = false,
            config = presetConfig,
        )
        context.edgeDataStore.edit { prefs ->
            val current = LightingJsonCodec.decodePresets(prefs[Keys.SAVED_PRESETS])
            val updated = listOf(newPreset) + current
            prefs[Keys.SAVED_PRESETS] = LightingJsonCodec.encodePresets(updated)
            prefs[Keys.ACTIVE_CONFIG] = LightingJsonCodec.encodeConfig(presetConfig)
        }
        EdgeStateHub.updateConfig(presetConfig)
        return newPreset
    }

    suspend fun deleteCustomPreset(presetId: String) {
        context.edgeDataStore.edit { prefs ->
            val current = LightingJsonCodec.decodePresets(prefs[Keys.SAVED_PRESETS])
            val updated = current.filterNot { it.id == presetId }
            prefs[Keys.SAVED_PRESETS] = LightingJsonCodec.encodePresets(updated)

            val active = LightingJsonCodec.decodeConfig(prefs[Keys.ACTIVE_CONFIG])
            if (active.activePresetId == presetId) {
                val detached = active.copy(activePresetId = null)
                prefs[Keys.ACTIVE_CONFIG] = LightingJsonCodec.encodeConfig(detached)
                EdgeStateHub.updateConfig(detached)
            }
        }
    }

    suspend fun resetToDefault() {
        val defaultConfig = LightingConfig()
        saveActiveConfig(defaultConfig)
    }

    private fun buildSubtitle(config: LightingConfig): String {
        val paletteName = if (config.paletteId == LightingConfig.CUSTOM_PALETTE_ID) {
            "Custom Dual"
        } else {
            EdgeCatalog.palettes.firstOrNull { it.id == config.paletteId }?.name ?: "RGB"
        }
        return "${config.effectMode.label} • $paletteName"
    }
}
