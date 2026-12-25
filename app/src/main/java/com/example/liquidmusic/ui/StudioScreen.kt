package com.example.liquidmusic.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.liquidmusic.AppTriggerMode
import com.example.liquidmusic.EdgeEffectMode
import com.example.liquidmusic.LightingConfig
import com.example.liquidmusic.withAppOverride
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextSecondary

@Composable
fun StudioScreen(
    uiState: EdgeUiState,
    onToggleOverlay: (Boolean) -> Unit,
    onToggleInAppPreview: (Boolean) -> Unit,
    onSelectMode: (EdgeEffectMode) -> Unit,
    onOpenPermissions: () -> Unit,
    onNavigateToApps: () -> Unit,
    onNavigateToCustomize: () -> Unit,
    onNavigateToPresets: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    val previewOverrideColor = uiState.activeMusicPackage?.let {
        uiState.appFilter.appCustomColors[it]
    }
    val previewConfig = uiState.activeConfig.withAppOverride(previewOverrideColor)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Top editorial brand header with live status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.studio_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                StatusPill(
                    isOverlayActive = uiState.isServiceRunning,
                    isMusicOnly = uiState.appFilter.triggerMode == AppTriggerMode.MUSIC_ONLY,
                    playingAppLabel = uiState.activeMusicAppLabel,
                    isPreviewActive = uiState.inAppPreviewEnabled,
                )
            }

            // Hero live smartphone silhouette preview
            PhoneEdgePreviewCard(
                config = previewConfig,
                isOverlayActive = uiState.isServiceRunning,
                activePresetName = uiState.activeMusicAppLabel
                    ?: uiState.activePresetName
                    ?: stringResource(R.string.custom_preset_name),
                onTapCustomize = onNavigateToCustomize,
            )

            // Primary Master Overlay Control Card
            MasterOverlayCard(
                isRunning = uiState.isServiceRunning,
                isMusicOnly = uiState.appFilter.triggerMode == AppTriggerMode.MUSIC_ONLY,
                onToggle = { enable ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleOverlay(enable)
                },
            )

            // App Scope Shortcut Banner (Music Apps Only vs Always On)
            AppTriggerSummaryCard(
                triggerMode = uiState.appFilter.triggerMode,
                enabledCount = uiState.appFilter.enabledPackages.size,
                onManageApps = onNavigateToApps,
            )

            // Permission Readiness Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PermissionChip(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Layers,
                    label = stringResource(
                        if (uiState.permissions.canDrawOverlays) R.string.perm_overlay_granted
                        else R.string.perm_overlay_needed,
                    ),
                    granted = uiState.permissions.canDrawOverlays,
                    testTag = "overlay_perm_chip",
                    onClick = onOpenPermissions,
                )
                PermissionChip(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.GraphicEq,
                    label = stringResource(
                        if (uiState.permissions.hasMediaListenerAccess) R.string.perm_media_granted
                        else R.string.perm_media_needed,
                    ),
                    granted = uiState.permissions.hasMediaListenerAccess,
                    testTag = "media_perm_chip",
                    onClick = onOpenPermissions,
                )
            }

            // Quick Effect Mode Strip
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.quick_mode_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                EffectModeSelectorRow(
                    selectedMode = uiState.activeConfig.effectMode,
                    onSelectMode = { mode ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectMode(mode)
                    },
                )
            }

            // In-App Live Frame Toggle + Quick Shortcut Row
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = stringResource(R.string.toggle_in_app_preview),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.toggle_in_app_preview),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.toggle_in_app_preview_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = uiState.inAppPreviewEnabled,
                        onCheckedChange = onToggleInAppPreview,
                        modifier = Modifier.testTag("in_app_preview_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBlack,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = SurfaceElevated,
                        ),
                    )
                }
            }

            // Quick Links Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickActionCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.nav_customize),
                    subtitle = "${"%.1f".format(uiState.activeConfig.strokeWidthDp)} dp • ${"%.1f".format(uiState.activeConfig.speedMultiplier)}×",
                    accent = MaterialTheme.colorScheme.primary,
                    testTag = "quick_customize_card",
                    onClick = onNavigateToCustomize,
                )
                QuickActionCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.nav_presets),
                    subtitle = uiState.activePresetName ?: stringResource(R.string.custom_preset_name),
                    accent = MaterialTheme.colorScheme.secondary,
                    testTag = "quick_presets_card",
                    onClick = onNavigateToPresets,
                )
            }
        }
    }
}

@Composable
private fun StatusPill(
    isOverlayActive: Boolean,
    isMusicOnly: Boolean,
    playingAppLabel: String?,
    isPreviewActive: Boolean,
) {
    val dotColor by animateColorAsState(
        targetValue = when {
            playingAppLabel != null -> EmeraldReady
            isOverlayActive && isMusicOnly -> AmberNotice
            isOverlayActive -> EmeraldReady
            isPreviewActive -> MaterialTheme.colorScheme.primary
            else -> TextSecondary
        },
        animationSpec = spring(),
        label = "statusDotColor",
    )
    val label = when {
        playingAppLabel != null -> stringResource(R.string.status_playing_now, playingAppLabel)
        isOverlayActive && isMusicOnly -> stringResource(R.string.status_listening_music)
        isOverlayActive -> stringResource(R.string.status_overlay_active)
        isPreviewActive -> stringResource(R.string.status_preview_only)
        else -> stringResource(R.string.status_off)
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun PhoneEdgePreviewCard(
    config: LightingConfig,
    isOverlayActive: Boolean,
    activePresetName: String,
    onTapCustomize: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.studio_phone_backdrop_1798182392853)
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTapCustomize)
            .testTag("phone_preview_card"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(config.resolvedColors().first()).copy(alpha = 0.14f),
                            ObsidianBlack.copy(alpha = 0.5f),
                            SurfaceCard,
                        ),
                    ),
                )
                .padding(vertical = 22.dp, horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Smartphone silhouette frame
            Box(
                modifier = Modifier
                    .width(156.dp)
                    .aspectRatio(9f / 17.5f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(ObsidianBlack),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = R.drawable.studio_phone_backdrop_1798182392853,
                    contentDescription = stringResource(R.string.cd_phone_preview),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(28.dp)),
                )

                // Dark scrim so clock & glowing border pop
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBlack.copy(alpha = 0.36f)),
                )

                // Live animated RGB edge border inside phone silhouette
                EdgeBorderCanvas(
                    config = config,
                    scaleFactor = 0.58f,
                    modifier = Modifier.fillMaxSize(),
                )

                // Minimal camera punch-hole
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.9f)),
                )

                // Ambient OLED clock display
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.preview_clock_sample),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1).sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.preview_date_sample),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SurfaceElevated.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, HairlineBorder),
                    ) {
                        Text(
                            text = if (isOverlayActive) stringResource(R.string.status_overlay_active)
                            else activePresetName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                // Bottom gesture bar pill
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .width(46.dp)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.36f)),
                )
            }
        }
    }
}

@Composable
private fun MasterOverlayCard(
    isRunning: Boolean,
    isMusicOnly: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val accent by animateColorAsState(
        targetValue = if (isRunning) EmeraldReady else MaterialTheme.colorScheme.primary,
        animationSpec = spring(),
        label = "masterAccent",
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isRunning) EmeraldReady.copy(alpha = 0.08f) else SurfaceCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (isRunning) EmeraldReady.copy(alpha = 0.45f) else HairlineBorder,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle(!isRunning) }
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = stringResource(R.string.cd_overlay_switch),
                    tint = accent,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.toggle_overlay_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(
                        when {
                            isRunning && isMusicOnly -> R.string.toggle_overlay_music_desc
                            isRunning -> R.string.toggle_overlay_on_desc
                            else -> R.string.toggle_overlay_off_desc
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = isRunning,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("overlay_toggle_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBlack,
                    checkedTrackColor = EmeraldReady,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = SurfaceElevated,
                ),
            )
        }
    }
}

@Composable
private fun AppTriggerSummaryCard(
    triggerMode: AppTriggerMode,
    enabledCount: Int,
    onManageApps: () -> Unit,
) {
    val isMusicOnly = triggerMode == AppTriggerMode.MUSIC_ONLY
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onManageApps)
            .testTag("app_trigger_summary_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = stringResource(R.string.nav_apps),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = if (isMusicOnly) {
                    stringResource(R.string.trigger_summary_music_only, enabledCount)
                } else {
                    stringResource(R.string.trigger_summary_always_on)
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.trigger_summary_action),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun PermissionChip(
    icon: ImageVector,
    label: String,
    granted: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (granted) EmeraldReady else AmberNotice
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.28f)),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun EffectModeSelectorRow(
    selectedMode: EdgeEffectMode,
    onSelectMode: (EdgeEffectMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        EdgeEffectMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            val bgColor by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else SurfaceCard,
                animationSpec = spring(),
                label = "modeChipBg",
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary else HairlineBorder,
                animationSpec = spring(),
                label = "modeChipBorder",
            )
            val icon = when (mode) {
                EdgeEffectMode.RAINBOW -> Icons.Rounded.AutoAwesome
                EdgeEffectMode.DUAL_FLOW -> Icons.Rounded.Palette
                EdgeEffectMode.BREATHING -> Icons.Rounded.Visibility
                EdgeEffectMode.CHASE -> Icons.Rounded.Bolt
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bgColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectMode(mode) }
                    .testTag("mode_chip_${mode.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = mode.label,
                        tint = if (selected) MaterialTheme.colorScheme.primary else TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onBackground else TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
