package com.example.liquidmusic.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.liquidmusic.ColorPalette
import com.example.liquidmusic.EdgeCatalog
import com.example.liquidmusic.EdgeEffectMode
import com.example.liquidmusic.LightingConfig
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import kotlin.math.roundToInt

@Composable
fun CustomizeScreen(
    config: LightingConfig,
    onSelectMode: (EdgeEffectMode) -> Unit,
    onSelectPalette: (String) -> Unit,
    onSelectCustomStart: (Long) -> Unit,
    onSelectCustomEnd: (Long) -> Unit,
    onPreviewChange: ((LightingConfig) -> LightingConfig) -> Unit,
    onCommitChange: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.customize_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.customize_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onReset()
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reset_defaults_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.reset_defaults),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.reset_defaults),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // Live miniature strip preview inside Customize
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EdgeBorderCanvas(
                        config = config,
                        scaleFactor = 0.85f,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Text(
                        text = "${config.effectMode.label} • ${"%.1f".format(config.strokeWidthDp)} dp • ${(config.opacity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            // Animation Mode section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.section_effect_mode),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                EffectModeSelectorRow(
                    selectedMode = config.effectMode,
                    onSelectMode = onSelectMode,
                )
            }

            // Color Palette section
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.section_palette),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    EdgeCatalog.palettes.forEach { palette ->
                        PaletteCard(
                            palette = palette,
                            selected = config.paletteId == palette.id,
                            onClick = { onSelectPalette(palette.id) },
                        )
                    }
                }

                // Custom dual color pickers
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceCard,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (config.paletteId == LightingConfig.CUSTOM_PALETTE_ID) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        } else {
                            HairlineBorder
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SwatchPickerRow(
                            label = stringResource(R.string.custom_color_start),
                            selectedColor = config.customStartColor,
                            isActivePalette = config.paletteId == LightingConfig.CUSTOM_PALETTE_ID,
                            onPick = onSelectCustomStart,
                        )
                        SwatchPickerRow(
                            label = stringResource(R.string.custom_color_end),
                            selectedColor = config.customEndColor,
                            isActivePalette = config.paletteId == LightingConfig.CUSTOM_PALETTE_ID,
                            onPick = onSelectCustomEnd,
                        )
                    }
                }
            }

            // Geometry sliders
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.section_geometry),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    TuningSlider(
                        label = stringResource(R.string.slider_thickness),
                        valueText = "${"%.1f".format(config.strokeWidthDp)} dp",
                        value = config.strokeWidthDp,
                        valueRange = 1.5f..12f,
                        testTag = "slider_thickness",
                        onValueChange = { v -> onPreviewChange { it.copy(strokeWidthDp = v) } },
                        onValueChangeFinished = onCommitChange,
                    )

                    TuningSlider(
                        label = stringResource(R.string.slider_corner),
                        valueText = "${config.cornerRadiusDp.roundToInt()} dp",
                        value = config.cornerRadiusDp,
                        valueRange = 0f..48f,
                        testTag = "slider_corner",
                        onValueChange = { v -> onPreviewChange { it.copy(cornerRadiusDp = v) } },
                        onValueChangeFinished = onCommitChange,
                    )
                }
            }

            // Glow & Motion sliders
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.section_motion),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    TuningSlider(
                        label = stringResource(R.string.slider_glow),
                        valueText = "${config.glowRadiusDp.roundToInt()} dp",
                        value = config.glowRadiusDp,
                        valueRange = 0f..30f,
                        testTag = "slider_glow",
                        onValueChange = { v -> onPreviewChange { it.copy(glowRadiusDp = v) } },
                        onValueChangeFinished = onCommitChange,
                    )

                    TuningSlider(
                        label = stringResource(R.string.slider_speed),
                        valueText = "${"%.2f".format(config.speedMultiplier)}×",
                        value = config.speedMultiplier,
                        valueRange = 0.25f..3.0f,
                        testTag = "slider_speed",
                        onValueChange = { v -> onPreviewChange { it.copy(speedMultiplier = v) } },
                        onValueChangeFinished = onCommitChange,
                    )

                    TuningSlider(
                        label = stringResource(R.string.slider_opacity),
                        valueText = "${(config.opacity * 100).roundToInt()}%",
                        value = config.opacity,
                        valueRange = 0.2f..1.0f,
                        testTag = "slider_opacity",
                        onValueChange = { v -> onPreviewChange { it.copy(opacity = v) } },
                        onValueChangeFinished = onCommitChange,
                    )
                }
            }
        }
    }
}

@Composable
private fun PaletteCard(
    palette: ColorPalette,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val gradientColors = palette.colors.map { Color(it) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) SurfaceElevated else SurfaceCard,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else HairlineBorder,
        ),
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("palette_card_${palette.id}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(gradientColors)),
            )
            Text(
                text = palette.name,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SwatchPickerRow(
    label: String,
    selectedColor: Long,
    isActivePalette: Boolean,
    onPick: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            EdgeCatalog.customSwatches.forEach { argb ->
                val isSelected = isActivePalette && selectedColor == argb
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onPick(argb) }
                        .testTag("swatch_${argb.toString(16)}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.2f),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.cd_color_swatch),
                                tint = Color(0xFF07070B),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TuningSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    testTag: String,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = SurfaceElevated,
            ),
        )
    }
}
