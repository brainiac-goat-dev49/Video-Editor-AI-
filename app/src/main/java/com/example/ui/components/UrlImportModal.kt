package com.example.ui.components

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.AudioFormatOption
import com.example.data.DownloadMediaMode
import com.example.data.SUPPORTED_SOCIAL_PLATFORMS
import com.example.data.SocialDownloadTask
import com.example.data.SocialDownloadTaskStatus
import com.example.data.SocialDownloaderEngine
import com.example.data.SocialVideoInfo
import com.example.data.VideoQualityOption
import com.example.data.WebAndMediaTools
import com.example.data.WebSearchResult
import com.example.data.YtDlpUpdatePhase
import com.example.data.detectSocialPlatform
import com.example.data.formatMediaBytes
import com.example.data.formatMediaDuration
import com.example.data.isDirectMediaUrl
import com.example.ui.theme.LocalStudioPalette
import kotlinx.coroutines.launch

/**
 * Rebuilt Social Video & Audio Downloader modal powered by yt-dlp + FFmpeg
 * (Seal's engine), supporting 1,000+ platforms with quality/format picking,
 * live download queue, AI analysis bundle handoff, and Web Search.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UrlImportModal(
    isOnline: Boolean,
    onAttachTextToChat: (title: String, url: String, content: String) -> Unit,
    onAddMediaToTimeline: (name: String, kind: String, localUri: String, durationMs: Long) -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpenFullDownloader: (() -> Unit)? = null,
    onAddTaskWithSubtitles: ((name: String, kind: String, localUri: String, durationMs: Long, subtitlePath: String) -> Unit)? = null,
    initialUrl: String = "",
    initialMode: DownloadMediaMode? = null,
) {
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val ytStatus by SocialDownloaderEngine.ytDlpStatus.collectAsStateWithLifecycle()
    val prefs by SocialDownloaderEngine.preferences.collectAsStateWithLifecycle()
    val allTasks by SocialDownloaderEngine.tasks.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf("dl") } // dl | queue | search
    var urlInput by remember(initialUrl) { mutableStateOf(initialUrl.trim()) }
    var searchInput by remember { mutableStateOf("") }
    var mode by remember(initialMode) { mutableStateOf(initialMode ?: prefs.defaultMode) }
    var selectedVideoQ by remember { mutableStateOf(prefs.defaultVideoQuality) }
    var selectedAudioFmt by remember { mutableStateOf(prefs.defaultAudioFormat) }
    var selectedFormatId by remember { mutableStateOf("") }
    var embedSubs by remember { mutableStateOf(prefs.downloadSubtitles) }
    var selectedSubLang by remember { mutableStateOf("en") }
    var embedThumb by remember { mutableStateOf(prefs.embedThumbnail) }

    var isFetching by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var probedInfo by remember { mutableStateOf<SocialVideoInfo?>(null) }
    var searchResults by remember { mutableStateOf<List<WebSearchResult>>(emptyList()) }

    val detectedPlatform = remember(urlInput) { detectSocialPlatform(urlInput) }
    val activeCount = remember(allTasks) { allTasks.count { it.isActive } }

    fun fetchInfo(raw: String) {
        if (!isOnline) {
            errorMsg = "Connect to the internet to fetch video/audio details."
            return
        }
        val clean = raw.trim()
        if (clean.isEmpty()) {
            errorMsg = "Paste a link from YouTube, TikTok, Instagram, X, Reddit, SoundCloud, or any supported site."
            return
        }
        isFetching = true
        errorMsg = null
        probedInfo = null
        selectedFormatId = ""
        scope.launch {
            val res = SocialDownloaderEngine.fetchMediaInfo(context, clean)
            isFetching = false
            res.onSuccess { info ->
                probedInfo = info
                urlInput = info.url
                if (info.subtitleLanguages.isNotEmpty() && selectedSubLang !in info.subtitleLanguages) {
                    selectedSubLang = info.subtitleLanguages.first()
                }
            }.onFailure { err ->
                errorMsg = err.message?.take(160) ?: "Could not inspect this link."
            }
        }
    }

    LaunchedEffect(initialUrl, isOnline) {
        val cleanInit = initialUrl.trim()
        if (cleanInit.isNotBlank() && isOnline) {
            fetchInfo(cleanInit)
        }
    }

    fun startDownload(raw: String, info: SocialVideoInfo? = probedInfo) {
        if (!isOnline) {
            onShowToast("Connect to the internet to download media")
            return
        }
        val clean = raw.trim()
        if (clean.isEmpty()) {
            errorMsg = "Paste a social media or direct media link first."
            return
        }
        errorMsg = null
        SocialDownloaderEngine.enqueueDownload(
            context = context,
            url = info?.url ?: clean,
            title = info?.title.orEmpty(),
            uploader = info?.uploader.orEmpty(),
            platformName = info?.platformName.orEmpty(),
            thumbnailUrl = info?.thumbnailUrl,
            durationSec = info?.durationSec ?: 0,
            mode = mode,
            videoQuality = selectedVideoQ,
            audioFormat = selectedAudioFmt,
            explicitFormatId = selectedFormatId,
            embedSubtitles = embedSubs,
            subtitleLang = selectedSubLang,
            embedThumbnail = embedThumb,
            embedMetadata = prefs.embedMetadata,
        )
        onShowToast(if (mode == DownloadMediaMode.AUDIO) "Audio download started" else "Video download started")
        activeTab = "queue"
    }

    fun addTaskToEditor(task: SocialDownloadTask) {
        val uri = SocialDownloaderEngine.taskFileUri(task) ?: run {
            onShowToast("File not found on device")
            return
        }
        val kind = if (task.mode == DownloadMediaMode.AUDIO) "audio" else "video"
        val durMs = if (task.durationSec > 0) task.durationSec * 1000L else if (kind == "audio") 8000L else 6000L
        if (onAddTaskWithSubtitles != null) {
            onAddTaskWithSubtitles(task.title.take(36), kind, uri, durMs, task.subtitlePath)
        } else {
            onAddMediaToTimeline(task.title.take(36), kind, uri, durMs)
        }
        onShowToast("Imported \"${task.title.take(24)}\"")
        onDismiss()
    }

    fun runSearch() {
        if (!isOnline) {
            errorMsg = "You're offline. Connect to search the web."
            return
        }
        val clean = searchInput.trim()
        if (clean.isEmpty()) return
        isFetching = true
        errorMsg = null
        scope.launch {
            val list = WebAndMediaTools.searchWeb(clean, maxResults = 6)
            isFetching = false
            searchResults = list
            if (list.isEmpty()) errorMsg = "No results found for \"$clean\"."
        }
    }

    StudioModalShell(title = "Social Video Downloader", onDismiss = onDismiss) {
        // yt-dlp engine status bar + open full page button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(palette.inputBg)
                .border(1.dp, palette.line, RoundedCornerShape(11.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val dotColor = when (ytStatus.updatePhase) {
                YtDlpUpdatePhase.UPDATING, YtDlpUpdatePhase.INITIALIZING, YtDlpUpdatePhase.CHECKING -> Color(0xFF38BDF8)
                YtDlpUpdatePhase.ERROR -> Color(0xFFEF4444)
                else -> Color(0xFF14B8A6)
            }
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ytStatus.message,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.txt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "1,000+ sites · Video & Audio · Auto-updates on launch",
                    fontSize = 9.5.sp,
                    color = palette.mut,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                onClick = { scope.launch { SocialDownloaderEngine.checkAndUpdateYtDlp(context) } },
                shape = RoundedCornerShape(8.dp),
                color = Color(0x1F14B8A6),
                border = BorderStroke(1.dp, Color(0x5514B8A6)),
                modifier = Modifier.size(48.dp).testTag("dl_modal_check_ytdlp_btn"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Sync,
                        contentDescription = "Check yt-dlp update",
                        tint = Color(0xFF2DD4BF),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            if (onOpenFullDownloader != null) {
                Surface(
                    onClick = {
                        onDismiss()
                        onOpenFullDownloader()
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0x226366F1),
                    border = BorderStroke(1.dp, Color(0x556366F1)),
                    modifier = Modifier.size(48.dp).testTag("dl_modal_open_full_btn"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.OpenInFull,
                            contentDescription = "Open Downloader page",
                            tint = Color(0xFFA5B4FC),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Segmented tabs: Download | Queue | Web Search
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.inputBg)
                .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                "dl" to "Download",
                "queue" to if (activeCount > 0) "Queue ($activeCount)" else "Queue (${allTasks.size})",
                "search" to "Web",
            ).forEach { (key, label) ->
                val sel = activeTab == key
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (sel) palette.acc else Color.Transparent)
                        .clickable { activeTab = key; errorMsg = null }
                        .testTag("dl_modal_tab_$key"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (sel) Color.White else palette.mut,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (activeTab) {
            "dl" -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioInputField(
                        value = urlInput,
                        onValueChange = { urlInput = it; errorMsg = null },
                        placeholder = "Paste YouTube, TikTok, IG, X, Reddit, SoundCloud…",
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("dl_modal_url_input"),
                    )
                    Surface(
                        onClick = {
                            val clipText = clipboard.getText()?.text?.trim().orEmpty()
                            if (clipText.isNotBlank()) {
                                urlInput = clipText
                                errorMsg = null
                                fetchInfo(clipText)
                            } else {
                                onShowToast("Clipboard is empty")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = palette.inputBg,
                        border = BorderStroke(1.dp, palette.line),
                        modifier = Modifier.size(48.dp).testTag("dl_modal_paste_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste link", tint = palette.txt, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Detected platform pill + popular platforms preview strip
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (detectedPlatform != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(detectedPlatform.badgeColor.copy(alpha = 0.22f))
                                .border(1.dp, detectedPlatform.badgeColor.copy(alpha = 0.65f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(
                                "Detected: ${detectedPlatform.name}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.txt,
                            )
                        }
                    } else if (isDirectMediaUrl(urlInput)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x2614B8A6))
                                .border(1.dp, Color(0x6614B8A6), RoundedCornerShape(999.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text("Direct Media Link", fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2DD4BF))
                        }
                    } else {
                        SUPPORTED_SOCIAL_PLATFORMS.take(10).forEach { p ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(p.badgeColor.copy(alpha = 0.14f))
                                    .border(1.dp, p.badgeColor.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(p.name, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = palette.txt)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Mode selector: Video vs Audio
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DownloadMediaMode.entries.forEach { m ->
                        val sel = mode == m
                        val icon = if (m == DownloadMediaMode.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.Audiotrack
                        Surface(
                            onClick = { mode = m; selectedFormatId = "" },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dl_modal_mode_${m.key}"),
                            shape = RoundedCornerShape(11.dp),
                            color = if (sel) Color(0x2814B8A6) else palette.inputBg,
                            border = BorderStroke(1.dp, if (sel) Color(0xFF14B8A6) else palette.line),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Icon(icon, contentDescription = null, tint = if (sel) Color(0xFF2DD4BF) else palette.mut, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    m.label,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sel) Color(0xFF2DD4BF) else palette.txt,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quality / Audio format chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (mode == DownloadMediaMode.VIDEO) {
                        VideoQualityOption.entries.forEach { q ->
                            val sel = selectedFormatId.isBlank() && selectedVideoQ == q
                            Surface(
                                onClick = { selectedVideoQ = q; selectedFormatId = "" },
                                shape = RoundedCornerShape(9.dp),
                                color = if (sel) palette.acc else palette.inputBg,
                                border = BorderStroke(1.dp, if (sel) palette.acc else palette.line),
                                modifier = Modifier.heightIn(min = 40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)) {
                                    Text(q.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else palette.txt)
                                }
                            }
                        }
                    } else {
                        AudioFormatOption.entries.forEach { fmt ->
                            val sel = selectedFormatId.isBlank() && selectedAudioFmt == fmt
                            Surface(
                                onClick = { selectedAudioFmt = fmt; selectedFormatId = "" },
                                shape = RoundedCornerShape(9.dp),
                                color = if (sel) palette.acc else palette.inputBg,
                                border = BorderStroke(1.dp, if (sel) palette.acc else palette.line),
                                modifier = Modifier.heightIn(min = 40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)) {
                                    Text(fmt.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else palette.txt)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Quick toggles: Embed thumbnail & Subtitles (.srt across video & audio)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Embed Cover", fontSize = 11.5.sp, color = palette.mut, fontWeight = FontWeight.SemiBold)
                        Switch(
                            checked = embedThumb,
                            onCheckedChange = { embedThumb = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF14B8A6)),
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Subtitles, null, tint = palette.mut, modifier = Modifier.size(13.dp))
                            Text("Subs (.srt)", fontSize = 11.5.sp, color = palette.mut, fontWeight = FontWeight.SemiBold)
                        }
                        Switch(
                            checked = embedSubs,
                            onCheckedChange = { embedSubs = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF14B8A6)),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Action buttons: Fetch Info + Download Now
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioGhostButton(
                        label = if (isFetching) "Fetching…" else "Preview",
                        icon = StudioIcons.Search,
                        onClick = { if (!isFetching) fetchInfo(urlInput) },
                        modifier = Modifier.weight(1f).testTag("dl_modal_preview_btn"),
                    )
                    StudioPrimaryButton(
                        label = if (mode == DownloadMediaMode.AUDIO) "Download Audio" else "Download Video",
                        icon = StudioIcons.Download,
                        enabled = urlInput.isNotBlank() && isOnline,
                        onClick = { startDownload(urlInput, probedInfo) },
                        modifier = Modifier.weight(1.35f).testTag("dl_modal_download_btn"),
                    )
                }

                if (!errorMsg.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(errorMsg.orEmpty(), fontSize = 11.5.sp, color = palette.dangerText, lineHeight = 16.sp)
                }

                if (isFetching) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF2DD4BF))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Inspecting media formats via yt-dlp…", fontSize = 12.sp, color = palette.mut)
                    }
                }

                probedInfo?.let { info ->
                    Spacer(modifier = Modifier.height(12.dp))
                    ProbedInfoCard(
                        info = info,
                        mode = mode,
                        selectedFormatId = selectedFormatId,
                        selectedSubLang = selectedSubLang,
                        onSelectFormat = { selectedFormatId = if (selectedFormatId == it) "" else it },
                        onSelectSubLang = { lang ->
                            selectedSubLang = lang
                            embedSubs = true
                        },
                        onAnalyzeWithAi = {
                            val summary = buildString {
                                appendLine("Platform: ${info.platformName}")
                                appendLine("Title: ${info.title}")
                                if (info.uploader.isNotBlank()) appendLine("Creator: ${info.uploader}")
                                if (info.durationSec > 0) appendLine("Duration: ${formatMediaDuration(info.durationSec)}")
                                if (info.description.isNotBlank()) appendLine("\n${info.description}")
                            }
                            onAttachTextToChat(info.title, info.url, summary)
                            onShowToast("Sent media details to AI Director")
                            onDismiss()
                        },
                        onOpenExternal = { runCatching { uriHandler.openUri(info.url) } },
                    )
                }
            }

            "queue" -> {
                if (allTasks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.inputBg)
                            .border(1.dp, palette.line, RoundedCornerShape(14.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("No downloads yet. Paste any social link to save videos or audio offline.", fontSize = 12.sp, color = palette.mut)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        allTasks.take(10).forEach { task ->
                            ModalQueueRow(
                                task = task,
                                onAdd = { addTaskToEditor(task) },
                                onCancel = { SocialDownloaderEngine.cancelTask(context, task.id) },
                                onRetry = { SocialDownloaderEngine.retryTask(context, task.id) },
                                onDelete = { SocialDownloaderEngine.deleteTask(context, task.id, deleteFile = true) },
                            )
                        }
                    }
                }
            }

            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StudioInputField(
                        value = searchInput,
                        onValueChange = { searchInput = it; errorMsg = null },
                        placeholder = "Search public videos, articles, or news…",
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    StudioPrimaryButton(
                        label = if (isFetching) "…" else "Go",
                        onClick = { if (!isFetching) runSearch() },
                    )
                }
                if (!errorMsg.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(errorMsg.orEmpty(), fontSize = 11.5.sp, color = palette.dangerText)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    searchResults.forEach { res ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.inputBg)
                                .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(res.title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.txt, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(res.snippet, fontSize = 11.sp, color = palette.mut, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StudioGhostButton(
                                    label = "Open in Downloader",
                                    compact = true,
                                    onClick = {
                                        urlInput = res.url
                                        activeTab = "dl"
                                        fetchInfo(res.url)
                                    },
                                )
                                StudioGhostButton(
                                    label = "Attach to AI",
                                    compact = true,
                                    onClick = {
                                        onAttachTextToChat(res.title, res.url, res.snippet)
                                        onDismiss()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProbedInfoCard(
    info: SocialVideoInfo,
    mode: DownloadMediaMode,
    selectedFormatId: String,
    selectedSubLang: String,
    onSelectFormat: (String) -> Unit,
    onSelectSubLang: (String) -> Unit,
    onAnalyzeWithAi: () -> Unit,
    onOpenExternal: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val relevantFormats = remember(info.formats, mode) {
        if (mode == DownloadMediaMode.AUDIO) info.formats.filter { it.isAudioOnly }
        else info.formats.filter { it.hasVideo }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.inputBg)
            .border(1.dp, palette.line, RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!info.thumbnailUrl.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp)),
            ) {
                AsyncImage(
                    model = info.thumbnailUrl,
                    contentDescription = info.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color(0xAA000000))),
                )
                Text(
                    text = info.platformName,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xCC0F172A))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
                if (info.durationSec > 0) {
                    Text(
                        text = formatMediaDuration(info.durationSec),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(7.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xCC000000))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
        Text(info.title, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (info.uploader.isNotBlank()) {
            Text(info.uploader, fontSize = 11.sp, color = Color(0xFF2DD4BF), fontWeight = FontWeight.SemiBold)
        }
        if (relevantFormats.isNotEmpty()) {
            Text("Specific format (optional)", fontSize = 10.5.sp, color = palette.mut, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                relevantFormats.take(6).forEach { fmt ->
                    val sel = selectedFormatId == fmt.formatId
                    val sz = formatMediaBytes(fmt.fileSizeBytes)
                    Surface(
                        onClick = { onSelectFormat(fmt.formatId) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) Color(0x2814B8A6) else Color.Transparent,
                        border = BorderStroke(1.dp, if (sel) Color(0xFF14B8A6) else palette.line),
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)) {
                            Text(
                                text = if (sz.isNotBlank()) "${fmt.label} · $sz" else fmt.label,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (sel) Color(0xFF2DD4BF) else palette.txt,
                            )
                        }
                    }
                }
            }
        }
        if (info.subtitleLanguages.isNotEmpty()) {
            Text("Available subtitles (.srt)", fontSize = 10.5.sp, color = palette.mut, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                info.subtitleLanguages.take(8).forEach { lang ->
                    val sel = selectedSubLang == lang
                    Surface(
                        onClick = { onSelectSubLang(lang) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) Color(0x286366F1) else Color.Transparent,
                        border = BorderStroke(1.dp, if (sel) Color(0xFF818CF8) else palette.line),
                        modifier = Modifier.heightIn(min = 38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)) {
                            Text(lang, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color(0xFFA5B4FC) else palette.txt)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioGhostButton(label = "Analyze with AI", icon = StudioIcons.Spark, compact = true, onClick = onAnalyzeWithAi)
            StudioGhostButton(label = "Open Source", icon = StudioIcons.Globe, compact = true, onClick = onOpenExternal)
        }
    }
}

@Composable
private fun ModalQueueRow(
    task: SocialDownloadTask,
    onAdd: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.inputBg)
            .border(1.dp, palette.line, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                imageVector = if (task.status == SocialDownloadTaskStatus.COMPLETED) Icons.Rounded.CheckCircle
                else if (task.mode == DownloadMediaMode.AUDIO) Icons.Rounded.Audiotrack
                else Icons.Rounded.Download,
                contentDescription = null,
                tint = if (task.status == SocialDownloadTaskStatus.COMPLETED) Color(0xFF10B981)
                else if (task.status == SocialDownloadTaskStatus.FAILED) palette.dangerText
                else Color(0xFF2DD4BF),
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(task.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${task.platformName} · ${task.qualityLabel} · ${task.statusLine}", fontSize = 10.5.sp, color = palette.mut, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (task.isActive) {
                Surface(onClick = onCancel, shape = CircleShape, color = Color.Transparent, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = palette.mut, modifier = Modifier.size(16.dp))
                    }
                }
            } else if (task.status == SocialDownloadTaskStatus.FAILED || task.status == SocialDownloadTaskStatus.CANCELED) {
                Surface(onClick = onRetry, shape = CircleShape, color = Color.Transparent, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Retry", tint = Color(0xFF2DD4BF), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        if (task.isActive) {
            if (task.progress > 0f) {
                LinearProgressIndicator(
                    progress = { task.progress },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                    color = Color(0xFF14B8A6),
                    trackColor = palette.line,
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                    color = Color(0xFF14B8A6),
                    trackColor = palette.line,
                )
            }
        }
        if (task.status == SocialDownloadTaskStatus.COMPLETED) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioPrimaryButton(label = "Add to Timeline", icon = StudioIcons.Plus, onClick = onAdd, modifier = Modifier.weight(1f))
                StudioGhostButton(label = "Delete", compact = true, onClick = onDelete)
            }
        } else if (task.errorMessage.isNotBlank()) {
            Text(task.errorMessage, fontSize = 10.5.sp, color = palette.dangerText, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
