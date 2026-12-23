package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppPermissionsHelper
import com.example.ui.theme.LocalStudioPalette

/**
 * Transparent Permissions & Data Access Consent Dialog so the user always sees
 * why each permission is used and explicitly grants access before any feature uses it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PermissionsConsentModal(
    onStatusUpdated: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalStudioPalette.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val status = remember(refreshTick) { AppPermissionsHelper.getStatus(context) }

    val multiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        AppPermissionsHelper.markReviewed(context)
        refreshTick++
        onStatusUpdated()
    }

    val singleMicLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        AppPermissionsHelper.markReviewed(context)
        refreshTick++
        onStatusUpdated()
    }

    val singleNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        AppPermissionsHelper.markReviewed(context)
        refreshTick++
        onStatusUpdated()
    }

    StudioModalShell(
        title = "Permissions & Data Access",
        onDismiss = {
            AppPermissionsHelper.markReviewed(context)
            onDismiss()
        },
    ) {
        Text(
            text = "Video-Editor-AI only accesses hardware or files you approve. Projects, scripts, downloaded voice models, and your BYOK Gemini key stay locally on your device.",
            fontSize = 12.5.sp,
            color = palette.mut,
            lineHeight = 18.sp,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PermissionRowItem(
                icon = StudioIcons.Mic,
                title = "Microphone (RECORD_AUDIO)",
                desc = "Only active when you tap Dictate or STT in Voiceover and Auto Captions.",
                granted = status.micGranted,
                buttonLabel = if (status.micGranted) "Allowed" else "Allow Mic",
                onAction = {
                    if (status.micGranted) {
                        AppPermissionsHelper.openAppSettings(context)
                    } else {
                        singleMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
            )

            if (status.notificationsRequiredOnOs) {
                PermissionRowItem(
                    icon = StudioIcons.Bell,
                    title = "Notifications (POST_NOTIFICATIONS)",
                    desc = "Alerts you when a new release arrives on GitHub so you can update in one tap.",
                    granted = status.notificationsGranted,
                    buttonLabel = if (status.notificationsGranted) "Allowed" else "Allow Alerts",
                    onAction = {
                        if (status.notificationsGranted) {
                            AppPermissionsHelper.openAppSettings(context)
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            singleNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )
            } else {
                PermissionRowItem(
                    icon = StudioIcons.Bell,
                    title = "Notifications",
                    desc = "Update alerts use your Android system notification channel without extra prompts on this Android version.",
                    granted = true,
                    buttonLabel = "Active",
                    onAction = { AppPermissionsHelper.openAppSettings(context) },
                )
            }

            PermissionRowItem(
                icon = StudioIcons.Film,
                title = "Photos, Videos, Audio & Scripts (Scoped Pickers)",
                desc = "Uses Android Photo Picker & System File Picker — zero broad storage access; the app can only read items you explicitly pick.",
                granted = true,
                buttonLabel = "Per-File",
                onAction = { AppPermissionsHelper.openAppSettings(context) },
            )

            PermissionRowItem(
                icon = StudioIcons.Globe,
                title = "Network & Offline First",
                desc = "Used only when you run BYOK Gemini AI, web/YouTube import, offline model downloads, or update checks.",
                granted = true,
                buttonLabel = "Ready",
                onAction = { AppPermissionsHelper.openAppSettings(context) },
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!status.allRuntimeGranted) {
                StudioPrimaryButton(
                    label = "Grant Required Permissions",
                    icon = StudioIcons.Check,
                    onClick = {
                        multiLauncher.launch(AppPermissionsHelper.runtimePermissionsToRequest())
                    },
                    modifier = Modifier.testTag("perm_grant_all_btn"),
                )
            }
            StudioGhostButton(
                label = "App Settings",
                icon = StudioIcons.Sliders,
                compact = true,
                onClick = { AppPermissionsHelper.openAppSettings(context) },
                modifier = Modifier.testTag("perm_open_settings_btn"),
            )
            StudioPrimaryButton(
                label = if (status.allRuntimeGranted) "Done" else "Continue",
                onClick = {
                    AppPermissionsHelper.markReviewed(context)
                    onStatusUpdated()
                    onDismiss()
                },
                modifier = Modifier.testTag("perm_continue_btn"),
            )
        }
    }
}

@Composable
private fun PermissionRowItem(
    icon: ImageVector,
    title: String,
    desc: String,
    granted: Boolean,
    buttonLabel: String,
    onAction: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val badgeBg = if (granted) Color(0x1F10B981) else Color(0x1FF59E0B)
    val badgeBorder = if (granted) Color(0x5510B981) else Color(0x55F59E0B)
    val badgeFg = if (granted) Color(0xFF10B981) else Color(0xFFF59E0B)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(palette.optionBg)
            .border(1.dp, palette.line, RoundedCornerShape(13.dp))
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.acc.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = palette.acc, modifier = Modifier.size(16.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.txt)
            Text(desc, fontSize = 11.sp, color = palette.mut, lineHeight = 15.sp)
        }
        Surface(
            onClick = onAction,
            shape = RoundedCornerShape(9.dp),
            color = badgeBg,
            border = BorderStroke(1.dp, badgeBorder),
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = buttonLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeFg,
                )
            }
        }
    }
}

/**
 * Contextual disclosure shown right before requesting Microphone access.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MicrophoneRationaleDialog(
    featureName: String,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    StudioModalShell(
        title = "Microphone Permission Needed",
        onDismiss = onDismiss,
    ) {
        Text(
            text = "Video-Editor-AI needs Microphone (RECORD_AUDIO) access only while you actively use $featureName. Audio is processed on-device and never recorded in the background.",
            fontSize = 13.sp,
            color = palette.mut,
            lineHeight = 19.sp,
        )
        Spacer(modifier = Modifier.height(14.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StudioPrimaryButton(
                label = "Allow Microphone",
                icon = StudioIcons.Mic,
                onClick = onAllow,
                modifier = Modifier.testTag("mic_rationale_allow_btn"),
            )
            StudioGhostButton(
                label = "App Settings",
                compact = true,
                onClick = onOpenSettings,
            )
            StudioGhostButton(
                label = "Cancel",
                compact = true,
                onClick = onDismiss,
            )
        }
    }
}
