package com.example.data

import android.content.Context
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

data class AiStudioJobInfo(
    val id: String,
    val projectId: String,
    val kind: String, // social_download | tts_voiceover | image_gen | auto_captions
    val label: String,
    val status: String = "running", // running | done | err
    val progressPct: Int = 0,
    val detail: String = "",
    val mediaId: String = "",
    val clipId: String = "",
    val fileUri: String = "",
    val error: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
)

/**
 * Coordinates long-running background tasks triggered by the autonomous AI Director
 * (social .mp4 downloads, neural/cloned TTS voiceovers, AI images, auto-captions).
 *
 * Lets the AI either wait cleanly for completion OR launch tasks in the background,
 * keep editing/scripting other parts of the project, and later call `wait_for_jobs`.
 */
object AiBackgroundJobManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _jobs = MutableStateFlow<Map<String, AiStudioJobInfo>>(emptyMap())
    val jobs: StateFlow<Map<String, AiStudioJobInfo>> = _jobs.asStateFlow()

    private val waiters = ConcurrentHashMap<String, CompletableDeferred<AiStudioJobInfo>>()

    private fun updateJob(jobId: String, transform: (AiStudioJobInfo) -> AiStudioJobInfo) {
        var latest: AiStudioJobInfo? = null
        _jobs.update { cur ->
            val prev = cur[jobId] ?: return@update cur
            val next = transform(prev)
            latest = next
            cur + (jobId to next)
        }
        val cur = latest
        if (cur != null && cur.status != "running") {
            waiters.remove(jobId)?.complete(cur)
        }
    }

    fun listProjectJobs(projectId: String): List<AiStudioJobInfo> =
        _jobs.value.values.filter { it.projectId == projectId }.sortedByDescending { it.createdAtMs }

    suspend fun launchSocialDownloadJob(
        context: Context,
        projectId: String,
        url: String,
        mode: DownloadMediaMode,
        quality: VideoQualityOption,
        audioFormat: AudioFormatOption,
        downloadSubtitles: Boolean,
        autoImportToTimeline: Boolean,
        targetLane: String?,
        waitForCompletion: Boolean,
        waitTimeoutSec: Int = 90,
    ): AiStudioJobInfo {
        val appCtx = context.applicationContext
        val jobId = "job_${UUID.randomUUID().toString().take(8)}"
        val deferred = CompletableDeferred<AiStudioJobInfo>()
        waiters[jobId] = deferred

        val task = SocialDownloaderEngine.enqueueDownload(
            context = appCtx,
            url = url,
            mode = mode,
            videoQuality = quality,
            audioFormat = audioFormat,
            embedSubtitles = downloadSubtitles,
        )

        val initial = AiStudioJobInfo(
            id = jobId,
            projectId = projectId,
            kind = "social_download",
            label = "${mode.label} download (${task.platformName})",
            status = "running",
            detail = "Queued ${task.title} (${task.ext})",
        )
        _jobs.update { it + (jobId to initial) }

        scope.launch {
            val terminalTask = withTimeoutOrNull(180_000L) {
                SocialDownloaderEngine.tasks
                    .first { list ->
                        val t = list.firstOrNull { it.id == task.id }
                        t != null && !t.isActive
                    }
                    .firstOrNull { it.id == task.id }
            }

            if (terminalTask == null || terminalTask.status != SocialDownloadTaskStatus.COMPLETED) {
                val errMsg = terminalTask?.errorMessage?.ifBlank { terminalTask.statusLine } ?: "Download timed out or failed."
                updateJob(jobId) {
                    it.copy(
                        status = "err",
                        error = errMsg,
                        detail = errMsg,
                    )
                }
                return@launch
            }

            val fileUri = SocialDownloaderEngine.taskFileUri(terminalTask).orEmpty()
            val durMs = (terminalTask.durationSec * 1000L).coerceAtLeast(if (mode == DownloadMediaMode.AUDIO) 4000L else 5000L)
            val mediaKind = if (mode == DownloadMediaMode.AUDIO) "audio" else "video"
            val savedMedia = if (fileUri.isNotBlank()) {
                StudioRuntime.addMediaToProject(
                    projectId = projectId,
                    name = terminalTask.title,
                    kind = mediaKind,
                    uri = fileUri,
                    durationMs = durMs,
                )
            } else {
                null
            }

            var placedClipId = ""
            if (autoImportToTimeline && savedMedia != null) {
                val trkType = when (targetLane?.uppercase()) {
                    "OV" -> TrackType.OVERLAY
                    "A1" -> TrackType.AUDIO
                    else -> if (mediaKind == "audio") TrackType.AUDIO else TrackType.VIDEO
                }
                val laneId = targetLane?.takeIf { it.isNotBlank() } ?: trkType.laneId
                val placed = StudioRuntime.addClipToProject(
                    projectId = projectId,
                    trackType = trkType,
                    name = terminalTask.title.take(36),
                    durationMs = durMs,
                    colorHex = if (trkType == TrackType.AUDIO) "#0f766e" else "#2563eb",
                    mediaUri = savedMedia.uri,
                    mediaKind = mediaKind,
                    targetTrackId = laneId,
                )
                placedClipId = placed?.id.orEmpty()
            }

            // If subtitles were downloaded (.srt / .vtt), import them directly onto T1 & Scripts
            var importedSubCount = 0
            val subFile = terminalTask.subtitlePath.takeIf { it.isNotBlank() }?.let { File(it) }
            if (subFile != null && subFile.exists()) {
                val subText = runCatching { subFile.readText() }.getOrDefault("")
                if (subText.isNotBlank()) {
                    StudioRuntime.addOrUpdateScriptInProject(
                        projectId = projectId,
                        title = "${terminalTask.title.take(40)} (Subtitles)",
                        kind = "captions",
                        body = subText,
                    )
                    if (autoImportToTimeline) {
                        importedSubCount = StudioRuntime.importCaptionsFromScriptBodyInProject(projectId, subText)
                    }
                }
            }

            val summary = buildString {
                append("Downloaded ${terminalTask.ext.uppercase()} (${terminalTask.title.take(40)})")
                if (placedClipId.isNotBlank()) append(" · added to timeline")
                if (importedSubCount > 0) append(" · imported $importedSubCount subtitle cues")
            }
            updateJob(jobId) {
                it.copy(
                    status = "done",
                    progressPct = 100,
                    detail = summary,
                    mediaId = savedMedia?.id.orEmpty(),
                    clipId = placedClipId,
                    fileUri = fileUri,
                )
            }
        }

        if (waitForCompletion) {
            withTimeoutOrNull(waitTimeoutSec.coerceIn(5, 180) * 1000L) {
                deferred.await()
            }
        }
        return _jobs.value[jobId] ?: initial
    }

    suspend fun launchTtsVoiceoverJob(
        context: Context,
        projectId: String,
        scriptText: String,
        title: String,
        voiceProfileId: String?,
        ttsModelId: String?,
        addToTimeline: Boolean,
        startTimeMs: Long?,
        waitForCompletion: Boolean,
    ): AiStudioJobInfo {
        val appCtx = context.applicationContext
        val jobId = "job_${UUID.randomUUID().toString().take(8)}"
        val deferred = CompletableDeferred<AiStudioJobInfo>()
        waiters[jobId] = deferred

        val initial = AiStudioJobInfo(
            id = jobId,
            projectId = projectId,
            kind = "tts_voiceover",
            label = "Voiceover (${title.take(24)})",
            status = "running",
            detail = "Synthesizing speech…",
        )
        _jobs.update { it + (jobId to initial) }

        scope.launch {
            val engine = VoiceAndSpeechEngine(appCtx)
            try {
                val chosenModel = ttsModelId?.takeIf { it.isNotBlank() } ?: engine.getSelectedTtsModelId()
                val profiles = engine.loadProfiles()
                val chosenProfile = voiceProfileId?.let { id -> profiles.firstOrNull { it.id == id } }
                    ?: profiles.firstOrNull()
                    ?: VoiceCloneProfile(
                        id = "default_sys",
                        name = "Default Voice",
                        languageTag = "en-US",
                        engineId = chosenModel,
                    )
                val synth = engine.synthesizeToTimelineWav(
                    text = scriptText,
                    profile = chosenProfile,
                    selectedTtsModelId = chosenModel,
                )
                if (!synth.ok || synth.localUri.isBlank()) {
                    val errMsg = synth.error.ifBlank { "Voiceover synthesis failed" }
                    updateJob(jobId) { it.copy(status = "err", error = errMsg, detail = errMsg) }
                    return@launch
                }
                val savedMedia = StudioRuntime.addMediaToProject(
                    projectId = projectId,
                    name = title.ifBlank { "AI Voiceover" },
                    kind = "audio",
                    uri = synth.localUri,
                    durationMs = synth.estimatedDurationMs,
                )
                var placedId = ""
                if (addToTimeline) {
                    val clip = StudioRuntime.addClipToProject(
                        projectId = projectId,
                        trackType = TrackType.AUDIO,
                        name = title.ifBlank { "AI Voiceover" }.take(36),
                        durationMs = synth.estimatedDurationMs,
                        colorHex = "#0f766e",
                        desiredStartMs = startTimeMs,
                        mediaUri = synth.localUri,
                        mediaKind = "audio",
                        targetTrackId = "A1",
                    )
                    placedId = clip?.id.orEmpty()
                }
                updateJob(jobId) {
                    it.copy(
                        status = "done",
                        progressPct = 100,
                        detail = "Synthesized ${(synth.estimatedDurationMs / 1000f)}s via ${synth.engineUsed}",
                        mediaId = savedMedia?.id.orEmpty(),
                        clipId = placedId,
                        fileUri = synth.localUri,
                    )
                }
            } finally {
                engine.release()
            }
        }

        if (waitForCompletion) {
            withTimeoutOrNull(90_000L) { deferred.await() }
        }
        return _jobs.value[jobId] ?: initial
    }

    suspend fun launchAiImageJob(
        context: Context,
        projectId: String,
        apiKey: String,
        selectedImageModelId: String,
        prompt: String,
        aspectRatio: String,
        title: String,
        addToTimeline: Boolean,
        trackType: TrackType,
        durationMs: Long,
        waitForCompletion: Boolean,
    ): AiStudioJobInfo {
        val appCtx = context.applicationContext
        val jobId = "job_${UUID.randomUUID().toString().take(8)}"
        val deferred = CompletableDeferred<AiStudioJobInfo>()
        waiters[jobId] = deferred

        val initial = AiStudioJobInfo(
            id = jobId,
            projectId = projectId,
            kind = "image_gen",
            label = "AI Image (${title.take(24)})",
            status = "running",
            detail = "Generating image…",
        )
        _jobs.update { it + (jobId to initial) }

        scope.launch {
            val res = GeminiByokClient.generatePosterImage(
                context = appCtx,
                apiKey = apiKey,
                selectedImageModelId = selectedImageModelId,
                prompt = prompt,
                aspectRatio = aspectRatio,
            )
            if (!res.ok || res.localUri.isNullOrBlank()) {
                val errMsg = res.error.ifBlank { "Image generation failed" }
                updateJob(jobId) { it.copy(status = "err", error = errMsg, detail = errMsg) }
                return@launch
            }
            val savedMedia = StudioRuntime.addMediaToProject(
                projectId = projectId,
                name = title.ifBlank { "AI Visual" },
                kind = "image",
                uri = res.localUri,
                durationMs = durationMs,
            )
            var placedId = ""
            if (addToTimeline) {
                val clip = StudioRuntime.addClipToProject(
                    projectId = projectId,
                    trackType = trackType,
                    name = title.ifBlank { "AI Visual" }.take(36),
                    durationMs = durationMs,
                    colorHex = "#7c3aed",
                    mediaUri = res.localUri,
                    mediaKind = "image",
                    thumbUri = res.localUri,
                    targetTrackId = trackType.laneId,
                )
                placedId = clip?.id.orEmpty()
            }
            updateJob(jobId) {
                it.copy(
                    status = "done",
                    progressPct = 100,
                    detail = "Generated via ${res.modelUsed}",
                    mediaId = savedMedia?.id.orEmpty(),
                    clipId = placedId,
                    fileUri = res.localUri,
                )
            }
        }

        if (waitForCompletion) {
            withTimeoutOrNull(90_000L) { deferred.await() }
        }
        return _jobs.value[jobId] ?: initial
    }

    suspend fun awaitJobs(
        projectId: String,
        requestedIds: List<String>,
        timeoutSec: Int = 60,
    ): List<AiStudioJobInfo> {
        val targets = if (requestedIds.isNotEmpty()) {
            requestedIds.mapNotNull { id -> _jobs.value[id]?.takeIf { it.projectId == projectId } }
        } else {
            _jobs.value.values.filter { it.projectId == projectId && it.status == "running" }
        }
        val deadlineMs = System.currentTimeMillis() + timeoutSec.coerceIn(2, 180) * 1000L
        for (job in targets) {
            if (_jobs.value[job.id]?.status == "running") {
                val remaining = (deadlineMs - System.currentTimeMillis()).coerceAtLeast(100L)
                withTimeoutOrNull(remaining) {
                    waiters[job.id]?.await()
                }
            }
        }
        return if (requestedIds.isNotEmpty()) {
            requestedIds.mapNotNull { _jobs.value[it] }
        } else {
            listProjectJobs(projectId).take(10)
        }
    }

    fun jobsToJsonArray(items: List<AiStudioJobInfo>): JSONArray = JSONArray().apply {
        items.forEach { j ->
            put(
                JSONObject()
                    .put("jobId", j.id)
                    .put("kind", j.kind)
                    .put("label", j.label)
                    .put("status", j.status)
                    .put("detail", j.detail)
                    .put("mediaId", j.mediaId)
                    .put("clipId", j.clipId)
                    .put("fileUri", j.fileUri)
                    .put("error", j.error),
            )
        }
    }
}
