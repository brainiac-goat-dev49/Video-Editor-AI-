package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.AppPermissionsHelper
import com.example.data.DownloadMediaMode
import com.example.data.ENGINE_ANDROID_STT
import com.example.data.GeminiByokClient
import com.example.data.LocalMediaHelper
import com.example.data.OFFLINE_MODEL_LIBRARY
import com.example.data.SocialDownloadTask
import com.example.data.SocialDownloadTaskStatus
import com.example.data.SocialDownloaderEngine
import com.example.data.StudioDirectories
import com.example.data.VoiceAndSpeechEngine
import com.example.data.WebAndMediaTools
import com.example.data.formatMediaDuration
import com.example.ui.components.MicrophoneRationaleDialog
import com.example.ui.components.StageVideoPreviewSurface
import com.example.ui.components.StudioGhostButton
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioInputField
import com.example.ui.components.StudioModalShell
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.UrlImportModal
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private val CAP_LANGUAGES = listOf("English (en-US)" to "en-US", "Spanish (es-ES)" to "es-ES", "French (fr-FR)" to "fr-FR", "German (de-DE)" to "de-DE", "Hindi (hi-IN)" to "hi-IN", "Japanese (ja-JP)" to "ja-JP", "Portuguese (pt-BR)" to "pt-BR", "Chinese (zh-CN)" to "zh-CN")

private data class CaptionStyleState(
    val presetName: String = "Hormozi Bold",
    val textColorHex: String = "#ffffff",
    val bgHex: String = "rgba(2,6,23,.78)",
    val fontSizeSp: Int = 22,
    val yPercent: Float = 82f,
    val uppercase: Boolean = false,
    val bold: Boolean = true,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoCaptionsScreen(
    viewModel: EditorViewModel,
    isWideScreen: Boolean,
    onBack: () -> Unit,
    onOpenInWorkspace: () -> Unit,
) {
    BackHandler { onBack() }
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val voiceEngine = remember { VoiceAndSpeechEngine(context) }
    val sttSpecs = remember { OFFLINE_MODEL_LIBRARY.filter { it.task == "STT" } }
    var selectedSttModelId by remember {
        mutableStateOf(
            voiceEngine.firstInstalledWhisperModelId()
                ?: voiceEngine.getSelectedSttModelId().takeIf { it != ENGINE_ANDROID_STT }
                ?: sttSpecs.firstOrNull()?.id
                ?: ENGINE_ANDROID_STT,
        )
    }
    var mediaDurationSec by remember { mutableFloatStateOf(0f) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var mediaPlayerReady by remember { mutableStateOf(false) }

    fun releasePreviewPlayer() {
        val mp = mediaPlayer
        mediaPlayer = null
        mediaPlayerReady = false
        if (mp != null) {
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            releasePreviewPlayer()
            voiceEngine.release()
        }
    }

    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val socialTasks by SocialDownloaderEngine.tasks.collectAsStateWithLifecycle()
    var mediaUri by remember { mutableStateOf<String?>(null) }
    var mediaThumbUri by remember { mutableStateOf<String?>(null) }
    var mediaKind by remember { mutableStateOf("video") }
    var mediaTitle by remember { mutableStateOf("Import Video, Audio, Social Link, or SRT") }
    var firstVideoFrameReady by remember(mediaUri) { mutableStateOf(false) }
    var showUrlModal by remember { mutableStateOf(false) }
    var showSocialPicker by remember { mutableStateOf(false) }
    var selectedLangLabel by remember { mutableStateOf(CAP_LANGUAGES.first().first) }
    var selectedLangTag by remember { mutableStateOf(CAP_LANGUAGES.first().second) }
    var scriptText by remember { mutableStateOf("") }
    var aiDirection by remember { mutableStateOf("") }
    var rightTab by remember { mutableIntStateOf(0) } // 0 Lines, 1 Style
    var style by remember { mutableStateOf(CaptionStyleState()) }

    val lines = remember {
        mutableStateListOf<GeminiByokClient.StudioCaptionLine>().apply {
            add(GeminiByokClient.StudioCaptionLine("cap_0", 0f, 3.0f, "Import video/audio, Social link, or tap Transcribe (Whisper)."))
        }
    }

    var isPlaying by remember { mutableStateOf(false) }
    var playSec by remember { mutableFloatStateOf(0f) }
    val totalDurSec = maxOf(mediaDurationSec, lines.maxOfOrNull { it.endSec } ?: 10f).coerceAtLeast(6f)

    var isBusy by remember { mutableStateOf(false) }
    var isDictating by remember { mutableStateOf(false) }
    var showMicRationale by remember { mutableStateOf(false) }
    var statusTxt by remember { mutableStateOf("") }

    fun loadSubtitleFileIfPresent(subPath: String, sourceTitle: String = "") {
        if (subPath.isBlank()) return
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching { File(subPath).takeIf { it.exists() }?.readText().orEmpty() }.getOrDefault("")
            }
            val parsed = parseSrtOrVtt(raw)
            if (!parsed.isNullOrEmpty()) {
                lines.clear()
                lines.addAll(parsed)
                scriptText = parsed.joinToString("\n") { it.text }
                playSec = 0f
                val prefix = if (sourceTitle.isNotBlank()) "Loaded ${parsed.size} subtitles for \"$sourceTitle\"" else "Loaded ${parsed.size} timed subtitles"
                statusTxt = prefix
            }
        }
    }

    // Prepare audio-only MediaPlayer whenever an audio asset is selected;
    // video assets render and play directly inside StageVideoPreviewSurface.
    LaunchedEffect(mediaUri, mediaKind) {
        releasePreviewPlayer()
        val uriStr = mediaUri ?: return@LaunchedEffect
        if (mediaKind != "audio") return@LaunchedEffect
        val mp = runCatching {
            MediaPlayer().apply {
                val u = Uri.parse(uriStr)
                if (u.scheme == "file" || uriStr.startsWith("/")) {
                    setDataSource(u.path ?: uriStr)
                } else {
                    setDataSource(context, u)
                }
                setOnPreparedListener { prepared ->
                    val d = prepared.duration
                    if (d > 200) mediaDurationSec = d / 1000f
                    mediaPlayerReady = true
                }
                setOnCompletionListener {
                    isPlaying = false
                    playSec = 0f
                }
                setOnErrorListener { _, _, _ ->
                    mediaPlayerReady = false
                    true
                }
                prepareAsync()
            }
        }.getOrNull()
        mediaPlayer = mp
    }

    LaunchedEffect(isPlaying, totalDurSec, mediaPlayerReady, mediaKind) {
        val mp = if (mediaKind == "audio") mediaPlayer else null
        if (isPlaying) {
            if (mp != null && mediaPlayerReady) {
                runCatching {
                    val targetMs = (playSec * 1000f).toInt().coerceIn(0, mp.duration.coerceAtLeast(0))
                    if (kotlin.math.abs(mp.currentPosition - targetMs) > 350) {
                        mp.seekTo(targetMs)
                    }
                    if (!mp.isPlaying) mp.start()
                }
            }
            var lastTick = System.currentTimeMillis()
            while (isPlaying) {
                delay(50L)
                if (mp != null && mediaPlayerReady && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    playSec = (mp.currentPosition / 1000f).coerceIn(0f, totalDurSec)
                } else {
                    val now = System.currentTimeMillis()
                    val dt = ((now - lastTick) / 1000f).coerceAtMost(0.15f)
                    lastTick = now
                    playSec += dt
                    if (playSec >= totalDurSec) {
                        playSec = 0f
                        isPlaying = false
                    }
                }
            }
        } else {
            if (mp != null && mediaPlayerReady) {
                runCatching { if (mp.isPlaying) mp.pause() }
            }
        }
    }

    suspend fun runWhisperTranscribe(uriStr: String): Boolean {
        isBusy = true
        statusTxt = "Starting offline Whisper transcription…"
        val res = voiceEngine.transcribeMediaOffline(
            mediaUri = uriStr,
            languageTag = selectedLangTag,
            modelId = selectedSttModelId,
            onStatus = { statusTxt = it },
        )
        isBusy = false
        if (!res.ok) {
            statusTxt = res.error.ifBlank { "Offline Whisper transcription failed." }
            viewModel.showToast(statusTxt.take(64))
            return false
        }
        if (res.segments.isEmpty()) {
            statusTxt = "No clear speech detected in this media file."
            return false
        }
        val mapped = res.segments.mapIndexed { idx, seg ->
            GeminiByokClient.StudioCaptionLine(
                id = "wh_${idx}_${System.currentTimeMillis() % 10_000}",
                startSec = seg.startSec,
                endSec = seg.endSec,
                text = seg.text,
            )
        }
        lines.clear()
        lines.addAll(mapped)
        scriptText = res.fullText
        playSec = 0f
        statusTxt = String.format(Locale.US, "Transcribed %d lines (%.1fs speech) via offline Whisper", mapped.size, res.speechSeconds)
        return true
    }

    val visualPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            statusTxt = "Caching media offline..."
            scope.launch {
                val cached = WebAndMediaTools.copyUriToOfflineCache(context, uri.toString(), "caption_media")
                val info = LocalMediaHelper.inspectAndThumbnail(context, cached, "Imported media")
                mediaUri = cached
                mediaThumbUri = info.thumbUri
                mediaKind = info.kind
                mediaTitle = info.displayName
                mediaDurationSec = (info.durationMs / 1000f).coerceAtLeast(0f)
                playSec = 0f
                statusTxt = "${info.kind.replaceFirstChar { it.uppercase() }} ready offline — tap Transcribe (Whisper) or Dictate"
            }
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            statusTxt = "Caching audio offline..."
            scope.launch {
                val cached = WebAndMediaTools.copyUriToOfflineCache(context, uri.toString(), "caption_audio")
                val durSec = withContext(Dispatchers.IO) {
                    val mmr = MediaMetadataRetriever()
                    try {
                        val u = Uri.parse(cached)
                        if (u.scheme == "file" || cached.startsWith("/")) {
                            mmr.setDataSource(u.path ?: cached)
                        } else {
                            mmr.setDataSource(context, u)
                        }
                        (mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000f
                    } catch (_: Throwable) {
                        0f
                    } finally {
                        runCatching { mmr.release() }
                    }
                }
                mediaUri = cached
                mediaThumbUri = null
                mediaKind = "audio"
                mediaTitle = uri.lastPathSegment?.substringAfterLast('/') ?: "Imported audio"
                mediaDurationSec = durSec
                playSec = 0f
                statusTxt = if (durSec > 0f) {
                    String.format(Locale.US, "Audio ready (%.1fs) — tap Transcribe (Whisper) or Dictate", durSec)
                } else {
                    "Audio ready offline — tap Transcribe (Whisper) or Dictate"
                }
            }
        }
    }
    val textPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            if (content.isNotBlank()) {
                val timedSrt = parseSrtOrVtt(content)
                if (!timedSrt.isNullOrEmpty()) {
                    lines.clear()
                    lines.addAll(timedSrt)
                    scriptText = timedSrt.joinToString("\n") { it.text }.take(8000)
                    playSec = 0f
                    statusTxt = "Imported ${timedSrt.size} timed cues from subtitle file"
                } else {
                    scriptText = content.take(8000)
                    val parsed = GeminiByokClient.splitTextToCaptionLines(scriptText, totalDurSec.coerceAtLeast(18f))
                    lines.clear()
                    lines.addAll(parsed)
                    statusTxt = "Imported ${parsed.size} lines from text file"
                }
            }
        }
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            isDictating = true
            statusTxt = "Listening offline ($selectedLangTag)..."
            voiceEngine.startDictation(
                languageTag = selectedLangTag,
                preferOffline = true,
                onPartial = { statusTxt = "Hearing: $it" },
                onFinal = { text ->
                    isDictating = false
                    scriptText = if (scriptText.isBlank()) text else "$scriptText\n$text"
                    val parsed = GeminiByokClient.splitTextToCaptionLines(scriptText, 15f)
                    lines.clear()
                    lines.addAll(parsed)
                    statusTxt = "Transcribed & timed ${parsed.size} lines"
                },
                onError = { err -> isDictating = false; statusTxt = err },
            )
        } else {
            statusTxt = "Microphone permission required for live STT dictation."
        }
    }

    fun saveAndShareSubtitle(format: String, saveToFolders: Boolean) {
        val text = when (format) {
            "srt" -> buildSrt(lines)
            "vtt" -> buildVtt(lines)
            else -> lines.joinToString("\n") { it.text }
        }
        if (saveToFolders) {
            scope.launch {
                val res = StudioDirectories.saveCaptionFile(
                    context = context,
                    title = mediaTitle.ifBlank { "captions" },
                    ext = format,
                    content = text,
                    alsoSaveToDownloads = true,
                )
                if (res.isSuccess) {
                    statusTxt = "Saved .$format to Captions/ & Download/V-E-AI Social Downloads/Subtitles"
                    viewModel.showToast("Saved .${format.uppercase()} file!")
                } else {
                    viewModel.showToast("Save failed: ${res.exceptionOrNull()?.message}")
                }
            }
        } else {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "captions.$format")
                putExtra(Intent.EXTRA_TEXT, text)
            }
            runCatching { context.startActivity(Intent.createChooser(send, "Share .$format")) }
        }
    }

    val activeLine = lines.firstOrNull { playSec >= it.startSec && playSec <= it.endSec }

    val bgMod = if (palette.isLight) {
        Modifier.background(Brush.verticalGradient(0f to palette.hmGradTop, 0.35f to palette.hmGradMid, 1f to palette.hmBg))
    } else {
        Modifier.background(palette.bg)
    }

    val imeVisible = WindowInsets.isImeVisible
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(bgMod)
            .statusBarsPadding()
            .then(
                if (imeVisible) {
                    Modifier.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                } else {
                    Modifier
                },
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isWideScreen) 24.dp else 16.dp, vertical = 14.dp)
                .padding(bottom = if (isWideScreen || imeVisible) 24.dp else 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top bar
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.widthIn(min = 220.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.card)
                                .border(1.dp, palette.line, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(StudioIcons.Back, contentDescription = "Back", tint = palette.txt, modifier = Modifier.size(18.dp))
                        }
                    }
                    Column {
                        Text("Auto Captions Studio", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
                        Text("Transcribe, live STT dictate, style & send to T1", fontSize = 11.5.sp, color = palette.mut)
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioGhostButton(label = "Save .SRT", icon = StudioIcons.Download, compact = true, onClick = { saveAndShareSubtitle("srt", saveToFolders = true) })
                    StudioGhostButton(label = "Save .VTT", icon = StudioIcons.Download, compact = true, onClick = { saveAndShareSubtitle("vtt", saveToFolders = true) })
                    StudioGhostButton(label = "Share .SRT", icon = StudioIcons.Share, compact = true, onClick = { saveAndShareSubtitle("srt", saveToFolders = false) })
                    StudioPrimaryButton(
                        label = "Open in Workspace",
                        icon = StudioIcons.Film,
                        onClick = {
                            viewModel.openCaptionsInWorkspace(
                                title = if (mediaTitle.startsWith("Import ")) "Captioned Video" else mediaTitle.take(36),
                                mediaUri = mediaUri,
                                lines = lines.toList(),
                                textColorHex = style.textColorHex,
                                textBg = style.bgHex,
                                fontSize = style.fontSizeSp + 6,
                                yPos = style.yPercent,
                            )
                            onOpenInWorkspace()
                        },
                    )
                }
            }

            // Import & AI Trigger Strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioGhostButton(label = "Import Video", icon = StudioIcons.Film, compact = true, onClick = {
                            visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        })
                        StudioGhostButton(label = "Import Audio", icon = StudioIcons.Music, compact = true, onClick = { audioPicker.launch("audio/*") })
                        StudioGhostButton(label = "Social / URL", icon = StudioIcons.Link, compact = true, onClick = { showUrlModal = true })
                        StudioGhostButton(label = "Downloads", icon = StudioIcons.Download, compact = true, onClick = { showSocialPicker = true })
                        StudioGhostButton(label = "TXT / SRT", icon = StudioIcons.File, compact = true, onClick = { textPicker.launch("*/*") })
                        StudioGhostButton(
                            label = if (isDictating) "Stop Mic" else "Dictate (STT)",
                            icon = StudioIcons.Mic,
                            compact = true,
                            onClick = {
                            if (isDictating) {
                                voiceEngine.stopDictation()
                                isDictating = false
                                statusTxt = "Stopped listening"
                            } else {
                                val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                    PackageManager.PERMISSION_GRANTED
                                if (ok) {
                                    isDictating = true
                                    statusTxt = "Listening offline ($selectedLangTag)..."
                                    voiceEngine.startDictation(
                                        languageTag = selectedLangTag,
                                        preferOffline = true,
                                        onPartial = { statusTxt = "Hearing: $it" },
                                        onFinal = { text ->
                                            isDictating = false
                                            scriptText = if (scriptText.isBlank()) text else "$scriptText\n$text"
                                            val parsed = GeminiByokClient.splitTextToCaptionLines(scriptText, 15f)
                                            lines.clear()
                                            lines.addAll(parsed)
                                            statusTxt = "Transcribed & timed ${parsed.size} lines"
                                        },
                                        onError = { err -> isDictating = false; statusTxt = err },
                                    )
                                } else {
                                    showMicRationale = true
                                }
                            }
                        })
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CAP_LANGUAGES.forEach { (label, tag) ->
                            OverlayPillChip(label.substringBefore(" "), selectedLangTag == tag) {
                                selectedLangLabel = label
                                selectedLangTag = tag
                            }
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sttSpecs.forEach { spec ->
                            val ready = voiceEngine.modelStatus(spec).installed
                            val shortName = spec.name.substringBefore(" STT").replace("Multilingual", "Multi")
                            OverlayPillChip(
                                label = if (ready) "$shortName · Ready" else shortName,
                                active = selectedSttModelId == spec.id,
                            ) {
                                selectedSttModelId = spec.id
                                voiceEngine.setSelectedSttModelId(spec.id)
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudioPrimaryButton(
                            label = if (isBusy) "Working..." else "Transcribe (Whisper)",
                            icon = StudioIcons.Mic,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("cap_transcribe_whisper_btn"),
                            onClick = {
                                val uri = mediaUri
                                if (uri.isNullOrBlank()) {
                                    statusTxt = "Import a video or audio file first to transcribe offline."
                                    viewModel.showToast("Import video or audio first")
                                } else {
                                    scope.launch { runWhisperTranscribe(uri) }
                                }
                            },
                        )
                        StudioGhostButton(
                            label = if (isBusy) "Captioning..." else "AI Style / Polish",
                            icon = StudioIcons.Spark,
                            compact = true,
                            onClick = {
                                if (isBusy) return@StudioGhostButton
                                val eff = viewModel.effectiveAiConfigForCurrentProject()
                                scope.launch {
                                    if (scriptText.isBlank()) {
                                        val uri = mediaUri
                                        if (!uri.isNullOrBlank() && voiceEngine.isWhisperModelReady(selectedSttModelId) && voiceEngine.isOfflineAsrRuntimeBundled()) {
                                            val ok = runWhisperTranscribe(uri)
                                            if (!ok) return@launch
                                        } else {
                                            statusTxt = "Transcribe (Whisper), Dictate (STT), or paste a script first — AI won't guess captions from the filename."
                                            viewModel.showToast("Add or transcribe real speech first")
                                            return@launch
                                        }
                                    }
                                    isBusy = true
                                    val (generated, note) = GeminiByokClient.generateAutoCaptions(
                                        apiKey = eff.apiKey,
                                        selectedModelId = eff.model,
                                        sourceText = scriptText,
                                        language = selectedLangLabel,
                                        direction = aiDirection,
                                        totalDurationSec = totalDurSec,
                                    )
                                    isBusy = false
                                    lines.clear()
                                    lines.addAll(generated)
                                    scriptText = generated.joinToString("\n") { it.text }
                                    statusTxt = note
                                    playSec = 0f
                                }
                            },
                        )
                        if (isBusy || isDictating) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.acc)
                        }
                    }
                    if (statusTxt.isNotBlank()) {
                        Text(statusTxt, fontSize = 11.sp, color = palette.mut, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Live Caption Stage Preview
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF070A14)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val isVideoSrc = !mediaUri.isNullOrBlank() && mediaKind == "video"
                        if (isVideoSrc && mediaUri != null) {
                            StageVideoPreviewSurface(
                                uriString = mediaUri!!,
                                positionMs = (playSec * 1000f).toLong(),
                                isPlaying = isPlaying,
                                fitMode = "fit",
                                onFirstFrameReady = { firstVideoFrameReady = true },
                                onDurationKnown = { ms -> if (ms > 200L) mediaDurationSec = ms / 1000f },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        val previewModel = mediaThumbUri ?: if (!isVideoSrc) mediaUri else null
                        if (!isVideoSrc || !firstVideoFrameReady) {
                            if (previewModel != null) {
                                AsyncImage(
                                    model = previewModel,
                                    contentDescription = mediaTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(StudioIcons.Captions, contentDescription = null, tint = Color(0xFF818CF8), modifier = Modifier.size(28.dp))
                                    Text(mediaTitle, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp))
                                }
                            }
                        }
                        val shownTxt = activeLine?.text ?: lines.firstOrNull()?.text.orEmpty()
                        if (shownTxt.isNotBlank()) {
                            val display = if (style.uppercase) shownTxt.uppercase() else shownTxt
                            val txtCol = parseCssColor(style.textColorHex, Color.White)
                            val bgCol = parseCssColor(style.bgHex, Color(0xCC020617))
                            val yBias = (((style.yPercent - 15f) / 75f) * 2f - 1f).coerceIn(-0.85f, 0.85f)
                            Box(
                                modifier = Modifier
                                    .align(BiasAlignment(0f, yBias))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(bgCol)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = display,
                                    color = txtCol,
                                    fontSize = style.fontSizeSp.sp,
                                    fontWeight = if (style.bold) FontWeight.ExtraBold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = { isPlaying = !isPlaying }, modifier = Modifier.testTag("cap_play_btn")) {
                            Icon(if (isPlaying) StudioIcons.Pause else StudioIcons.Play, contentDescription = "Play preview", tint = palette.txt, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            "${String.format(Locale.US, "%.1f", playSec)}s / ${String.format(Locale.US, "%.1f", totalDurSec)}s",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.txt,
                        )
                        StudioRail(
                            value = playSec.coerceIn(0f, totalDurSec),
                            min = 0f,
                            max = totalDurSec,
                            step = 0.1f,
                            defaultValue = 0f,
                            onValueChange = { next ->
                                playSec = next
                                if (mediaKind == "audio") {
                                    val mp = mediaPlayer
                                    if (mp != null && mediaPlayerReady) {
                                        runCatching { mp.seekTo((next * 1000f).toInt().coerceIn(0, mp.duration.coerceAtLeast(0))) }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Script Editor
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Script / Transcript Editor", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioGhostButton(label = "Split Lines", icon = StudioIcons.Check, compact = true, onClick = {
                                val parsed = GeminiByokClient.splitTextToCaptionLines(scriptText, totalDurSec)
                                lines.clear()
                                lines.addAll(parsed)
                                statusTxt = "Split into ${parsed.size} timed lines"
                            })
                            StudioGhostButton(label = "Copy", icon = StudioIcons.Copy, compact = true, onClick = {
                                clipboard.setText(AnnotatedString(scriptText))
                                viewModel.showToast("Script copied")
                            })
                        }
                    }
                    StudioInputField(
                        value = scriptText,
                        onValueChange = { scriptText = it },
                        placeholder = "Paste script, dictated speech, or imported subtitles here...",
                        singleLine = false,
                        minLines = 4,
                    )
                    StudioInputField(
                        value = aiDirection,
                        onValueChange = { aiDirection = it },
                        placeholder = "Optional AI direction (e.g. 'Punchy 4-word Reels captions' or 'Translate to Spanish')",
                    )
                }
            }

            // Lines vs Group Styling Panel
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OverlayPillChip("Caption Lines (${lines.size})", rightTab == 0) { rightTab = 0 }
                        OverlayPillChip("Styling Presets", rightTab == 1) { rightTab = 1 }
                        Spacer(modifier = Modifier.weight(1f))
                        if (rightTab == 0) {
                            StudioGhostButton(label = "+ Line", compact = true, onClick = {
                                val s = lines.maxOfOrNull { it.endSec } ?: 0f
                                lines.add(GeminiByokClient.StudioCaptionLine("cap_${System.currentTimeMillis()}", s, s + 2.5f, "New caption line"))
                            })
                        }
                    }

                    if (rightTab == 0) {
                        lines.forEachIndexed { idx, line ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.optionBg)
                                    .border(1.dp, palette.line, RoundedCornerShape(10.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(String.format(Locale.US, "%.1fs", line.startSec), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.acc)
                                    Text(String.format(Locale.US, "%.1fs", line.endSec), fontSize = 9.sp, color = palette.mut)
                                }
                                StudioInputField(
                                    value = line.text,
                                    onValueChange = { lines[idx] = line.copy(text = it) },
                                    placeholder = "Caption text",
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { if (lines.size > 1) lines.removeAt(idx) }) {
                                    Icon(StudioIcons.Trash, contentDescription = "Remove line", tint = palette.dangerText, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                CaptionStyleState("Hormozi Bold", "#fde047", "rgba(0,0,0,.78)", 24, 80f, true, true),
                                CaptionStyleState("Cinematic Minimal", "#ffffff", "rgba(0,0,0,.40)", 18, 86f, false, false),
                                CaptionStyleState("Neon Karaoke", "#22d3ee", "rgba(15,23,42,.85)", 22, 82f, true, true),
                                CaptionStyleState("News Lower-Third", "#ffffff", "rgba(79,70,229,.90)", 19, 86f, false, true),
                                CaptionStyleState("Clean Pill Box", "#0f172a", "#ffffff", 20, 82f, false, true),
                            ).forEach { pr ->
                                OverlayPillChip(pr.presetName, style.presetName == pr.presetName) { style = pr }
                            }
                        }
                        StudioParamRow(
                            label = "Font Size",
                            value = style.fontSizeSp.toFloat(),
                            min = 14f,
                            max = 34f,
                            step = 1f,
                            defaultValue = 22f,
                            unit = "sp",
                            onValueChange = { style = style.copy(fontSizeSp = it.roundToInt().coerceIn(14, 34)) },
                        )
                        StudioParamRow(
                            label = "Vertical Position Y",
                            value = style.yPercent,
                            min = 18f,
                            max = 90f,
                            step = 1f,
                            defaultValue = 82f,
                            unit = "%",
                            onValueChange = { style = style.copy(yPercent = it.coerceIn(18f, 90f)) },
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.heightIn(min = 48.dp).clickable { style = style.copy(bold = !style.bold) },
                            ) {
                                Checkbox(checked = style.bold, onCheckedChange = { style = style.copy(bold = it) }, colors = CheckboxDefaults.colors(checkedColor = palette.acc))
                                Text("Bold", fontSize = 12.sp, color = palette.txt)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.heightIn(min = 48.dp).clickable { style = style.copy(uppercase = !style.uppercase) },
                            ) {
                                Checkbox(checked = style.uppercase, onCheckedChange = { style = style.copy(uppercase = it) }, colors = CheckboxDefaults.colors(checkedColor = palette.acc))
                                Text("UPPERCASE", fontSize = 12.sp, color = palette.txt)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUrlModal) {
        UrlImportModal(
            isOnline = isOnline,
            onAttachTextToChat = { title, _, content ->
                scriptText = content.take(4000)
                statusTxt = "Attached notes from \"$title\""
            },
            onAddMediaToTimeline = { name, kind, localUri, durationMs ->
                scope.launch {
                    val info = LocalMediaHelper.inspectAndThumbnail(context, localUri, name, kind, durationMs)
                    mediaUri = localUri
                    mediaThumbUri = info.thumbUri
                    mediaKind = kind
                    mediaTitle = info.displayName
                    mediaDurationSec = (info.durationMs / 1000f).coerceAtLeast(durationMs / 1000f)
                    playSec = 0f
                    statusTxt = "Imported \"$name\" — tap Transcribe (Whisper)"
                }
            },
            onAddTaskWithSubtitles = { name, kind, localUri, durationMs, subPath ->
                scope.launch {
                    val info = LocalMediaHelper.inspectAndThumbnail(context, localUri, name, kind, durationMs)
                    mediaUri = localUri
                    mediaThumbUri = info.thumbUri
                    mediaKind = kind
                    mediaTitle = info.displayName
                    mediaDurationSec = (info.durationMs / 1000f).coerceAtLeast(durationMs / 1000f)
                    playSec = 0f
                    if (subPath.isNotBlank()) {
                        loadSubtitleFileIfPresent(subPath, name)
                    } else {
                        statusTxt = "Imported \"$name\" — tap Transcribe (Whisper)"
                    }
                }
            },
            onShowToast = { viewModel.showToast(it) },
            onDismiss = { showUrlModal = false },
        )
    }

    if (showSocialPicker) {
        val doneTasks = socialTasks.filter { it.status == SocialDownloadTaskStatus.COMPLETED && it.outputPath.isNotBlank() }
        StudioModalShell(title = "V-E-AI Social Downloads", onDismiss = { showSocialPicker = false }) {
            if (doneTasks.isEmpty()) {
                Text(
                    "No completed social downloads yet. Use Social / URL to download videos, audio, and .srt subtitles.",
                    fontSize = 12.5.sp,
                    color = palette.mut,
                    lineHeight = 18.sp,
                )
                Spacer(modifier = Modifier.height(12.dp))
                StudioPrimaryButton(
                    label = "Open Social Downloader",
                    icon = StudioIcons.Link,
                    onClick = { showSocialPicker = false; showUrlModal = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    doneTasks.take(15).forEach { task ->
                        Surface(
                            onClick = {
                                showSocialPicker = false
                                val uri = SocialDownloaderEngine.taskFileUri(task)
                                if (uri.isNullOrBlank()) {
                                    viewModel.showToast("File missing on device")
                                    return@Surface
                                }
                                scope.launch {
                                    val kind = if (task.mode == DownloadMediaMode.AUDIO) "audio" else "video"
                                    val info = LocalMediaHelper.inspectAndThumbnail(
                                        context,
                                        uri,
                                        task.title.take(36),
                                        kind,
                                        (task.durationSec * 1000L).coerceAtLeast(4000L),
                                    )
                                    mediaUri = uri
                                    mediaThumbUri = task.localThumbPath?.let { "file://$it" } ?: info.thumbUri
                                    mediaKind = kind
                                    mediaTitle = task.title.take(40)
                                    mediaDurationSec = (info.durationMs / 1000f).coerceAtLeast(task.durationSec.toFloat())
                                    playSec = 0f
                                    if (task.subtitlePath.isNotBlank()) {
                                        loadSubtitleFileIfPresent(task.subtitlePath, task.title.take(28))
                                    } else {
                                        statusTxt = "Loaded \"${task.title.take(28)}\" — tap Transcribe (Whisper)"
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.inputBg,
                            border = BorderStroke(1.dp, palette.line),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (task.mode == DownloadMediaMode.AUDIO) StudioIcons.Music else StudioIcons.Film,
                                    contentDescription = task.mode.label,
                                    tint = if (task.mode == DownloadMediaMode.AUDIO) Color(0xFF2DD4BF) else palette.acc,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(task.title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val dur = formatMediaDuration(task.durationSec)
                                    val subBadge = if (task.subtitlePath.isNotBlank()) "SRT ready" else ""
                                    Text(
                                        listOf(task.platformName, task.mode.label, dur, subBadge).filter { it.isNotBlank() }.joinToString(" · "),
                                        fontSize = 10.5.sp,
                                        color = palette.mut,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text("Load", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2DD4BF))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMicRationale) {
        MicrophoneRationaleDialog(
            featureName = "Live Speech-to-Text Captions",
            onAllow = {
                showMicRationale = false
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onOpenSettings = {
                showMicRationale = false
                AppPermissionsHelper.openAppSettings(context)
            },
            onDismiss = { showMicRationale = false },
        )
    }
}

private fun parseSrtOrVtt(raw: String): List<GeminiByokClient.StudioCaptionLine>? {
    if (raw.isBlank() || !raw.contains("-->")) return null
    val normalized = raw.replace("\r\n", "\n").replace('\r', '\n')
    val blocks = normalized.split(Regex("\n\\s*\n"))
    val tsPattern = Regex("((?:\\d{1,2}:)?\\d{1,2}:\\d{2}[,.]\\d{1,3})\\s*-->\\s*((?:\\d{1,2}:)?\\d{1,2}:\\d{2}[,.]\\d{1,3})")
    val htmlTagRegex = Regex("<[^>]+>")
    val out = mutableListOf<GeminiByokClient.StudioCaptionLine>()

    fun parseSec(ts: String): Float {
        val clean = ts.trim().replace(',', '.')
        val parts = clean.split(':')
        return when (parts.size) {
            3 -> (parts[0].toFloatOrNull() ?: 0f) * 3600f +
                (parts[1].toFloatOrNull() ?: 0f) * 60f +
                (parts[2].toFloatOrNull() ?: 0f)
            2 -> (parts[0].toFloatOrNull() ?: 0f) * 60f +
                (parts[1].toFloatOrNull() ?: 0f)
            else -> 0f
        }
    }

    blocks.forEachIndexed { idx, block ->
        val linesInBlock = block.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        if (linesInBlock.isEmpty()) return@forEachIndexed
        val head = linesInBlock.first().trim()
        if (head.startsWith("WEBVTT", true) || head.startsWith("NOTE", true) || head.startsWith("STYLE", true)) return@forEachIndexed
        val tsLineIdx = linesInBlock.indexOfFirst { tsPattern.containsMatchIn(it) }
        if (tsLineIdx < 0) return@forEachIndexed
        val match = tsPattern.find(linesInBlock[tsLineIdx]) ?: return@forEachIndexed
        val start = parseSec(match.groupValues[1])
        val end = parseSec(match.groupValues[2]).coerceAtLeast(start + 0.4f)
        val txt = linesInBlock.drop(tsLineIdx + 1)
            .joinToString(" ") { it.replace(htmlTagRegex, "").trim() }
            .replace(Regex("\\s+"), " ")
            .trim()
        if (txt.isNotBlank()) {
            out.add(GeminiByokClient.StudioCaptionLine("sub_$idx", start, end, txt))
        }
    }
    return out.takeIf { it.isNotEmpty() }
}

private fun formatSrtTs(sec: Float, comma: Boolean): String {
    val totalMs = (sec.coerceAtLeast(0f) * 1000f).toLong()
    val h = totalMs / 3_600_000L
    val m = (totalMs % 3_600_000L) / 60_000L
    val s = (totalMs % 60_000L) / 1000L
    val ms = totalMs % 1000L
    val sep = if (comma) ',' else '.'
    return String.format(Locale.US, "%02d:%02d:%02d%c%03d", h, m, s, sep, ms)
}

private fun buildSrt(lines: List<GeminiByokClient.StudioCaptionLine>): String =
    lines.mapIndexed { idx, l ->
        "${idx + 1}\n${formatSrtTs(l.startSec, true)} --> ${formatSrtTs(l.endSec, true)}\n${l.text}"
    }.joinToString("\n\n")

private fun buildVtt(lines: List<GeminiByokClient.StudioCaptionLine>): String =
    "WEBVTT\n\n" + lines.joinToString("\n\n") { l ->
        "${formatSrtTs(l.startSec, false)} --> ${formatSrtTs(l.endSec, false)}\n${l.text}"
    }
