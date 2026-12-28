package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.DownloadMediaMode
import com.example.data.SUPPORTED_SOCIAL_PLATFORMS
import com.example.data.SocialDownloadTask
import com.example.data.SocialDownloadTaskStatus
import com.example.data.SocialDownloaderEngine
import com.example.data.StudioRuntime
import com.example.data.TrackType
import com.example.data.YtDlpUpdatePhase
import com.example.data.formatMediaBytes
import com.example.data.formatMediaDuration
import com.example.ui.components.StudioGhostButton
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.UrlImportModal
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.launch
import java.io.File

private enum class DownloaderFilter(val key: String, val label: String) {
    ALL("all", "All"),
    ACTIVE("active", "Downloading"),
    DONE("done", "Completed"),
    FAILED("failed", "Failed"),
    VIDEO("video", "Video"),
    AUDIO("audio", "Audio"),
}

/**
 * Full-bleed Seal-inspired Social Media Video & Audio Downloader page
 * styled in Video-Editor-AI's dark/cyan studio palette.
 */
@Composable
fun SocialDownloaderScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit,
    onOpenInEditor: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val isOnline by StudioRuntime.networkMonitor.isOnline.collectAsStateWithLifecycle()
    val ytStatus by SocialDownloaderEngine.ytDlpStatus.collectAsStateWithLifecycle()
    val prefs by SocialDownloaderEngine.preferences.collectAsStateWithLifecycle()
    val tasks by SocialDownloaderEngine.tasks.collectAsStateWithLifecycle()

    var filter by remember { mutableStateOf(DownloaderFilter.ALL) }
    var showAddModal by remember { mutableStateOf(false) }
    var showPlatformsDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val filteredTasks = remember(tasks, filter) {
        when (filter) {
            DownloaderFilter.ALL -> tasks
            DownloaderFilter.ACTIVE -> tasks.filter { it.isActive }
            DownloaderFilter.DONE -> tasks.filter { it.status == SocialDownloadTaskStatus.COMPLETED }
            DownloaderFilter.FAILED -> tasks.filter {
                it.status == SocialDownloadTaskStatus.FAILED || it.status == SocialDownloadTaskStatus.CANCELED
            }
            DownloaderFilter.VIDEO -> tasks.filter { it.mode == DownloadMediaMode.VIDEO }
            DownloaderFilter.AUDIO -> tasks.filter { it.mode == DownloadMediaMode.AUDIO }
        }
    }

    val activeCount = remember(tasks) { tasks.count { it.isActive } }
    val completedCount = remember(tasks) { tasks.count { it.status == SocialDownloadTaskStatus.COMPLETED } }

    fun importTaskIntoEditor(task: SocialDownloadTask) {
        val uri = SocialDownloaderEngine.taskFileUri(task) ?: run {
            viewModel.showToast("File is missing on device")
            return
        }
        val isAudio = task.mode == DownloadMediaMode.AUDIO
        val durMs = if (task.durationSec > 0) task.durationSec * 1000L else if (isAudio) 10000L else 6000L
        viewModel.createNewProject(
            title = task.title.take(32).ifBlank { "Downloaded Clip" },
            folder = "Social",
            aspectRatio = "9:16",
        )
        viewModel.addImportedWebMediaClip(
            name = task.title.take(36),
            kind = if (isAudio) "audio" else "video",
            localUri = uri,
            durationMs = durMs,
        )
        viewModel.showToast("Opened \"${task.title.take(24)}\" in Editor")
        onOpenInEditor()
    }

    fun shareTaskFile(task: SocialDownloadTask) {
        runCatching {
            val f = File(task.outputPath)
            require(f.exists())
            val contentUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            val mime = if (task.mode == DownloadMediaMode.AUDIO) "audio/*" else "video/*"
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Share media"))
        }.onFailure {
            viewModel.showToast("Could not share file")
        }
    }

    Scaffold(
        containerColor = palette.bg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddModal = true },
                containerColor = Color(0xFF14B8A6),
                contentColor = Color(0xFF042F2E),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("downloader_fab_add"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = "New download", modifier = Modifier.size(20.dp))
                    Text("Download", fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg)
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("downloader_back_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.txt)
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Text(
                        text = "Social Downloader",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.txt,
                        maxLines = 1,
                    )
                    Text(
                        text = if (ytStatus.version.isNotBlank()) {
                            "yt-dlp ${ytStatus.version} · ${ytStatus.channel.label}" + if (activeCount > 0) " · $activeCount active" else ""
                        } else ytStatus.message,
                        fontSize = 11.sp,
                        color = Color(0xFF2DD4BF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = { showPlatformsDialog = true },
                    modifier = Modifier.testTag("downloader_platforms_btn"),
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = "Supported platforms", tint = palette.txt)
                }
                IconButton(
                    onClick = { showSettingsDialog = true },
                    modifier = Modifier.testTag("downloader_settings_btn"),
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Downloader settings", tint = palette.txt)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp, top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Live yt-dlp status & auto-update banner
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.cardSolid,
                            border = BorderStroke(1.dp, palette.line),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val accent = when (ytStatus.updatePhase) {
                                    YtDlpUpdatePhase.UPDATING, YtDlpUpdatePhase.CHECKING, YtDlpUpdatePhase.INITIALIZING -> Color(0xFF38BDF8)
                                    YtDlpUpdatePhase.ERROR -> Color(0xFFEF4444)
                                    YtDlpUpdatePhase.UPDATED -> Color(0xFF10B981)
                                    else -> Color(0xFF14B8A6)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ytStatus.message,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.txt,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (prefs.autoUpdateOnOpen) "Auto-checks yt-dlp on every app open · $completedCount saved"
                                        else "Auto-update disabled · $completedCount saved",
                                        fontSize = 10.5.sp,
                                        color = palette.mut,
                                    )
                                }
                                Surface(
                                    onClick = { scope.launch { SocialDownloaderEngine.checkAndUpdateYtDlp(context) } },
                                    shape = RoundedCornerShape(9.dp),
                                    color = accent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                    modifier = Modifier.heightIn(min = 40.dp).testTag("downloader_update_ytdlp_btn"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp)) {
                                        Text(
                                            text = if (ytStatus.updatePhase == YtDlpUpdatePhase.UPDATING) "Updating…" else "Update",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = accent,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Supported platforms horizontal strip
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            SUPPORTED_SOCIAL_PLATFORMS.take(12).forEach { p ->
                                Surface(
                                    onClick = { showPlatformsDialog = true },
                                    shape = RoundedCornerShape(999.dp),
                                    color = p.badgeColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, p.badgeColor.copy(alpha = 0.35f)),
                                    modifier = Modifier.heightIn(min = 36.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                                        Text(p.name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.txt)
                                    }
                                }
                            }
                            Surface(
                                onClick = { showPlatformsDialog = true },
                                shape = RoundedCornerShape(999.dp),
                                color = palette.inputBg,
                                border = BorderStroke(1.dp, palette.line),
                                modifier = Modifier.heightIn(min = 36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                                    Text("+1,000 more", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2DD4BF))
                                }
                            }
                        }
                    }

                    // Seal V2-style filter chips
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DownloaderFilter.entries.forEach { f ->
                                val sel = filter == f
                                val count = when (f) {
                                    DownloaderFilter.ALL -> tasks.size
                                    DownloaderFilter.ACTIVE -> activeCount
                                    DownloaderFilter.DONE -> completedCount
                                    DownloaderFilter.FAILED -> tasks.count {
                                        it.status == SocialDownloadTaskStatus.FAILED || it.status == SocialDownloadTaskStatus.CANCELED
                                    }
                                    DownloaderFilter.VIDEO -> tasks.count { it.mode == DownloadMediaMode.VIDEO }
                                    DownloaderFilter.AUDIO -> tasks.count { it.mode == DownloadMediaMode.AUDIO }
                                }
                                Surface(
                                    onClick = { filter = f },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (sel) Color(0xFF14B8A6) else palette.cardSolid,
                                    border = BorderStroke(1.dp, if (sel) Color(0xFF14B8A6) else palette.line),
                                    modifier = Modifier.heightIn(min = 42.dp).testTag("downloader_filter_${f.key}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                                        Text(
                                            text = if (count > 0) "${f.label} ($count)" else f.label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (sel) Color(0xFF042F2E) else palette.txt,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filteredTasks.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.cardSolid,
                                border = BorderStroke(1.dp, palette.line),
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x2014B8A6)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, tint = Color(0xFF2DD4BF), modifier = Modifier.size(28.dp))
                                    }
                                    Text(
                                        text = if (tasks.isEmpty()) "Save videos & audio from 1,000+ sites"
                                        else "No ${filter.label.lowercase()} downloads",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.txt,
                                    )
                                    Text(
                                        text = "Paste a link from YouTube, TikTok, Instagram, X, Facebook, Reddit, Twitch, Vimeo, SoundCloud, or Bilibili to download offline and edit directly on your timeline.",
                                        fontSize = 12.sp,
                                        color = palette.mut,
                                        lineHeight = 18.sp,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        StudioPrimaryButton(
                                            label = "Paste & Download",
                                            icon = StudioIcons.Download,
                                            onClick = { showAddModal = true },
                                        )
                                        StudioGhostButton(
                                            label = "Supported Sites",
                                            icon = StudioIcons.Globe,
                                            onClick = { showPlatformsDialog = true },
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredTasks, key = { it.id }) { task ->
                            DownloaderVideoCard(
                                task = task,
                                onEdit = { importTaskIntoEditor(task) },
                                onExtractAudio = {
                                    scope.launch {
                                        viewModel.showToast("Extracting audio from video…")
                                        SocialDownloaderEngine.extractAudioFromVideoTask(context, task)
                                            .onSuccess { viewModel.showToast("Extracted M4A to Download/V-E-AI Social Downloads/Audio") }
                                            .onFailure { viewModel.showToast(it.message ?: "Audio extraction failed") }
                                    }
                                },
                                onSaveGallery = {
                                    scope.launch {
                                        SocialDownloaderEngine.saveToDeviceGallery(context, task)
                                            .onSuccess { viewModel.showToast(it) }
                                            .onFailure { viewModel.showToast(it.message ?: "Export failed") }
                                    }
                                },
                                onShare = { shareTaskFile(task) },
                                onCopyUrl = {
                                    clipboard.setText(AnnotatedString(task.url))
                                    viewModel.showToast("Link copied")
                                },
                                onCancel = { SocialDownloaderEngine.cancelTask(context, task.id) },
                                onRetry = { SocialDownloaderEngine.retryTask(context, task.id) },
                                onDelete = {
                                    SocialDownloaderEngine.deleteTask(context, task.id, deleteFile = true)
                                    viewModel.showToast("Removed download")
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddModal) {
        UrlImportModal(
            isOnline = isOnline,
            onAttachTextToChat = { title, _, _ -> viewModel.showToast("Saved context for \"$title\"") },
            onAddMediaToTimeline = { name, kind, localUri, durMs ->
                viewModel.createNewProject(title = name.take(32), folder = "Social", aspectRatio = "9:16")
                viewModel.addImportedWebMediaClip(name, kind, localUri, durMs)
                onOpenInEditor()
            },
            onShowToast = { viewModel.showToast(it) },
            onDismiss = { showAddModal = false },
        )
    }

    if (showPlatformsDialog) {
        SupportedPlatformsDialog(onDismiss = { showPlatformsDialog = false })
    }

    if (showSettingsDialog) {
        DownloaderSettingsDialog(
            prefs = prefs,
            ytStatus = ytStatus,
            onUpdatePrefs = { SocialDownloaderEngine.updatePreferences(context, it) },
            onCheckUpdate = { ch -> scope.launch { SocialDownloaderEngine.checkAndUpdateYtDlp(context, ch) } },
            onClearCompleted = {
                SocialDownloaderEngine.clearCompleted(context)
                viewModel.showToast("Cleared completed history")
            },
            onDismiss = { showSettingsDialog = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloaderVideoCard(
    task: SocialDownloadTask,
    onEdit: () -> Unit,
    onExtractAudio: () -> Unit,
    onSaveGallery: () -> Unit,
    onShare: () -> Unit,
    onCopyUrl: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val thumbModel = task.localThumbPath?.takeIf { File(it).exists() } ?: task.thumbnailUrl

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSolid,
        border = BorderStroke(1.dp, palette.line),
        modifier = Modifier.fillMaxWidth().testTag("downloader_card_${task.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 16:9 media preview header (Seal VideoCardV2 style)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(
                        Brush.linearGradient(
                            if (task.mode == DownloadMediaMode.AUDIO) listOf(Color(0xFF0F293A), Color(0xFF064E3B))
                            else listOf(Color(0xFF10182B), Color(0xFF1E293B)),
                        ),
                    ),
            ) {
                if (thumbModel != null) {
                    AsyncImage(
                        model = thumbModel,
                        contentDescription = task.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = if (task.mode == DownloadMediaMode.AUDIO) Icons.Rounded.Audiotrack else Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = Color(0x882DD4BF),
                        modifier = Modifier.align(Alignment.Center).size(44.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xCC060913))),
                )
                // Platform badge
                Text(
                    text = task.platformName,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xCC0F172A))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                )
                // Format pill
                Text(
                    text = "${task.qualityLabel} · ${task.ext.uppercase()}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2DD4BF),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xCC042F2E))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                )
                // Duration / file size pill
                val cornerMeta = buildString {
                    val d = formatMediaDuration(task.durationSec)
                    val s = formatMediaBytes(task.fileSizeBytes)
                    if (d.isNotBlank()) append(d)
                    if (d.isNotBlank() && s.isNotBlank()) append(" · ")
                    if (s.isNotBlank()) append(s)
                }
                if (cornerMeta.isNotBlank()) {
                    Text(
                        text = cornerMeta,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xCC000000))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = task.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.txt,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 19.sp,
                        )
                        if (task.uploader.isNotBlank()) {
                            Text(task.uploader, fontSize = 11.5.sp, color = palette.mut, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    when (task.status) {
                        SocialDownloadTaskStatus.COMPLETED -> Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = Color(0xFF10B981), modifier = Modifier.size(20.dp))
                        SocialDownloadTaskStatus.FAILED -> Icon(Icons.Rounded.ErrorOutline, contentDescription = "Failed", tint = palette.dangerText, modifier = Modifier.size(20.dp))
                        else -> {}
                    }
                }

                Text(
                    text = if (task.errorMessage.isNotBlank()) task.errorMessage else task.statusLine,
                    fontSize = 11.5.sp,
                    color = if (task.status == SocialDownloadTaskStatus.FAILED) palette.dangerText else Color(0xFF2DD4BF),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                AnimatedVisibility(visible = task.isActive) {
                    if (task.progress > 0f) {
                        LinearProgressIndicator(
                            progress = { task.progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                            color = Color(0xFF14B8A6),
                            trackColor = palette.line,
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                            color = Color(0xFF14B8A6),
                            trackColor = palette.line,
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (task.status == SocialDownloadTaskStatus.COMPLETED) {
                        Surface(
                            onClick = onEdit,
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF14B8A6),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = Color(0xFF042F2E), modifier = Modifier.size(16.dp))
                                Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF042F2E))
                            }
                        }
                        if (task.mode == DownloadMediaMode.VIDEO) {
                            IconButton(onClick = onExtractAudio) {
                                Icon(Icons.Rounded.Audiotrack, contentDescription = "Extract audio M4A", tint = Color(0xFF2DD4BF), modifier = Modifier.size(19.dp))
                            }
                        }
                        IconButton(onClick = onSaveGallery) {
                            Icon(Icons.Rounded.SaveAlt, contentDescription = "Save to Movies or Music", tint = palette.txt, modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = onShare) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share file", tint = palette.txt, modifier = Modifier.size(19.dp))
                        }
                    } else if (task.isActive) {
                        IconButton(onClick = onCancel) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel download", tint = palette.dangerText, modifier = Modifier.size(20.dp))
                        }
                    } else {
                        IconButton(onClick = onRetry) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Retry download", tint = Color(0xFF2DD4BF), modifier = Modifier.size(20.dp))
                        }
                    }
                    IconButton(onClick = onCopyUrl) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy link", tint = palette.mut, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete download", tint = palette.mut, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }
    }
}
