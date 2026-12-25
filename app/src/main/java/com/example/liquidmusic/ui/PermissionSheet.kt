package com.example.liquidmusic.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionSheet(
    permissions: OverlayPermissionState,
    showMediaStep: Boolean,
    onRequestOverlay: () -> Unit,
    onRequestMediaAccess: () -> Unit,
    onRequestNotification: () -> Unit,
    onStartOverlay: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceCard,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.perm_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.perm_sheet_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            PermissionStepCard(
                icon = Icons.Rounded.Layers,
                title = stringResource(R.string.perm_step_overlay_title),
                description = stringResource(R.string.perm_step_overlay_desc),
                granted = permissions.canDrawOverlays,
                actionTestTag = "grant_overlay_button",
                onGrant = onRequestOverlay,
            )

            if (showMediaStep) {
                PermissionStepCard(
                    icon = Icons.Rounded.GraphicEq,
                    title = stringResource(R.string.perm_step_media_title),
                    description = stringResource(R.string.perm_step_media_desc),
                    granted = permissions.hasMediaListenerAccess,
                    actionTestTag = "grant_media_button",
                    onGrant = onRequestMediaAccess,
                )
            }

            PermissionStepCard(
                icon = Icons.Rounded.NotificationsActive,
                title = stringResource(R.string.perm_step_notif_title),
                description = stringResource(R.string.perm_step_notif_desc),
                granted = permissions.hasNotificationPermission,
                actionTestTag = "grant_notif_button",
                onGrant = onRequestNotification,
            )

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = onStartOverlay,
                enabled = permissions.canDrawOverlays,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_overlay_confirm_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    text = stringResource(R.string.perm_action_start),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("stay_preview_button"),
            ) {
                Text(
                    text = stringResource(R.string.perm_action_later),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PermissionStepCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    actionTestTag: String,
    onGrant: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (granted) EmeraldReady.copy(alpha = 0.4f) else HairlineBorder,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (granted) EmeraldReady.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                    contentDescription = title,
                    tint = if (granted) EmeraldReady else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (granted) {
                Text(
                    text = stringResource(R.string.perm_action_granted),
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldReady,
                )
            } else {
                FilledTonalButton(
                    onClick = onGrant,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(actionTestTag),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        contentColor = MaterialTheme.colorScheme.primary,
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
}
