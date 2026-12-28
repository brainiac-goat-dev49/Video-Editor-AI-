package com.example.data

import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.ui.screens.interpolateClipKeyframes
import com.example.viewmodel.AiToolExecutor
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.roundToLong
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
import org.json.JSONArray
import org.json.JSONObject

/**
 * App-scoped reactive state + multi-project background AI agent runtime.
 * Keeps multiple concurrent AI conversations running safely across project switches
 * and when the user exits the app (backed by AiAgentForegroundService).
 */
object StudioRuntime {

    const val EXTRA_OPEN_PROJECT_ID = "extra_open_project_id"
    const val CHANNEL_AI_TASKS_ID = "ai_tasks"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var initialized = false
    private lateinit var appContext: Context
    private lateinit var storage: StudioStorage
    lateinit var networkMonitor: NetworkMonitor
        private set

    private val _projects = MutableStateFlow<List<VideoProject>>(emptyList())
    val projects: StateFlow<List<VideoProject>> = _projects.asStateFlow()

    private val _folders = MutableStateFlow<List<String>>(listOf("General", "Social", "Client"))
    val folders: StateFlow<List<String>> = _folders.asStateFlow()

    private val _filterFolder = MutableStateFlow("")
    val filterFolder: StateFlow<String> = _filterFolder.asStateFlow()

    private val _sortMode = MutableStateFlow(ProjectSort.RECENT)
    val sortMode: StateFlow<ProjectSort> = _sortMode.asStateFlow()

    private val _isLightTheme = MutableStateFlow(false)
    val isLightTheme: StateFlow<Boolean> = _isLightTheme.asStateFlow()

    private val _globalAiConfig = MutableStateFlow(GlobalAiConfig())
    val globalAiConfig: StateFlow<GlobalAiConfig> = _globalAiConfig.asStateFlow()

    private val _generatingProjectIds = MutableStateFlow<Set<String>>(emptySet())
    val generatingProjectIds: StateFlow<Set<String>> = _generatingProjectIds.asStateFlow()

    private val _projectAiStatus = MutableStateFlow<Map<String, String>>(emptyMap())
    val projectAiStatus: StateFlow<Map<String, String>> = _projectAiStatus.asStateFlow()

    private val _aiNotices = MutableStateFlow<List<AiBackgroundNotice>>(emptyList())
    val aiNotices: StateFlow<List<AiBackgroundNotice>> = _aiNotices.asStateFlow()

    private val _isAppInForeground = MutableStateFlow(true)
    val isAppInForeground: StateFlow<Boolean> = _isAppInForeground.asStateFlow()

    val viewedChatProjectId = MutableStateFlow<String?>(null)
    val activeEditorProjectId = MutableStateFlow<String?>(null)
    val selectedClipIdHint = MutableStateFlow<String?>(null)
    val playheadMsHint = MutableStateFlow(0L)

    private val _openProjectEvent = MutableStateFlow<String?>(null)
    val openProjectEvent: StateFlow<String?> = _openProjectEvent.asStateFlow()

    private val _openExportProjectEvent = MutableStateFlow<String?>(null)
    val openExportProjectEvent: StateFlow<String?> = _openExportProjectEvent.asStateFlow()

    private val _openSocialDownloaderEvent = MutableStateFlow<Triple<String, String, String>?>(null)
    val openSocialDownloaderEvent: StateFlow<Triple<String, String, String>?> = _openSocialDownloaderEvent.asStateFlow()

    private val activeJobs = ConcurrentHashMap<String, Job>()
    private var startedActivityCount = 0

    @Synchronized
    fun ensureInitialized(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        StudioDirectories.ensureAllDirectories(appContext)
        storage = StudioStorage(appContext)
        networkMonitor = NetworkMonitor(appContext)

        val initial = storage.load()
        // Finalize any leftover streaming placeholder from a killed prior process with resume support
        val cleanedProjects = initial.projects.map { proj ->
            val hasStale = proj.messages.any { it.isStreaming }
            if (!hasStale) {
                proj
            } else {
                val lastPrompt = proj.messages.lastOrNull { it.role == ChatRole.USER }?.text.orEmpty()
                val fixed = proj.messages.map { m ->
                    if (!m.isStreaming) {
                        m
                    } else {
                        val cleanedBlocks = m.blocks.map { blk ->
                            if (blk.status == "run") blk.copy(status = "err", detail = blk.detail.ifBlank { "Interrupted when app closed" })
                            else blk
                        }
                        val actionCount = cleanedBlocks.count { it.kind == ChatBlockKind.ACTION }
                        val hasPartial = cleanedBlocks.isNotEmpty() || m.text.isNotBlank() || m.tools.isNotEmpty()
                        m.copy(
                            isStreaming = false,
                            statusLabel = "",
                            blocks = cleanedBlocks,
                            text = m.text.ifBlank { "Paused when app closed — tap Continue to resume from step ${actionCount + 1}." },
                            continuation = if (hasPartial || lastPrompt.isNotBlank()) {
                                ChatContinuationState(
                                    canResume = true,
                                    reason = "App closed mid-run",
                                    stepIndex = actionCount,
                                    completedSummary = m.modifiedLabels.joinToString(", ").ifBlank {
                                        if (actionCount > 0) "Completed $actionCount action(s)" else "Paused before completion"
                                    },
                                    originalPrompt = lastPrompt,
                                )
                            } else {
                                null
                            },
                        )
                    }
                }
                proj.copy(messages = fixed, messageCount = fixed.size)
            }
        }
        _projects.value = cleanedProjects
        _folders.value = initial.folders
        _filterFolder.value = initial.filterFolder
        _sortMode.value = initial.sortMode
        _isLightTheme.value = initial.isLightTheme
        _globalAiConfig.value = initial.globalAiConfig
        scope.launch(Dispatchers.IO) {
            StudioDirectories.syncProjectsToExternalFolders(appContext, cleanedProjects)
        }

        (appContext as? Application)?.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
                override fun onActivityStarted(activity: Activity) {
                    startedActivityCount++
                    _isAppInForeground.value = startedActivityCount > 0
                }
                override fun onActivityResumed(activity: Activity) {}
                override fun onActivityPaused(activity: Activity) {}
                override fun onActivityStopped(activity: Activity) {
                    startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
                    _isAppInForeground.value = startedActivityCount > 0
                }
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
                override fun onActivityDestroyed(activity: Activity) {}
            },
        )
        initialized = true
    }

    fun persist() {
        if (!initialized) return
        val snapshotProjects = _projects.value
        storage.save(
            PersistedStudioState(
                projects = snapshotProjects,
                folders = _folders.value,
                filterFolder = _filterFolder.value,
                sortMode = _sortMode.value,
                isLightTheme = _isLightTheme.value,
                globalAiConfig = _globalAiConfig.value,
            ),
        )
        scope.launch(Dispatchers.IO) {
            StudioDirectories.syncProjectsToExternalFolders(appContext, snapshotProjects)
        }
    }

    fun getProject(projectId: String): VideoProject? = _projects.value.firstOrNull { it.id == projectId }

    fun updateProjects(transform: (List<VideoProject>) -> List<VideoProject>) {
        _projects.update(transform)
        persist()
    }

    fun updateProjectById(projectId: String, transform: (VideoProject) -> VideoProject): VideoProject? {
        var result: VideoProject? = null
        _projects.update { list ->
            list.map { p ->
                if (p.id == projectId) {
                    val u = transform(p).copy(updatedAt = System.currentTimeMillis())
                    result = u
                    u
                } else {
                    p
                }
            }
        }
        persist()
        return result
    }

    /**
     * Lightweight in-memory project update used for rapid SSE streaming text/thought ticks
     * without rewriting disk JSON 10+ times per second; call [persist] at milestones.
     */
    private fun updateProjectInMemory(projectId: String, transform: (VideoProject) -> VideoProject): VideoProject? {
        var result: VideoProject? = null
        _projects.update { list ->
            list.map { p ->
                if (p.id == projectId) {
                    val u = transform(p)
                    result = u
                    u
                } else {
                    p
                }
            }
        }
        return result
    }

    fun insertOrReplaceProject(project: VideoProject) {
        _projects.update { list ->
            if (list.any { it.id == project.id }) {
                list.map { if (it.id == project.id) project else it }
            } else {
                listOf(project) + list
            }
        }
        persist()
    }

    fun updateFolders(transform: (List<String>) -> List<String>) {
        _folders.update(transform)
        persist()
    }

    fun setFilterFolder(folder: String) {
        _filterFolder.value = folder
        persist()
    }

    fun setSortMode(sort: ProjectSort) {
        _sortMode.value = sort
        persist()
    }

    fun setLightTheme(light: Boolean) {
        _isLightTheme.value = light
        persist()
    }

    fun setGlobalAiConfig(config: GlobalAiConfig) {
        _globalAiConfig.value = config
        persist()
    }

    fun effectiveAiConfigForProject(project: VideoProject?): GlobalAiConfig {
        val g = _globalAiConfig.value
        val ov = project?.aiOverride ?: return g
        return GlobalAiConfig(
            model = ov.model ?: g.model,
            imageModel = ov.imageModel ?: g.imageModel,
            ttsModel = ov.ttsModel ?: g.ttsModel,
            voice = ov.voice ?: g.voice,
            maxTokens = ov.maxTokens ?: g.maxTokens,
            temperature = ov.temperature ?: g.temperature,
            confirmManual = ov.confirmManual ?: g.confirmManual,
            systemInstruction = ov.systemInstruction ?: g.systemInstruction,
            apiKey = ov.apiKey ?: g.apiKey,
        )
    }

    fun triggerOpenProjectFromNotification(projectId: String) {
        if (projectId.isNotBlank()) {
            _openProjectEvent.value = projectId
        }
    }

    fun clearOpenProjectEvent() {
        _openProjectEvent.value = null
    }

    fun requestExportForProject(projectId: String) {
        _openExportProjectEvent.value = projectId
    }

    fun clearExportProjectEvent() {
        _openExportProjectEvent.value = null
    }

    fun requestOpenSocialDownloader(projectId: String, url: String = "", mode: String = "video") {
        _openSocialDownloaderEvent.value = Triple(projectId, url.trim(), mode.lowercase())
    }

    fun clearOpenSocialDownloaderEvent() {
        _openSocialDownloaderEvent.value = null
    }

    fun dismissAiNotice(noticeId: String) {
        _aiNotices.update { list -> list.filterNot { it.id == noticeId } }
    }

    fun clearAiNoticesForProject(projectId: String) {
        _aiNotices.update { list -> list.filterNot { it.projectId == projectId } }
    }

    fun isProjectGenerating(projectId: String): Boolean = projectId in _generatingProjectIds.value

    fun stopAiForProject(projectId: String) {
        activeJobs.remove(projectId)?.cancel()
        _generatingProjectIds.update { it - projectId }
        _projectAiStatus.update { it - projectId }
        syncForegroundService()
    }

    fun stopAllAiTasks() {
        val keys = activeJobs.keys.toList()
        keys.forEach { k -> activeJobs.remove(k)?.cancel() }
        _generatingProjectIds.value = emptySet()
        _projectAiStatus.value = emptyMap()
        if (initialized) {
            AiAgentForegroundService.stop(appContext)
        }
    }

    private fun syncForegroundService() {
        if (!initialized) return
        val ids = _generatingProjectIds.value
        if (ids.isEmpty()) {
            AiAgentForegroundService.stop(appContext)
        } else {
            val firstTitle = ids.firstOrNull()?.let { getProject(it)?.title }.orEmpty()
            AiAgentForegroundService.startOrUpdate(
                context = appContext,
                activeCount = ids.size,
                activeLabel = firstTitle.ifBlank { "project" },
            )
        }
    }

    // =========================================================================
    // Project-Isolated Timeline / Layer / Keyframe / Script Operations
    // =========================================================================

    fun laneDisplayName(proj: VideoProject, laneId: String): String {
        val custom = proj.laneMeta[laneId]?.label?.trim().orEmpty()
        if (custom.isNotEmpty()) return custom
        return when {
            laneId == "V1" -> "Cover"
            laneId == "OV" -> "Overlay"
            laneId == "A1" -> "Audio"
            laneId == "T1" -> "Text"
            laneId == "FX" -> "Effects"
            laneId == "ADJ" -> "Filter"
            laneId.matches(Regex("^V\\d+$")) -> "Video ${laneId.drop(1)}"
            else -> laneId
        }
    }

    fun trackTypeForLaneId(laneId: String): TrackType = when (laneId) {
        "OV" -> TrackType.OVERLAY
        "A1" -> TrackType.AUDIO
        "T1" -> TrackType.TEXT
        "FX" -> TrackType.EFFECT
        "ADJ" -> TrackType.FILTER
        else -> TrackType.VIDEO
    }

    fun videoTrackIds(proj: VideoProject): List<String> {
        val out = mutableListOf("V1")
        proj.extraVideoTracks.forEach { if (it.startsWith("V") && it != "V1" && it !in out) out.add(it) }
        proj.clips.forEach { c ->
            if (c.trackType == TrackType.VIDEO && c.trackId.matches(Regex("^V\\d+$")) && c.trackId !in out) {
                out.add(c.trackId)
            }
        }
        return out
    }

    fun freeSpotOnLane(
        clips: List<TimelineClip>,
        laneId: String,
        desiredMs: Long,
        durMs: Long,
        skipClipId: String? = null,
    ): Long {
        val same = clips
            .filter { it.trackId == laneId && it.id != skipClipId }
            .sortedBy { it.startTimeMs }
        var t = desiredMs.coerceAtLeast(0L)
        for (c in same) {
            val end = c.startTimeMs + c.durationMs
            if (t + durMs <= c.startTimeMs + 50L) break
            if (t < end && t + durMs > c.startTimeMs) {
                t = end
            }
        }
        return t
    }

    fun addClipToProject(
        projectId: String,
        trackType: TrackType,
        name: String,
        durationMs: Long,
        colorHex: String,
        desiredStartMs: Long? = null,
        mediaUri: String? = null,
        mediaKind: String = "",
        thumbUri: String? = null,
        textContent: String? = null,
        targetTrackId: String? = null,
        gradientEndHex: String? = null,
        fx: String = "none",
        animation: String = "none",
        textBg: String = "",
        fontSize: Int = 28,
        yPos: Float = 50f,
    ): TimelineClip? {
        val proj = getProject(projectId) ?: return null
        val laneId = targetTrackId ?: trackType.laneId
        if (proj.laneMeta[laneId]?.locked == true) return null
        val resolvedKind = mediaKind.ifBlank {
            when (trackType) {
                TrackType.AUDIO -> "audio"
                TrackType.VIDEO, TrackType.OVERLAY -> if (mediaUri != null) "image" else ""
                else -> ""
            }
        }
        val baseStart = desiredStartMs ?: if (activeEditorProjectId.value == projectId) playheadMsHint.value else 0L
        val startMs = freeSpotOnLane(proj.clips, laneId, baseStart, durationMs)
        val newClip = TimelineClip(
            id = "clip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            trackType = trackType,
            trackId = laneId,
            name = name,
            startTimeMs = startMs,
            durationMs = durationMs.coerceAtLeast(500L),
            colorHex = colorHex,
            gradientEndHex = gradientEndHex,
            fx = fx,
            animation = animation,
            textBg = textBg,
            fontSize = fontSize,
            y = yPos,
            mediaUri = mediaUri,
            mediaKind = resolvedKind,
            thumbUri = thumbUri,
            textContent = textContent,
        )
        updateProjectById(projectId) { cur ->
            val updatedClips = cur.clips + newClip
            val maxDur = updatedClips.maxOf { it.startTimeMs + it.durationMs }.coerceAtLeast(5000L)
            cur.copy(
                clips = updatedClips,
                durationMs = maxDur,
                mediaCount = updatedClips.size,
                extraVideoTracks = if (trackType == TrackType.VIDEO && laneId != "V1" && laneId.matches(Regex("^V\\d+$")) && laneId !in cur.extraVideoTracks) {
                    cur.extraVideoTracks + laneId
                } else {
                    cur.extraVideoTracks
                },
            )
        }
        if (activeEditorProjectId.value == projectId) {
            selectedClipIdHint.value = newClip.id
        }
        return newClip
    }

    fun splitClipInProject(projectId: String, atTimeMs: Long? = null): Long? {
        val proj = getProject(projectId) ?: return null
        val ph = atTimeMs ?: if (activeEditorProjectId.value == projectId) playheadMsHint.value else {
            val first = proj.clips.firstOrNull { proj.laneMeta[it.trackId]?.locked != true }
            if (first != null) first.startTimeMs + first.durationMs / 2L else 0L
        }
        val selId = if (activeEditorProjectId.value == projectId) selectedClipIdHint.value else null
        val target = proj.clips.firstOrNull {
            it.id == selId && proj.laneMeta[it.trackId]?.locked != true && ph > it.startTimeMs + 150L && ph < it.startTimeMs + it.durationMs - 150L
        } ?: proj.clips.lastOrNull {
            proj.laneMeta[it.trackId]?.locked != true && ph > it.startTimeMs + 150L && ph < it.startTimeMs + it.durationMs - 150L
        } ?: return null

        val firstDur = ph - target.startTimeMs
        val secondDur = target.durationMs - firstDur
        val firstHalf = target.copy(durationMs = firstDur)
        val secondHalf = target.copy(
            id = "clip_${System.currentTimeMillis()}_s",
            name = "${target.name} (2)",
            startTimeMs = ph,
            durationMs = secondDur,
        )
        updateProjectById(projectId) { cur ->
            val updated = cur.clips.flatMap { if (it.id == target.id) listOf(firstHalf, secondHalf) else listOf(it) }
            cur.copy(clips = updated, mediaCount = updated.size)
        }
        if (activeEditorProjectId.value == projectId) {
            selectedClipIdHint.value = secondHalf.id
            playheadMsHint.value = ph
        }
        return ph
    }

    fun duplicateClipInProject(projectId: String, clipId: String): TimelineClip? {
        val proj = getProject(projectId) ?: return null
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return null
        if (proj.laneMeta[clip.trackId]?.locked == true) return null
        val desiredStart = clip.startTimeMs + clip.durationMs
        val safeStart = freeSpotOnLane(proj.clips, clip.trackId, desiredStart, clip.durationMs)
        val copy = clip.copy(
            id = "clip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            name = "${clip.name} copy",
            startTimeMs = safeStart,
        )
        updateProjectById(projectId) { cur ->
            val all = cur.clips + copy
            val maxDur = all.maxOf { it.startTimeMs + it.durationMs }.coerceAtLeast(5000L)
            cur.copy(clips = all, durationMs = maxDur, mediaCount = all.size)
        }
        if (activeEditorProjectId.value == projectId) {
            selectedClipIdHint.value = copy.id
        }
        return copy
    }

    fun deleteClipInProject(projectId: String, clipId: String): Boolean {
        val proj = getProject(projectId) ?: return false
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return false
        if (proj.laneMeta[clip.trackId]?.locked == true) return false
        updateProjectById(projectId) { cur ->
            val rem = cur.clips.filterNot { it.id == clipId }
            val maxDur = rem.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
            cur.copy(clips = rem, durationMs = maxDur, mediaCount = rem.size)
        }
        if (activeEditorProjectId.value == projectId && selectedClipIdHint.value == clipId) {
            selectedClipIdHint.value = null
        }
        return true
    }

    fun updateClipInProject(
        projectId: String,
        clipId: String,
        transform: (TimelineClip) -> TimelineClip,
    ): Boolean {
        var found = false
        updateProjectById(projectId) { cur ->
            val updated = cur.clips.map { c ->
                if (c.id == clipId) {
                    found = true
                    transform(c)
                } else {
                    c
                }
            }
            val maxDur = updated.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
            cur.copy(clips = updated, durationMs = maxDur)
        }
        return found
    }

    fun changeClipSpeedWithRippleInProject(
        projectId: String,
        clipId: String,
        newSpeed: Float,
        srcDurationMs: Long,
    ): Boolean {
        val curProj = getProject(projectId) ?: return false
        val cur = curProj.clips.firstOrNull { it.id == clipId } ?: return false
        val clamped = newSpeed.coerceIn(0.1f, 100f)
        val oldEnd = cur.startTimeMs + cur.durationMs
        val newDur = (srcDurationMs / clamped).roundToLong().coerceAtLeast(200L)
        val delta = newDur - cur.durationMs
        updateProjectById(projectId) { p ->
            val updated = p.clips.map { c ->
                when {
                    c.id == clipId -> c.copy(speed = clamped, durationMs = newDur)
                    c.trackId == cur.trackId && abs(delta) >= 10L && c.startTimeMs >= oldEnd - 10L ->
                        c.copy(startTimeMs = (c.startTimeMs + delta).coerceAtLeast(0L))
                    else -> c
                }
            }
            val maxDur = updated.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
            p.copy(clips = updated, durationMs = maxDur)
        }
        return true
    }

    fun extractAudioInProject(projectId: String, clipId: String): Boolean {
        val proj = getProject(projectId) ?: return false
        val clip = proj.clips.firstOrNull { it.id == clipId && (it.trackType == TrackType.VIDEO || it.trackType == TrackType.OVERLAY) }
            ?: return false
        if (proj.laneMeta[clip.trackId]?.locked == true || proj.laneMeta["A1"]?.locked == true) return false
        val startMs = freeSpotOnLane(proj.clips, "A1", clip.startTimeMs, clip.durationMs)
        val extracted = TimelineClip(
            id = "clip_${System.currentTimeMillis()}_aud",
            trackType = TrackType.AUDIO,
            trackId = "A1",
            name = "Extracted audio",
            startTimeMs = startMs,
            durationMs = clip.durationMs,
            colorHex = "#0891b2",
            gradientEndHex = "#14b8a6",
            volume = clip.volume.coerceAtLeast(0.8f),
            speed = clip.speed,
            fadeIn = clip.fadeIn,
            fadeOut = clip.fadeOut,
            mediaUri = clip.mediaUri,
            mediaKind = "audio",
            linkedGroupId = clip.linkedGroupId ?: "lnk_${System.currentTimeMillis()}",
        )
        updateProjectById(projectId) { cur ->
            val updated = cur.clips.map {
                if (it.id == clip.id) it.copy(volume = 0f, linkedGroupId = extracted.linkedGroupId) else it
            } + extracted
            val maxDur = updated.maxOf { it.startTimeMs + it.durationMs }.coerceAtLeast(5000L)
            cur.copy(clips = updated, durationMs = maxDur, mediaCount = updated.size)
        }
        if (activeEditorProjectId.value == projectId) {
            selectedClipIdHint.value = extracted.id
        }
        return true
    }

    fun insertFreezeFrameInProject(projectId: String, clipId: String, atPlayheadMs: Long): Boolean {
        val proj = getProject(projectId) ?: return false
        val clip = proj.clips.firstOrNull { it.id == clipId && (it.trackType == TrackType.VIDEO || it.trackType == TrackType.OVERLAY) }
            ?: return false
        if (proj.laneMeta[clip.trackId]?.locked == true) return false
        val freezeDur = 2000L
        val insertAt = atPlayheadMs.coerceIn(clip.startTimeMs, clip.startTimeMs + clip.durationMs)
        val freezeClip = clip.copy(
            id = "clip_${System.currentTimeMillis()}_frz",
            name = "${clip.name} (Freeze)",
            startTimeMs = insertAt,
            durationMs = freezeDur,
            frozen = true,
            speed = 1f,
            volume = 0f,
        )
        updateProjectById(projectId) { cur ->
            val updated = if (insertAt > clip.startTimeMs + 150L && insertAt < clip.startTimeMs + clip.durationMs - 150L) {
                val left = clip.copy(durationMs = insertAt - clip.startTimeMs)
                val right = clip.copy(
                    id = "clip_${System.currentTimeMillis()}_r",
                    name = "${clip.name} (2)",
                    startTimeMs = insertAt + freezeDur,
                    durationMs = (clip.startTimeMs + clip.durationMs) - insertAt,
                )
                cur.clips.flatMap { c ->
                    when {
                        c.id == clip.id -> listOf(left, freezeClip, right)
                        c.trackId == clip.trackId && c.startTimeMs >= insertAt -> listOf(c.copy(startTimeMs = c.startTimeMs + freezeDur))
                        else -> listOf(c)
                    }
                }
            } else {
                val endAt = freeSpotOnLane(cur.clips, clip.trackId, clip.startTimeMs + clip.durationMs, freezeDur)
                cur.clips + freezeClip.copy(startTimeMs = endAt)
            }
            val maxDur = updated.maxOf { it.startTimeMs + it.durationMs }.coerceAtLeast(5000L)
            cur.copy(clips = updated, durationMs = maxDur, mediaCount = updated.size)
        }
        return true
    }

    fun applyFxOrFilterToAllInProject(projectId: String, fxKey: String, fxRange: Float, fxSpeed: Float): Int {
        val proj = getProject(projectId) ?: return 0
        var count = 0
        updateProjectById(projectId) { cur ->
            val updated = cur.clips.map { c ->
                if ((c.trackType == TrackType.VIDEO || c.trackType == TrackType.OVERLAY) && cur.laneMeta[c.trackId]?.locked != true) {
                    count++
                    c.copy(fx = fxKey, filterName = fxKey, fxRange = fxRange, fxSpeed = fxSpeed)
                } else {
                    c
                }
            }
            cur.copy(clips = updated)
        }
        return count
    }

    fun addVideoTrackInProject(projectId: String): String {
        val proj = getProject(projectId) ?: return "V2"
        val existing = videoTrackIds(proj)
        var n = 2
        while ("V$n" in existing) n++
        val nid = "V$n"
        updateProjectById(projectId) { cur -> cur.copy(extraVideoTracks = cur.extraVideoTracks + nid) }
        return nid
    }

    fun moveClipToLaneInProject(projectId: String, clipId: String, targetLaneId: String): Boolean {
        val proj = getProject(projectId) ?: return false
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return false
        if (clip.trackType != TrackType.VIDEO && clip.trackType != TrackType.OVERLAY) return false
        if (proj.laneMeta[clip.trackId]?.locked == true) return false
        val destLane = if (targetLaneId == "NEW_VID") {
            val existing = videoTrackIds(proj)
            var n = 2
            while ("V$n" in existing) n++
            "V$n"
        } else {
            targetLaneId
        }
        if (destLane != "OV" && !destLane.matches(Regex("^V\\d+$"))) return false
        if (proj.laneMeta[destLane]?.locked == true) return false
        val freeStart = freeSpotOnLane(proj.clips, destLane, clip.startTimeMs, clip.durationMs, skipClipId = clipId)
        val nextType = if (destLane == "OV") TrackType.OVERLAY else TrackType.VIDEO
        updateProjectById(projectId) { cur ->
            val updated = cur.clips.map {
                if (it.id == clipId) it.copy(trackId = destLane, trackType = nextType, startTimeMs = freeStart) else it
            }
            val maxDur = updated.maxOfOrNull { it.startTimeMs + it.durationMs }?.coerceAtLeast(5000L) ?: 5000L
            cur.copy(
                clips = updated,
                durationMs = maxDur,
                extraVideoTracks = if (destLane.matches(Regex("^V\\d+$")) && destLane != "V1" && destLane !in cur.extraVideoTracks) {
                    cur.extraVideoTracks + destLane
                } else {
                    cur.extraVideoTracks
                },
            )
        }
        return true
    }

    fun reorderClipInProject(projectId: String, clipId: String, moveUp: Boolean): Boolean {
        val proj = getProject(projectId) ?: return false
        val list = proj.clips.toMutableList()
        val idx = list.indexOfFirst { it.id == clipId }
        if (idx < 0) return false
        val item = list[idx]
        if (proj.laneMeta[item.trackId]?.locked == true) return false
        val sameLane = list.indices.filter { list[it].trackId == item.trackId }
        val pos = sameLane.indexOf(idx)
        val neighborPos = if (moveUp) pos + 1 else pos - 1
        if (neighborPos !in sameLane.indices) return false
        val targetIdx = sameLane[neighborPos]
        val other = list[targetIdx]
        list[idx] = other
        list[targetIdx] = item
        updateProjectById(projectId) { it.copy(clips = list) }
        return true
    }

    fun addOrUpdateKeyframeInProject(
        projectId: String,
        clipId: String,
        timeOffsetMs: Long,
        x: Float? = null,
        y: Float? = null,
        scale: Float? = null,
        rotation: Float? = null,
        opacity: Float? = null,
        volume: Float? = null,
    ): Boolean {
        return updateClipInProject(projectId, clipId) { c ->
            val clampedOff = timeOffsetMs.coerceIn(0L, c.durationMs.coerceAtLeast(1L))
            val curPose = interpolateClipKeyframes(c, c.startTimeMs + clampedOff)
            val existing = c.keyframes.firstOrNull { abs(it.timeOffsetMs - clampedOff) <= 80L }
            val nextKf = ClipKeyframe(
                id = existing?.id ?: "kf_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
                timeOffsetMs = clampedOff,
                x = (x ?: curPose.x).coerceIn(0f, 100f),
                y = (y ?: curPose.y).coerceIn(0f, 100f),
                scale = (scale ?: curPose.scale).coerceIn(25f, 300f),
                rotation = rotation ?: curPose.rotation,
                opacity = (opacity ?: curPose.opacity).coerceIn(0f, 1f),
                volume = (volume ?: curPose.volume).coerceIn(0f, 2f),
            )
            val merged = (c.keyframes.filterNot { it.id == nextKf.id } + nextKf).sortedBy { it.timeOffsetMs }
            c.copy(keyframes = merged)
        }
    }

    fun removeKeyframeNearOffsetInProject(projectId: String, clipId: String, timeOffsetMs: Long): Boolean {
        val proj = getProject(projectId) ?: return false
        val clip = proj.clips.firstOrNull { it.id == clipId } ?: return false
        val target = clip.keyframes.minByOrNull { abs(it.timeOffsetMs - timeOffsetMs) }
            ?.takeIf { abs(it.timeOffsetMs - timeOffsetMs) <= 250L } ?: return false
        updateClipInProject(projectId, clipId) { c ->
            c.copy(keyframes = c.keyframes.filterNot { it.id == target.id })
        }
        return true
    }

    fun addOrUpdateScriptInProject(
        projectId: String,
        title: String,
        kind: String,
        body: String,
        existingId: String? = null,
        append: Boolean = false,
    ): String {
        val proj = getProject(projectId) ?: return ""
        val cleanTitle = title.trim().ifEmpty { "Untitled note" }.take(120)
        val cleanBody = body
        val now = System.currentTimeMillis()
        val matched = when {
            existingId != null -> proj.scripts.firstOrNull { it.id == existingId }
            append -> proj.scripts.firstOrNull { it.title.equals(cleanTitle, ignoreCase = true) }
            else -> null
        }
        val resolvedId = matched?.id ?: "sc_$now"
        updateProjectById(projectId) { p ->
            val currentMatched = when {
                existingId != null -> p.scripts.firstOrNull { it.id == existingId }
                append -> p.scripts.firstOrNull { it.title.equals(cleanTitle, ignoreCase = true) }
                else -> null
            }
            val updated = if (currentMatched != null) {
                val mergedBody = if (append && currentMatched.body.isNotBlank()) {
                    currentMatched.body.trimEnd() + "\n\n" + cleanBody.trimStart()
                } else {
                    cleanBody
                }
                p.scripts.map {
                    if (it.id == currentMatched.id) {
                        it.copy(title = cleanTitle, kind = kind, body = mergedBody, updatedAt = now)
                    } else {
                        it
                    }
                }
            } else {
                listOf(ScriptNote(resolvedId, cleanTitle, kind, cleanBody, now)) + p.scripts
            }
            p.copy(scripts = updated)
        }
        return resolvedId
    }

    fun deleteScriptInProject(projectId: String, scriptId: String): Boolean {
        val proj = getProject(projectId) ?: return false
        if (proj.scripts.none { it.id == scriptId }) return false
        updateProjectById(projectId) { p ->
            p.copy(scripts = p.scripts.filterNot { it.id == scriptId })
        }
        return true
    }

    fun addMediaToProject(
        projectId: String,
        name: String,
        kind: String,
        uri: String,
        durationMs: Long = 4000L,
    ): ProjectMediaItem? {
        if (getProject(projectId) == null) return null
        val item = ProjectMediaItem(
            id = "media_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            name = name.take(64).ifBlank { kind },
            kind = kind,
            uri = uri,
            thumbUri = if (kind == "image") uri else null,
            durationMs = durationMs.coerceAtLeast(1000L),
        )
        updateProjectById(projectId) { p ->
            val updated = listOf(item) + p.mediaLibrary.filterNot { it.uri == uri }
            p.copy(mediaLibrary = updated.take(80))
        }
        return item
    }

    fun importCaptionsFromScriptBodyInProject(projectId: String, body: String): Int {
        val clips = CaptionTimecodeParser.parseToTimelineClips(body, fps = 30, maxClips = 25_000)
        if (clips.isEmpty()) return 0
        updateProjectById(projectId) { p ->
            val all = p.clips + clips
            val maxDur = all.maxOf { it.startTimeMs + it.durationMs }.coerceAtLeast(5000L)
            p.copy(clips = all, durationMs = maxDur, mediaCount = all.size)
        }
        return clips.size
    }

    // =========================================================================
    // Multi-Project Concurrent Background AI Conversation Runner
    // =========================================================================

    private fun formatHms(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }

    private fun buildProjectSnapshotText(p: VideoProject): String {
        val isOpen = activeEditorProjectId.value == p.id
        val playhead = if (isOpen) playheadMsHint.value else 0L
        val sel = if (isOpen) selectedClipIdHint.value else null
        val computedDur = maxOf(p.durationMs, p.clips.maxOfOrNull { it.startTimeMs + it.durationMs } ?: 0L)
        return buildString {
            appendLine("LIVE PROJECT SNAPSHOT:")
            appendLine("- Title: ${p.title} | Aspect: ${p.aspectRatio} | Duration: ${computedDur}ms (${formatHms(computedDur)}) | Playhead: ${playhead}ms (${formatHms(playhead)})")
            appendLine("- Web Search Toggle: ${if (p.webSearch) "ON" else "OFF"} | Selected clip: ${sel ?: "none"}")
            val laneSummary = p.clips.groupBy { it.trackId }.entries.joinToString(", ") { (k, v) -> "$k=${v.size}" }
            appendLine("- Clips (${p.clips.size}${if (laneSummary.isNotBlank()) ": $laneSummary" else ""}):")
            p.clips.take(100).forEach { c ->
                append("  * [${c.id}] lane=${c.trackId} type=${c.trackType.name} name=\"${c.name}\" ${c.startTimeMs}..${c.startTimeMs + c.durationMs}ms")
                if (c.fx != "none") append(" fx=${c.fx}")
                if (c.animation != "none") append(" anim=${c.animation}")
                if (c.maskShape != "none") append(" mask=${c.maskShape}")
                if (c.cropL > 0f || c.cropT > 0f || c.cropR > 0f || c.cropB > 0f) {
                    append(" crop=(${c.cropL.toInt()},${c.cropT.toInt()},${c.cropR.toInt()},${c.cropB.toInt()})%")
                }
                if (!c.mediaUri.isNullOrBlank()) append(" media=${c.mediaKind.ifBlank { "asset" }}")
                if (c.keyframes.isNotEmpty()) append(" kf=${c.keyframes.size}")
                if (!c.textContent.isNullOrBlank()) append(" text=\"${c.textContent.take(60)}\"")
                appendLine()
            }
            if (p.clips.size > 100) {
                appendLine("  ... (+${p.clips.size - 100} more clips; use get_timeline_state or run_evals for full audit)")
            }
            if (p.mediaLibrary.isNotEmpty()) {
                appendLine("- Media Library (${p.mediaLibrary.size}):")
                p.mediaLibrary.take(40).forEach { m ->
                    appendLine("  * [${m.id}] kind=${m.kind} name=\"${m.name}\" dur=${m.durationMs}ms")
                }
            }
            if (p.scripts.isNotEmpty()) {
                appendLine("- Saved scripts/notes (${p.scripts.size}):")
                p.scripts.take(40).forEach { s ->
                    val words = s.body.split(Regex("\\s+")).count { it.isNotBlank() }
                    val preview = s.body.replace(Regex("\\s+"), " ").trim().take(90)
                    appendLine("  * [${s.id}] kind=${s.kind} title=\"${s.title}\" chars=${s.body.length} words=$words preview=\"$preview\"")
                }
            }
        }
    }

    private fun shouldRunAutomaticWebSearch(prompt: String, webToggleOn: Boolean): Boolean {
        val p = prompt.lowercase().trim()
        if (p.length < 6) return false
        // Direct URLs should go straight to scrape/download tools, never web search
        if (p.contains("http://") || p.contains("https://")) return false

        val asksForLiveInfo = Regex(
            "\\b(search|look up|research|latest|news|2025|2026|current|trending|price|pricing|" +
                "release date|specs|vs\\.?|compare|who is|what happened|statistics|fact check|sources?|real[- ]world)\\b",
        ).containsMatchIn(p)
        if (asksForLiveInfo) return true

        // Editor, timeline, script, caption, audio, download, or export commands execute directly
        val isEditorCommand = Regex(
            "\\b(clip|timeline|track|lane|script|caption|subtitles?|0\\d:\\d\\d:\\d\\d|==" +
                "|split|trim|cut|delete|duplicate|move|rotate|flip|crop|mask|cutout|chroma|" +
                "green screen|animation|fade|filter|fx|color|brightness|contrast|saturation|" +
                "speed|reverse|freeze|keyframe|voiceover|tts|audio|volume|mute|denoise|" +
                "backdrop|canvas|blend|export|render|download|screenshot|poll|choice|plan|continue|resume)\\b",
        ).containsMatchIn(p)
        if (isEditorCommand) return false

        return webToggleOn
    }

    /**
     * Builds strictly valid alternating user/model Gemini `contents` array,
     * skipping error/streaming messages and merging consecutive same-role turns.
     */
    private fun buildAutonomousContents(history: List<ChatMessage>): JSONArray {
        val arr = JSONArray()
        var lastRole: String? = null
        history.takeLast(20).forEach { msg ->
            if (msg.error || msg.isStreaming) return@forEach
            val body = msg.text.trim()
            if (body.isEmpty()) return@forEach
            val role = if (msg.role == ChatRole.USER) "user" else "model"
            // Gemini contents must begin with a user turn
            if (arr.length() == 0 && role != "user") return@forEach
            if (role == lastRole && arr.length() > 0) {
                arr.optJSONObject(arr.length() - 1)
                    ?.optJSONArray("parts")
                    ?.put(JSONObject().put("text", body))
            } else {
                arr.put(
                    JSONObject()
                        .put("role", role)
                        .put("parts", JSONArray().put(JSONObject().put("text", body))),
                )
                lastRole = role
            }
        }
        return arr
    }

    private fun formatToolActionTitle(tc: GeminiToolCall): String {
        val a = tc.args
        return when (tc.name) {
            "get_timeline_state" -> "Inspecting project timeline"
            "read_script" -> "Reading script"
            "write_script" -> {
                val t = a.optString("title", "script").take(26)
                if (a.optBoolean("append", false)) "Appending to \"$t\"" else "Writing \"$t\""
            }
            "import_script_captions" -> "Importing timed captions to T1"
            "web_search" -> "Searching for \"${a.optString("query").take(28)}\""
            "inspect_youtube_or_web" -> "Scraping ${a.optString("url").take(34)}"
            "download_web_media" -> "Downloading web media"
            "capture_webpage_screenshot" -> "Screenshotting webpage"
            "analyze_image" -> if (a.optBoolean("autoApplyCrop", false)) "Analyzing & auto-cropping image" else "Analyzing image with Vision"
            "social_download_media" -> if (a.optString("action").equals("inspect", true)) "Inspecting social media post" else "Downloading social media"
            "generate_tts_voiceover" -> "Synthesizing voiceover"
            "generate_auto_captions" -> "Generating synchronized captions"
            "generate_ai_image" -> "Generating AI image"
            "wait_for_jobs" -> "Waiting for background tasks"
            "set_cutout" -> "Applying cutout (${a.optString("cutoutMode", "chroma")})"
            "set_canvas_and_blend" -> "Updating canvas & blend"
            "set_audio_polish" -> "Polishing audio track"
            "open_export" -> "Opening MP4 Export"
            "ask_user_input" -> "Preparing planning choices"
            else -> tc.name.replace('_', ' ').replaceFirstChar { it.uppercase() }
        }
    }

    private fun buildToolActionDetail(name: String, args: JSONObject, resp: JSONObject): String {
        val err = resp.optString("error").trim()
        if (!resp.optBoolean("ok", true) && err.isNotBlank()) return err
        return when (name) {
            "write_script" -> "scriptId=${resp.optString("scriptId")} · chars=${resp.optInt("totalChars")} · imported=${resp.optInt("importedCaptions")}"
            "import_script_captions" -> "Imported ${resp.optInt("importedCount")} cues onto T1"
            "social_download_media" -> resp.optString("detail").ifBlank { resp.optString("title") }
            "generate_tts_voiceover", "generate_ai_image" -> resp.optString("detail").ifBlank { "jobId=${resp.optString("jobId")}" }
            "generate_auto_captions" -> "scriptId=${resp.optString("scriptId")} · ${resp.optInt("lineCount")} cues (${resp.optInt("importedCount")} on T1)"
            "inspect_youtube_or_web" -> "${resp.optString("title").take(50)} · ${resp.optInt("mediaCount")} media items"
            else -> resp.optString("detail").ifBlank { args.toString().take(160) }
        }
    }

    fun startAiConversation(projectId: String) {
        if (!initialized) return
        val proj = getProject(projectId) ?: return
        val eff = effectiveAiConfigForProject(proj)
        val online = networkMonitor.checkCurrentlyOnline()

        if (!online) {
            val offlineMsg = ChatMessage(
                id = "a_${System.currentTimeMillis()}",
                role = ChatRole.AI,
                text = "You're currently offline. Your project \"${proj.title}\" (${proj.clips.size} clips, ${proj.scripts.size} scripts) is safely saved on-device — all timeline editing, layers, effects, keyframes, scripts, and MP4 export keep working offline. Reconnect to send prompts to Gemini.",
                seconds = 0f,
                error = false,
            )
            updateProjectById(projectId) { p ->
                val msgs = p.messages.filterNot { it.isStreaming } + offlineMsg
                p.copy(messages = msgs, messageCount = msgs.size)
            }
            return
        }

        activeJobs.remove(projectId)?.cancel()

        val historySnapshot = proj.messages.filterNot { it.isStreaming }
        val lastUserText = historySnapshot.lastOrNull { it.role == ChatRole.USER }?.text.orEmpty()
        val liveMsgId = "a_live_${System.currentTimeMillis()}"
        val willPreSearch = shouldRunAutomaticWebSearch(lastUserText, proj.webSearch)
        val initialStatus = if (willPreSearch) "Searching live web…" else "Connecting to ${modelDisplayName(eff.model)}…"

        val placeholderMsg = ChatMessage(
            id = liveMsgId,
            role = ChatRole.AI,
            text = "",
            isStreaming = true,
            statusLabel = initialStatus,
            timestamp = System.currentTimeMillis(),
        )
        updateProjectById(projectId) { p ->
            val clean = p.messages.filterNot { it.isStreaming }
            val msgs = clean + placeholderMsg
            p.copy(messages = msgs, messageCount = msgs.size)
        }

        runAutonomousLoop(
            projectId = projectId,
            eff = eff,
            projSnapshot = proj,
            historySnapshot = historySnapshot,
            liveMsgId = liveMsgId,
            resumeFromMessage = null,
            initialStatus = initialStatus,
        )
    }

    fun continueAiConversation(projectId: String, messageId: String) {
        if (!initialized) return
        val proj = getProject(projectId) ?: return
        val eff = effectiveAiConfigForProject(proj)
        if (!networkMonitor.checkCurrentlyOnline()) {
            return
        }
        val targetMsg = proj.messages.firstOrNull { it.id == messageId } ?: return
        val cont = targetMsg.continuation ?: return

        activeJobs.remove(projectId)?.cancel()

        // History strictly up to BEFORE targetMsg so Gemini doesn't see duplicate partial errors
        val idx = proj.messages.indexOfFirst { it.id == messageId }
        val priorHistory = if (idx > 0) proj.messages.subList(0, idx).filterNot { it.isStreaming } else emptyList()
        val resumeStatus = "Continuing from step ${cont.stepIndex + 1}…"

        val cleanedExistingBlocks = targetMsg.blocks.filterNot { it.status == "err" && it.content.isBlank() }
        updateProjectById(projectId) { p ->
            val updated = p.messages.map { m ->
                if (m.id == messageId) {
                    m.copy(
                        isStreaming = true,
                        error = false,
                        statusLabel = resumeStatus,
                        blocks = cleanedExistingBlocks,
                        continuation = null,
                    )
                } else {
                    m
                }
            }
            p.copy(messages = updated, messageCount = updated.size)
        }

        runAutonomousLoop(
            projectId = projectId,
            eff = eff,
            projSnapshot = proj,
            historySnapshot = priorHistory,
            liveMsgId = messageId,
            resumeFromMessage = targetMsg.copy(blocks = cleanedExistingBlocks),
            initialStatus = resumeStatus,
        )
    }

    private fun runAutonomousLoop(
        projectId: String,
        eff: GlobalAiConfig,
        projSnapshot: VideoProject,
        historySnapshot: List<ChatMessage>,
        liveMsgId: String,
        resumeFromMessage: ChatMessage?,
        initialStatus: String,
    ) {
        _generatingProjectIds.update { it + projectId }
        _projectAiStatus.update { it + (projectId to initialStatus) }
        syncForegroundService()

        lateinit var launchedJob: Job
        launchedJob = scope.launch {
            val startedAt = System.currentTimeMillis()
            val blocks = (resumeFromMessage?.blocks ?: emptyList()).toMutableList()
            val allChips = (resumeFromMessage?.tools ?: emptyList()).toMutableList()
            val modifiedSet = linkedSetOf<String>().apply {
                resumeFromMessage?.modifiedLabels?.forEach { add(it) }
            }
            val thoughts = mutableListOf<String>().apply {
                resumeFromMessage?.thoughtText?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            var pendingPoll: ChatPollState? = resumeFromMessage?.poll
            var lastModelUsed = eff.model
            var anyTurnSucceeded = resumeFromMessage != null && (blocks.isNotEmpty() || resumeFromMessage.tools.isNotEmpty())
            var fallbackErrorText = ""
            var liveSources: List<GroundingSource> = resumeFromMessage?.sources.orEmpty()
            val lastUserText = historySnapshot.lastOrNull { it.role == ChatRole.USER }?.text.orEmpty()
            var continuationState: ChatContinuationState? = null
            var actionCounter = blocks.count { it.kind == ChatBlockKind.ACTION }

            fun upsertBlock(blk: ChatTimelineBlock) {
                val i = blocks.indexOfFirst { it.id == blk.id }
                if (i >= 0) blocks[i] = blk else blocks.add(blk)
            }

            fun removeBlock(id: String) {
                blocks.removeAll { it.id == id }
            }

            fun aggregatedReplyText(): String {
                val fromBlocks = blocks.filter { it.kind == ChatBlockKind.TEXT }
                    .map { it.content.trim() }
                    .filter { it.isNotEmpty() }
                return fromBlocks.joinToString("\n\n").trim()
            }

            fun publishLiveCard(
                statusLabel: String = "",
                isStreaming: Boolean = true,
                textOverride: String? = null,
                error: Boolean = false,
                finalSeconds: Float? = null,
                poll: ChatPollState? = null,
                sources: List<GroundingSource> = liveSources,
                continuation: ChatContinuationState? = continuationState,
                persistNow: Boolean = false,
            ) {
                if (statusLabel.isNotBlank() && isStreaming) {
                    _projectAiStatus.update { it + (projectId to statusLabel) }
                }
                val elapsed = finalSeconds ?: (((System.currentTimeMillis() - startedAt).coerceAtLeast(100L)) / 1000f)
                val body = textOverride ?: aggregatedReplyText()
                val thought = blocks.filter { it.kind == ChatBlockKind.THINKING }
                    .map { it.content.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString("\n\n")
                    .ifBlank { thoughts.joinToString("\n\n").trim() }

                val updater: (VideoProject) -> VideoProject = { p ->
                    val updatedMsgs = p.messages.map { m ->
                        if (m.id == liveMsgId) {
                            m.copy(
                                text = body,
                                thoughtText = thought,
                                blocks = blocks.toList(),
                                modifiedLabels = modifiedSet.toList(),
                                continuation = continuation,
                                seconds = if (isStreaming) 0f else elapsed,
                                error = error,
                                isStreaming = isStreaming,
                                statusLabel = if (isStreaming) statusLabel else "",
                                tools = allChips.toList(),
                                sources = sources,
                                poll = poll,
                            )
                        } else {
                            m
                        }
                    }
                    p.copy(messages = updatedMsgs, messageCount = updatedMsgs.size)
                }
                if (persistNow || !isStreaming) {
                    updateProjectById(projectId, updater)
                } else {
                    updateProjectInMemory(projectId, updater)
                }
            }

            try {
                var liveSearchResults: List<WebSearchResult> = emptyList()
                if (resumeFromMessage == null && shouldRunAutomaticWebSearch(lastUserText, projSnapshot.webSearch)) {
                    val searchId = "blk_search_${System.currentTimeMillis()}"
                    val qPreview = lastUserText.take(60)
                    val sStart = System.currentTimeMillis()
                    upsertBlock(
                        ChatTimelineBlock(
                            id = searchId,
                            kind = ChatBlockKind.ACTION,
                            title = "Searching web for \"$qPreview\"",
                            status = "run",
                            toolName = "web_search",
                        ),
                    )
                    publishLiveCard(statusLabel = "Searching web…")
                    val lastQuery = lastUserText.take(160)
                    liveSearchResults = if (lastQuery.isNotBlank()) WebAndMediaTools.searchWeb(lastQuery, maxResults = 5) else emptyList()
                    liveSources = liveSearchResults.map { GroundingSource(title = it.title, url = it.url) }
                    val sDur = ((System.currentTimeMillis() - sStart).coerceAtLeast(100L)) / 1000f
                    upsertBlock(
                        ChatTimelineBlock(
                            id = searchId,
                            kind = ChatBlockKind.ACTION,
                            title = if (liveSources.isNotEmpty()) "Searched web (${liveSources.size} sources)" else "Web grounding checked",
                            detail = liveSearchResults.joinToString("\n") { "• ${it.title}: ${it.url}" },
                            status = "done",
                            durationSec = sDur,
                            toolName = "web_search",
                        ),
                    )
                    allChips.add(
                        ChatToolChip(
                            name = "web_search",
                            label = if (liveSources.isNotEmpty()) "Searched web (${liveSources.size})" else "Web grounding",
                            status = "done",
                        ),
                    )
                    publishLiveCard(statusLabel = "Thinking with ${modelDisplayName(eff.model)}…", persistNow = true)
                }

                val latestProj = getProject(projectId) ?: projSnapshot
                val effectiveSystem = buildString {
                    append(eff.systemInstruction.trim())
                    append("\n\n")
                    append(buildProjectSnapshotText(latestProj))
                    if (eff.confirmManual) {
                        append("\nCONFIRM MODE: ON. Before making large multi-clip edits, ask the user via ask_user_input (1 to 10 option-based questions).")
                    } else {
                        append("\nAUTONOMOUS MODE: ON. Execute editor/scripting commands directly with tools, stream brief natural status updates between tool steps, and only pause for ask_user_input when genuine creative choices help. Remember: write `MM:SS:FF == Text` (e.g., `01:00:00 == ...` = 1m00s) for timed scripts/captions, use write_script(..., append=true) to write long scripts in complete sections without stopping early, and use checkbox/radio options—never rating scales—in polls.")
                    }
                    if (liveSearchResults.isNotEmpty()) {
                        append("\n\nLIVE WEB SEARCH CONTEXT (cite relevant links naturally):\n")
                        liveSearchResults.forEachIndexed { idx, r ->
                            append("${idx + 1}. ${r.title} (${r.url})\n")
                            if (r.snippet.isNotBlank()) append("   ${r.snippet}\n")
                        }
                    }
                }

                val contents = buildAutonomousContents(historySnapshot)
                if (resumeFromMessage != null) {
                    val prevCont = resumeFromMessage.continuation
                    val prevActions = blocks.filter { it.kind == ChatBlockKind.ACTION }.joinToString("; ") {
                        "${it.title} (${it.status})"
                    }.take(1500)
                    val prevReply = aggregatedReplyText().takeLast(2000)
                    val resumePrompt = buildString {
                        appendLine("RESUMING INTERRUPTED WORK FROM STEP ${(prevCont?.stepIndex ?: actionCounter) + 1}:")
                        if (!prevCont?.completedSummary.isNullOrBlank()) {
                            appendLine("- Completed so far: ${prevCont?.completedSummary}")
                        }
                        if (prevActions.isNotBlank()) {
                            appendLine("- Prior tool steps: $prevActions")
                        }
                        if (prevReply.isNotBlank()) {
                            appendLine("- Last streamed text excerpt (do NOT repeat it):")
                            appendLine(prevReply)
                        }
                        appendLine("Continue smoothly from where work paused. Do not redo already completed tool edits unless needed; if continuing a script, use read_script or write_script(..., append=true).")
                    }
                    contents.put(
                        JSONObject()
                            .put("role", "user")
                            .put("parts", JSONArray().put(JSONObject().put("text", resumePrompt))),
                    )
                }

                var loopFinishedCleanly = false
                var consecutiveMaxTokens = 0
                val maxTurns = 48

                for (turn in 0 until maxTurns) {
                    val turnStart = System.currentTimeMillis()
                    val thinkBlockId = "blk_th_${turn}_$turnStart"
                    val textBlockId = "blk_tx_${turn}_$turnStart"
                    val streamThoughtBuf = StringBuilder()
                    val streamTextBuf = StringBuilder()
                    var lastUiEmitMs = 0L

                    publishLiveCard(
                        statusLabel = if (turn == 0 && resumeFromMessage == null) {
                            "Thinking with ${modelDisplayName(eff.model)}…"
                        } else {
                            "Step ${actionCounter + 1}: planning…"
                        },
                    )

                    val turnRes = GeminiByokClient.streamAutonomousTurn(
                        apiKey = eff.apiKey,
                        selectedModelId = eff.model,
                        systemInstruction = effectiveSystem,
                        contents = contents,
                        maxTokens = eff.maxTokens,
                        temperature = eff.temperature,
                        onStreamDelta = { thoughtDelta, textDelta ->
                            if (thoughtDelta.isNotEmpty()) streamThoughtBuf.append(thoughtDelta)
                            if (textDelta.isNotEmpty()) streamTextBuf.append(textDelta)
                            val now = System.currentTimeMillis()
                            if (now - lastUiEmitMs >= 90L) {
                                lastUiEmitMs = now
                                val tElapsed = ((now - turnStart).coerceAtLeast(100L)) / 1000f
                                if (streamThoughtBuf.isNotEmpty()) {
                                    upsertBlock(
                                        ChatTimelineBlock(
                                            id = thinkBlockId,
                                            kind = ChatBlockKind.THINKING,
                                            title = "AI THINKING PROCESS",
                                            content = streamThoughtBuf.toString().trim(),
                                            status = "run",
                                            durationSec = tElapsed,
                                        ),
                                    )
                                }
                                if (streamTextBuf.isNotEmpty()) {
                                    val cleanPreview = streamTextBuf.toString()
                                        .replace(Regex("</?(?:think|thought|reasoning)>", RegexOption.IGNORE_CASE), "")
                                        .trim()
                                    if (cleanPreview.isNotEmpty()) {
                                        upsertBlock(
                                            ChatTimelineBlock(
                                                id = textBlockId,
                                                kind = ChatBlockKind.TEXT,
                                                content = cleanPreview,
                                                status = "run",
                                            ),
                                        )
                                    }
                                }
                                publishLiveCard(
                                    statusLabel = if (streamTextBuf.isNotEmpty()) "Writing response…" else "Reasoning…",
                                )
                            }
                        },
                    )

                    if (!turnRes.ok) {
                        removeBlock(thinkBlockId)
                        if (streamTextBuf.isEmpty()) removeBlock(textBlockId)
                        fallbackErrorText = turnRes.text
                        if (anyTurnSucceeded || blocks.isNotEmpty()) {
                            continuationState = ChatContinuationState(
                                canResume = true,
                                reason = turnRes.text.take(120),
                                stepIndex = actionCounter,
                                completedSummary = modifiedSet.joinToString(", ").ifBlank {
                                    if (actionCounter > 0) "Completed $actionCounter step(s)" else "Partial output saved"
                                },
                                originalPrompt = lastUserText,
                            )
                        }
                        break
                    }

                    anyTurnSucceeded = true
                    if (turnRes.modelUsed.isNotBlank()) lastModelUsed = turnRes.modelUsed
                    val turnElapsedSec = ((System.currentTimeMillis() - turnStart).coerceAtLeast(100L)) / 1000f

                    val finalTurnThought = turnRes.thoughtText.ifBlank { streamThoughtBuf.toString().trim() }
                    if (finalTurnThought.isNotBlank()) {
                        thoughts.add(finalTurnThought)
                        upsertBlock(
                            ChatTimelineBlock(
                                id = thinkBlockId,
                                kind = ChatBlockKind.THINKING,
                                title = "AI THINKING PROCESS",
                                content = finalTurnThought,
                                status = "done",
                                durationSec = turnElapsedSec,
                            ),
                        )
                    } else {
                        removeBlock(thinkBlockId)
                    }

                    val finalTurnText = turnRes.text.trim()
                    if (finalTurnText.isNotBlank()) {
                        upsertBlock(
                            ChatTimelineBlock(
                                id = textBlockId,
                                kind = ChatBlockKind.TEXT,
                                content = finalTurnText,
                                status = "done",
                            ),
                        )
                    } else {
                        removeBlock(textBlockId)
                    }

                    if (turnRes.toolCalls.isEmpty()) {
                        if (turnRes.wasTruncated && consecutiveMaxTokens < 12) {
                            consecutiveMaxTokens++
                            val partialModelText = finalTurnText.ifBlank { "…" }
                            contents.put(
                                JSONObject()
                                    .put("role", "model")
                                    .put("parts", JSONArray().put(JSONObject().put("text", partialModelText))),
                            )
                            contents.put(
                                JSONObject()
                                    .put("role", "user")
                                    .put(
                                        "parts",
                                        JSONArray().put(
                                            JSONObject().put(
                                                "text",
                                                "Your response hit the output length limit. Continue seamlessly from the exact point you stopped without repeating previous text. If writing a long script or caption sheet, call write_script(..., append=true) to save the rest.",
                                            ),
                                        ),
                                    ),
                            )
                            publishLiveCard(statusLabel = "Auto-continuing long output…", persistNow = true)
                            continue
                        }
                        loopFinishedCleanly = true
                        break
                    }

                    consecutiveMaxTokens = 0
                    val modelParts = turnRes.rawModelParts ?: JSONArray().apply {
                        turnRes.toolCalls.forEach { tc ->
                            put(JSONObject().put("functionCall", JSONObject().put("name", tc.name).put("args", tc.args)))
                        }
                    }
                    contents.put(JSONObject().put("role", "model").put("parts", modelParts))

                    val fnRespParts = JSONArray()
                    var shouldPause = false
                    for (tc in turnRes.toolCalls) {
                        actionCounter++
                        val actionBlockId = "blk_act_${turn}_${actionCounter}_${System.currentTimeMillis()}"
                        val actStart = System.currentTimeMillis()
                        val runTitle = formatToolActionTitle(tc)
                        upsertBlock(
                            ChatTimelineBlock(
                                id = actionBlockId,
                                kind = ChatBlockKind.ACTION,
                                title = runTitle,
                                status = "run",
                                toolName = tc.name,
                            ),
                        )
                        publishLiveCard(statusLabel = "$runTitle…")

                        val exec = AiToolExecutor.executeForProject(appContext, projectId, tc)
                        val actDur = ((System.currentTimeMillis() - actStart).coerceAtLeast(100L)) / 1000f
                        allChips.add(exec.chip)
                        exec.modifiedLabel?.takeIf { it.isNotBlank() }?.let { modifiedSet.add(it) }
                        if (exec.poll != null) pendingPoll = exec.poll
                        if (exec.pauseLoop) shouldPause = true

                        upsertBlock(
                            ChatTimelineBlock(
                                id = actionBlockId,
                                kind = ChatBlockKind.ACTION,
                                title = exec.chip.label.ifBlank { runTitle },
                                detail = buildToolActionDetail(tc.name, tc.args, exec.responseJson),
                                status = exec.chip.status,
                                durationSec = actDur,
                                toolName = tc.name,
                            ),
                        )

                        fnRespParts.put(
                            JSONObject().put(
                                "functionResponse",
                                JSONObject()
                                    .put("name", tc.name)
                                    .put("response", exec.responseJson),
                            ),
                        )
                        publishLiveCard(statusLabel = "Completed ${exec.chip.label}", persistNow = true)
                    }
                    contents.put(JSONObject().put("role", "user").put("parts", fnRespParts))

                    if (shouldPause) {
                        loopFinishedCleanly = true
                        break
                    }
                }

                if (!loopFinishedCleanly && continuationState == null && anyTurnSucceeded) {
                    continuationState = ChatContinuationState(
                        canResume = true,
                        reason = "Reached $maxTurns autonomous turns",
                        stepIndex = actionCounter,
                        completedSummary = modifiedSet.joinToString(", ").ifBlank { "Completed $actionCounter actions" },
                        originalPrompt = lastUserText,
                    )
                }

                if (!anyTurnSucceeded) {
                    publishLiveCard(statusLabel = "Retrying standard Gemini reply…")
                    val fallback = GeminiByokClient.generateChatReply(
                        apiKey = eff.apiKey,
                        selectedModelId = eff.model,
                        systemInstruction = effectiveSystem,
                        history = historySnapshot,
                        webSearch = false,
                        maxTokens = eff.maxTokens,
                        temperature = eff.temperature,
                    )
                    allChips.add(
                        ChatToolChip(
                            name = "gemini",
                            label = fallback.modelUsed.ifBlank { eff.model },
                            status = if (fallback.ok) "done" else "err",
                        ),
                    )
                    val finalText = if (fallback.ok) fallback.text else fallbackErrorText.ifBlank { fallback.text }
                    val mergedSrc = liveSources + fallback.sources
                    if (fallback.ok && finalText.isNotBlank()) {
                        upsertBlock(
                            ChatTimelineBlock(
                                id = "blk_tx_fb_${System.currentTimeMillis()}",
                                kind = ChatBlockKind.TEXT,
                                content = finalText,
                                status = "done",
                            ),
                        )
                    }
                    publishLiveCard(
                        isStreaming = false,
                        textOverride = finalText,
                        error = !fallback.ok,
                        finalSeconds = fallback.elapsedSeconds,
                        sources = mergedSrc,
                        continuation = null,
                        persistNow = true,
                    )
                    maybeNotifyBackgroundResult(
                        projectId = projectId,
                        summary = finalText,
                        needsAction = false,
                        isError = !fallback.ok,
                    )
                } else {
                    val elapsed = ((System.currentTimeMillis() - startedAt).coerceAtLeast(100L)) / 1000f
                    allChips.add(ChatToolChip(name = "gemini", label = lastModelUsed, status = "done"))
                    val bodyText = aggregatedReplyText()
                    val finalText = when {
                        bodyText.isNotBlank() && continuationState == null -> bodyText
                        bodyText.isNotBlank() && continuationState != null -> bodyText
                        pendingPoll != null -> pendingPoll!!.question
                        continuationState != null -> "Paused after ${continuationState!!.stepIndex} step(s): ${continuationState!!.reason}. Tap Continue below to pick up right where I stopped."
                        else -> "Done — updated your project."
                    }
                    if (bodyText.isBlank() && pendingPoll == null && finalText.isNotBlank()) {
                        upsertBlock(
                            ChatTimelineBlock(
                                id = "blk_tx_end_${System.currentTimeMillis()}",
                                kind = ChatBlockKind.TEXT,
                                content = finalText,
                                status = if (continuationState != null) "err" else "done",
                            ),
                        )
                    }
                    publishLiveCard(
                        isStreaming = false,
                        textOverride = finalText,
                        error = false,
                        finalSeconds = elapsed,
                        poll = pendingPoll,
                        continuation = continuationState,
                        persistNow = true,
                    )
                    maybeNotifyBackgroundResult(
                        projectId = projectId,
                        summary = finalText,
                        needsAction = pendingPoll != null,
                        isError = false,
                    )
                }
            } catch (ce: CancellationException) {
                val elapsed = ((System.currentTimeMillis() - startedAt).coerceAtLeast(100L)) / 1000f
                // Finalize any still-running blocks as interrupted
                blocks.replaceAll { blk ->
                    if (blk.status == "run") blk.copy(status = "done") else blk
                }
                val partial = aggregatedReplyText()
                val stoppedText = partial.ifBlank { "Paused before response completed." }
                val stopCont = ChatContinuationState(
                    canResume = true,
                    reason = "Stopped mid-run",
                    stepIndex = actionCounter,
                    completedSummary = modifiedSet.joinToString(", ").ifBlank {
                        if (actionCounter > 0) "Completed $actionCounter action(s)" else "Partial progress saved"
                    },
                    originalPrompt = lastUserText,
                )
                publishLiveCard(
                    isStreaming = false,
                    textOverride = stoppedText,
                    error = false,
                    finalSeconds = elapsed,
                    poll = pendingPoll,
                    continuation = stopCont,
                    persistNow = true,
                )
            } catch (t: Throwable) {
                val elapsed = ((System.currentTimeMillis() - startedAt).coerceAtLeast(100L)) / 1000f
                val msg = t.message?.takeIf { it.isNotBlank() } ?: "Unexpected error contacting Gemini."
                blocks.replaceAll { blk ->
                    if (blk.status == "run") blk.copy(status = "err", detail = msg) else blk
                }
                allChips.add(ChatToolChip(name = "gemini", label = "Failed", status = "err"))
                val hasProgress = anyTurnSucceeded || blocks.any { it.kind == ChatBlockKind.ACTION || it.kind == ChatBlockKind.TEXT }
                val errCont = if (hasProgress) {
                    ChatContinuationState(
                        canResume = true,
                        reason = msg.take(120),
                        stepIndex = actionCounter,
                        completedSummary = modifiedSet.joinToString(", ").ifBlank { "Completed $actionCounter step(s)" },
                        originalPrompt = lastUserText,
                    )
                } else {
                    null
                }
                publishLiveCard(
                    isStreaming = false,
                    textOverride = if (hasProgress) aggregatedReplyText().ifBlank { msg } else msg,
                    error = !hasProgress,
                    finalSeconds = elapsed,
                    continuation = errCont,
                    persistNow = true,
                )
                maybeNotifyBackgroundResult(
                    projectId = projectId,
                    summary = msg,
                    needsAction = false,
                    isError = !hasProgress,
                )
            } finally {
                if (activeJobs[projectId] === launchedJob) {
                    activeJobs.remove(projectId)
                }
                _generatingProjectIds.update { it - projectId }
                _projectAiStatus.update { it - projectId }
                syncForegroundService()
            }
        }
        activeJobs[projectId] = launchedJob
    }

    private fun maybeNotifyBackgroundResult(
        projectId: String,
        summary: String,
        needsAction: Boolean,
        isError: Boolean,
    ) {
        val viewingThisChat = _isAppInForeground.value && viewedChatProjectId.value == projectId
        if (viewingThisChat) return

        val proj = getProject(projectId) ?: return
        val cleanSummary = summary
            .lineSequence()
            .firstOrNull { it.trim().isNotEmpty() }
            ?.trim()
            ?.take(120)
            ?: if (needsAction) "Tap to review & answer AI question" else "AI finished working on ${proj.title}"

        val notice = AiBackgroundNotice(
            id = "notice_${System.currentTimeMillis()}_${projectId.take(6)}",
            projectId = projectId,
            projectTitle = proj.title.ifBlank { "Untitled" },
            summary = cleanSummary,
            needsAction = needsAction,
        )
        _aiNotices.update { list -> (listOf(notice) + list.filterNot { it.projectId == projectId }).take(15) }

        postProjectNotification(
            projectId = projectId,
            projectTitle = proj.title.ifBlank { "Untitled" },
            summary = cleanSummary,
            needsAction = needsAction,
            isError = isError,
        )
    }

    private fun ensureTasksNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = appContext.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_AI_TASKS_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_AI_TASKS_ID,
                    "AI Results & Actions",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Alerts when an AI conversation finishes or needs your input."
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    private fun postProjectNotification(
        projectId: String,
        projectTitle: String,
        summary: String,
        needsAction: Boolean,
        isError: Boolean,
    ) {
        if (!AppUpdateManager.hasNotificationPermission(appContext)) return
        ensureTasksNotificationChannel()

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PROJECT_ID, projectId)
        }
        val notifId = 6000 + (projectId.hashCode() and 0x0FFF)
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val pi = PendingIntent.getActivity(appContext, notifId, openIntent, pendingFlags)

        val title = when {
            needsAction -> "Action needed · ${projectTitle.take(26)}"
            isError -> "AI needs attention · ${projectTitle.take(24)}"
            else -> "AI completed · ${projectTitle.take(28)}"
        }

        val notif = NotificationCompat.Builder(appContext, CHANNEL_AI_TASKS_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
            .setPriority(if (needsAction) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(notifId, notif)
        }
    }
}
