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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppUpdateInstallPhase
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

    val lifecycleOwner = LocalLifecycleOwner.current
    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.onReturnFromUnknownSourcesSettings()
    }

    DisposableEffect(lifecycleOwner, updateState.installPhase) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                updateState.installPhase == AppUpdateInstallPhase.NEEDS_UNKNOWN_SOURCES_PERMISSION
            ) {
                viewModel.onReturnFromUnknownSourcesSettings()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(updateState.installPhase, updateState.autoPromptedUnknownSources, updateState.showInstallModal) {
        if (!updateState.showInstallModal &&
            updateState.installPhase == AppUpdateInstallPhase.NEEDS_UNKNOWN_SOURCES_PERMISSION &&
            !updateState.autoPromptedUnknownSources
        ) {
            viewModel.markUnknownSourcesPrompted()
            runCatching {
                unknownSourcesLauncher.launch(AppUpdateManager.createUnknownSourcesSettingsIntent(context))
            }
        }
    }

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

                        if (rel != null) {
                            val hasApk = !rel.apkDownloadUrl.isNullOrBlank()
                            val isBusyInstall = updateState.installPhase == AppUpdateInstallPhase.DOWNLOADING ||
                                updateState.installPhase == AppUpdateInstallPhase.VERIFYING ||
                                updateState.installPhase == AppUpdateInstallPhase.INSTALLING
                            Button(
                                onClick = {
                                    viewModel.startInAppUpdateInstall(showModal = false)
                                },
                                enabled = hasApk && !isBusyInstall,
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
                                    text = when {
                                        isBusyInstall -> "Installing…"
                                        !hasApk -> "No APK Asset"
                                        updateState.hasUpdate -> "Update ${rel.versionTag}"
                                        else -> "Reinstall ${rel.versionTag}"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Dedicated In-App Installation Progress Section (never bounces to GitHub)
                    if (updateState.installPhase != AppUpdateInstallPhase.IDLE && rel != null) {
                        val phase = updateState.installPhase
                        val pct = (updateState.downloadProgress * 100f).toInt().coerceIn(0, 100)
                        val dlStr = AppUpdateManager.formatByteSize(updateState.downloadedBytes).ifBlank { "0.0 MB" }
                        val totStr = AppUpdateManager.formatByteSize(updateState.totalBytes)
                        val accentBar = when {
                            phase == AppUpdateInstallPhase.FAILED -> Color(0xFFEF4444)
                            updateState.signatureMismatch -> Color(0xFFF59E0B)
                            else -> Color(0xFF10B981)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.optionBg,
                            border = BorderStroke(1.dp, accentBar.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("updates_inline_install_section"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = when (phase) {
                                            AppUpdateInstallPhase.DOWNLOADING -> "Downloading ${rel.versionTag} in-app"
                                            AppUpdateInstallPhase.VERIFYING -> "Verifying APK & signature"
                                            AppUpdateInstallPhase.NEEDS_UNKNOWN_SOURCES_PERMISSION -> "Permission required to install"
                                            AppUpdateInstallPhase.READY_TO_INSTALL -> "Verified & ready to install"
                                            AppUpdateInstallPhase.INSTALLING -> "Installing ${rel.versionTag}…"
                                            AppUpdateInstallPhase.INSTALLED -> "Update installed!"
                                            AppUpdateInstallPhase.FAILED -> if (updateState.signatureMismatch) "Signature conflict" else "Install failed"
                                            AppUpdateInstallPhase.IDLE -> ""
                                        },
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.txt,
                                    )
                                    val showPct = phase == AppUpdateInstallPhase.DOWNLOADING && updateState.totalBytes > 0L
                                    if (showPct || phase == AppUpdateInstallPhase.READY_TO_INSTALL || phase == AppUpdateInstallPhase.INSTALLED) {
                                        Text(
                                            text = if (phase == AppUpdateInstallPhase.DOWNLOADING) "$pct%" else "100%",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = accentBar,
                                        )
                                    }
                                }

                                // 3-step visual tracker
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    val step1Done = phase != AppUpdateInstallPhase.DOWNLOADING && phase != AppUpdateInstallPhase.FAILED
                                    val step2Done = phase == AppUpdateInstallPhase.READY_TO_INSTALL ||
                                        phase == AppUpdateInstallPhase.NEEDS_UNKNOWN_SOURCES_PERMISSION ||
                                        phase == AppUpdateInstallPhase.INSTALLING ||
                                        phase == AppUpdateInstallPhase.INSTALLED
                                    val step3Done = phase == AppUpdateInstallPhase.INSTALLED
                                    listOf(
                                        Triple("1. Download", phase == AppUpdateInstallPhase.DOWNLOADING, step1Done),
                                        Triple("2. Verify", phase == AppUpdateInstallPhase.VERIFYING, step2Done),
                                        Triple("3. Install", phase == AppUpdateInstallPhase.INSTALLING, step3Done),
                                    ).forEach { (label, active, done) ->
                                        val chipColor = when {
                                            done -> Color(0xFF10B981)
                                            active -> palette.acc
                                            else -> palette.mut
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = chipColor.copy(alpha = if (done || active) 0.16f else 0.08f),
                                            border = BorderStroke(1.dp, chipColor.copy(alpha = if (done || active) 0.5f else 0.2f)),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = if (done) "✓ ${label.substringAfter(". ")}" else label,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = chipColor,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }

                                val indeterminate = (phase == AppUpdateInstallPhase.DOWNLOADING && updateState.totalBytes <= 0L) ||
                                    phase == AppUpdateInstallPhase.VERIFYING ||
                                    phase == AppUpdateInstallPhase.INSTALLING
                                if (indeterminate) {
                                    LinearProgressIndicator(
                                        color = accentBar,
                                        trackColor = palette.card,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .testTag("updates_inline_progress_bar"),
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        progress = {
                                            when (phase) {
                                                AppUpdateInstallPhase.FAILED -> 0f
                                                AppUpdateInstallPhase.INSTALLED -> 1f
                                                else -> updateState.downloadProgress.coerceIn(0f, 1f)
                                            }
                                        },
                                        color = accentBar,
                                        trackColor = palette.card,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .testTag("updates_inline_progress_bar"),
                                    )
                                }

                                val sizeText = if (totStr.isNotBlank()) "$dlStr / $totStr" else dlStr
                                Text(
                                    text = when (phase) {
                                        AppUpdateInstallPhase.DOWNLOADING -> "Downloading package ($sizeText)…"
                                        AppUpdateInstallPhase.FAILED -> updateState.installError ?: "Update failed."
                                        else -> updateState.installStatusMessage.ifBlank { "Working inside app…" }
                                    },
                                    fontSize = 11.5.sp,
                                    color = if (phase == AppUpdateInstallPhase.FAILED) Color(0xFFEF4444) else palette.mut,
                                    lineHeight = 16.sp,
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    when (phase) {
                                        AppUpdateInstallPhase.DOWNLOADING -> {
                                            OutlinedButton(
                                                onClick = { viewModel.dismissInstallModal() },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Text("Cancel", fontSize = 12.sp, color = palette.mut)
                                            }
                                        }
                                        AppUpdateInstallPhase.NEEDS_UNKNOWN_SOURCES_PERMISSION -> {
                                            Button(
                                                onClick = {
                                                    runCatching {
                                                        unknownSourcesLauncher.launch(AppUpdateManager.createUnknownSourcesSettingsIntent(context))
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color.Black),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f).height(48.dp),
                                            ) {
                                                Text("Allow From This Source", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        AppUpdateInstallPhase.READY_TO_INSTALL -> {
                                            Button(
                                                onClick = { viewModel.launchDownloadedApkInstaller() },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color.White),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f).height(48.dp),
                                            ) {
                                                Text("Install Now", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        AppUpdateInstallPhase.FAILED -> {
                                            if (updateState.signatureMismatch) {
                                                Button(
                                                    onClick = {
                                                        runCatching { context.startActivity(AppUpdateManager.createAppInfoIntent(context)) }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color.Black),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.weight(1f).height(48.dp),
                                                ) {
                                                    Text("Open App Info (Uninstall Once)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            Button(
                                                onClick = { viewModel.startInAppUpdateInstall(showModal = false) },
                                                colors = ButtonDefaults.buttonColors(containerColor = palette.acc, contentColor = Color.White),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.height(48.dp),
                                            ) {
                                                Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        AppUpdateInstallPhase.INSTALLED -> {
                                            TextButton(onClick = { viewModel.dismissInstallModal() }) {
                                                Text("Done", fontSize = 12.sp, color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        else -> Unit
                                    }
                                }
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = { viewModel.openReleaseUpdate() },
                                modifier = Modifier.testTag("updates_release_page_btn"),
                            ) {
                                Icon(StudioIcons.Link, contentDescription = null, tint = palette.mut, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("View release notes on GitHub", color = palette.mut, fontSize = 11.5.sp)
                            }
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
