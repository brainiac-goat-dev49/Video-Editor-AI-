package com.example.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * App-scoped social media video & audio downloader powered by embedded yt-dlp + FFmpeg
 * (the same open-source engine used by Seal), with automatic yt-dlp self-update check
 * on every app opening, persistent queue/history, and zero-permission MediaStore export.
 */
object SocialDownloaderEngine {

    private const val PREFS_FILE = "downloader_prefs.json"
    private const val HISTORY_FILE = "downloader_history.json"
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initMutex = Mutex()
    private val updateMutex = Mutex()
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    private var appOpenAutoChecked = false

    @Volatile
    private var loadedFromDisk = false

    private val _ytDlpStatus = MutableStateFlow(YtDlpStatus())
    val ytDlpStatus: StateFlow<YtDlpStatus> = _ytDlpStatus.asStateFlow()

    private val _preferences = MutableStateFlow(DownloaderPreferences())
    val preferences: StateFlow<DownloaderPreferences> = _preferences.asStateFlow()

    private val _tasks = MutableStateFlow<List<SocialDownloadTask>>(emptyList())
    val tasks: StateFlow<List<SocialDownloadTask>> = _tasks.asStateFlow()

    private fun downloadsDir(context: Context, mode: DownloadMediaMode = DownloadMediaMode.VIDEO): File =
        if (mode == DownloadMediaMode.AUDIO) StudioDirectories.socialAudioDir(context)
        else StudioDirectories.socialDownloadsDir(context)

    private fun thumbsDir(context: Context): File =
        StudioDirectories.socialThumbsDir(context)

    private fun subtitlesDir(context: Context): File =
        StudioDirectories.socialSubtitlesDir(context)

    fun ensureLoaded(context: Context) {
        if (loadedFromDisk) return
        synchronized(this) {
            if (loadedFromDisk) return
            val appCtx = context.applicationContext
            loadPreferences(appCtx)
            loadHistory(appCtx)
            loadedFromDisk = true
        }
    }

    /**
     * Called once on every app opening (MainActivity.onCreate).
     * Initializes yt-dlp + FFmpeg and automatically checks for the latest yt-dlp update.
     */
    fun onAppOpened(context: Context, isOnline: Boolean) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        if (appOpenAutoChecked) return
        appOpenAutoChecked = true
        scope.launch {
            val ready = initializeEngine(appCtx)
            if (ready && _preferences.value.autoUpdateOnOpen && isOnline) {
                checkAndUpdateYtDlp(appCtx)
            } else if (ready && !isOnline) {
                _ytDlpStatus.update {
                    it.copy(
                        updatePhase = YtDlpUpdatePhase.IDLE,
                        message = if (it.version.isNotBlank()) "yt-dlp ${it.version} · Offline" else "Offline",
                    )
                }
            }
        }
    }

    suspend fun initializeEngine(context: Context): Boolean = initMutex.withLock {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        if (_ytDlpStatus.value.initialized && _ytDlpStatus.value.available) return@withLock true
        _ytDlpStatus.update {
            it.copy(
                updatePhase = YtDlpUpdatePhase.INITIALIZING,
                channel = _preferences.value.channel,
                message = "Preparing yt-dlp engine…",
            )
        }
        return@withLock withContext(Dispatchers.IO) {
            runCatching {
                YoutubeDL.init(appCtx)
                runCatching { FFmpeg.init(appCtx) }
                val ver = runCatching { YoutubeDL.getInstance().version(appCtx) }.getOrNull().orEmpty()
                _ytDlpStatus.update {
                    it.copy(
                        initialized = true,
                        available = true,
                        version = ver.ifBlank { "bundled" },
                        channel = _preferences.value.channel,
                        updatePhase = YtDlpUpdatePhase.IDLE,
                        message = if (ver.isNotBlank()) "yt-dlp $ver ready" else "yt-dlp ready",
                    )
                }
                true
            }.getOrElse { err ->
                _ytDlpStatus.update {
                    it.copy(
                        initialized = true,
                        available = false,
                        updatePhase = YtDlpUpdatePhase.ERROR,
                        message = "yt-dlp unavailable: ${err.message?.take(60) ?: "init error"}",
                    )
                }
                false
            }
        }
    }

    suspend fun checkAndUpdateYtDlp(
        context: Context,
        channelOverride: YtDlpChannel? = null,
    ): YtDlpStatus = updateMutex.withLock {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val channel = channelOverride ?: _preferences.value.channel
        if (!_ytDlpStatus.value.available) {
            val ok = initializeEngine(appCtx)
            if (!ok) return@withLock _ytDlpStatus.value
        }
        _ytDlpStatus.update {
            it.copy(
                channel = channel,
                updatePhase = YtDlpUpdatePhase.UPDATING,
                message = "Checking latest yt-dlp (${channel.label})…",
            )
        }
        return@withLock withContext(Dispatchers.IO) {
            runCatching {
                val ytChannel = when (channel) {
                    YtDlpChannel.NIGHTLY -> YoutubeDL.UpdateChannel.NIGHTLY
                    YtDlpChannel.STABLE -> YoutubeDL.UpdateChannel.STABLE
                }
                val result = YoutubeDL.getInstance().updateYoutubeDL(appCtx, ytChannel)
                val ver = runCatching { YoutubeDL.getInstance().version(appCtx) }.getOrNull().orEmpty()
                    .ifBlank { _ytDlpStatus.value.version }
                val now = System.currentTimeMillis()
                val updated = result == YoutubeDL.UpdateStatus.DONE
                _ytDlpStatus.update {
                    it.copy(
                        version = ver,
                        channel = channel,
                        updatePhase = if (updated) YtDlpUpdatePhase.UPDATED else YtDlpUpdatePhase.UP_TO_DATE,
                        lastCheckedMs = now,
                        message = if (updated) "Updated yt-dlp to $ver" else "yt-dlp $ver · Up to date",
                    )
                }
            }.onFailure { err ->
                _ytDlpStatus.update {
                    it.copy(
                        updatePhase = YtDlpUpdatePhase.ERROR,
                        lastCheckedMs = System.currentTimeMillis(),
                        message = "Update check failed: ${err.message?.take(60) ?: "network error"}",
                    )
                }
            }
            _ytDlpStatus.value
        }
    }

    /**
     * Fetches rich video/audio metadata & selectable formats using yt-dlp --dump-single-json.
     */
    suspend fun fetchMediaInfo(context: Context, rawUrl: String): Result<SocialVideoInfo> =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            val parsedUrl = WebAndMediaTools.normalizePublicHttpUrl(rawUrl).getOrElse {
                return@withContext Result.failure(it)
            }
            val url = parsedUrl.toString()
            val ready = initializeEngine(appCtx)
            if (!ready) {
                return@withContext Result.failure(
                    IllegalStateException("yt-dlp engine is unavailable on this device."),
                )
            }

            runCatching {
                val req = YoutubeDLRequest(url).apply {
                    addOption("--dump-single-json")
                    addOption("--flat-playlist")
                    addOption("--no-warnings")
                    addOption("-R", "1")
                    addOption("--socket-timeout", "12")
                    addOption("--no-check-certificates")
                }
                val resp = YoutubeDL.getInstance().execute(req, "probe_${UUID.randomUUID()}")
                val out = resp.out.trim()
                val jsonLine = out.lineSequence().lastOrNull { it.trim().startsWith("{") } ?: out
                val obj = JSONObject(jsonLine)
                parseVideoInfoJson(url, obj)
            }
        }

    private fun parseVideoInfoJson(fallbackUrl: String, obj: JSONObject): SocialVideoInfo {
        val type = obj.optString("_type", "")
        val isPlaylist = type == "playlist"
        val entries = obj.optJSONArray("entries")
        val rawTitle = obj.optString("title").ifBlank { obj.optString("fulltitle") }.ifBlank { "Untitled Media" }
        val uploader = obj.optString("uploader").ifBlank { obj.optString("channel") }.ifBlank { obj.optString("extractor_key") }
        val extractorKey = obj.optString("extractor_key").ifBlank { "Web" }
        val detected = detectSocialPlatform(obj.optString("webpage_url").ifBlank { fallbackUrl })
        val platformName = detected?.name ?: extractorKey.ifBlank { "Web" }
        val durationSec = obj.optDouble("duration", 0.0).takeIf { !it.isNaN() && it > 0 }?.roundToInt() ?: 0
        val viewCount = obj.optLong("view_count", 0L).coerceAtLeast(0L)
        val thumb = obj.optString("thumbnail").takeIf { it.startsWith("http") }
            ?: obj.optJSONArray("thumbnails")?.let { arr ->
                if (arr.length() > 0) arr.optJSONObject(arr.length() - 1)?.optString("url") else null
            }?.takeIf { it.startsWith("http") }
        val desc = obj.optString("description").take(500)
        val subsObj = obj.optJSONObject("subtitles")
        val autoSubsObj = obj.optJSONObject("automatic_captions")
        val subLangs = linkedSetOf<String>()
        subsObj?.keys()?.forEach { k -> if (k != "live_chat") subLangs.add(k) }
        val preferredCodes = listOf("en", "en-orig", "en-US", "es", "fr", "de", "pt", "hi", "ja", "zh", "ar")
        autoSubsObj?.keys()?.forEach { k ->
            if (k != "live_chat" && (k in preferredCodes || subLangs.size < 12)) {
                subLangs.add(k)
            }
        }
        val sortedSubLangs = subLangs.sortedBy { lang ->
            val idx = preferredCodes.indexOfFirst { lang.equals(it, true) || lang.startsWith("$it-", true) }
            if (idx >= 0) idx else 100
        }.take(16)
        val hasSubs = sortedSubLangs.isNotEmpty()

        val formatsList = mutableListOf<SocialFormatOption>()
        val fmts = obj.optJSONArray("formats")
        if (fmts != null) {
            for (i in 0 until fmts.length()) {
                val f = fmts.optJSONObject(i) ?: continue
                val fid = f.optString("format_id").takeIf { it.isNotBlank() } ?: continue
                val ext = f.optString("ext").lowercase(Locale.US)
                if (ext == "mhtml") continue
                val vcodec = f.optString("vcodec", "none")
                val acodec = f.optString("acodec", "none")
                val hasV = vcodec.isNotBlank() && vcodec != "none"
                val hasA = acodec.isNotBlank() && acodec != "none"
                if (!hasV && !hasA) continue
                val h = f.optInt("height", 0).coerceAtLeast(0)
                val fps = f.optDouble("fps", 0.0).takeIf { !it.isNaN() && it > 0 }?.roundToInt() ?: 0
                val tbr = f.optDouble("tbr", f.optDouble("abr", 0.0)).takeIf { !it.isNaN() && it > 0 }?.roundToInt() ?: 0
                val size = f.optLong("filesize", 0L).takeIf { it > 0L }
                    ?: f.optLong("filesize_approx", 0L).coerceAtLeast(0L)
                val note = f.optString("format_note").trim()
                val label = when {
                    !hasV -> buildString {
                        append(ext.uppercase(Locale.US))
                        if (tbr > 0) append(" · ${tbr}k")
                        else if (note.isNotBlank()) append(" · $note")
                    }
                    else -> buildString {
                        if (h > 0) append("${h}p") else append(note.ifBlank { fid })
                        if (fps >= 48) append("${fps}")
                        append(" · ${ext.uppercase(Locale.US)}")
                        if (!hasA) append(" (video)")
                    }
                }
                formatsList.add(
                    SocialFormatOption(
                        formatId = fid,
                        label = label,
                        ext = ext.ifBlank { if (hasV) "mp4" else "m4a" },
                        height = h,
                        fps = fps,
                        bitrateKbps = tbr,
                        fileSizeBytes = size,
                        hasVideo = hasV,
                        hasAudio = hasA,
                        vcodec = vcodec,
                        acodec = acodec,
                    ),
                )
            }
        }

        // Keep highest-bitrate representative per height/audio format for clean UI selection
        val curatedVideos = formatsList.filter { it.hasVideo }
            .sortedWith(compareByDescending<SocialFormatOption> { it.height }.thenByDescending { it.isMuxed }.thenByDescending { it.bitrateKbps })
            .distinctBy { "${it.height}_${it.ext}_${it.isMuxed}" }
            .take(10)
        val curatedAudios = formatsList.filter { it.isAudioOnly }
            .sortedByDescending { it.bitrateKbps }
            .distinctBy { "${it.ext}_${(it.bitrateKbps / 32) * 32}" }
            .take(6)

        return SocialVideoInfo(
            url = obj.optString("webpage_url").ifBlank { fallbackUrl },
            title = rawTitle,
            uploader = uploader,
            extractorKey = extractorKey,
            platformName = platformName,
            durationSec = durationSec,
            viewCount = viewCount,
            thumbnailUrl = thumb,
            description = desc,
            isPlaylist = isPlaylist,
            playlistCount = entries?.length() ?: 0,
            hasSubtitles = hasSubs,
            subtitleLanguages = sortedSubLangs,
            formats = curatedVideos + curatedAudios,
        )
    }

    /**
     * Enqueues a real video or audio download via yt-dlp + FFmpeg (or direct HTTP fallback for raw media URLs).
     */
    fun enqueueDownload(
        context: Context,
        url: String,
        title: String = "",
        uploader: String = "",
        platformName: String = "",
        thumbnailUrl: String? = null,
        durationSec: Int = 0,
        mode: DownloadMediaMode = _preferences.value.defaultMode,
        videoQuality: VideoQualityOption = _preferences.value.defaultVideoQuality,
        audioFormat: AudioFormatOption = _preferences.value.defaultAudioFormat,
        explicitFormatId: String = "",
        embedSubtitles: Boolean = _preferences.value.downloadSubtitles,
        subtitleLang: String = "en",
        embedThumbnail: Boolean = _preferences.value.embedThumbnail,
        embedMetadata: Boolean = _preferences.value.embedMetadata,
    ): SocialDownloadTask {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val id = "dl_${UUID.randomUUID().toString().take(8)}"
        val detected = detectSocialPlatform(url)
        val resolvedPlatform = platformName.ifBlank { detected?.name ?: if (isDirectMediaUrl(url)) "Direct Media" else "Web" }
        val qLabel = when {
            explicitFormatId.isNotBlank() -> "Format $explicitFormatId"
            mode == DownloadMediaMode.AUDIO -> "${audioFormat.label} Audio"
            else -> videoQuality.label
        }
        val expectedExt = if (mode == DownloadMediaMode.AUDIO) audioFormat.ext else "mp4"

        val task = SocialDownloadTask(
            id = id,
            url = url.trim(),
            title = title.ifBlank { "$resolvedPlatform media" },
            uploader = uploader,
            platformName = resolvedPlatform,
            thumbnailUrl = thumbnailUrl,
            durationSec = durationSec,
            mode = mode,
            qualityLabel = qLabel,
            formatId = explicitFormatId,
            ext = expectedExt,
            subtitleLang = subtitleLang.ifBlank { "en" },
            progress = 0f,
            status = SocialDownloadTaskStatus.FETCHING,
            statusLine = "Starting yt-dlp…",
            embedSubtitles = embedSubtitles,
            embedThumbnail = embedThumbnail,
            embedMetadata = embedMetadata,
        )
        _tasks.update { listOf(task) + it }
        saveHistory(appCtx)
        startTaskJob(appCtx, task, videoQuality, audioFormat)
        return task
    }

    private fun buildDownloadRequest(
        initialTask: SocialDownloadTask,
        outputTemplate: String,
        videoQuality: VideoQualityOption,
        audioFormat: AudioFormatOption,
        allowPostProcessEmbed: Boolean,
    ): YoutubeDLRequest = YoutubeDLRequest(initialTask.url).apply {
        addOption("-o", outputTemplate)
        addOption("--no-playlist")
        addOption("--no-mtime")
        addOption("--newline")
        addOption("--no-warnings")
        addOption("--restrict-filenames")
        addOption("--concurrent-fragments", _preferences.value.concurrentFragments.coerceIn(1, 8))
        if (allowPostProcessEmbed && initialTask.embedMetadata) {
            addOption("--add-metadata")
        }
        if (allowPostProcessEmbed && initialTask.embedThumbnail) {
            addOption("--embed-thumbnail")
            addOption("--convert-thumbnails", "jpg")
        }

        val lang = initialTask.subtitleLang.ifBlank { "en" }
        if (initialTask.mode == DownloadMediaMode.AUDIO) {
            addOption("-x")
            if (initialTask.formatId.isNotBlank()) {
                addOption("-f", initialTask.formatId)
            } else {
                addOption("-f", "bestaudio/best")
            }
            addOption("--audio-format", audioFormat.ext)
            addOption("--audio-quality", "0")
            if (initialTask.embedSubtitles) {
                addOption("--write-subs")
                addOption("--write-auto-subs")
                addOption("--convert-subs", "srt")
                addOption("--sub-langs", "$lang.*,en.*,all,-live_chat")
            }
        } else {
            when {
                initialTask.formatId.isNotBlank() -> {
                    addOption("-f", "${initialTask.formatId}+bestaudio/${initialTask.formatId}/best")
                }
                videoQuality.maxHeight != null -> {
                    val h = videoQuality.maxHeight
                    addOption("-f", "bestvideo[height<=$h]+bestaudio/best[height<=$h]/best")
                    addOption("-S", "res:$h,proto,vcodec:h264,ext:mp4:m4a")
                }
                else -> {
                    addOption("-f", "bestvideo+bestaudio/best")
                    addOption("-S", "proto,vcodec:h264,ext:mp4:m4a")
                }
            }
            addOption("--merge-output-format", "mp4")
            if (initialTask.embedSubtitles) {
                addOption("--write-subs")
                addOption("--write-auto-subs")
                addOption("--convert-subs", "srt")
                addOption("--sub-langs", "$lang.*,en.*,all,-live_chat")
                if (allowPostProcessEmbed) {
                    addOption("--embed-subs")
                }
            }
        }
    }

    private fun startTaskJob(
        appCtx: Context,
        initialTask: SocialDownloadTask,
        videoQuality: VideoQualityOption,
        audioFormat: AudioFormatOption,
    ) {
        val job = scope.launch {
            try {
                // Cache thumbnail locally for offline cards
                if (!initialTask.thumbnailUrl.isNullOrBlank()) {
                    launch {
                        val localThumb = downloadThumbToLocal(appCtx, initialTask.id, initialTask.thumbnailUrl)
                        if (localThumb != null) {
                            updateTask(appCtx, initialTask.id) { it.copy(localThumbPath = localThumb) }
                        }
                    }
                }

                val ytReady = initializeEngine(appCtx)
                if (!ytReady && isDirectMediaUrl(initialTask.url)) {
                    runDirectHttpDownload(appCtx, initialTask)
                    return@launch
                }
                if (!ytReady) {
                    updateTask(appCtx, initialTask.id, persist = true) {
                        it.copy(
                            status = SocialDownloadTaskStatus.FAILED,
                            statusLine = "Engine unavailable",
                            errorMessage = "yt-dlp failed to initialize on this device.",
                        )
                    }
                    return@launch
                }

                val outDir = downloadsDir(appCtx, initialTask.mode)
                val token = initialTask.id
                val outputTemplate = File(outDir, "${token}_%(title).90B.%(ext)s").absolutePath

                updateTask(appCtx, initialTask.id) {
                    it.copy(status = SocialDownloadTaskStatus.DOWNLOADING, statusLine = "Connecting…")
                }

                val progressCallback: (Float, Long, String) -> Unit = { progress, etaInSeconds, line ->
                    val cleanLine = line.trim()
                    val isPostProc = cleanLine.startsWith("[Merger]") ||
                        cleanLine.startsWith("[ExtractAudio]") ||
                        cleanLine.startsWith("[EmbedThumbnail]") ||
                        cleanLine.startsWith("[Metadata]") ||
                        cleanLine.startsWith("[ffmpeg]")
                    val speedMatch = Regex("at\\s+([\\d.]+\\s*[KMG]?i?B/s)").find(cleanLine)?.groupValues?.getOrNull(1).orEmpty()
                    val etaText = if (etaInSeconds > 0L) "ETA ${formatMediaDuration(etaInSeconds.toInt())}" else ""
                    val pct = progress.takeIf { !it.isNaN() && it >= 0f }?.coerceIn(0f, 100f) ?: -1f

                    updateTask(appCtx, initialTask.id) { prev ->
                        val nextProgress = when {
                            isPostProc -> maxOf(prev.progress, 0.96f)
                            pct >= 0f -> (pct / 100f).coerceIn(0f, 0.99f)
                            else -> prev.progress
                        }
                        prev.copy(
                            status = if (isPostProc) SocialDownloadTaskStatus.PROCESSING else SocialDownloadTaskStatus.DOWNLOADING,
                            progress = nextProgress,
                            speedText = if (speedMatch.isNotBlank()) speedMatch else prev.speedText,
                            etaText = if (etaText.isNotBlank()) etaText else prev.etaText,
                            statusLine = when {
                                isPostProc -> "Merging & embedding metadata…"
                                pct >= 0f -> "${pct.roundToInt()}%" +
                                    (if (speedMatch.isNotBlank()) " · $speedMatch" else "") +
                                    (if (etaText.isNotBlank()) " · $etaText" else "")
                                cleanLine.isNotBlank() -> cleanLine.take(64)
                                else -> prev.statusLine
                            },
                        )
                    }
                }

                val primaryReq = buildDownloadRequest(initialTask, outputTemplate, videoQuality, audioFormat, allowPostProcessEmbed = true)
                try {
                    YoutubeDL.getInstance().execute(primaryReq, token, progressCallback)
                } catch (firstErr: Throwable) {
                    // Retry once without post-process embed flags if ffmpeg rejects embedding cover art / subs on this site
                    if (firstErr is CancellationException) throw firstErr
                    if (initialTask.embedThumbnail || initialTask.embedSubtitles || initialTask.embedMetadata) {
                        updateTask(appCtx, initialTask.id) {
                            it.copy(status = SocialDownloadTaskStatus.PROCESSING, statusLine = "Retrying stream without embed container…")
                        }
                        val safeReq = buildDownloadRequest(initialTask, outputTemplate, videoQuality, audioFormat, allowPostProcessEmbed = false)
                        YoutubeDL.getInstance().execute(safeReq, token, progressCallback)
                    } else {
                        throw firstErr
                    }
                }

                // Locate downloaded media output AND any extracted .srt/.vtt subtitle files
                val tokenFiles = outDir.listFiles()
                    ?.filter {
                        it.isFile &&
                            it.name.startsWith("${token}_") &&
                            !it.name.endsWith(".part") &&
                            !it.name.endsWith(".ytdl") &&
                            !it.name.endsWith(".temp")
                    }
                    .orEmpty()

                val subtitleExts = setOf("srt", "vtt", "ass", "lrc")
                val rawSubFile = tokenFiles
                    .filter { it.extension.lowercase(Locale.US) in subtitleExts && it.length() > 0L }
                    .sortedBy { if (it.extension.equals("srt", true)) 0 else 1 }
                    .firstOrNull()

                val finalFile = tokenFiles
                    .filterNot { it.extension.lowercase(Locale.US) in subtitleExts }
                    .maxByOrNull { it.length() }

                if (finalFile != null && finalFile.exists() && finalFile.length() > 0L) {
                    val prettyTitle = initialTask.title.takeIf {
                        it.isNotBlank() && !it.endsWith(" media")
                    } ?: finalFile.nameWithoutExtension.removePrefix("${token}_").replace('_', ' ').trim()

                    var savedSubPath = ""
                    if (rawSubFile != null && rawSubFile.exists()) {
                        val subDest = File(subtitlesDir(appCtx), rawSubFile.name)
                        runCatching { rawSubFile.copyTo(subDest, overwrite = true); rawSubFile.delete() }
                        savedSubPath = if (subDest.exists()) subDest.absolutePath else rawSubFile.absolutePath
                        val subMime = if (savedSubPath.endsWith(".vtt", true)) "text/vtt" else "application/x-subrip"
                        StudioDirectories.saveFileToPublicSocialDownloads(
                            context = appCtx,
                            sourceFile = File(savedSubPath),
                            title = prettyTitle.ifBlank { initialTask.title },
                            subFolder = "Subtitles",
                            mimeType = subMime,
                            extOverride = File(savedSubPath).extension,
                        )
                    }

                    val extLower = finalFile.extension.lowercase(Locale.US).ifBlank { initialTask.ext }
                    val isAudioOut = initialTask.mode == DownloadMediaMode.AUDIO || extLower in setOf("mp3", "m4a", "opus", "ogg", "wav", "flac")
                    val mime = mimeForExt(extLower, isAudioOut)
                    val publicUri = StudioDirectories.saveFileToPublicSocialDownloads(
                        context = appCtx,
                        sourceFile = finalFile,
                        title = prettyTitle.ifBlank { initialTask.title },
                        subFolder = if (isAudioOut) "Audio" else "Videos",
                        mimeType = mime,
                        extOverride = extLower,
                    ).getOrNull()?.toString().orEmpty()

                    updateTask(appCtx, initialTask.id, persist = true) {
                        it.copy(
                            title = prettyTitle.ifBlank { it.title },
                            outputPath = finalFile.absolutePath,
                            subtitlePath = savedSubPath,
                            publicDownloadsUri = publicUri,
                            ext = extLower,
                            fileSizeBytes = finalFile.length(),
                            progress = 1f,
                            speedText = "",
                            etaText = "",
                            status = SocialDownloadTaskStatus.COMPLETED,
                            statusLine = buildString {
                                append("Saved to ${StudioDirectories.SOCIAL_DOWNLOADS_FOLDER}")
                                append(" · ${formatMediaBytes(finalFile.length())}")
                                if (savedSubPath.isNotBlank()) append(" · Subtitles ready")
                            },
                        )
                    }
                } else {
                    updateTask(appCtx, initialTask.id, persist = true) {
                        it.copy(
                            status = SocialDownloadTaskStatus.FAILED,
                            statusLine = "Output file missing",
                            errorMessage = "Download finished without producing a readable file.",
                        )
                    }
                }
            } catch (_: CancellationException) {
                updateTask(appCtx, initialTask.id, persist = true) {
                    it.copy(
                        status = SocialDownloadTaskStatus.CANCELED,
                        statusLine = "Canceled",
                        speedText = "",
                        etaText = "",
                    )
                }
            } catch (err: Throwable) {
                // If user pasted a direct MP4/MP3 link and yt-dlp hit a snag, try direct HTTP fallback
                if (isDirectMediaUrl(initialTask.url)) {
                    runCatching { runDirectHttpDownload(appCtx, initialTask) }.onFailure { fallbackErr ->
                        updateTask(appCtx, initialTask.id, persist = true) {
                            it.copy(
                                status = SocialDownloadTaskStatus.FAILED,
                                statusLine = "Download failed",
                                errorMessage = fallbackErr.message?.take(140) ?: err.message?.take(140) ?: "Unknown error",
                            )
                        }
                    }
                } else {
                    updateTask(appCtx, initialTask.id, persist = true) {
                        it.copy(
                            status = SocialDownloadTaskStatus.FAILED,
                            statusLine = "Download failed",
                            errorMessage = err.message?.lineSequence()?.lastOrNull { l -> l.contains("ERROR", true) }
                                ?.take(160) ?: err.message?.take(160) ?: "Failed to download URL.",
                        )
                    }
                }
            } finally {
                activeJobs.remove(initialTask.id)
            }
        }
        activeJobs[initialTask.id] = job
    }

    private suspend fun runDirectHttpDownload(appCtx: Context, task: SocialDownloadTask) {
        updateTask(appCtx, task.id) {
            it.copy(status = SocialDownloadTaskStatus.DOWNLOADING, statusLine = "Downloading direct media…")
        }
        val req = Request.Builder().url(task.url).header("User-Agent", USER_AGENT).get().build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = resp.body ?: error("Empty response")
            val total = body.contentLength()
            val urlExt = task.url.substringBefore('?').substringAfterLast('.', "").lowercase(Locale.US)
                .takeIf { it.length in 2..5 } ?: task.ext
            val dest = File(downloadsDir(appCtx, task.mode), "${task.id}_direct.$urlExt")
            var copied = 0L
            body.byteStream().use { input ->
                FileOutputStream(dest).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var lastEmit = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        copied += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmit > 160L) {
                            lastEmit = now
                            val frac = if (total > 0L) (copied.toFloat() / total).coerceIn(0f, 0.99f) else 0f
                            updateTask(appCtx, task.id) {
                                it.copy(
                                    progress = frac,
                                    statusLine = if (total > 0L) "${(frac * 100f).roundToInt()}% · ${formatMediaBytes(copied)}"
                                    else formatMediaBytes(copied),
                                )
                            }
                        }
                    }
                }
            }
            val isAudioOut = task.mode == DownloadMediaMode.AUDIO || urlExt in setOf("mp3", "m4a", "opus", "ogg", "wav", "flac")
            val publicUri = StudioDirectories.saveFileToPublicSocialDownloads(
                context = appCtx,
                sourceFile = dest,
                title = task.title,
                subFolder = if (isAudioOut) "Audio" else "Videos",
                mimeType = mimeForExt(urlExt, isAudioOut),
                extOverride = urlExt,
            ).getOrNull()?.toString().orEmpty()
            updateTask(appCtx, task.id, persist = true) {
                it.copy(
                    outputPath = dest.absolutePath,
                    publicDownloadsUri = publicUri,
                    ext = urlExt,
                    fileSizeBytes = dest.length(),
                    progress = 1f,
                    status = SocialDownloadTaskStatus.COMPLETED,
                    statusLine = "Saved to ${StudioDirectories.SOCIAL_DOWNLOADS_FOLDER} · ${formatMediaBytes(dest.length())}",
                )
            }
        }
    }

    private fun mimeForExt(ext: String, isAudio: Boolean): String = when (ext.lowercase(Locale.US)) {
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "opus", "ogg" -> "audio/ogg"
        "wav" -> "audio/wav"
        "webm" -> if (isAudio) "audio/webm" else "video/webm"
        "mkv" -> "video/x-matroska"
        else -> if (isAudio) "audio/mp4" else "video/mp4"
    }

    /**
     * Extracts the audio track from an already-downloaded social video directly offline via
     * Android MediaExtractor + MediaMuxer into M4A (with WAV fallback if needed), registers it
     * in Download/V-E-AI Social Downloads/Audio, and adds the extracted Audio task to the queue.
     */
    suspend fun extractAudioFromVideoTask(
        context: Context,
        sourceTask: SocialDownloadTask,
    ): Result<SocialDownloadTask> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        runCatching {
            val srcFile = File(sourceTask.outputPath)
            require(srcFile.exists() && srcFile.length() > 0L) { "Source video file missing." }
            val outId = "aud_${UUID.randomUUID().toString().take(8)}"
            val cleanTitle = "${sourceTask.title.take(48)} (Audio)"
            val outM4a = File(downloadsDir(appCtx, DownloadMediaMode.AUDIO), "${outId}_${StudioDirectories.sanitizeName(sourceTask.title, 40)}.m4a")

            val extractor = android.media.MediaExtractor()
            var muxer: android.media.MediaMuxer? = null
            var extractedOk = false
            try {
                extractor.setDataSource(srcFile.absolutePath)
                var audioTrackIdx = -1
                var audioFmt: android.media.MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(android.media.MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        audioTrackIdx = i
                        audioFmt = fmt
                        break
                    }
                }
                if (audioTrackIdx >= 0 && audioFmt != null) {
                    extractor.selectTrack(audioTrackIdx)
                    muxer = android.media.MediaMuxer(outM4a.absolutePath, android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                    val outTrack = muxer.addTrack(audioFmt)
                    muxer.start()
                    val buf = java.nio.ByteBuffer.allocate(512 * 1024)
                    val info = android.media.MediaCodec.BufferInfo()
                    while (true) {
                        val sz = extractor.readSampleData(buf, 0)
                        if (sz < 0) break
                        info.offset = 0
                        info.size = sz
                        info.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                        info.flags = extractor.sampleFlags
                        muxer.writeSampleData(outTrack, buf, info)
                        extractor.advance()
                    }
                    extractedOk = true
                }
            } finally {
                runCatching { muxer?.stop() }
                runCatching { muxer?.release() }
                runCatching { extractor.release() }
            }

            if (!extractedOk || !outM4a.exists() || outM4a.length() <= 0L) {
                // Fallback to yt-dlp audio-only extraction from source URL if video mux container didn't allow M4A remux
                if (sourceTask.url.startsWith("http", true)) {
                    val fallbackTask = enqueueDownload(
                        context = appCtx,
                        url = sourceTask.url,
                        title = cleanTitle,
                        uploader = sourceTask.uploader,
                        platformName = sourceTask.platformName,
                        thumbnailUrl = sourceTask.thumbnailUrl,
                        durationSec = sourceTask.durationSec,
                        mode = DownloadMediaMode.AUDIO,
                        audioFormat = AudioFormatOption.M4A,
                        embedSubtitles = false,
                        embedThumbnail = sourceTask.embedThumbnail,
                        embedMetadata = sourceTask.embedMetadata,
                    )
                    return@runCatching fallbackTask
                }
                error("No audio stream found in this video.")
            }

            val publicUri = StudioDirectories.saveFileToPublicSocialDownloads(
                context = appCtx,
                sourceFile = outM4a,
                title = cleanTitle,
                subFolder = "Audio",
                mimeType = "audio/mp4",
                extOverride = "m4a",
            ).getOrNull()?.toString().orEmpty()

            val newTask = SocialDownloadTask(
                id = outId,
                url = sourceTask.url,
                title = cleanTitle,
                uploader = sourceTask.uploader,
                platformName = sourceTask.platformName,
                thumbnailUrl = sourceTask.thumbnailUrl,
                localThumbPath = sourceTask.localThumbPath,
                durationSec = sourceTask.durationSec,
                mode = DownloadMediaMode.AUDIO,
                qualityLabel = "M4A Audio",
                ext = "m4a",
                outputPath = outM4a.absolutePath,
                subtitlePath = sourceTask.subtitlePath,
                publicDownloadsUri = publicUri,
                fileSizeBytes = outM4a.length(),
                progress = 1f,
                status = SocialDownloadTaskStatus.COMPLETED,
                statusLine = "Audio extracted · Download/${StudioDirectories.SOCIAL_DOWNLOADS_FOLDER}/Audio",
            )
            _tasks.update { listOf(newTask) + it }
            saveHistory(appCtx)
            newTask
        }
    }

    fun cancelTask(context: Context, taskId: String) {
        val appCtx = context.applicationContext
        runCatching { YoutubeDL.getInstance().destroyProcessById(taskId) }
        activeJobs.remove(taskId)?.cancel()
        updateTask(appCtx, taskId, persist = true) {
            if (it.isActive) it.copy(
                status = SocialDownloadTaskStatus.CANCELED,
                statusLine = "Canceled",
                speedText = "",
                etaText = "",
            ) else it
        }
    }

    fun retryTask(context: Context, taskId: String) {
        val appCtx = context.applicationContext
        val existing = _tasks.value.firstOrNull { it.id == taskId } ?: return
        val qOpt = VideoQualityOption.entries.firstOrNull { it.label.equals(existing.qualityLabel, true) }
            ?: _preferences.value.defaultVideoQuality
        val aOpt = AudioFormatOption.entries.firstOrNull { existing.qualityLabel.startsWith(it.label, true) }
            ?: _preferences.value.defaultAudioFormat
        val reset = existing.copy(
            progress = 0f,
            status = SocialDownloadTaskStatus.FETCHING,
            statusLine = "Retrying…",
            errorMessage = "",
        )
        updateTask(appCtx, taskId, persist = true) { reset }
        startTaskJob(appCtx, reset, qOpt, aOpt)
    }

    fun deleteTask(context: Context, taskId: String, deleteFile: Boolean = true) {
        val appCtx = context.applicationContext
        val target = _tasks.value.firstOrNull { it.id == taskId }
        if (target?.isActive == true) {
            runCatching { YoutubeDL.getInstance().destroyProcessById(taskId) }
            activeJobs.remove(taskId)?.cancel()
        }
        if (deleteFile && target != null) {
            runCatching { if (target.outputPath.isNotBlank()) File(target.outputPath).delete() }
            runCatching { if (target.subtitlePath.isNotBlank()) File(target.subtitlePath).delete() }
            runCatching { if (!target.localThumbPath.isNullOrBlank()) File(target.localThumbPath).delete() }
        }
        _tasks.update { list -> list.filterNot { it.id == taskId } }
        saveHistory(appCtx)
    }

    fun clearCompleted(context: Context) {
        val appCtx = context.applicationContext
        _tasks.update { list -> list.filterNot { it.status == SocialDownloadTaskStatus.COMPLETED } }
        saveHistory(appCtx)
    }

    fun updatePreferences(context: Context, transform: (DownloaderPreferences) -> DownloaderPreferences) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        _preferences.update(transform)
        savePreferences(appCtx)
    }

    /** Copies a downloaded file to Movies/Video-Editor-AI or Music/Video-Editor-AI via MediaStore (zero broad permissions). */
    suspend fun saveToDeviceGallery(context: Context, task: SocialDownloadTask): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val src = File(task.outputPath)
                require(src.exists() && src.length() > 0L) { "Downloaded file not found." }
                val isAudio = task.mode == DownloadMediaMode.AUDIO ||
                    task.ext.lowercase(Locale.US) in setOf("mp3", "m4a", "opus", "ogg", "wav", "flac")
                val safeName = task.title
                    .replace(Regex("[^a-zA-Z0-9._ -]+"), "_")
                    .trim()
                    .take(60)
                    .ifBlank { task.id }
                val fileName = "$safeName.${task.ext.ifBlank { if (isAudio) "m4a" else "mp4" }}"
                val mime = when (task.ext.lowercase(Locale.US)) {
                    "mp3" -> "audio/mpeg"
                    "m4a" -> "audio/mp4"
                    "opus", "ogg" -> "audio/ogg"
                    "wav" -> "audio/wav"
                    "webm" -> if (isAudio) "audio/webm" else "video/webm"
                    "mkv" -> "video/x-matroska"
                    else -> if (isAudio) "audio/mp4" else "video/mp4"
                }
                val resolver = context.contentResolver
                val collection = if (isAudio) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    } else MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    } else MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(
                            MediaStore.MediaColumns.RELATIVE_PATH,
                            if (isAudio) "${Environment.DIRECTORY_MUSIC}/Video-Editor-AI"
                            else "${Environment.DIRECTORY_MOVIES}/Video-Editor-AI",
                        )
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                }
                val uri = resolver.insert(collection, values) ?: error("Unable to create media entry.")
                resolver.openOutputStream(uri)?.use { out ->
                    src.inputStream().use { inp -> inp.copyTo(out) }
                } ?: error("Unable to write media stream.")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                if (isAudio) "Saved to Music/Video-Editor-AI" else "Saved to Movies/Video-Editor-AI"
            }
        }

    fun taskFileUri(task: SocialDownloadTask): String? {
        if (task.outputPath.isBlank()) return null
        val f = File(task.outputPath)
        return if (f.exists() && f.length() > 0L) Uri.fromFile(f).toString() else null
    }

    private fun downloadThumbToLocal(appCtx: Context, id: String, url: String): String? = runCatching {
        val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).get().build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val bytes = resp.body?.bytes() ?: return null
            if (bytes.isEmpty() || bytes.size > 4 * 1024 * 1024) return null
            val f = File(thumbsDir(appCtx), "$id.jpg")
            f.writeBytes(bytes)
            f.absolutePath
        }
    }.getOrNull()

    private fun updateTask(
        appCtx: Context,
        id: String,
        persist: Boolean = false,
        transform: (SocialDownloadTask) -> SocialDownloadTask,
    ) {
        _tasks.update { list -> list.map { if (it.id == id) transform(it) else it } }
        if (persist) saveHistory(appCtx)
    }

    private fun loadPreferences(appCtx: Context) {
        val f = File(appCtx.filesDir, PREFS_FILE)
        if (!f.exists()) return
        runCatching {
            val o = JSONObject(f.readText())
            _preferences.value = DownloaderPreferences(
                autoUpdateOnOpen = o.optBoolean("autoUpdateOnOpen", true),
                channel = YtDlpChannel.entries.firstOrNull { it.key == o.optString("channel") } ?: YtDlpChannel.STABLE,
                defaultMode = DownloadMediaMode.entries.firstOrNull { it.key == o.optString("defaultMode") } ?: DownloadMediaMode.VIDEO,
                defaultVideoQuality = VideoQualityOption.entries.firstOrNull { it.key == o.optString("defaultVideoQuality") } ?: VideoQualityOption.Q1080,
                defaultAudioFormat = AudioFormatOption.entries.firstOrNull { it.key == o.optString("defaultAudioFormat") } ?: AudioFormatOption.M4A,
                embedThumbnail = o.optBoolean("embedThumbnail", true),
                embedMetadata = o.optBoolean("embedMetadata", true),
                downloadSubtitles = o.optBoolean("downloadSubtitles", false),
                concurrentFragments = o.optInt("concurrentFragments", 4).coerceIn(1, 8),
            )
        }
    }

    private fun savePreferences(appCtx: Context) {
        runCatching {
            val p = _preferences.value
            val o = JSONObject()
                .put("autoUpdateOnOpen", p.autoUpdateOnOpen)
                .put("channel", p.channel.key)
                .put("defaultMode", p.defaultMode.key)
                .put("defaultVideoQuality", p.defaultVideoQuality.key)
                .put("defaultAudioFormat", p.defaultAudioFormat.key)
                .put("embedThumbnail", p.embedThumbnail)
                .put("embedMetadata", p.embedMetadata)
                .put("downloadSubtitles", p.downloadSubtitles)
                .put("concurrentFragments", p.concurrentFragments)
            File(appCtx.filesDir, PREFS_FILE).writeText(o.toString())
        }
    }

    private fun loadHistory(appCtx: Context) {
        val f = File(appCtx.filesDir, HISTORY_FILE)
        if (!f.exists()) return
        runCatching {
            val arr = JSONArray(f.readText())
            val out = mutableListOf<SocialDownloadTask>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val statusRaw = SocialDownloadTaskStatus.entries.firstOrNull { it.key == o.optString("status") }
                    ?: SocialDownloadTaskStatus.FAILED
                // Interrupted active tasks become Canceled on cold launch (matches Seal DownloaderV2)
                val status = if (
                    statusRaw == SocialDownloadTaskStatus.FETCHING ||
                    statusRaw == SocialDownloadTaskStatus.DOWNLOADING ||
                    statusRaw == SocialDownloadTaskStatus.PROCESSING
                ) SocialDownloadTaskStatus.CANCELED else statusRaw
                out.add(
                    SocialDownloadTask(
                        id = o.optString("id"),
                        url = o.optString("url"),
                        title = o.optString("title"),
                        uploader = o.optString("uploader"),
                        platformName = o.optString("platformName", "Web"),
                        thumbnailUrl = o.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                        localThumbPath = o.optString("localThumbPath").takeIf { it.isNotBlank() && File(it).exists() },
                        durationSec = o.optInt("durationSec", 0),
                        mode = DownloadMediaMode.entries.firstOrNull { it.key == o.optString("mode") } ?: DownloadMediaMode.VIDEO,
                        qualityLabel = o.optString("qualityLabel", "1080p"),
                        formatId = o.optString("formatId"),
                        ext = o.optString("ext", "mp4"),
                        outputPath = o.optString("outputPath"),
                        subtitlePath = o.optString("subtitlePath"),
                        subtitleLang = o.optString("subtitleLang", "en"),
                        publicDownloadsUri = o.optString("publicDownloadsUri"),
                        fileSizeBytes = o.optLong("fileSizeBytes", 0L),
                        progress = if (status == SocialDownloadTaskStatus.COMPLETED) 1f else o.optDouble("progress", 0.0).toFloat(),
                        status = status,
                        statusLine = if (status == SocialDownloadTaskStatus.CANCELED && statusRaw != SocialDownloadTaskStatus.CANCELED) "Interrupted — tap retry" else o.optString("statusLine"),
                        errorMessage = o.optString("errorMessage"),
                        createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                        embedSubtitles = o.optBoolean("embedSubtitles", false),
                        embedThumbnail = o.optBoolean("embedThumbnail", true),
                        embedMetadata = o.optBoolean("embedMetadata", true),
                    ),
                )
            }
            _tasks.value = out
        }
    }

    private fun saveHistory(appCtx: Context) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val arr = JSONArray()
                _tasks.value.take(100).forEach { t ->
                    arr.put(
                        JSONObject()
                            .put("id", t.id)
                            .put("url", t.url)
                            .put("title", t.title)
                            .put("uploader", t.uploader)
                            .put("platformName", t.platformName)
                            .put("thumbnailUrl", t.thumbnailUrl.orEmpty())
                            .put("localThumbPath", t.localThumbPath.orEmpty())
                            .put("durationSec", t.durationSec)
                            .put("mode", t.mode.key)
                            .put("qualityLabel", t.qualityLabel)
                            .put("formatId", t.formatId)
                            .put("ext", t.ext)
                            .put("outputPath", t.outputPath)
                            .put("subtitlePath", t.subtitlePath)
                            .put("subtitleLang", t.subtitleLang)
                            .put("publicDownloadsUri", t.publicDownloadsUri)
                            .put("fileSizeBytes", t.fileSizeBytes)
                            .put("progress", t.progress.toDouble())
                            .put("status", t.status.key)
                            .put("statusLine", t.statusLine)
                            .put("errorMessage", t.errorMessage)
                            .put("createdAtMs", t.createdAtMs)
                            .put("embedSubtitles", t.embedSubtitles)
                            .put("embedThumbnail", t.embedThumbnail)
                            .put("embedMetadata", t.embedMetadata),
                    )
                }
                File(appCtx.filesDir, HISTORY_FILE).writeText(arr.toString())
            }
        }
    }
}
