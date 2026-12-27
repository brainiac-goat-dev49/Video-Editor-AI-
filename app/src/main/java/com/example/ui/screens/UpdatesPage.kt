package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppUpdateManager
import com.example.ui.components.ChatMarkdownText
import com.example.ui.components.StudioIcons
import com.example.ui.theme.AccentGradient
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import java.text.DateFormat
import java.util.Date

@Composable
fun UpdatesPage(
    viewModel: EditorViewModel,
    isWideScreen: Boolean,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    var hasNotifPerm by remember { mutableStateOf(AppUpdateManager.hasNotificationPermission(context)) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotifPerm = granted || AppUpdateManager.hasNotificationPermission(context)
        if (granted) {
            viewModel.setUpdateNotificationsEnabled(true)
            viewModel.showToast("Update notifications enabled")
        } else {
            viewModel.showToast("Notification permission denied — in-app update cards still active")
        }
    }

    fun requestNotifIfNeededAndCheck() {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            updateState.notificationsEnabled &&
            !AppUpdateManager.hasNotificationPermission(context)
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.checkForUpdates(manual = true)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = if (isWideScreen) 24.dp else 16.dp,
                end = if (isWideScreen) 24.dp else 16.dp,
                top = 18.dp,
                bottom = if (isWideScreen) 48.dp else 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.card)
                            .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                            .clickable(onClick = onBack)
                            .testTag("updates_back_btn"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(StudioIcons.Back, contentDescription = "Back", tint = palette.txt, modifier = Modifier.size(18.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Brush.linearGradient(AccentGradient)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(StudioIcons.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "App Updates",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.txt,
                            letterSpacing = (-0.4).sp,
                        )
                        val shortSig = AppUpdateManager.shortFingerprint(updateState.installedCertSha256)
                        Text(
                            "v${updateState.installedVersion} (Build ${updateState.installedVersionCode}) · Sig $shortSig",
                            fontSize = 12.sp,
                            color = palette.mut,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Status Banner Card
            item {
                val rel = updateState.latestRelease
                val accent = when {
                    updateState.hasUpdate -> Color(0xFF10B981)
                    updateState.errorMessage != null -> Color(0xFFF59E0B)
                    else -> palette.acc
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.card)
                        .border(1.dp, if (updateState.hasUpdate) Color(0x6610B981) else palette.line, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                            ) {
                                Text(
                                    text = when {
                                        updateState.isChecking -> "Checking GitHub..."
                                        updateState.hasUpdate -> "New Update Available"
                                        rel != null -> "Up to Date"
                                        updateState.hasChecked -> "No Releases Found"
                                        else -> "Ready to Check"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = when {
                                    updateState.hasUpdate && rel != null -> "${rel.title} (${rel.versionTag})"
                                    rel != null -> "Installed v${updateState.installedVersion} · Latest ${rel.versionTag}"
                                    else -> "Installed version v${updateState.installedVersion}"
                                },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.txt,
                            )
                            val checkedStr = if (updateState.lastCheckedAt > 0L) {
                                "Last checked ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(updateState.lastCheckedAt))}"
                            } else {
                                "Checks public GitHub releases directly from your device"
                            }
                            Text(checkedStr, fontSize = 12.sp, color = palette.mut)
                        }
                        if (updateState.isChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp,
                                color = palette.acc,
                            )
                        }
                    }

                    if (!updateState.errorMessage.isNullOrBlank()) {
                        Text(
                            text = updateState.errorMessage.orEmpty(),
                            fontSize = 12.sp,
                            color = Color(0xFFF59E0B),
                            lineHeight = 17.sp,
                        )
                    }

                    val relCert = rel?.certSha256
                    if (rel != null && relCert != null) {
                        val isMismatch = updateState.signatureMismatch
                        val sigColor = if (isMismatch) Color(0xFFF59E0B) else Color(0xFF10B981)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = sigColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, sigColor.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = if (isMismatch) {
                                        "Signing key mismatch detected"
                                    } else {
                                        "Signature matches — safe in-place update"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sigColor,
                                )
                                Text(
                                    text = if (isMismatch) {
                                        "Installed ${AppUpdateManager.shortFingerprint(updateState.installedCertSha256)} vs release ${AppUpdateManager.shortFingerprint(relCert)}. " +
                                            "Android blocks updating across different keys (\"package conflicts with an existing package\"). Uninstall this old copy once before installing, or build both with the same debug.keystore."
                                    } else {
                                        "Both APKs use signing key ${AppUpdateManager.shortFingerprint(relCert)} (${context.packageName})."
                                    },
                                    fontSize = 11.sp,
                                    color = palette.mut,
                                    lineHeight = 15.sp,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { requestNotifIfNeededAndCheck() },
                            enabled = !updateState.isChecking,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (updateState.hasUpdate) palette.optionBg else palette.acc,
                                contentColor = if (updateState.hasUpdate) palette.txt else Color.White,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("updates_check_btn"),
                        ) {
                            Icon(StudioIcons.Regen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                if (updateState.isChecking) "Checking..." else "Check GitHub",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        OutlinedButton(
                            onClick = { viewModel.simulateTestUpdate() },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.line),
                            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = palette.txt),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("updates_simulate_btn"),
                        ) {
                            Text("Simulate", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }

                        if (updateState.hasUpdate || rel != null) {
                            Button(
                                onClick = {
                                    if (updateState.hasUpdate) {
                                        viewModel.startInAppUpdateInstall()
                                    } else {
                                        viewModel.openReleaseUpdate()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (updateState.hasUpdate) Color(0xFF10B981) else palette.acc,
                                    contentColor = Color.White,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.5f)
                                    .height(48.dp)
                                    .testTag("updates_install_btn"),
                            ) {
                                Icon(StudioIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    if (updateState.hasUpdate) "Install ${rel?.versionTag.orEmpty()}" else "Open Release",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (!isOnline) {
                        Text(
                            "Offline right now — auto-check runs when your connection returns.",
                            fontSize = 12.sp,
                            color = Color(0xFFF59E0B),
                        )
                    }
                }
            }

            // Release Changelog & Asset Card
            val rel = updateState.latestRelease
            if (rel != null) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.card)
                            .border(1.dp, palette.line, RoundedCornerShape(18.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Release Notes · ${rel.versionTag}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                            if (rel.publishedAt.isNotBlank()) {
                                Text(rel.publishedAt.take(10), fontSize = 11.5.sp, color = palette.mut)
                            }
                        }
                        if (!rel.apkName.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.optionBg)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "Package: ${rel.apkName}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.txt,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val sz = AppUpdateManager.formatByteSize(rel.apkSizeBytes)
                                if (sz.isNotBlank()) {
                                    Text(sz, fontSize = 11.5.sp, color = palette.acc, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        val normalizedNotes = remember(rel.changelog) {
                            rel.changelog
                                .replace(Regex("(?:<!|<)--[\\s\\S]*?-->"), "")
                                .replace(Regex("(?m)^\\s*[•▪▸]\\s+"), "- ")
                                .trim()
                                .ifBlank { "No changelog notes included with this release." }
                        }
                        ChatMarkdownText(
                            markdown = normalizedNotes,
                            textColor = palette.txt,
                            mutedColor = palette.mut,
                            accentColor = palette.acc,
                            isLight = palette.isLight,
                            onOpenUrl = { url ->
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        },
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(
                            onClick = { viewModel.openReleaseUpdate() },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.line),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("updates_release_page_btn"),
                        ) {
                            Icon(StudioIcons.Link, contentDescription = null, tint = palette.txt, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open GitHub Release & APK Download", color = palette.txt, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Notification & Auto-Check Preferences
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.card)
                        .border(1.dp, palette.line, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Update Preferences", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Check automatically on launch", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.txt)
                            Text("Silently queries GitHub Releases when online.", fontSize = 12.sp, color = palette.mut)
                        }
                        Switch(
                            checked = updateState.autoCheckEnabled,
                            onCheckedChange = { viewModel.setAutoUpdateCheck(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = palette.acc),
                            modifier = Modifier.testTag("updates_auto_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("System update notifications", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.txt)
                            Text(
                                if (hasNotifPerm) "Shows a notification card when a newer version ships."
                                else "Grant notification permission or use the Home update banner.",
                                fontSize = 12.sp,
                                color = palette.mut,
                            )
                        }
                        Switch(
                            checked = updateState.notificationsEnabled,
                            onCheckedChange = { next ->
                                if (next && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !AppUpdateManager.hasNotificationPermission(context)) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.setUpdateNotificationsEnabled(next)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = palette.acc),
                            modifier = Modifier.testTag("updates_notify_switch"),
                        )
                    }
                }
            }
        }
    }
}
