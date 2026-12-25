package com.example

import com.example.liquidmusic.EdgeEffectMode
import com.example.liquidmusic.LightingConfig
import com.example.liquidmusic.LightingJsonCodec
import com.example.liquidmusic.LightingPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EdgeModelsTest {

    @Test
    fun configRoundTripPreservesFields() {
        val original = LightingConfig(
            effectMode = EdgeEffectMode.CHASE,
            strokeWidthDp = 6.5f,
            glowRadiusDp = 20f,
            cornerRadiusDp = 34f,
            speedMultiplier = 1.75f,
            opacity = 0.82f,
            paletteId = LightingConfig.CUSTOM_PALETTE_ID,
            customStartColor = 0xFF00F5D4L,
            customEndColor = 0xFFFF2A85L,
            activePresetId = "user_123",
        )

        val decoded = LightingJsonCodec.decodeConfig(LightingJsonCodec.encodeConfig(original))
        assertEquals(original, decoded)
    }

    @Test
    fun decodeConfigClampsOutOfRangeValues() {
        val raw = """
            {
              "effectMode": "breathing",
              "strokeWidthDp": 99.0,
              "glowRadiusDp": -10.0,
              "cornerRadiusDp": 120.0,
              "speedMultiplier": 12.0,
              "opacity": 0.01
            }
        """.trimIndent()

        val decoded = LightingJsonCodec.decodeConfig(raw)
        assertEquals(EdgeEffectMode.BREATHING, decoded.effectMode)
        assertEquals(12f, decoded.strokeWidthDp, 0.001f)
        assertEquals(0f, decoded.glowRadiusDp, 0.001f)
        assertEquals(48f, decoded.cornerRadiusDp, 0.001f)
        assertEquals(3.0f, decoded.speedMultiplier, 0.001f)
        assertEquals(0.2f, decoded.opacity, 0.001f)
    }

    @Test
    fun presetsCodecSkipsBuiltInAndRestoresCustomPresets() {
        val customPreset = LightingPreset(
            id = "user_42",
            name = "Desk Glow",
            subtitle = "Chase • Cyber Neon",
            isBuiltIn = false,
            config = LightingConfig(
                effectMode = EdgeEffectMode.CHASE,
                paletteId = "cyber_neon",
                activePresetId = "user_42",
            ),
        )
        val builtInPreset = customPreset.copy(id = "preset_builtin", isBuiltIn = true)

        val encoded = LightingJsonCodec.encodePresets(listOf(builtInPreset, customPreset))
        val decoded = LightingJsonCodec.decodePresets(encoded)

        assertEquals(1, decoded.size)
        assertEquals("user_42", decoded.first().id)
        assertEquals("Desk Glow", decoded.first().name)
        assertTrue(!decoded.first().isBuiltIn)
    }

    @Test
    fun appFilterRoundTripAndMusicOnlyMatching() {
        val original = com.example.liquidmusic.AppFilterSettings(
            triggerMode = com.example.liquidmusic.AppTriggerMode.MUSIC_ONLY,
            enabledPackages = setOf("com.spotify.music", "com.google.android.apps.youtube.music"),
            appCustomColors = mapOf("com.spotify.music" to 0xFF1DB954L),
            hasInitializedDefaults = true,
        )

        val decoded = LightingJsonCodec.decodeAppFilter(LightingJsonCodec.encodeAppFilter(original))
        assertEquals(original, decoded)

        assertTrue(decoded.shouldShowOverlay(setOf("com.spotify.music")))
        assertEquals("com.spotify.music", decoded.matchingPlayingPackage(setOf("com.spotify.music")))
        assertTrue(!decoded.shouldShowOverlay(setOf("com.example.otherapp")))
        assertTrue(!decoded.shouldShowOverlay(emptySet()))

        val alwaysOn = decoded.copy(triggerMode = com.example.liquidmusic.AppTriggerMode.ALWAYS_ON)
        assertTrue(alwaysOn.shouldShowOverlay(emptySet()))
    }
}
