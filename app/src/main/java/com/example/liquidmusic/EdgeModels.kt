package com.example.liquidmusic

import org.json.JSONArray
import org.json.JSONObject

enum class EdgeEffectMode(
    val id: String,
    val label: String,
) {
    RAINBOW("rainbow", "Rainbow"),
    DUAL_FLOW("dual_flow", "Dual Flow"),
    BREATHING("breathing", "Pulse"),
    CHASE("chase", "Chase");

    companion object {
        fun fromId(id: String?): EdgeEffectMode =
            entries.firstOrNull { it.id == id } ?: RAINBOW
    }
}

data class ColorPalette(
    val id: String,
    val name: String,
    val colors: List<Long>,
)

data class LightingConfig(
    val effectMode: EdgeEffectMode = EdgeEffectMode.RAINBOW,
    val strokeWidthDp: Float = 4.5f,
    val glowRadiusDp: Float = 14f,
    val cornerRadiusDp: Float = 28f,
    val speedMultiplier: Float = 1.0f,
    val opacity: Float = 0.95f,
    val paletteId: String = "liquid_spectrum",
    val customStartColor: Long = 0xFF5CE1E6L,
    val customEndColor: Long = 0xFFA855F7L,
    val activePresetId: String? = "preset_liquid_spectrum",
) {
    fun resolvedColors(): List<Long> {
        if (paletteId == CUSTOM_PALETTE_ID) {
            return listOf(
                customStartColor,
                customEndColor,
                customStartColor,
                customEndColor,
            )
        }
        return EdgeCatalog.palettes.firstOrNull { it.id == paletteId }?.colors
            ?: EdgeCatalog.palettes.first().colors
    }

    companion object {
        const val CUSTOM_PALETTE_ID = "custom"
    }
}

data class LightingPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val isBuiltIn: Boolean,
    val config: LightingConfig,
)

object EdgeCatalog {
    val palettes: List<ColorPalette> = listOf(
        ColorPalette(
            id = "liquid_spectrum",
            name = "Liquid RGB",
            colors = listOf(
                0xFF00F5D4L,
                0xFF5CE1E6L,
                0xFF3B82F6L,
                0xFFA855F7L,
                0xFFEC4899L,
                0xFFFF9F1CL,
                0xFF10B981L,
            ),
        ),
        ColorPalette(
            id = "cyber_neon",
            name = "Cyber Neon",
            colors = listOf(
                0xFF00F0FFL,
                0xFF7B2FFFL,
                0xFFFF2A85L,
                0xFF00F0FFL,
            ),
        ),
        ColorPalette(
            id = "aurora",
            name = "Aurora",
            colors = listOf(
                0xFF00FFB3L,
                0xFF00D4FFL,
                0xFF6366F1L,
                0xFF22D3EEL,
            ),
        ),
        ColorPalette(
            id = "sunset_ember",
            name = "Sunset Ember",
            colors = listOf(
                0xFFFF5E3AL,
                0xFFFF2A68L,
                0xFFFF9500L,
                0xFFFFC107L,
            ),
        ),
        ColorPalette(
            id = "arctic_pulse",
            name = "Arctic Pulse",
            colors = listOf(
                0xFFE0F2FEL,
                0xFF38BDF8L,
                0xFF818CF8L,
                0xFF06B6D4L,
            ),
        ),
        ColorPalette(
            id = "acid_lime",
            name = "Hyper Lime",
            colors = listOf(
                0xFFCCFF00L,
                0xFF00FF87L,
                0xFF00D1FFL,
                0xFFA3E635L,
            ),
        ),
    )

    val customSwatches: List<Long> = listOf(
        0xFF5CE1E6L,
        0xFF3B82F6L,
        0xFFA855F7L,
        0xFFEC4899L,
        0xFFFF4D6DL,
        0xFFFF9F1CL,
        0xFFFACC15L,
        0xFF22C55EL,
        0xFF00F5D4L,
        0xFFE2E8F0L,
    )

    val builtInPresets: List<LightingPreset> = listOf(
        LightingPreset(
            id = "preset_liquid_spectrum",
            name = "Liquid Spectrum",
            subtitle = "Smooth full-hue rainbow wave",
            isBuiltIn = true,
            config = LightingConfig(
                effectMode = EdgeEffectMode.RAINBOW,
                strokeWidthDp = 4.5f,
                glowRadiusDp = 14f,
                cornerRadiusDp = 28f,
                speedMultiplier = 1.0f,
                opacity = 0.96f,
                paletteId = "liquid_spectrum",
                activePresetId = "preset_liquid_spectrum",
            ),
        ),
        LightingPreset(
            id = "preset_cyber_runner",
            name = "Cyber Runner",
            subtitle = "High-energy cyan to magenta chase",
            isBuiltIn = true,
            config = LightingConfig(
                effectMode = EdgeEffectMode.CHASE,
                strokeWidthDp = 5.0f,
                glowRadiusDp = 18f,
                cornerRadiusDp = 28f,
                speedMultiplier = 1.55f,
                opacity = 1.0f,
                paletteId = "cyber_neon",
                activePresetId = "preset_cyber_runner",
            ),
        ),
        LightingPreset(
            id = "preset_aurora_mist",
            name = "Aurora Mist",
            subtitle = "Calm northern lights breathing glow",
            isBuiltIn = true,
            config = LightingConfig(
                effectMode = EdgeEffectMode.BREATHING,
                strokeWidthDp = 3.8f,
                glowRadiusDp = 22f,
                cornerRadiusDp = 32f,
                speedMultiplier = 0.65f,
                opacity = 0.88f,
                paletteId = "aurora",
                activePresetId = "preset_aurora_mist",
            ),
        ),
        LightingPreset(
            id = "preset_sunset_drift",
            name = "Sunset Drift",
            subtitle = "Warm coral and amber dual flow",
            isBuiltIn = true,
            config = LightingConfig(
                effectMode = EdgeEffectMode.DUAL_FLOW,
                strokeWidthDp = 4.2f,
                glowRadiusDp = 16f,
                cornerRadiusDp = 26f,
                speedMultiplier = 0.9f,
                opacity = 0.94f,
                paletteId = "sunset_ember",
                activePresetId = "preset_sunset_drift",
            ),
        ),
        LightingPreset(
            id = "preset_arctic_edge",
            name = "Arctic Edge",
            subtitle = "Minimal ice-blue razor outline",
            isBuiltIn = true,
            config = LightingConfig(
                effectMode = EdgeEffectMode.DUAL_FLOW,
                strokeWidthDp = 2.6f,
                glowRadiusDp = 10f,
                cornerRadiusDp = 30f,
                speedMultiplier = 0.8f,
                opacity = 0.85f,
                paletteId = "arctic_pulse",
                activePresetId = "preset_arctic_edge",
            ),
        ),
        LightingPreset(
            id = "preset_hyper_lime",
            name = "Hyper Lime",
            subtitle = "Electric neon volt chase beam",
            isBuiltIn = true,
            config = LightingConfig(
                effectMode = EdgeEffectMode.CHASE,
                strokeWidthDp = 4.8f,
                glowRadiusDp = 16f,
                cornerRadiusDp = 24f,
                speedMultiplier = 1.8f,
                opacity = 0.98f,
                paletteId = "acid_lime",
                activePresetId = "preset_hyper_lime",
            ),
        ),
    )
}

object LightingJsonCodec {
    fun encodeConfig(config: LightingConfig): String = JSONObject().apply {
        put("effectMode", config.effectMode.id)
        put("strokeWidthDp", config.strokeWidthDp.toDouble())
        put("glowRadiusDp", config.glowRadiusDp.toDouble())
        put("cornerRadiusDp", config.cornerRadiusDp.toDouble())
        put("speedMultiplier", config.speedMultiplier.toDouble())
        put("opacity", config.opacity.toDouble())
        put("paletteId", config.paletteId)
        put("customStartColor", config.customStartColor)
        put("customEndColor", config.customEndColor)
        put("activePresetId", config.activePresetId ?: JSONObject.NULL)
    }.toString()

    fun decodeConfig(raw: String?): LightingConfig {
        if (raw.isNullOrBlank()) return LightingConfig()
        return runCatching {
            val obj = JSONObject(raw)
            LightingConfig(
                effectMode = EdgeEffectMode.fromId(obj.optString("effectMode")),
                strokeWidthDp = obj.optDouble("strokeWidthDp", 4.5).toFloat().coerceIn(1.5f, 12f),
                glowRadiusDp = obj.optDouble("glowRadiusDp", 14.0).toFloat().coerceIn(0f, 30f),
                cornerRadiusDp = obj.optDouble("cornerRadiusDp", 28.0).toFloat().coerceIn(0f, 48f),
                speedMultiplier = obj.optDouble("speedMultiplier", 1.0).toFloat().coerceIn(0.25f, 3.0f),
                opacity = obj.optDouble("opacity", 0.95).toFloat().coerceIn(0.2f, 1.0f),
                paletteId = obj.optString("paletteId", "liquid_spectrum"),
                customStartColor = obj.optLong("customStartColor", 0xFF5CE1E6L),
                customEndColor = obj.optLong("customEndColor", 0xFFA855F7L),
                activePresetId = if (obj.isNull("activePresetId")) null else obj.optString("activePresetId"),
            )
        }.getOrDefault(LightingConfig())
    }

    fun encodePresets(presets: List<LightingPreset>): String {
        val array = JSONArray()
        presets.filterNot { it.isBuiltIn }.forEach { preset ->
            val obj = JSONObject().apply {
                put("id", preset.id)
                put("name", preset.name)
                put("subtitle", preset.subtitle)
                put("config", encodeConfig(preset.config))
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun decodePresets(raw: String?): List<LightingPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val subtitle = obj.optString("subtitle", "Custom saved look")
                    val config = decodeConfig(obj.optString("config"))
                    add(
                        LightingPreset(
                            id = id,
                            name = name,
                            subtitle = subtitle,
                            isBuiltIn = false,
                            config = config.copy(activePresetId = id),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeAppFilter(filter: AppFilterSettings): String = JSONObject().apply {
        put("triggerMode", filter.triggerMode.id)
        put("hasInitializedDefaults", filter.hasInitializedDefaults)
        val pkgArray = JSONArray()
        filter.enabledPackages.sorted().forEach { pkgArray.put(it) }
        put("enabledPackages", pkgArray)
        val colorObj = JSONObject()
        filter.appCustomColors.forEach { (pkg, color) -> colorObj.put(pkg, color) }
        put("appCustomColors", colorObj)
    }.toString()

    fun decodeAppFilter(raw: String?): AppFilterSettings {
        if (raw.isNullOrBlank()) return AppFilterSettings()
        return runCatching {
            val obj = JSONObject(raw)
            val triggerMode = AppTriggerMode.fromId(obj.optString("triggerMode"))
            val initialized = obj.optBoolean("hasInitializedDefaults", false)
            val pkgArray = obj.optJSONArray("enabledPackages") ?: JSONArray()
            val pkgs = buildSet {
                for (i in 0 until pkgArray.length()) {
                    val pkg = pkgArray.optString(i)
                    if (pkg.isNotBlank()) add(pkg)
                }
            }
            val colorObj = obj.optJSONObject("appCustomColors") ?: JSONObject()
            val colors = buildMap<String, Long> {
                val keys = colorObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, colorObj.optLong(key))
                }
            }
            AppFilterSettings(
                triggerMode = triggerMode,
                enabledPackages = pkgs,
                appCustomColors = colors,
                hasInitializedDefaults = initialized,
            )
        }.getOrDefault(AppFilterSettings())
    }
}

enum class AppTriggerMode(val id: String) {
    MUSIC_ONLY("music_only"),
    ALWAYS_ON("always_on");

    companion object {
        fun fromId(id: String?): AppTriggerMode =
            entries.firstOrNull { it.id == id } ?: MUSIC_ONLY
    }
}

data class AppFilterSettings(
    val triggerMode: AppTriggerMode = AppTriggerMode.MUSIC_ONLY,
    val enabledPackages: Set<String> = emptySet(),
    val appCustomColors: Map<String, Long> = emptyMap(),
    val hasInitializedDefaults: Boolean = false,
) {
    fun matchingPlayingPackage(playingPackages: Set<String>): String? {
        if (triggerMode != AppTriggerMode.MUSIC_ONLY) return null
        return playingPackages.firstOrNull { it in enabledPackages }
    }

    fun shouldShowOverlay(playingPackages: Set<String>): Boolean = when (triggerMode) {
        AppTriggerMode.ALWAYS_ON -> true
        AppTriggerMode.MUSIC_ONLY -> matchingPlayingPackage(playingPackages) != null
    }
}

fun LightingConfig.withAppOverride(overrideColorArgb: Long?): LightingConfig {
    if (overrideColorArgb == null) return this
    val endColor = shiftLightnessForAccent(overrideColorArgb)
    return copy(
        paletteId = LightingConfig.CUSTOM_PALETTE_ID,
        customStartColor = overrideColorArgb,
        customEndColor = endColor,
    )
}

private fun shiftLightnessForAccent(argb: Long): Long {
    val a = ((argb shr 24) and 0xFFL).coerceAtLeast(0xFFL)
    val r = ((argb shr 16) and 0xFFL).toInt()
    val g = ((argb shr 8) and 0xFFL).toInt()
    val b = (argb and 0xFFL).toInt()
    val nr = (r + (255 - r) * 0.42f).toInt().coerceIn(0, 255).toLong()
    val ng = (g + (255 - g) * 0.42f).toInt().coerceIn(0, 255).toLong()
    val nb = (b + (255 - b) * 0.42f).toInt().coerceIn(0, 255).toLong()
    return (a shl 24) or (nr shl 16) or (ng shl 8) or nb
}
