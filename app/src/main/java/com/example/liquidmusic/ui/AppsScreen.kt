package com.example.liquidmusic.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.liquidmusic.AppFilterSettings
import com.example.liquidmusic.AppTriggerMode
import com.example.liquidmusic.EdgeCatalog
import com.example.liquidmusic.InstalledAppInfo
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextSecondary

@Composable
fun AppsScreen(
    uiState: EdgeUiState,
    onSetTriggerMode: (AppTriggerMode) -> Unit,
    onToggleApp: (String, Boolean) -> Unit,
    onBatchToggleApps: (Collection<String>, Boolean) -> Unit,
    onSetAppColor: (String, Long?) -> Unit,
    onRequestMediaAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    var showOnlyMusic by remember { mutableStateOf(true) }
    var colorDialogApp by remember { mutableStateOf<InstalledAppInfo?>(null) }

    val filteredApps = remember(uiState.installedApps, showOnlyMusic, searchQuery) {
        val query = searchQuery.trim().lowercase()
        uiState.installedApps.filter { app ->
            val matchesFilter = !showOnlyMusic || app.isMusicApp
            val matchesQuery = query.isEmpty() ||
                app.label.lowercase().contains(query) ||
                app.packageName.lowercase().contains(query)
            matchesFilter && matchesQuery
        }
    }

    val enabledInFilterCount = remember(filteredApps, uiState.appFilter.enabledPackages) {
        filteredApps.count { it.packageName in uiState.appFilter.enabledPackages }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.apps_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.apps_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Music Only vs Always On segmented selector
            item {
                TriggerModeSelector(
                    selectedMode = uiState.appFilter.triggerMode,
                    onSelect = { mode ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetTriggerMode(mode)
                    },
                )
            }

            // Notification / Media Listener Access Banner when missing
            if (!uiState.permissions.hasMediaListenerAccess &&
                uiState.appFilter.triggerMode == AppTriggerMode.MUSIC_ONLY
            ) {
                item {
                    MediaAccessBanner(onGrant = onRequestMediaAccess)
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.apps_search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = TextSecondary,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apps_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = HairlineBorder,
                        focusedContainerColor = SurfaceCard,
                        unfocusedContainerColor = SurfaceCard,
                    ),
                )
            }

            // Filter chips + bulk Select All / Clear actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppFilterChip(
                            label = stringResource(R.string.apps_filter_music),
                            icon = Icons.Rounded.MusicNote,
                            selected = showOnlyMusic,
                            testTag = "filter_music_apps",
                            onClick = { showOnlyMusic = true },
                        )
                        AppFilterChip(
                            label = stringResource(R.string.apps_filter_all),
                            icon = Icons.Rounded.Apps,
                            selected = !showOnlyMusic,
                            testTag = "filter_all_apps",
                            onClick = { showOnlyMusic = false },
                        )
                    }

                    Text(
                        text = stringResource(R.string.apps_selected_count, uiState.appFilter.enabledPackages.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            if (filteredApps.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        val allSelected = enabledInFilterCount == filteredApps.size
                        TextButton(
                            onClick = {
                                onBatchToggleApps(filteredApps.map { it.packageName }, !allSelected)
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("apps_batch_toggle_button"),
                        ) {
                            Text(
                                text = stringResource(
                                    if (allSelected) R.string.apps_clear_all
                                    else R.string.apps_select_all,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            if (uiState.isLoadingApps) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = stringResource(R.string.apps_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else if (filteredApps.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = stringResource(R.string.apps_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(
                                    if (searchQuery.isNotBlank()) R.string.apps_empty_search_desc
                                    else R.string.apps_empty_music_desc,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (showOnlyMusic && searchQuery.isBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                FilledTonalButton(
                                    onClick = { showOnlyMusic = false },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text(text = stringResource(R.string.apps_filter_all))
                                }
                            }
                        }
                    }
                }
            } else {
                items(filteredApps, key = { it.packageName }) { app ->
                    val enabled = app.packageName in uiState.appFilter.enabledPackages
                    val isPlaying = app.packageName in uiState.playingPackages
                    val customColor = uiState.appFilter.appCustomColors[app.packageName]

                    AppRuleCard(
                        app = app,
                        enabled = enabled,
                        isPlaying = isPlaying,
                        customColor = customColor,
                        onToggle = { next ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleApp(app.packageName, next)
                        },
                        onCustomizeColor = { colorDialogApp = app },
                    )
                }
            }
        }
    }

    colorDialogApp?.let { app ->
        AppColorDialog(
            app = app,
            currentColor = uiState.appFilter.appCustomColors[app.packageName],
            onSelectColor = { color ->
                onSetAppColor(app.packageName, color)
                colorDialogApp = null
            },
            onDismiss = { colorDialogApp = null },
        )
    }
}

@Composable
private fun TriggerModeSelector(
    selectedMode: AppTriggerMode,
    onSelect: (AppTriggerMode) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TriggerSegment(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.trigger_mode_music),
                icon = Icons.Rounded.GraphicEq,
                selected = selectedMode == AppTriggerMode.MUSIC_ONLY,
                testTag = "trigger_mode_music_only",
                onClick = { onSelect(AppTriggerMode.MUSIC_ONLY) },
            )
            TriggerSegment(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.trigger_mode_all),
                icon = Icons.Rounded.Apps,
                selected = selectedMode == AppTriggerMode.ALWAYS_ON,
                testTag = "trigger_mode_always_on",
                onClick = { onSelect(AppTriggerMode.ALWAYS_ON) },
            )
        }
    }
}

@Composable
private fun TriggerSegment(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent,
        animationSpec = spring(),
        label = "segmentBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else TextSecondary,
        animationSpec = spring(),
        label = "segmentContent",
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) else null,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
            )
        }
    }
}

@Composable
private fun MediaAccessBanner(
    onGrant: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AmberNotice.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, AmberNotice.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AmberNotice.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = stringResource(R.string.apps_media_access_title),
                    tint = AmberNotice,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.apps_media_access_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.apps_media_access_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onGrant,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("apps_grant_media_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = AmberNotice.copy(alpha = 0.24f),
                    contentColor = AmberNotice,
                ),
            ) {
                Text(
                    text = stringResource(R.string.perm_action_grant),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun AppFilterChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) SurfaceElevated else SurfaceCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else HairlineBorder,
        ),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else TextSecondary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onBackground else TextSecondary,
            )
        }
    }
}

@Composable
private fun AppRuleCard(
    app: InstalledAppInfo,
    enabled: Boolean,
    isPlaying: Boolean,
    customColor: Long?,
    onToggle: (Boolean) -> Unit,
    onCustomizeColor: () -> Unit,
) {
    val iconBitmap = remember(app.packageName, app.icon) {
        app.icon?.let { drawableToBitmap(it, 96) }?.asImageBitmap()
    }
    val borderAccent = when {
        isPlaying && enabled -> EmeraldReady.copy(alpha = 0.6f)
        customColor != null && enabled -> Color(customColor).copy(alpha = 0.5f)
        enabled -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        else -> HairlineBorder
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (enabled) SurfaceElevated else SurfaceCard,
        border = BorderStroke(1.dp, borderAccent),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onToggle(!enabled) }
            .testTag("app_card_${app.packageName}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBlack),
                contentAlignment = Alignment.Center,
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = stringResource(R.string.cd_app_icon),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    Icon(
                        imageVector = if (app.isMusicApp) Icons.Rounded.MusicNote else Icons.Rounded.Apps,
                        contentDescription = stringResource(R.string.cd_app_icon),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isPlaying) {
                        MiniBadge(
                            text = stringResource(R.string.apps_badge_playing),
                            color = EmeraldReady,
                        )
                    } else if (app.isMusicApp) {
                        MiniBadge(
                            text = stringResource(R.string.apps_badge_music),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (customColor != null) {
                        MiniBadge(
                            text = stringResource(R.string.apps_badge_custom_color),
                            color = Color(customColor),
                        )
                    }
                }
            }

            IconButton(
                onClick = onCustomizeColor,
                modifier = Modifier.testTag("app_color_${app.packageName}"),
            ) {
                if (customColor != null) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(customColor))
                            .border(1.5.dp, Color.White, CircleShape),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = stringResource(R.string.cd_app_color),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("app_switch_${app.packageName}"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBlack,
                    checkedTrackColor = if (customColor != null) Color(customColor) else MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = ObsidianBlack.copy(alpha = 0.6f),
                ),
            )
        }
    }
}

@Composable
private fun MiniBadge(
    text: String,
    color: Color,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun AppColorDialog(
    app: InstalledAppInfo,
    currentColor: Long?,
    onSelectColor: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    val swatches = remember(app.suggestedAccentColor) {
        buildList {
            app.suggestedAccentColor?.let { add(it) }
            addAll(EdgeCatalog.customSwatches)
        }.distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.apps_color_dialog_title, app.label),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = stringResource(R.string.apps_color_dialog_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    swatches.forEach { argb ->
                        val selected = currentColor == argb
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { onSelectColor(argb) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = ObsidianBlack,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (app.suggestedAccentColor != null) {
                    Button(
                        onClick = { onSelectColor(app.suggestedAccentColor) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(app.suggestedAccentColor),
                            contentColor = ObsidianBlack,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.apps_color_use_brand),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                OutlinedButton(
                    onClick = { onSelectColor(null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                ) {
                    Text(
                        text = stringResource(R.string.apps_color_use_studio),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp),
            ) {
                Text(text = stringResource(R.string.dialog_cancel))
            }
        },
    )
}

private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}
