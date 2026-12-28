package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.ExportConfig
import com.example.data.ExportEngine
import com.example.data.ExportProgress
import com.example.data.ExportResult
import com.example.data.VideoProject
import com.example.data.displayThumbUri
import com.example.ui.components.RenameProjectModal
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioModalShell
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.theme.AccentGradient
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

private enum class WorkspaceMobileTab { CHAT, EDITOR }

/**
 * Mirrors #workspaceViewEl from index.html:
 * - Wide screens (>= 840.dp): side-by-side Chat + Timeline Editor split view
 * - Compact screens (< 840.dp): full-height pane switching via #wsMobileTabsEl (Chat | Editor)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val project by viewModel.currentProject.collectAsStateWithLifecycle()
    val openExportRequested by viewModel.openExportRequested.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(WorkspaceMobileTab.CHAT) }
    var showRenameModal by remember { mutableStateOf(false) }
    var showScriptsModal by remember { mutableStateOf(false) }
    var showExportModal by remember { mutableStateOf(false) }
    val imeVisible = WindowInsets.isImeVisible

    LaunchedEffect(openExportRequested) {
        if (openExportRequested) {
            showExportModal = true
            viewModel.clearOpenExportRequest()
        }
    }

    val openProjectEvent by viewModel.openProjectEvent.collectAsStateWithLifecycle()
    LaunchedEffect(openProjectEvent) {
        if (!openProjectEvent.isNullOrBlank()) {
            activeTab = WorkspaceMobileTab.CHAT
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding(),
    ) {
        val isWide = maxWidth >= 840.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            ) {
                WorkspaceChatPane(
                    viewModel = viewModel,
                    project = project,
                    onBack = onBack,
                    onRenameClick = { showRenameModal = true },
                    onOpenScripts = { showScriptsModal = true },
                    isChatVisible = true,
                    modifier = Modifier
                        .weight(0.4f)
                        .fillMaxHeight(),
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(palette.line),
                )
                WorkspaceTimelinePane(
                    viewModel = viewModel,
                    project = project,
                    showMobileBack = false,
                    onBack = onBack,
                    onExportClick = { showExportModal = true },
                    modifier = Modifier
                        .weight(0.6f)
                        .fillMaxHeight(),
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .then(
                            if (imeVisible) {
                                Modifier.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    when (activeTab) {
                        WorkspaceMobileTab.CHAT -> WorkspaceChatPane(
                            viewModel = viewModel,
                            project = project,
                            onBack = onBack,
                            onRenameClick = { showRenameModal = true },
                            onOpenScripts = { showScriptsModal = true },
                            isChatVisible = true,
                        )
                        WorkspaceMobileTab.EDITOR -> WorkspaceTimelinePane(
                            viewModel = viewModel,
                            project = project,
                            showMobileBack = true,
                            onBack = onBack,
                            onExportClick = { showExportModal = true },
                        )
                    }
                }

                // Exact #wsMobileTabsEl (Chat | Editor) — collapsed while IME keyboard is active so chat input stays flush above keyboard
                if (!imeVisible) {
                    HorizontalDivider(thickness = 1.dp, color = palette.navBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.navBg)
                            .navigationBarsPadding()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WsMobileTabButton(
                            label = "Chat",
                            icon = StudioIcons.Chat,
                            active = activeTab == WorkspaceMobileTab.CHAT,
                            onClick = { activeTab = WorkspaceMobileTab.CHAT },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ws_tab_chat"),
                        )
                        WsMobileTabButton(
                            label = "Editor",
                            icon = StudioIcons.Film,
                            active = activeTab == WorkspaceMobileTab.EDITOR,
                            onClick = { activeTab = WorkspaceMobileTab.EDITOR },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ws_tab_editor"),
                        )
                    }
                }
            }
        }
    }

    if (showRenameModal) {
        RenameProjectModal(
            currentName = project.title,
            onRename = { viewModel.renameProject(project.id, it) },
            onDismiss = { showRenameModal = false },
        )
    }

    if (showScriptsModal) {
        ScriptsAndNotesPage(
            viewModel = viewModel,
            project = project,
            onClose = { showScriptsModal = false },
        )
    }

    if (showExportModal) {
        ExportVideoModal(
            project = project,
            onRenameClick = { showRenameModal = true },
            onToast = { viewModel.showToast(it) },
            onDismiss = { showExportModal = false },
        )
    }
}

@Composable
private fun WsMobileTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    val tint = if (active) palette.navActiveTxt else palette.navInactiveTxt
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) palette.navActiveBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp, color = tint)
    }
}

@Composable
private fun ExportVideoModal(
    project: VideoProject,
    onRenameClick: () -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedHeight by remember { mutableIntStateOf(720) }
    var selectedFps by remember { mutableIntStateOf(30) }
    var highBitrate by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<ExportProgress?>(null) }
    var result by remember { mutableStateOf<ExportResult?>(null) }
    var savedToGallery by remember { mutableStateOf(false) }
    var exportJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            exportJob?.cancel()
        }
    }

    val totalSec = (project.clips.maxOfOrNull { it.startTimeMs + it.durationMs } ?: project.durationMs).coerceAtLeast(3000L) / 1000.0
    val (estW, estH) = remember(project.aspectRatio, selectedHeight) {
        ExportEngine.resolveDimensions(project.aspectRatio, selectedHeight)
    }
    val previewThumb = remember(project.clips) {
        project.clips.firstOrNull { it.displayThumbUri() != null }?.displayThumbUri()
    }
    val estSizeMb = remember(estW, estH, selectedFps, highBitrate, totalSec) {
        val baseMbps = when {
            estW * estH >= 1920 * 1080 -> 9.0
            estW * estH >= 1280 * 720 -> 5.5
            else -> 3.2
        }
        val mbps = if (highBitrate) baseMbps * 1.45 else baseMbps
        ((mbps / 8.0) * totalSec).coerceAtLeast(0.2)
    }

    StudioModalShell(
        title = "Export Video",
        onDismiss = {
            if (isExporting) {
                exportJob?.cancel()
                isExporting = false
            }
            onDismiss()
        },
    ) {
        // Preview header card with inline Rename Project button
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.line),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(AccentGradient)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (previewThumb != null) {
                        AsyncImage(
                            model = previewThumb,
                            contentDescription = project.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            StudioIcons.Film,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xCC020617))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    ) {
                        Text(project.aspectRatio, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = project.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.txt,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        IconButton(
                            onClick = onRenameClick,
                            enabled = !isExporting,
                            modifier = Modifier.testTag("export_rename_project_btn"),
                        ) {
                            Icon(
                                StudioIcons.Edit,
                                contentDescription = "Rename project",
                                tint = if (isExporting) palette.mut.copy(alpha = 0.4f) else palette.acc,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Text(
                        text = "${estW}×${estH} · ${String.format(Locale.US, "%.1f", totalSec)}s · ~${String.format(Locale.US, "%.1f", estSizeMb)} MB",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.mut,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (!isExporting && result == null) {
            Text("Resolution", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.mut)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(720 to "720p HD", 1080 to "1080p FHD").forEach { (h, label) ->
                    val active = selectedHeight == h
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) palette.acc.copy(alpha = 0.2f) else palette.card,
                        border = BorderStroke(1.dp, if (active) palette.acc else palette.line),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable { selectedHeight = h }
                            .testTag("export_res_$h"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (active) palette.acc else palette.txt)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Frame Rate", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.mut)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(24, 30).forEach { fps ->
                            val active = selectedFps == fps
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) palette.acc.copy(alpha = 0.2f) else palette.card,
                                border = BorderStroke(1.dp, if (active) palette.acc else palette.line),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable { selectedFps = fps }
                                    .testTag("export_fps_$fps"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("$fps fps", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) palette.acc else palette.txt)
                                }
                            }
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Quality", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.mut)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(false to "Std", true to "High").forEach { (isHigh, label) ->
                            val active = highBitrate == isHigh
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) palette.acc.copy(alpha = 0.2f) else palette.card,
                                border = BorderStroke(1.dp, if (active) palette.acc else palette.line),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable { highBitrate = isHigh }
                                    .testTag("export_quality_${label.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) palette.acc else palette.txt)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Exports smooth H.264 MP4 on-device with exact frame decoding, color grades, masks, crop, keyframes, captions, and AAC audio passthrough.",
                fontSize = 11.5.sp,
                color = palette.mut,
                lineHeight = 16.sp,
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("export_close_btn"),
                ) {
                    Text("Cancel", fontWeight = FontWeight.Bold, color = palette.txt)
                }
                StudioPrimaryButton(
                    label = "Export MP4",
                    icon = StudioIcons.Download,
                    onClick = {
                        isExporting = true
                        result = null
                        savedToGallery = false
                        progress = ExportProgress("Preparing H.264 encoder", 0.02f, 0, 1, "Initializing surface & tracks")
                        exportJob = scope.launch {
                            try {
                                val res = ExportEngine.exportProjectToMp4(
                                    context = context,
                                    project = project,
                                    config = ExportConfig(heightPx = selectedHeight, fps = selectedFps, highBitrate = highBitrate),
                                    onProgress = { p -> progress = p },
                                )
                                result = res
                                savedToGallery = res.savedToMoviesUri != null
                                if (res.ok) onToast(if (res.savedToMoviesUri != null) "Saved to Movies/Video-Editor-AI!" else "Export complete!") else onToast("Export failed")
                            } catch (_: CancellationException) {
                                progress = null
                                onToast("Export cancelled")
                            } finally {
                                isExporting = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("export_start_btn"),
                )
            }
        } else if (isExporting) {
            val p = progress
            val pct = ((p?.progress ?: 0f) * 100f).toInt().coerceIn(0, 100)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.acc.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = p?.stage ?: "Rendering MP4",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.txt,
                            )
                            Text(
                                text = p?.phaseDetail?.ifBlank { "Encoding smooth timeline output" } ?: "Encoding smooth timeline output",
                                fontSize = 11.5.sp,
                                color = palette.mut,
                            )
                        }
                        Text(
                            text = "$pct%",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            color = palette.acc,
                        )
                    }
                    // Smooth gradient progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.line),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((p?.progress ?: 0.02f).coerceIn(0.02f, 1f))
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(AccentGradient)),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Keep app open while exporting",
                            fontSize = 11.sp,
                            color = palette.mut,
                        )
                        val eta = p?.etaSeconds ?: -1
                        Text(
                            text = if (eta >= 0) "~${eta}s left" else "Calculating ETA…",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.acc,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(
                    onClick = { exportJob?.cancel() },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("export_cancel_btn"),
                ) {
                    Text("Cancel Export", fontWeight = FontWeight.Bold, color = Color(0xFFFB7185))
                }
            }
        } else {
            val res = result!!
            if (res.ok && res.file != null) {
                val sizeMb = res.fileSizeBytes / (1024.0 * 1024.0)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF10B981).copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "MP4 Ready · ${res.width}×${res.height} · ${String.format(Locale.US, "%.2f", sizeMb)} MB",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF34D399),
                        )
                        Text(
                            text = res.audioNote,
                            fontSize = 11.5.sp,
                            color = palette.txt.copy(alpha = 0.85f),
                            lineHeight = 16.sp,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            runCatching { ExportEngine.openVideo(context, res.file) }
                                .onFailure { onToast("No video player found") }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_play_btn"),
                    ) {
                        Icon(StudioIcons.Play, contentDescription = "Play video", modifier = Modifier.size(16.dp), tint = palette.txt)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play", fontWeight = FontWeight.Bold, color = palette.txt, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching { ExportEngine.shareVideo(context, res.file, project.title) }
                                .onFailure { onToast("Share failed: ${it.message}") }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_share_btn"),
                    ) {
                        Icon(StudioIcons.Share, contentDescription = "Share video", modifier = Modifier.size(16.dp), tint = palette.txt)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share", fontWeight = FontWeight.Bold, color = palette.txt, maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioPrimaryButton(
                        label = if (savedToGallery) "Saved to Movies" else "Save to Movies",
                        enabled = !savedToGallery,
                        onClick = {
                            scope.launch {
                                val saved = ExportEngine.saveToGallery(context, res.file, project.title)
                                if (saved.isSuccess) {
                                    savedToGallery = true
                                    onToast("Saved to Movies/Video-Editor-AI")
                                } else {
                                    onToast("Gallery save failed: ${saved.exceptionOrNull()?.message}")
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("export_save_gallery_btn"),
                    )
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold, color = palette.txt)
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFB7185).copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = res.error.ifBlank { "Export failed on this device." },
                        fontSize = 12.5.sp,
                        color = Color(0xFFFB7185),
                        modifier = Modifier.padding(12.dp),
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Close", fontWeight = FontWeight.Bold, color = palette.txt)
                    }
                    StudioPrimaryButton(
                        label = "Try Again",
                        onClick = { result = null },
                        modifier = Modifier.testTag("export_retry_btn"),
                    )
                }
            }
        }
    }
}
