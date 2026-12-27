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

    private val activeJobs = ConcurrentHashMap<String, Job>()
    private var startedActivityCount = 0

    @Synchronized
    fun ensureInitialized(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        storage = StudioStorage(appContext)
        networkMonitor = NetworkMonitor(appContext)

        val initial = storage.load()
        // Finalize any leftover streaming placeholder from a killed prior process cleanly
        val cleanedProjects = initial.projects.map { proj ->
            val hasStale = proj.messages.any { it.isStreaming }
            if (!hasStale) {
                proj
            } else {
                val fixed = proj.messages.map { m ->
                    if (!m.isStreaming) {
                        m
                    } else {
                        m.copy(
                            isStreaming = false,
                            statusLabel = "",
                            text = m.text.ifBlank { "Interrupted when app closed — tap Regenerate to retry." },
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
        storage.save(
            PersistedStudioState(
                projects = _projects.value,
                folders = _folders.value,
                filterFolder = _filterFolder.value,
                sortMode = _sortMode.value,
                isLightTheme = _isLightTheme.value,
                globalAiConfig = _globalAiConfig.value,
            ),
        )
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
    ): String {
        val proj = getProject(projectId) ?: return ""
        val cleanTitle = title.trim().ifEmpty { "Untitled note" }.take(120)
        val cleanBody = if (body.length > 60_000) body.take(60_000) + "\n\n…(truncated)" else body
        val now = System.currentTimeMillis()
        val resolvedId = if (existingId != null && proj.scripts.any { it.id == existingId }) existingId else "sc_$now"
        updateProjectById(projectId) { p ->
            val updated = if (existingId != null && p.scripts.any { it.id == existingId }) {
                p.scripts.map { if (it.id == existingId) it.copy(title = cleanTitle, kind = kind, body = cleanBody, updatedAt = now) else it }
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
        val tsRegex = Regex("\\[(\\d+\\.?\\d*)s\\s*[→>\\-]+\\s*(\\d+\\.?\\d*)s\\]")
        val numPrefixRegex = Regex("^\\d+\\.\\s*")
        val bracketRegex = Regex("\\[.*?\\]\\s*")
        var cursorSec = 0.0
        val clips = mutableListOf<TimelineClip>()
        var idx = 0
        for (rawLine in body.lines()) {
            val ln = rawLine.trim()
            if (ln.isEmpty()) continue
            val m = tsRegex.find(ln)
            var durSec = 2.5
            var txt: String
            if (m != null) {
                val a = m.groupValues[1].toDoubleOrNull() ?: cursorSec
                val b = m.groupValues[2].toDoubleOrNull() ?: (a + 2.5)
                if (b > a) {
                    cursorSec = maxOf(cursorSec, a)
                    durSec = maxOf(0.8, b - a)
                }
                txt = ln.replaceFirst(numPrefixRegex, "").replaceFirst(bracketRegex, "").trim().ifEmpty { ln }
            } else {
                txt = ln.replaceFirst(numPrefixRegex, "").trim()
            }
            if (txt.isEmpty()) continue
            val startMs = (cursorSec * 1000.0).toLong().coerceAtLeast(0L)
            val durMs = (durSec * 1000.0).toLong().coerceAtLeast(800L)
            clips.add(
                TimelineClip(
                    id = "clip_sc_cap_${System.currentTimeMillis()}_$idx",
                    trackType = TrackType.TEXT,
                    trackId = "T1",
                    name = "caption",
                    startTimeMs = startMs,
                    durationMs = durMs,
                    colorHex = "#9333ea",
                    textContent = txt.take(120),
                    fontSize = 26,
                    y = 82f,
                ),
            )
            cursorSec = (startMs + durMs) / 1000.0
            idx++
        }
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

    private fun buildProjectSnapshotText(p: VideoProject): String {
        val isOpen = activeEditorProjectId.value == p.id
        val playhead = if (isOpen) playheadMsHint.value else 0L
        val sel = if (isOpen) selectedClipIdHint.value else null
        return buildString {
            appendLine("LIVE PROJECT SNAPSHOT:")
            appendLine("- Title: ${p.title} | Aspect: ${p.aspectRatio} | Duration: ${p.durationMs}ms | Playhead: ${playhead}ms")
            appendLine("- Web Search Toggle: ${if (p.webSearch) "ON" else "OFF"} | Selected clip: ${sel ?: "none"}")
            appendLine("- Clips (${p.clips.size}):")
            p.clips.take(30).forEach { c ->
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
            if (p.mediaLibrary.isNotEmpty()) {
                appendLine("- Media Library (${p.mediaLibrary.size}):")
                p.mediaLibrary.take(15).forEach { m ->
                    appendLine("  * [${m.id}] kind=${m.kind} name=\"${m.name}\"")
                }
            }
            if (p.scripts.isNotEmpty()) {
                appendLine("- Saved scripts/notes (${p.scripts.size}):")
                p.scripts.take(12).forEach { s ->
                    val preview = s.body.replace(Regex("\\s+"), " ").trim().take(90)
                    appendLine("  * [${s.id}] kind=${s.kind} title=\"${s.title}\" chars=${s.body.length} preview=\"$preview\"")
                }
            }
        }
    }

    private fun shouldAutoSearchWeb(prompt: String): Boolean {
        val p = prompt.lowercase()
        if (p.length < 12) return false
        return Regex(
            "\\b(search|look up|research|latest|news|2025|2026|current|trending|price|pricing|release|specs|vs\\.?|compare|best .+ for|who is|what happened|statistics|fact check|sources?)\\b",
        ).containsMatchIn(p)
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

        // Cancel only any prior running job on THIS specific project (leave other projects running!)
        activeJobs.remove(projectId)?.cancel()

        val webOn = proj.webSearch
        val historySnapshot = proj.messages.filterNot { it.isStreaming }
        val liveMsgId = "a_live_${System.currentTimeMillis()}"
        val initialStatus = if (webOn) "Searching web & preparing…" else "Connecting to ${modelDisplayName(eff.model)}…"

        // Immediately insert the live streaming AI message card so UI renders it at t = 0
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

        _generatingProjectIds.update { it + projectId }
        _projectAiStatus.update { it + (projectId to initialStatus) }
        syncForegroundService()

        lateinit var launchedJob: Job
        launchedJob = scope.launch {
            val startedAt = System.currentTimeMillis()
            val allChips = mutableListOf<ChatToolChip>()
            val thoughts = mutableListOf<String>()
            val replyParts = mutableListOf<String>()
            var pendingPoll: ChatPollState? = null
            var lastModelUsed = eff.model
            var succeeded = false
            var fallbackErrorText = ""
            var liveSources: List<GroundingSource> = emptyList()

            fun updateLiveCard(
                statusLabel: String = "",
                isStreaming: Boolean = true,
                textOverride: String? = null,
                error: Boolean = false,
                finalSeconds: Float? = null,
                poll: ChatPollState? = null,
                sources: List<GroundingSource> = liveSources,
            ) {
                if (statusLabel.isNotBlank() && isStreaming) {
                    _projectAiStatus.update { it + (projectId to statusLabel) }
                }
                val elapsed = finalSeconds ?: (((System.currentTimeMillis() - startedAt).coerceAtLeast(100L)) / 1000f)
                val body = textOverride ?: replyParts.joinToString("\n\n").trim()
                val thought = thoughts.joinToString("\n\n").trim()
                updateProjectById(projectId) { p ->
                    val updatedMsgs = p.messages.map { m ->
                        if (m.id == liveMsgId) {
                            m.copy(
                                text = body,
                                thoughtText = thought,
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
            }

            try {
                val lastUserText = historySnapshot.lastOrNull { it.role == ChatRole.USER }?.text.orEmpty()
                val doWebSearch = webOn || shouldAutoSearchWeb(lastUserText)
                val liveSearchResults = if (doWebSearch) {
                    val lastQuery = lastUserText.take(160)
                    if (lastQuery.isNotBlank()) WebAndMediaTools.searchWeb(lastQuery, maxResults = 5) else emptyList()
                } else {
                    emptyList()
                }
                liveSources = liveSearchResults.map { GroundingSource(title = it.title, url = it.url) }
                if (doWebSearch) {
                    allChips.add(
                        ChatToolChip(
                            name = "web_search",
                            label = if (liveSources.isNotEmpty()) "Searched web (${liveSources.size})" else "Web grounding",
                            status = "done",
                        ),
                    )
                    updateLiveCard(statusLabel = "Thinking with ${modelDisplayName(eff.model)}…")
                }

                val latestProj = getProject(projectId) ?: proj
                val effectiveSystem = buildString {
                    append(eff.systemInstruction.trim())
                    append("\n\n")
                    append(buildProjectSnapshotText(latestProj))
                    if (eff.confirmManual) {
                        append("\nCONFIRM MODE: ON. Before making large multi-clip edits, ask the user via ask_user_input (1 to 10 clear questions as needed).")
                    } else {
                        append("\nAUTONOMOUS MODE: ON. For actual editing commands, act directly with tools and use ask_user_input (1 to 10 questions when planning a rich video/script, or 1 question for quick choices) only when genuine creative choices should be confirmed. For casual chat or questions, reply directly without modifying the timeline.")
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

                for (turn in 0 until 10) {
                    updateLiveCard(
                        statusLabel = if (turn == 0) {
                            "Thinking with ${modelDisplayName(eff.model)}…"
                        } else {
                            "Step ${turn + 1}: planning next action…"
                        },
                    )

                    val turnRes = GeminiByokClient.generateAutonomousTurn(
                        apiKey = eff.apiKey,
                        selectedModelId = eff.model,
                        systemInstruction = effectiveSystem,
                        contents = contents,
                        maxTokens = eff.maxTokens,
                        temperature = eff.temperature,
                    )
                    if (!turnRes.ok) {
                        fallbackErrorText = turnRes.text
                        break
                    }
                    succeeded = true
                    if (turnRes.modelUsed.isNotBlank()) lastModelUsed = turnRes.modelUsed
                    if (turnRes.thoughtText.isNotBlank()) thoughts.add(turnRes.thoughtText)
                    if (turnRes.toolCalls.isEmpty()) {
                        if (turnRes.text.isNotBlank()) replyParts.add(turnRes.text)
                        break
                    } else if (turnRes.text.isNotBlank()) {
                        // Route intermediate tool-turn planning narration into collapsible Thoughts,
                        // keeping the final user-facing bubble clean and free of leaked monologue.
                        thoughts.add(turnRes.text)
                    }

                    updateLiveCard(statusLabel = "Running ${turnRes.toolCalls.first().name.replace('_', ' ')}…")

                    val modelParts = turnRes.rawModelParts ?: JSONArray().apply {
                        turnRes.toolCalls.forEach { tc ->
                            put(JSONObject().put("functionCall", JSONObject().put("name", tc.name).put("args", tc.args)))
                        }
                    }
                    contents.put(JSONObject().put("role", "model").put("parts", modelParts))

                    val fnRespParts = JSONArray()
                    var shouldPause = false
                    for (tc in turnRes.toolCalls) {
                        updateLiveCard(statusLabel = "Running ${tc.name.replace('_', ' ')}…")
                        val exec = AiToolExecutor.executeForProject(appContext, projectId, tc)
                        allChips.add(exec.chip)
                        if (exec.poll != null) pendingPoll = exec.poll
                        if (exec.pauseLoop) shouldPause = true
                        fnRespParts.put(
                            JSONObject().put(
                                "functionResponse",
                                JSONObject()
                                    .put("name", tc.name)
                                    .put("response", exec.responseJson),
                            ),
                        )
                        updateLiveCard(statusLabel = "Completed ${tc.name.replace('_', ' ')}…")
                    }
                    contents.put(JSONObject().put("role", "user").put("parts", fnRespParts))

                    if (shouldPause) break
                }

                if (!succeeded) {
                    updateLiveCard(statusLabel = "Retrying standard Gemini reply…")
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
                    updateLiveCard(
                        isStreaming = false,
                        textOverride = finalText,
                        error = !fallback.ok,
                        finalSeconds = fallback.elapsedSeconds,
                        sources = mergedSrc,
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
                    val finalText = when {
                        replyParts.isNotEmpty() -> replyParts.joinToString("\n\n").trim()
                        pendingPoll != null -> pendingPoll!!.question
                        else -> "Done — updated your project timeline."
                    }
                    updateLiveCard(
                        isStreaming = false,
                        textOverride = finalText,
                        error = false,
                        finalSeconds = elapsed,
                        poll = pendingPoll,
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
                val partial = replyParts.joinToString("\n\n").trim()
                val stoppedText = if (partial.isNotBlank()) {
                    "$partial\n\n*(Stopped)*"
                } else {
                    "Stopped before response completed."
                }
                updateLiveCard(
                    isStreaming = false,
                    textOverride = stoppedText,
                    error = false,
                    finalSeconds = elapsed,
                    poll = pendingPoll,
                )
            } catch (t: Throwable) {
                val elapsed = ((System.currentTimeMillis() - startedAt).coerceAtLeast(100L)) / 1000f
                val msg = t.message?.takeIf { it.isNotBlank() } ?: "Unexpected error contacting Gemini."
                allChips.add(ChatToolChip(name = "gemini", label = "Failed", status = "err"))
                updateLiveCard(
                    isStreaming = false,
                    textOverride = msg,
                    error = true,
                    finalSeconds = elapsed,
                )
                maybeNotifyBackgroundResult(
                    projectId = projectId,
                    summary = msg,
                    needsAction = false,
                    isError = true,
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
