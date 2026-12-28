package com.example.viewmodel

import android.content.Context
import android.net.Uri
import com.example.data.AiBackgroundJobManager
import com.example.data.AudioFormatOption
import com.example.data.CaptionTimecodeParser
import com.example.data.ChatPollOption
import com.example.data.ChatPollState
import com.example.data.ChatToolChip
import com.example.data.DownloadMediaMode
import com.example.data.GeminiByokClient
import com.example.data.GeminiToolCall
import com.example.data.LaneMeta
import com.example.data.SocialDownloaderEngine
import com.example.data.StudioRuntime
import com.example.data.TrackType
import com.example.data.VideoQualityOption
import com.example.data.WebAndMediaTools
import java.io.File
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

data class AiToolExecutionResult(
    val responseJson: JSONObject,
    val chip: ChatToolChip,
    val poll: ChatPollState? = null,
    val pauseLoop: Boolean = false,
    val modifiedLabel: String? = null,
)

/**
 * Dispatches Gemini autonomous function calls strictly against the target [projectId]
 * inside [StudioRuntime], so multiple AI conversations can modify different projects
 * concurrently without ever mutating another open project.
 */
object AiToolExecutor {

    suspend fun executeForProject(
        context: Context,
        projectId: String,
        call: GeminiToolCall,
    ): AiToolExecutionResult {
        val a = call.args
        val p = StudioRuntime.getProject(projectId)
            ?: return AiToolExecutionResult(
                JSONObject().put("ok", false).put("error", "Project no longer exists"),
                ChatToolChip(call.name, "Project missing", "err"),
            )
        val isOpen = StudioRuntime.activeEditorProjectId.value == projectId
        val activePlayhead = if (isOpen) StudioRuntime.playheadMsHint.value else 0L
        val activeSel = if (isOpen) StudioRuntime.selectedClipIdHint.value else null

        return runCatching {
            when (call.name) {
                "create_plan" -> {
                    val goal = a.optString("goal", "Video Editing Plan")
                    val stepsJsonStr = a.optString("stepsJson", "[]")
                    val stepTitles = runCatching {
                        val arr = JSONArray(stepsJsonStr)
                        buildList {
                            for (i in 0 until arr.length()) {
                                add(arr.optString(i))
                            }
                        }
                    }.getOrElse { listOf("Inspect project", "Execute edits", "Review results") }

                    val steps = stepTitles.mapIndexed { idx, title ->
                        com.example.data.AiPlanStep(
                            id = "step_$idx",
                            title = title,
                            status = if (idx == 0) "in_progress" else "pending",
                        )
                    }
                    val planState = com.example.data.AiPlanState(
                        goal = goal,
                        steps = steps,
                        currentStepIndex = 0,
                        isRunning = true,
                    )
                    StudioRuntime.updateProjectById(projectId) { proj ->
                        proj.copy(aiPlanState = planState)
                    }
                    AiToolExecutionResult(
                        responseJson = JSONObject().put("ok", true).put("goal", goal).put("stepCount", steps.size),
                        chip = ChatToolChip(call.name, "Plan created: $goal (${steps.size} steps)", "done"),
                        modifiedLabel = "AI Plan Tracker",
                    )
                }

                "update_plan" -> {
                    val stepIdx = a.optInt("stepIndex", 0)
                    val status = a.optString("status", "done")
                    val detail = a.optString("detail")

                    StudioRuntime.updateProjectById(projectId) { proj ->
                        val oldPlan = proj.aiPlanState ?: com.example.data.AiPlanState(goal = "Current Task", steps = listOf(com.example.data.AiPlanStep("0", "Task execution", "in_progress")))
                        val newSteps = oldPlan.steps.mapIndexed { i, s ->
                            when {
                                i == stepIdx -> s.copy(status = status, detail = detail.ifBlank { s.detail })
                                i < stepIdx && s.status == "pending" -> s.copy(status = "done")
                                i == stepIdx + 1 && status == "done" -> s.copy(status = "in_progress")
                                else -> s
                            }
                        }
                        val nextIdx = if (status == "done" && stepIdx + 1 < newSteps.size) stepIdx + 1 else oldPlan.currentStepIndex
                        val isRunning = newSteps.any { it.status == "in_progress" || it.status == "pending" }
                        proj.copy(aiPlanState = oldPlan.copy(steps = newSteps, currentStepIndex = nextIdx, isRunning = isRunning))
                    }
                    AiToolExecutionResult(
                        responseJson = JSONObject().put("ok", true).put("stepIndex", stepIdx).put("status", status),
                        chip = ChatToolChip(call.name, "Updated plan step $stepIdx -> $status", "done"),
                        modifiedLabel = "AI Plan Tracker",
                    )
                }

                "get_timeline_state" -> {
                    val clipsArr = JSONArray()
                    p.clips.forEach { c ->
                        clipsArr.put(
                            JSONObject()
                                .put("id", c.id)
                                .put("name", c.name)
                                .put("lane", c.trackId)
                                .put("type", c.trackType.name)
                                .put("startMs", c.startTimeMs)
                                .put("durationMs", c.durationMs)
                                .put("fx", c.fx)
                                .put("animation", c.animation)
                                .put("mask", c.maskShape)
                                .put("speed", c.speed.toDouble())
                                .put("volume", c.volume.toDouble())
                                .put("keyframeCount", c.keyframes.size)
                                .apply {
                                    if (!c.textContent.isNullOrBlank()) put("text", c.textContent.take(120))
                                },
                        )
                    }
                    val scriptsArr = JSONArray()
                    if (a.optBoolean("includeScripts", true)) {
                        p.scripts.take(10).forEach { s ->
                            scriptsArr.put(
                                JSONObject()
                                    .put("id", s.id)
                                    .put("title", s.title)
                                    .put("kind", s.kind)
                                    .put("chars", s.body.length),
                            )
                        }
                    }
                    val resp = JSONObject()
                        .put("ok", true)
                        .put("title", p.title)
                        .put("aspectRatio", p.aspectRatio)
                        .put("playheadMs", activePlayhead)
                        .put("durationMs", p.durationMs)
                        .put("selectedClipId", activeSel ?: "")
                        .put("clips", clipsArr)
                        .put("scripts", scriptsArr)
                    AiToolExecutionResult(
                        responseJson = resp,
                        chip = ChatToolChip(call.name, "Inspected timeline (${p.clips.size} clips)", "done"),
                    )
                }

                "add_clip" -> {
                    val type = runCatching {
                        TrackType.valueOf(a.optString("trackType", "VIDEO").uppercase())
                    }.getOrDefault(TrackType.VIDEO)
                    val name = a.optString("name", "AI Clip").take(40)
                    val durMs = a.optLong("durationMs", 4000L).coerceIn(500L, 12L * 3600L * 1000L)
                    val targetLane = a.optString("targetTrackId").takeIf { it.isNotBlank() } ?: type.laneId
                    val colorHex = a.optString("colorHex").takeIf { it.startsWith("#") } ?: when (type) {
                        TrackType.AUDIO -> "#0f766e"
                        TrackType.TEXT -> "#9333ea"
                        TrackType.OVERLAY -> "#0891b2"
                        else -> "#4f46e5"
                    }
                    val startOverride = if (a.has("startTimeMs")) a.optLong("startTimeMs").coerceAtLeast(0L) else null
                    val textBody = a.optString("textContent").takeIf { it.isNotBlank() }
                    val fx = a.optString("fx", "none").ifBlank { "none" }
                    val anim = a.optString("animation").takeIf { it.isNotBlank() } ?: "none"
                    val mediaId = a.optString("mediaId").trim().takeIf { it.isNotBlank() }
                    val linkedMedia = mediaId?.let { mid -> p.mediaLibrary.firstOrNull { it.id == mid } }

                    val created = StudioRuntime.addClipToProject(
                        projectId = projectId,
                        trackType = type,
                        name = name,
                        durationMs = durMs,
                        colorHex = colorHex,
                        desiredStartMs = startOverride,
                        mediaUri = linkedMedia?.uri,
                        mediaKind = linkedMedia?.kind.orEmpty(),
                        thumbUri = linkedMedia?.thumbUri,
                        textContent = textBody,
                        targetTrackId = targetLane,
                        fx = fx,
                        animation = anim,
                    )
                    if (created == null) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "Target lane $targetLane is locked"),
                            ChatToolChip(call.name, "$targetLane is locked", "err"),
                        )
                    } else {
                        AiToolExecutionResult(
                            responseJson = JSONObject().put("ok", true).put("clipId", created.id).put("lane", targetLane),
                            chip = ChatToolChip(call.name, "Added \"$name\" to $targetLane", "done"),
                            modifiedLabel = "$targetLane Timeline",
                        )
                    }
                }

                "split_clip" -> {
                    val atMs = if (a.has("atTimeMs")) a.optLong("atTimeMs").coerceAtLeast(0L) else null
                    val splitPos = StudioRuntime.splitClipInProject(projectId, atMs)
                    if (splitPos == null) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No unlocked clip spans that timestamp"),
                            ChatToolChip(call.name, "Could not split clip", "err"),
                        )
                    } else {
                        AiToolExecutionResult(
                            responseJson = JSONObject().put("ok", true).put("playheadMs", splitPos),
                            chip = ChatToolChip(call.name, "Split clip at ${"%.1f".format(Locale.US, splitPos / 1000f)}s", "done"),
                            modifiedLabel = "Timeline Split",
                        )
                    }
                }

                "duplicate_clip" -> {
                    val id = resolveClipId(projectId, a.optString("clipId"))
                    if (id.isNullOrBlank()) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No clip to duplicate"),
                            ChatToolChip(call.name, "No clip to duplicate", "err"),
                        )
                    } else {
                        val copy = StudioRuntime.duplicateClipInProject(projectId, id)
                        if (copy == null) {
                            AiToolExecutionResult(
                                JSONObject().put("ok", false).put("error", "Layer locked or clip missing"),
                                ChatToolChip(call.name, "Duplicate failed", "err"),
                            )
                        } else {
                            AiToolExecutionResult(
                                JSONObject().put("ok", true).put("newClipId", copy.id),
                                ChatToolChip(call.name, "Duplicated clip", "done"),
                                modifiedLabel = "Timeline Copy",
                            )
                        }
                    }
                }

                "delete_clip" -> {
                    val id = resolveClipId(projectId, a.optString("clipId"))
                    if (id.isNullOrBlank()) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No clip selected"),
                            ChatToolChip(call.name, "No clip to delete", "err"),
                        )
                    } else {
                        val ok = StudioRuntime.deleteClipInProject(projectId, id)
                        AiToolExecutionResult(
                            JSONObject().put("ok", ok).put("deletedId", id),
                            ChatToolChip(call.name, if (ok) "Deleted clip" else "Layer locked", if (ok) "done" else "err"),
                            modifiedLabel = if (ok) "Timeline" else null,
                        )
                    }
                }

                "trim_or_move_clip" -> {
                    val id = resolveClipId(projectId, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    val cur = p.clips.firstOrNull { it.id == id }
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "Clip missing"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    val start = if (a.has("startTimeMs")) a.optLong("startTimeMs").coerceAtLeast(0L) else cur.startTimeMs
                    val dur = if (a.has("durationMs")) a.optLong("durationMs").coerceAtLeast(200L) else cur.durationMs
                    StudioRuntime.updateClipInProject(projectId, id) { it.copy(startTimeMs = start, durationMs = dur) }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("clipId", id).put("startTimeMs", start).put("durationMs", dur),
                        ChatToolChip(call.name, "Moved/trimmed ${cur.name}", "done"),
                        modifiedLabel = "${cur.trackId} Trim",
                    )
                }

                "transform_clip" -> {
                    val id = resolveClipId(projectId, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    val rotate90 = a.optBoolean("rotate90", false)
                    StudioRuntime.updateClipInProject(projectId, id) { c ->
                        val rotated = if (rotate90) ((c.rotation + 90f) + 540f) % 360f - 180f else c.rotation
                        c.copy(
                            x = if (a.has("x")) a.optDouble("x", c.x.toDouble()).toFloat().coerceIn(0f, 100f) else c.x,
                            y = if (a.has("y")) a.optDouble("y", c.y.toDouble()).toFloat().coerceIn(0f, 100f) else c.y,
                            scale = if (a.has("scale")) a.optDouble("scale", c.scale.toDouble()).toFloat().coerceIn(25f, 300f) else c.scale,
                            rotation = if (a.has("rotation")) a.optDouble("rotation", rotated.toDouble()).toFloat() else rotated,
                            flipH = if (a.has("flipH")) a.optBoolean("flipH", c.flipH) else c.flipH,
                            flipV = if (a.has("flipV")) a.optBoolean("flipV", c.flipV) else c.flipV,
                            opacity = if (a.has("opacity")) a.optDouble("opacity", c.opacity.toDouble()).toFloat().coerceIn(0f, 1f) else c.opacity,
                        )
                    }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("clipId", id),
                        ChatToolChip(call.name, "Transformed clip", "done"),
                        modifiedLabel = "Transform",
                    )
                }

                "crop_clip" -> {
                    val id = resolveClipId(projectId, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    StudioRuntime.updateClipInProject(projectId, id) { c ->
                        c.copy(
                            cropL = if (a.has("cropL")) a.optDouble("cropL").toFloat().coerceIn(0f, 45f) else c.cropL,
                            cropT = if (a.has("cropT")) a.optDouble("cropT").toFloat().coerceIn(0f, 45f) else c.cropT,
                            cropR = if (a.has("cropR")) a.optDouble("cropR").toFloat().coerceIn(0f, 45f) else c.cropR,
                            cropB = if (a.has("cropB")) a.optDouble("cropB").toFloat().coerceIn(0f, 45f) else c.cropB,
                            cropAspect = a.optString("cropAspect").takeIf { it.isNotBlank() } ?: c.cropAspect,
                        )
                    }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("clipId", id),
                        ChatToolChip(call.name, "Updated crop margins", "done"),
                        modifiedLabel = "Crop",
                    )
                }

                "set_mask" -> {
                    val id = resolveClipId(projectId, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    val shape = a.optString("maskShape", "none")
                    StudioRuntime.updateClipInProject(projectId, id) { it.copy(maskShape = shape) }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("maskShape", shape),
                        ChatToolChip(call.name, "Mask → $shape", "done"),
                        modifiedLabel = "Mask",
                    )
                }

                "set_animation" -> {
                    val id = resolveClipId(projectId, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    val anim = a.optString("animation", "none")
                    val mode = a.optString("animMode").takeIf { it in listOf("in", "out", "combo") }
                    val dur = if (a.has("animDuration")) a.optDouble("animDuration").toFloat().coerceIn(0.2f, 3f) else null
                    StudioRuntime.updateClipInProject(projectId, id) { c ->
                        c.copy(
                            animation = anim,
                            animMode = mode ?: c.animMode,
                            animDuration = dur ?: c.animDuration,
                        )
                    }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("animation", anim),
                        ChatToolChip(call.name, "Animation → $anim", "done"),
                        modifiedLabel = "Animation",
                    )
                }

                "set_audio_params" -> {
                    val id = resolveClipId(projectId, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    if (a.optBoolean("extractAudio", false)) {
                        val ok = StudioRuntime.extractAudioInProject(projectId, id)
                        return AiToolExecutionResult(
                            JSONObject().put("ok", ok).put("extracted", ok),
                            ChatToolChip(call.name, if (ok) "Extracted audio to A1" else "Audio extract failed", if (ok) "done" else "err"),
                            modifiedLabel = if (ok) "A1 Audio" else null,
                        )
                    }
                    StudioRuntime.updateClipInProject(projectId, id) { c ->
                        val nextVol = when {
                            a.has("muted") && a.optBoolean("muted") -> 0f
                            a.has("volume") -> a.optDouble("volume", c.volume.toDouble()).toFloat().coerceIn(0f, 2f)
                            a.has("muted") && !a.optBoolean("muted") -> c.volume.takeIf { it > 0.05f } ?: 1f
                            else -> c.volume
                        }
                        c.copy(
                            volume = nextVol,
                            fadeIn = if (a.has("fadeIn")) a.optDouble("fadeIn").toFloat().coerceIn(0f, 5f) else c.fadeIn,
                            fadeOut = if (a.has("fadeOut")) a.optDouble("fadeOut").toFloat().coerceIn(0f, 5f) else c.fadeOut,
                        )
                    }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("clipId", id),
                        ChatToolChip(call.name, "Updated audio levels", "done"),
                        modifiedLabel = "Audio Levels",
                    )
                }

                "set_speed" -> {
                    val id = resolveClipId(projectId, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    if (a.optBoolean("insertFreezeFrame", false)) {
                        val ok = StudioRuntime.insertFreezeFrameInProject(projectId, id, activePlayhead)
                        return AiToolExecutionResult(
                            JSONObject().put("ok", ok).put("freezeInserted", ok),
                            ChatToolChip(call.name, if (ok) "Inserted 2s freeze frame" else "Freeze frame failed", if (ok) "done" else "err"),
                            modifiedLabel = if (ok) "Freeze Frame" else null,
                        )
                    }
                    val cur = p.clips.firstOrNull { it.id == id }
                    if (a.has("speed") && cur != null) {
                        val spd = a.optDouble("speed", 1.0).toFloat().coerceIn(0.1f, 100f)
                        val srcDur = (cur.durationMs * cur.speed).toLong().coerceAtLeast(200L)
                        StudioRuntime.changeClipSpeedWithRippleInProject(projectId, id, spd, srcDur)
                    }
                    if (a.has("reversed") || a.has("frozen")) {
                        StudioRuntime.updateClipInProject(projectId, id) { c ->
                            c.copy(
                                reversed = if (a.has("reversed")) a.optBoolean("reversed") else c.reversed,
                                frozen = if (a.has("frozen")) a.optBoolean("frozen") else c.frozen,
                            )
                        }
                    }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("clipId", id),
                        ChatToolChip(call.name, "Updated clip speed", "done"),
                        modifiedLabel = "Speed",
                    )
                }

                "apply_fx_or_filter" -> {
                    val fx = a.optString("fx", "none")
                    val range = a.optDouble("fxRange", 85.0).toFloat().coerceIn(0f, 100f)
                    val speed = a.optDouble("fxSpeed", 1.0).toFloat().coerceIn(0.25f, 4f)
                    if (a.optBoolean("applyToAll", false)) {
                        val cnt = StudioRuntime.applyFxOrFilterToAllInProject(projectId, fx, range, speed)
                        return AiToolExecutionResult(
                            JSONObject().put("ok", cnt > 0).put("fx", fx).put("appliedCount", cnt),
                            ChatToolChip(call.name, "Applied $fx to $cnt clips", if (cnt > 0) "done" else "err"),
                            modifiedLabel = if (cnt > 0) "FX: $fx" else null,
                        )
                    }
                    val id = resolveClipId(projectId, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    StudioRuntime.updateClipInProject(projectId, id) {
                        it.copy(fx = fx, filterName = fx, fxRange = range, fxSpeed = speed)
                    }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("fx", fx).put("clipId", id),
                        ChatToolChip(call.name, "FX/filter → $fx", "done"),
                        modifiedLabel = "FX: $fx",
                    )
                }

                "adjust_color" -> {
                    val id = resolveClipId(projectId, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    if (a.optBoolean("resetAll", false)) {
                        StudioRuntime.updateClipInProject(projectId, id) { c ->
                            c.copy(
                                brightness = 100, contrast = 100, saturate = 100,
                                brilliance = 0, sharpen = 0, clarity = 0, graphs = 0,
                                highlights = 0, shadows = 0, whites = 0, blacks = 0,
                                temp = 0, hueAdj = 0, fadeAdj = 0, vignette = 0,
                                grainAdj = 0, hslH = 0, hslS = 0, hslL = 0,
                            )
                        }
                        return AiToolExecutionResult(
                            JSONObject().put("ok", true).put("reset", true),
                            ChatToolChip(call.name, "Reset color adjustments", "done"),
                            modifiedLabel = "Color Reset",
                        )
                    }
                    if (a.optBoolean("applySmart", false)) {
                        StudioRuntime.updateClipInProject(projectId, id) { c ->
                            c.copy(
                                brightness = 106, contrast = 112, saturate = 114,
                                brilliance = 18, sharpen = 22, clarity = 16,
                                highlights = 8, shadows = 20, whites = 6,
                                blacks = 4, temp = 4, graphs = 10,
                            )
                        }
                        return AiToolExecutionResult(
                            JSONObject().put("ok", true).put("smart", true),
                            ChatToolChip(call.name, "Applied smart color grade", "done"),
                            modifiedLabel = "Color Grade",
                        )
                    }
                    StudioRuntime.updateClipInProject(projectId, id) { c ->
                        c.copy(
                            brightness = if (a.has("brightness")) (100 + a.optInt("brightness")).coerceIn(0, 200) else c.brightness,
                            contrast = if (a.has("contrast")) (100 + a.optInt("contrast")).coerceIn(0, 200) else c.contrast,
                            saturate = if (a.has("saturation")) (100 + a.optInt("saturation")).coerceIn(0, 200) else c.saturate,
                            brilliance = if (a.has("brilliance")) a.optInt("brilliance").coerceIn(-100, 100) else c.brilliance,
                            sharpen = if (a.has("sharpen")) a.optInt("sharpen").coerceIn(-100, 100) else c.sharpen,
                            clarity = if (a.has("clarity")) a.optInt("clarity").coerceIn(-100, 100) else c.clarity,
                            graphs = if (a.has("graphs")) a.optInt("graphs").coerceIn(-100, 100) else c.graphs,
                            highlights = if (a.has("highlights")) a.optInt("highlights").coerceIn(-100, 100) else c.highlights,
                            shadows = if (a.has("shadows")) a.optInt("shadows").coerceIn(-100, 100) else c.shadows,
                            whites = if (a.has("whites")) a.optInt("whites").coerceIn(-100, 100) else c.whites,
                            blacks = if (a.has("blacks")) a.optInt("blacks").coerceIn(-100, 100) else c.blacks,
                            temp = if (a.has("temp")) a.optInt("temp").coerceIn(-100, 100) else c.temp,
                            hueAdj = if (a.has("hue")) a.optInt("hue").coerceIn(-180, 180) else c.hueAdj,
                            fadeAdj = if (a.has("fade")) a.optInt("fade").coerceIn(-100, 100) else c.fadeAdj,
                            vignette = if (a.has("vignette")) a.optInt("vignette").coerceIn(-100, 100) else c.vignette,
                            grainAdj = if (a.has("grain")) a.optInt("grain").coerceIn(-100, 100) else c.grainAdj,
                        )
                    }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("clipId", id),
                        ChatToolChip(call.name, "Graded clip colors", "done"),
                        modifiedLabel = "Color Grade",
                    )
                }

                "manage_layers" -> {
                    val action = a.optString("action")
                    val lane = a.optString("laneId", "V1")
                    val clipId = resolveClipId(projectId, a.optString("clipId"))
                    when (action) {
                        "add_video_track" -> {
                            val newLane = StudioRuntime.addVideoTrackInProject(projectId)
                            AiToolExecutionResult(
                                JSONObject().put("ok", true).put("laneId", newLane),
                                ChatToolChip(call.name, "Added layer $newLane", "done"),
                            )
                        }
                        "move_clip" -> {
                            val ok = if (clipId != null) StudioRuntime.moveClipToLaneInProject(projectId, clipId, lane) else false
                            AiToolExecutionResult(
                                JSONObject().put("ok", ok).put("laneId", lane),
                                ChatToolChip(call.name, if (ok) "Moved clip to $lane" else "Move failed", if (ok) "done" else "err"),
                            )
                        }
                        "reorder_up", "reorder_down" -> {
                            val ok = if (clipId != null) StudioRuntime.reorderClipInProject(projectId, clipId, moveUp = action == "reorder_up") else false
                            AiToolExecutionResult(
                                JSONObject().put("ok", ok),
                                ChatToolChip(call.name, if (ok) "Reordered layer" else "Cannot reorder", if (ok) "done" else "err"),
                            )
                        }
                        "rename_lane" -> {
                            val lbl = a.optString("label").trim()
                            if (lbl.isNotBlank()) {
                                StudioRuntime.updateProjectById(projectId) { cur ->
                                    val prev = cur.laneMeta[lane] ?: LaneMeta()
                                    cur.copy(laneMeta = cur.laneMeta + (lane to prev.copy(label = lbl)))
                                }
                            }
                            AiToolExecutionResult(
                                JSONObject().put("ok", lbl.isNotBlank()).put("laneId", lane),
                                ChatToolChip(call.name, "Renamed $lane → $lbl", "done"),
                            )
                        }
                        "toggle_mute" -> {
                            StudioRuntime.updateProjectById(projectId) { cur ->
                                val prev = cur.laneMeta[lane] ?: LaneMeta()
                                cur.copy(laneMeta = cur.laneMeta + (lane to prev.copy(muted = !prev.muted)))
                            }
                            AiToolExecutionResult(
                                JSONObject().put("ok", true).put("laneId", lane),
                                ChatToolChip(call.name, "Toggled mute on $lane", "done"),
                            )
                        }
                        "toggle_hide" -> {
                            StudioRuntime.updateProjectById(projectId) { cur ->
                                val prev = cur.laneMeta[lane] ?: LaneMeta()
                                cur.copy(laneMeta = cur.laneMeta + (lane to prev.copy(hidden = !prev.hidden)))
                            }
                            AiToolExecutionResult(
                                JSONObject().put("ok", true).put("laneId", lane),
                                ChatToolChip(call.name, "Toggled visibility on $lane", "done"),
                            )
                        }
                        "toggle_lock" -> {
                            StudioRuntime.updateProjectById(projectId) { cur ->
                                val prev = cur.laneMeta[lane] ?: LaneMeta()
                                cur.copy(laneMeta = cur.laneMeta + (lane to prev.copy(locked = !prev.locked)))
                            }
                            AiToolExecutionResult(
                                JSONObject().put("ok", true).put("laneId", lane),
                                ChatToolChip(call.name, "Toggled lock on $lane", "done"),
                            )
                        }
                        "set_aspect_ratio" -> {
                            val ar = a.optString("aspectRatio", "16:9")
                            StudioRuntime.updateProjectById(projectId) { it.copy(aspectRatio = ar) }
                            AiToolExecutionResult(
                                JSONObject().put("ok", true).put("aspectRatio", ar),
                                ChatToolChip(call.name, "Canvas → $ar", "done"),
                            )
                        }
                        else -> AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "Unknown layer action: $action"),
                            ChatToolChip(call.name, "Unknown action", "err"),
                        )
                    }
                }

                "manage_keyframes" -> {
                    val action = a.optString("action", "add")
                    val id = resolveClipId(projectId, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    when (action) {
                        "clear" -> {
                            StudioRuntime.updateClipInProject(projectId, id) { it.copy(keyframes = emptyList()) }
                            AiToolExecutionResult(
                                JSONObject().put("ok", true).put("cleared", true),
                                ChatToolChip(call.name, "Cleared keyframes", "done"),
                            )
                        }
                        "remove" -> {
                            val off = a.optLong("timeOffsetMs", 0L)
                            val ok = StudioRuntime.removeKeyframeNearOffsetInProject(projectId, id, off)
                            AiToolExecutionResult(
                                JSONObject().put("ok", ok),
                                ChatToolChip(call.name, if (ok) "Removed keyframe" else "No keyframe at ${off}ms", if (ok) "done" else "err"),
                            )
                        }
                        else -> {
                            val clipStart = p.clips.firstOrNull { it.id == id }?.startTimeMs ?: 0L
                            val off = a.optLong("timeOffsetMs", (activePlayhead - clipStart).coerceAtLeast(0L))
                            StudioRuntime.addOrUpdateKeyframeInProject(
                                projectId = projectId,
                                clipId = id,
                                timeOffsetMs = off,
                                x = if (a.has("x")) a.optDouble("x").toFloat() else null,
                                y = if (a.has("y")) a.optDouble("y").toFloat() else null,
                                scale = if (a.has("scale")) a.optDouble("scale").toFloat() else null,
                                rotation = if (a.has("rotation")) a.optDouble("rotation").toFloat() else null,
                                opacity = if (a.has("opacity")) a.optDouble("opacity").toFloat() else null,
                                volume = if (a.has("volume")) a.optDouble("volume").toFloat() else null,
                            )
                            AiToolExecutionResult(
                                JSONObject().put("ok", true).put("clipId", id).put("timeOffsetMs", off),
                                ChatToolChip(call.name, "Keyframe @ ${"%.1f".format(Locale.US, off / 1000f)}s", "done"),
                            )
                        }
                    }
                }

                "read_script" -> {
                    val scriptId = a.optString("scriptId").trim()
                    val found = p.scripts.firstOrNull { it.id == scriptId }
                    if (found == null) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "Script not found: $scriptId"),
                            ChatToolChip(call.name, "Script not found", "err"),
                        )
                    } else {
                        val total = found.body.length
                        val offset = a.optInt("offsetChars", 0).coerceIn(0, total)
                        val limit = a.optInt("limitChars", 24_000).coerceIn(500, 80_000)
                        val end = (offset + limit).coerceAtMost(total)
                        val slice = found.body.substring(offset, end)
                        val sectionsArr = JSONArray()
                        var charPos = 0
                        found.body.lines().forEach { line ->
                            val m = Regex("^(#{1,4})\\s+(.+)$").find(line.trim())
                            if (m != null) {
                                sectionsArr.put(
                                    JSONObject()
                                        .put("level", m.groupValues[1].length)
                                        .put("title", m.groupValues[2].trim())
                                        .put("offset", charPos),
                                )
                            }
                            charPos += line.length + 1
                        }
                        AiToolExecutionResult(
                            JSONObject()
                                .put("ok", true)
                                .put("id", found.id)
                                .put("title", found.title)
                                .put("kind", found.kind)
                                .put("totalChars", total)
                                .put("offsetChars", offset)
                                .put("returnedChars", slice.length)
                                .put("hasMore", end < total)
                                .put("nextOffset", if (end < total) end else JSONObject.NULL)
                                .put("sections", sectionsArr)
                                .put("body", slice),
                            ChatToolChip(
                                call.name,
                                "Read \"${found.title.take(20)}\" (${slice.length}/$total)",
                                "done",
                            ),
                        )
                    }
                }

                "organize_script" -> {
                    val scriptId = a.optString("scriptId").trim()
                    val action = a.optString("action", "analyze_sections").lowercase(Locale.US).trim()
                    val headingQuery = a.optString("sectionHeading").trim()
                    val newContent = a.optString("newContent")
                    val found = p.scripts.firstOrNull { it.id == scriptId }
                    if (found == null) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "Script not found: $scriptId"),
                            ChatToolChip(call.name, "Script not found", "err"),
                        )
                    } else {
                        val parsedSections = parseMarkdownSections(found.body)
                        when (action) {
                            "analyze_sections" -> {
                                val arr = JSONArray()
                                parsedSections.forEach { sec ->
                                    val slice = found.body.substring(sec.startOffset, sec.endOffset)
                                    val words = slice.split(Regex("\\s+")).count { it.isNotBlank() }
                                    val cues = CaptionTimecodeParser.parseCues(slice).size
                                    arr.put(
                                        JSONObject()
                                            .put("level", sec.level)
                                            .put("heading", sec.heading)
                                            .put("startOffset", sec.startOffset)
                                            .put("endOffset", sec.endOffset)
                                            .put("chars", sec.endOffset - sec.startOffset)
                                            .put("words", words)
                                            .put("cueCount", cues),
                                    )
                                }
                                val totalWords = found.body.split(Regex("\\s+")).count { it.isNotBlank() }
                                val totalCues = CaptionTimecodeParser.parseCues(found.body).size
                                AiToolExecutionResult(
                                    JSONObject()
                                        .put("ok", true)
                                        .put("scriptId", found.id)
                                        .put("title", found.title)
                                        .put("totalChars", found.body.length)
                                        .put("totalWords", totalWords)
                                        .put("totalCues", totalCues)
                                        .put("sectionCount", parsedSections.size)
                                        .put("sections", arr),
                                    ChatToolChip(call.name, "Analyzed ${parsedSections.size} sections", "done"),
                                )
                            }

                            "add_toc" -> {
                                if (parsedSections.isEmpty()) {
                                    AiToolExecutionResult(
                                        JSONObject().put("ok", false).put("error", "No Markdown headings (# / ## / ###) found to index."),
                                        ChatToolChip(call.name, "No headings for TOC", "err"),
                                    )
                                } else {
                                    val tocBlock = buildString {
                                        appendLine("## Table of Contents")
                                        parsedSections.filterNot { it.heading.equals("Table of Contents", ignoreCase = true) }
                                            .forEach { sec ->
                                                val indent = "  ".repeat((sec.level - 1).coerceIn(0, 3))
                                                appendLine("$indent- ${sec.heading}")
                                            }
                                        appendLine()
                                        appendLine("---")
                                    }.trim()
                                    val withoutOldToc = found.body.replace(
                                        Regex("(?ms)^##\\s+Table of Contents\\s*\\n[\\s\\S]*?(?:\\n---\\s*\\n|\\n(?=#))"),
                                        "",
                                    ).trimStart()
                                    val updatedBody = "$tocBlock\n\n$withoutOldToc"
                                    StudioRuntime.addOrUpdateScriptInProject(
                                        projectId = projectId,
                                        title = found.title,
                                        kind = found.kind,
                                        body = updatedBody,
                                        existingId = found.id,
                                        append = false,
                                    )
                                    AiToolExecutionResult(
                                        JSONObject()
                                            .put("ok", true)
                                            .put("scriptId", found.id)
                                            .put("indexedSections", parsedSections.size)
                                            .put("totalChars", updatedBody.length),
                                        ChatToolChip(call.name, "Added TOC (${parsedSections.size} sections)", "done"),
                                        modifiedLabel = "Script TOC",
                                    )
                                }
                            }

                            "replace_section", "insert_after_section" -> {
                                val target = parsedSections.firstOrNull {
                                    it.heading.equals(headingQuery, ignoreCase = true)
                                } ?: parsedSections.firstOrNull {
                                    headingQuery.isNotBlank() && it.heading.contains(headingQuery, ignoreCase = true)
                                }
                                if (target == null) {
                                    AiToolExecutionResult(
                                        JSONObject().put("ok", false).put("error", "Section heading not found: $headingQuery"),
                                        ChatToolChip(call.name, "Section not found", "err"),
                                    )
                                } else {
                                    val updatedBody = if (action == "replace_section") {
                                        val cleanNew = newContent.trim()
                                        val replacement = if (cleanNew.startsWith("#")) {
                                            cleanNew
                                        } else {
                                            "${"#".repeat(target.level)} ${target.heading}\n\n$cleanNew"
                                        }
                                        val before = found.body.substring(0, target.startOffset).trimEnd()
                                        val after = found.body.substring(target.endOffset).trimStart()
                                        listOf(before, replacement, after).filter { it.isNotBlank() }.joinToString("\n\n")
                                    } else {
                                        val before = found.body.substring(0, target.endOffset).trimEnd()
                                        val after = found.body.substring(target.endOffset).trimStart()
                                        listOf(before, newContent.trim(), after).filter { it.isNotBlank() }.joinToString("\n\n")
                                    }
                                    StudioRuntime.addOrUpdateScriptInProject(
                                        projectId = projectId,
                                        title = found.title,
                                        kind = found.kind,
                                        body = updatedBody,
                                        existingId = found.id,
                                        append = false,
                                    )
                                    AiToolExecutionResult(
                                        JSONObject()
                                            .put("ok", true)
                                            .put("scriptId", found.id)
                                            .put("section", target.heading)
                                            .put("totalChars", updatedBody.length),
                                        ChatToolChip(call.name, "Updated \"${target.heading.take(18)}\"", "done"),
                                        modifiedLabel = "Script Section",
                                    )
                                }
                            }

                            else -> AiToolExecutionResult(
                                JSONObject().put("ok", false).put("error", "Unsupported organize_script action: $action"),
                                ChatToolChip(call.name, "Invalid action", "err"),
                            )
                        }
                    }
                }

                "write_script" -> {
                    val existingId = a.optString("scriptId").trim().takeIf { it.isNotBlank() }
                    val title = a.optString("title", "AI Script").take(100)
                    val rawKind = a.optString("kind", "script").lowercase(Locale.US).trim()
                    val kind = if (rawKind == "notes") "note" else rawKind.ifBlank { "script" }
                    val body = a.optString("body")
                    val append = a.optBoolean("append", false)
                    val id = StudioRuntime.addOrUpdateScriptInProject(
                        projectId = projectId,
                        title = title,
                        kind = kind,
                        body = body,
                        existingId = existingId,
                        append = append,
                    )
                    val imported = if (a.optBoolean("importAsCaptions", false)) {
                        StudioRuntime.importCaptionsFromScriptBodyInProject(projectId, body)
                    } else {
                        0
                    }
                    val verb = when {
                        append -> "Appended to"
                        existingId != null -> "Updated"
                        else -> "Saved"
                    }
                    val totalChars = StudioRuntime.getProject(projectId)
                        ?.scripts?.firstOrNull { it.id == id }?.body?.length ?: body.length
                    AiToolExecutionResult(
                        responseJson = JSONObject()
                            .put("ok", true)
                            .put("scriptId", id)
                            .put("kind", kind)
                            .put("appended", append)
                            .put("totalChars", totalChars)
                            .put("importedCaptions", imported),
                        chip = ChatToolChip(call.name, "$verb $kind \"${title.take(22)}\"", "done"),
                        modifiedLabel = "${kind.replaceFirstChar { it.uppercase() }}: ${title.take(18)}",
                    )
                }

                "import_script_captions" -> {
                    val scriptId = a.optString("scriptId").trim().takeIf { it.isNotBlank() }
                    val rawText = a.optString("text")
                    val sourceBody = if (scriptId != null) {
                        p.scripts.firstOrNull { it.id == scriptId }?.body.orEmpty()
                    } else {
                        rawText
                    }
                    if (sourceBody.isBlank()) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No caption text or matching scriptId found."),
                            ChatToolChip(call.name, "No caption source", "err"),
                        )
                    } else {
                        val imported = StudioRuntime.importCaptionsFromScriptBodyInProject(projectId, sourceBody)
                        AiToolExecutionResult(
                            responseJson = JSONObject()
                                .put("ok", imported > 0)
                                .put("importedCount", imported),
                            chip = ChatToolChip(
                                call.name,
                                if (imported > 0) "Imported $imported cues to T1" else "No cues parsed",
                                if (imported > 0) "done" else "err",
                            ),
                            modifiedLabel = if (imported > 0) "T1 Captions" else null,
                        )
                    }
                }

                "delete_script" -> {
                    val scriptId = a.optString("scriptId").trim()
                    val ok = StudioRuntime.deleteScriptInProject(projectId, scriptId)
                    AiToolExecutionResult(
                        JSONObject().put("ok", ok).put("scriptId", scriptId),
                        ChatToolChip(call.name, if (ok) "Deleted note" else "Note not found", if (ok) "done" else "err"),
                    )
                }

                "web_search" -> {
                    val query = a.optString("query").trim()
                    val maxResults = a.optInt("maxResults", 5).coerceIn(1, 8)
                    if (query.isBlank()) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "Empty search query"),
                            ChatToolChip(call.name, "Empty query", "err"),
                        )
                    } else {
                        val results = WebAndMediaTools.searchWeb(query, maxResults = maxResults)
                        val arr = JSONArray()
                        results.forEach { r ->
                            arr.put(
                                JSONObject()
                                    .put("title", r.title)
                                    .put("url", r.url)
                                    .put("snippet", r.snippet.take(400)),
                            )
                        }
                        AiToolExecutionResult(
                            JSONObject().put("ok", true).put("query", query).put("results", arr),
                            ChatToolChip(call.name, "Searched \"${query.take(20)}\" (${results.size})", "done"),
                        )
                    }
                }

                "inspect_youtube_or_web" -> {
                    val url = a.optString("url").trim()
                    val isYt = WebAndMediaTools.extractYouTubeId(url) != null
                    val fetched = if (isYt) {
                        WebAndMediaTools.inspectYouTubeUrl(context, url)
                    } else {
                        WebAndMediaTools.scrapeWebUrl(context, url)
                    }
                    val res = fetched.getOrNull()
                    if (res == null) {
                        val errMsg = fetched.exceptionOrNull()?.message ?: "Could not fetch URL"
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", errMsg),
                            ChatToolChip(call.name, "Could not fetch URL", "err"),
                        )
                    } else {
                        val kindLabel = if (res.isYouTube) "YouTube" else "webpage"
                        val imagesArr = JSONArray()
                        res.media.filter { it.kind == "image" }.take(12).forEach { m ->
                            imagesArr.put(
                                JSONObject()
                                    .put("url", m.url)
                                    .put("alt", m.alt)
                                    .put("source", m.source),
                            )
                        }
                        val videosArr = JSONArray()
                        res.media.filter { it.kind == "video" }.take(10).forEach { m ->
                            videosArr.put(JSONObject().put("url", m.url).put("alt", m.alt).put("source", m.source))
                        }
                        val audiosArr = JSONArray()
                        res.media.filter { it.kind == "audio" }.take(8).forEach { m ->
                            audiosArr.put(JSONObject().put("url", m.url).put("alt", m.alt).put("source", m.source))
                        }
                        val socialArr = JSONArray()
                        res.media.filter { it.kind == "social_video" }.take(14).forEach { m ->
                            socialArr.put(JSONObject().put("url", m.url).put("title", m.alt).put("source", m.source))
                        }
                        val linksArr = JSONArray()
                        res.links.take(35).forEach { l ->
                            linksArr.put(
                                JSONObject()
                                    .put("url", l.url)
                                    .put("label", l.label)
                                    .put("kind", l.kind),
                            )
                        }
                        val payload = JSONObject()
                            .put("ok", true)
                            .put("kind", kindLabel)
                            .put("title", res.title)
                            .put("url", res.finalUrl)
                            .put("author", res.youtubeChannel ?: res.siteName)
                            .put("durationSec", res.durationSec)
                            .put("viewCount", res.viewCountText)
                            .put("chapters", JSONArray(res.chapters.take(30)))
                            .put("tags", JSONArray(res.tags.take(20)))
                            .put("images", imagesArr)
                            .put("videos", videosArr)
                            .put("audios", audiosArr)
                            .put("socialVideoLinks", socialArr)
                            .put("links", linksArr)
                            .put("mediaCount", res.media.size)
                            .put("linkCount", res.links.size)
                            .put("transcript", res.transcript.take(24_000))
                            .put("text", res.textContent.take(20_000))
                        AiToolExecutionResult(
                            payload,
                            ChatToolChip(
                                call.name,
                                "Scraped $kindLabel (${imagesArr.length()} imgs, ${videosArr.length() + socialArr.length()} vids, ${linksArr.length()} links)",
                                "done",
                            ),
                        )
                    }
                }

                "download_web_media" -> {
                    val url = a.optString("url").trim()
                    val nameHint = a.optString("name").trim().ifBlank { "web_media" }
                    val kindHint = a.optString("kind").trim().takeIf { it.isNotBlank() }
                    val addToTimeline = a.optBoolean("addToTimeline", false)
                    val dl = WebAndMediaTools.downloadRemoteMedia(context, url, kindHint = kindHint, nameHint = nameHint)
                    if (!dl.ok) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", dl.error),
                            ChatToolChip(call.name, "Download failed", "err"),
                        )
                    } else {
                        val saved = StudioRuntime.addMediaToProject(
                            projectId = projectId,
                            name = nameHint.ifBlank { dl.fileName },
                            kind = dl.kind,
                            uri = dl.localUri,
                            durationMs = a.optLong("durationMs", 4000L),
                        )
                        var placedClipId = ""
                        if (addToTimeline && saved != null) {
                            val type = when (a.optString("trackType").uppercase(Locale.US)) {
                                "OVERLAY" -> TrackType.OVERLAY
                                "AUDIO" -> TrackType.AUDIO
                                else -> if (dl.kind == "audio") TrackType.AUDIO else TrackType.VIDEO
                            }
                            val clip = StudioRuntime.addClipToProject(
                                projectId = projectId,
                                trackType = type,
                                name = saved.name.take(36),
                                durationMs = a.optLong("durationMs", 4000L).coerceIn(1000L, 12L * 3600L * 1000L),
                                colorHex = if (type == TrackType.AUDIO) "#0f766e" else "#4f46e5",
                                mediaUri = saved.uri,
                                mediaKind = saved.kind,
                                thumbUri = saved.thumbUri,
                            )
                            placedClipId = clip?.id.orEmpty()
                        }
                        AiToolExecutionResult(
                            JSONObject()
                                .put("ok", true)
                                .put("mediaId", saved?.id.orEmpty())
                                .put("clipId", placedClipId)
                                .put("fileName", dl.fileName)
                                .put("kind", dl.kind)
                                .put("localUri", dl.localUri),
                            ChatToolChip(
                                call.name,
                                if (placedClipId.isNotBlank()) "Saved & added ${saved?.name?.take(18) ?: dl.kind}" else "Saved ${saved?.name?.take(20) ?: dl.kind}",
                                "done",
                            ),
                        )
                    }
                }

                "capture_webpage_screenshot" -> {
                    val url = a.optString("url").trim()
                    val nameHint = a.optString("name").trim().ifBlank { "Web Screenshot" }
                    val w = a.optInt("widthPx", 1080)
                    val h = a.optInt("heightPx", 1920)
                    val scrollPct = a.optInt("scrollPercent", 0)
                    val addToTimeline = a.optBoolean("addToTimeline", true)
                    val shot = WebAndMediaTools.captureWebpageScreenshot(
                        context = context,
                        rawUrl = url,
                        widthPx = w,
                        heightPx = h,
                        scrollPercent = scrollPct,
                    )
                    if (!shot.ok) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", shot.error),
                            ChatToolChip(call.name, "Screenshot failed", "err"),
                        )
                    } else {
                        val durMs = a.optLong("durationMs", 4500L).coerceIn(1000L, 12L * 3600L * 1000L)
                        val saved = StudioRuntime.addMediaToProject(
                            projectId = projectId,
                            name = nameHint,
                            kind = "image",
                            uri = shot.localUri,
                            durationMs = durMs,
                        )
                        var placedClipId = ""
                        if (addToTimeline && saved != null) {
                            val type = if (a.optString("trackType").equals("OVERLAY", true)) {
                                TrackType.OVERLAY
                            } else {
                                TrackType.VIDEO
                            }
                            val clip = StudioRuntime.addClipToProject(
                                projectId = projectId,
                                trackType = type,
                                name = nameHint.take(36),
                                durationMs = durMs,
                                colorHex = "#0891b2",
                                mediaUri = saved.uri,
                                mediaKind = "image",
                                thumbUri = saved.uri,
                            )
                            placedClipId = clip?.id.orEmpty()
                        }
                        AiToolExecutionResult(
                            JSONObject()
                                .put("ok", true)
                                .put("mediaId", saved?.id.orEmpty())
                                .put("clipId", placedClipId)
                                .put("fileName", shot.fileName)
                                .put("localUri", shot.localUri)
                                .put("widthPx", w.coerceIn(480, 1440))
                                .put("heightPx", h.coerceIn(480, 2200)),
                            ChatToolChip(call.name, "Captured site screenshot", "done"),
                        )
                    }
                }

                "analyze_image" -> {
                    val requestedClipId = a.optString("clipId").trim().takeIf { it.isNotBlank() }
                    val requestedMediaId = a.optString("mediaId").trim().takeIf { it.isNotBlank() }
                    val autoCrop = a.optBoolean("autoApplyCrop", false)
                    val userPrompt = a.optString("prompt").trim()

                    val targetClip = requestedClipId?.let { cid -> p.clips.firstOrNull { it.id == cid } }
                        ?: if (requestedMediaId == null) resolveClipId(projectId, null)?.let { cid -> p.clips.firstOrNull { it.id == cid } } else null
                    val targetMedia = requestedMediaId?.let { mid -> p.mediaLibrary.firstOrNull { it.id == mid } }
                    val uriStr = targetMedia?.uri ?: targetClip?.thumbUri ?: targetClip?.mediaUri

                    if (uriStr.isNullOrBlank()) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No image URI found on that clip or media item."),
                            ChatToolChip(call.name, "No image to analyze", "err"),
                        )
                    } else {
                        val encoded = WebAndMediaTools.encodeLocalImageForVision(context, uriStr, maxSidePx = 1024)
                        if (encoded == null) {
                            AiToolExecutionResult(
                                JSONObject().put("ok", false).put("error", "Could not decode image for vision analysis."),
                                ChatToolChip(call.name, "Image decode failed", "err"),
                            )
                        } else {
                            val (b64, origW, origH) = encoded
                            val eff = StudioRuntime.effectiveAiConfigForProject(p)
                            val visionRes = com.example.data.GeminiByokClient.analyzeImageWithVision(
                                apiKey = eff.apiKey,
                                selectedModelId = eff.model,
                                base64Jpeg = b64,
                                analysisPrompt = userPrompt,
                            )
                            val rawText = visionRes.getOrNull()
                            if (rawText == null) {
                                AiToolExecutionResult(
                                    JSONObject().put("ok", false).put("error", visionRes.exceptionOrNull()?.message ?: "Vision failed"),
                                    ChatToolChip(call.name, "Vision failed", "err"),
                                )
                            } else {
                                val cleaned = rawText
                                    .removePrefix("```json")
                                    .removePrefix("```")
                                    .removeSuffix("```")
                                    .trim()
                                val parsed = runCatching { JSONObject(cleaned) }.getOrNull()
                                val cropObj = parsed?.optJSONObject("cropSuggestion")
                                var appliedCrop = false
                                if (autoCrop && cropObj != null && targetClip != null) {
                                    val cL = cropObj.optDouble("cropL", 0.0).toFloat().coerceIn(0f, 45f)
                                    val cT = cropObj.optDouble("cropT", 0.0).toFloat().coerceIn(0f, 45f)
                                    val cR = cropObj.optDouble("cropR", 0.0).toFloat().coerceIn(0f, 45f)
                                    val cB = cropObj.optDouble("cropB", 0.0).toFloat().coerceIn(0f, 45f)
                                    val cAsp = cropObj.optString("aspect", "custom").ifBlank { "custom" }
                                    StudioRuntime.updateClipInProject(projectId, targetClip.id) {
                                        it.copy(cropL = cL, cropT = cT, cropR = cR, cropB = cB, cropAspect = cAsp)
                                    }
                                    appliedCrop = true
                                }
                                val resp = JSONObject()
                                    .put("ok", true)
                                    .put("widthPx", origW)
                                    .put("heightPx", origH)
                                    .put("clipId", targetClip?.id.orEmpty())
                                    .put("mediaId", targetMedia?.id.orEmpty())
                                    .put("appliedCrop", appliedCrop)
                                if (parsed != null) {
                                    resp.put("analysis", parsed)
                                } else {
                                    resp.put("summary", rawText.take(1500))
                                }
                                AiToolExecutionResult(
                                    resp,
                                    ChatToolChip(
                                        call.name,
                                        if (appliedCrop) "Analyzed & cropped image" else "Analyzed image (${origW}×${origH})",
                                        "done",
                                    ),
                                    modifiedLabel = if (appliedCrop) "Auto-Crop" else null,
                                )
                            }
                        }
                    }
                }

                "set_cutout" -> {
                    val id = resolveClipId(projectId, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    val mode = a.optString("cutoutMode", "none").lowercase(Locale.US)
                    val colorHex = a.optString("cutoutColorHex", "#00ff00").ifBlank { "#00ff00" }
                    StudioRuntime.updateClipInProject(projectId, id) { c ->
                        c.copy(
                            cutoutMode = mode,
                            cutoutColorHex = colorHex,
                            cutoutThreshold = if (a.has("threshold")) a.optDouble("threshold").toFloat().coerceIn(0.02f, 0.95f) else c.cutoutThreshold,
                            cutoutSoftness = if (a.has("softness")) a.optDouble("softness").toFloat().coerceIn(0.01f, 0.6f) else c.cutoutSoftness,
                            cutoutInvert = if (a.has("invert")) a.optBoolean("invert") else c.cutoutInvert,
                        )
                    }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("clipId", id).put("cutoutMode", mode),
                        ChatToolChip(call.name, "Cutout → $mode", "done"),
                        modifiedLabel = "Cutout",
                    )
                }

                "set_canvas_and_blend" -> {
                    val canvasMode = a.optString("canvasMode").trim().takeIf { it in listOf("none", "checker", "blur", "color") }
                    val canvasColor = a.optString("canvasColorHex").trim().takeIf { it.startsWith("#") }
                    val canvasBlur = if (a.has("canvasBlur")) a.optDouble("canvasBlur").toFloat().coerceIn(0f, 1f) else null
                    if (canvasMode != null || canvasColor != null || canvasBlur != null) {
                        StudioRuntime.updateProjectById(projectId) { cur ->
                            cur.copy(
                                canvasMode = canvasMode ?: cur.canvasMode,
                                canvasColorHex = canvasColor ?: cur.canvasColorHex,
                                canvasBlur = canvasBlur ?: cur.canvasBlur,
                            )
                        }
                    }
                    val targetClipId = a.optString("clipId").trim().takeIf { it.isNotBlank() } ?: resolveClipId(projectId, null)
                    val fitMode = a.optString("fitMode").trim().takeIf { it in listOf("fit", "fill") }
                    val blendMode = a.optString("blendMode").trim().takeIf { it in listOf("normal", "multiply", "screen", "add", "lighten", "darken") }
                    if (targetClipId != null && (fitMode != null || blendMode != null)) {
                        StudioRuntime.updateClipInProject(projectId, targetClipId) { c ->
                            c.copy(
                                fitMode = fitMode ?: c.fitMode,
                                blendMode = blendMode ?: c.blendMode,
                            )
                        }
                    }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("canvasMode", canvasMode ?: p.canvasMode).put("blendMode", blendMode ?: ""),
                        ChatToolChip(call.name, "Updated canvas / blend", "done"),
                        modifiedLabel = "Canvas & Blend",
                    )
                }

                "set_audio_polish" -> {
                    val id = resolveClipId(projectId, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    StudioRuntime.updateClipInProject(projectId, id) { c ->
                        c.copy(
                            normLoudness = if (a.has("normLoudness")) a.optBoolean("normLoudness") else c.normLoudness,
                            denoiseAmount = if (a.has("denoiseAmount")) a.optDouble("denoiseAmount").toFloat().coerceIn(0f, 1f) else c.denoiseAmount,
                            enhanceVoiceAmount = if (a.has("enhanceVoiceAmount")) a.optDouble("enhanceVoiceAmount").toFloat().coerceIn(0f, 1f) else c.enhanceVoiceAmount,
                            audioFxPreset = a.optString("audioFxPreset").takeIf { it.isNotBlank() } ?: c.audioFxPreset,
                        )
                    }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("clipId", id),
                        ChatToolChip(call.name, "Polished clip audio", "done"),
                        modifiedLabel = "Audio Polish",
                    )
                }

                "generate_tts_voiceover" -> {
                    val text = a.optString("text").trim()
                    if (text.isBlank()) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "Voiceover text cannot be empty."),
                            ChatToolChip(call.name, "Empty text", "err"),
                        )
                    } else {
                        val title = a.optString("title", "AI Voiceover").trim().ifBlank { "AI Voiceover" }
                        val profileId = a.optString("voiceProfileId").trim().takeIf { it.isNotBlank() }
                        val modelId = a.optString("ttsModelId").trim().takeIf { it.isNotBlank() }
                        val addTl = a.optBoolean("addToTimeline", true)
                        val startMs = if (a.has("startTimeMs")) a.optLong("startTimeMs").coerceAtLeast(0L) else null
                        val wait = a.optBoolean("waitForCompletion", true)
                        val job = AiBackgroundJobManager.launchTtsVoiceoverJob(
                            context = context,
                            projectId = projectId,
                            scriptText = text,
                            title = title,
                            voiceProfileId = profileId,
                            ttsModelId = modelId,
                            addToTimeline = addTl,
                            startTimeMs = startMs,
                            waitForCompletion = wait,
                        )
                        val ok = job.status != "err"
                        AiToolExecutionResult(
                            responseJson = JSONObject()
                                .put("ok", ok)
                                .put("jobId", job.id)
                                .put("status", job.status)
                                .put("detail", job.detail)
                                .put("mediaId", job.mediaId)
                                .put("clipId", job.clipId)
                                .put("fileUri", job.fileUri)
                                .put("error", job.error),
                            chip = ChatToolChip(
                                call.name,
                                when (job.status) {
                                    "done" -> "Voiceover → ${title.take(18)}"
                                    "err" -> "Voiceover failed"
                                    else -> "Synthesizing voiceover…"
                                },
                                job.status.takeIf { it in listOf("done", "err", "run") } ?: "run",
                            ),
                            modifiedLabel = if (job.status == "done" && addTl) "A1 Voiceover" else null,
                        )
                    }
                }

                "generate_auto_captions" -> {
                    val srcText = a.optString("sourceText").trim()
                    val lang = a.optString("language", "English").ifBlank { "English" }
                    val direction = a.optString("direction").trim()
                    val targetDur = a.optDouble("targetDurationSec", (p.durationMs / 1000.0).coerceAtLeast(10.0)).toFloat()
                    val importTl = a.optBoolean("importToTimeline", true)
                    if (srcText.isBlank()) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "sourceText cannot be empty."),
                            ChatToolChip(call.name, "No caption source", "err"),
                        )
                    } else {
                        val eff = StudioRuntime.effectiveAiConfigForProject(p)
                        val (lines, statusMsg) = GeminiByokClient.generateAutoCaptions(
                            apiKey = eff.apiKey,
                            selectedModelId = eff.model,
                            sourceText = srcText,
                            language = lang,
                            direction = direction,
                            totalDurationSec = targetDur,
                        )
                        val formattedSheet = lines.joinToString("\n") { line ->
                            val tc = CaptionTimecodeParser.msToMmSsFf((line.startSec * 1000f).toLong(), fps = 30)
                            "$tc == ${line.text}"
                        }
                        val savedScriptId = StudioRuntime.addOrUpdateScriptInProject(
                            projectId = projectId,
                            title = "${p.title.take(28)} Captions ($lang)",
                            kind = "captions",
                            body = formattedSheet,
                        )
                        val importedCount = if (importTl && formattedSheet.isNotBlank()) {
                            StudioRuntime.importCaptionsFromScriptBodyInProject(projectId, formattedSheet)
                        } else {
                            0
                        }
                        AiToolExecutionResult(
                            responseJson = JSONObject()
                                .put("ok", lines.isNotEmpty())
                                .put("scriptId", savedScriptId)
                                .put("lineCount", lines.size)
                                .put("importedCount", importedCount)
                                .put("status", statusMsg)
                                .put("preview", formattedSheet.take(1500)),
                            chip = ChatToolChip(call.name, "Generated ${lines.size} captions", "done"),
                            modifiedLabel = if (importedCount > 0) "T1 Captions" else "Captions Script",
                        )
                    }
                }

                "generate_ai_image" -> {
                    val prompt = a.optString("prompt").trim()
                    if (prompt.isBlank()) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "Image prompt cannot be empty."),
                            ChatToolChip(call.name, "Empty image prompt", "err"),
                        )
                    } else {
                        val eff = StudioRuntime.effectiveAiConfigForProject(p)
                        val title = a.optString("title", "AI Visual").trim().ifBlank { "AI Visual" }
                        val aspect = a.optString("aspectRatio", p.aspectRatio).ifBlank { p.aspectRatio }
                        val addTl = a.optBoolean("addToTimeline", true)
                        val trackType = if (a.optString("trackType").equals("OVERLAY", true)) TrackType.OVERLAY else TrackType.VIDEO
                        val durMs = a.optLong("durationMs", 4000L).coerceIn(1000L, 12L * 3600L * 1000L)
                        val wait = a.optBoolean("waitForCompletion", true)
                        val job = AiBackgroundJobManager.launchAiImageJob(
                            context = context,
                            projectId = projectId,
                            apiKey = eff.apiKey,
                            selectedImageModelId = eff.imageModel,
                            prompt = prompt,
                            aspectRatio = aspect,
                            title = title,
                            addToTimeline = addTl,
                            trackType = trackType,
                            durationMs = durMs,
                            waitForCompletion = wait,
                        )
                        val ok = job.status != "err"
                        AiToolExecutionResult(
                            responseJson = JSONObject()
                                .put("ok", ok)
                                .put("jobId", job.id)
                                .put("status", job.status)
                                .put("detail", job.detail)
                                .put("mediaId", job.mediaId)
                                .put("clipId", job.clipId)
                                .put("fileUri", job.fileUri)
                                .put("error", job.error),
                            chip = ChatToolChip(
                                call.name,
                                when (job.status) {
                                    "done" -> "Generated \"${title.take(16)}\""
                                    "err" -> "Image gen failed"
                                    else -> "Generating image…"
                                },
                                job.status.takeIf { it in listOf("done", "err", "run") } ?: "run",
                            ),
                            modifiedLabel = if (job.status == "done" && addTl) "AI Visual" else null,
                        )
                    }
                }

                "social_download_media" -> {
                    val url = a.optString("url").trim()
                    val action = a.optString("action", "download").lowercase(Locale.US)
                    if (url.isBlank()) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "URL cannot be empty."),
                            ChatToolChip(call.name, "Empty URL", "err"),
                        )
                    } else if (action == "inspect") {
                        val infoRes = SocialDownloaderEngine.fetchMediaInfo(context, url)
                        val info = infoRes.getOrNull()
                        if (info == null) {
                            AiToolExecutionResult(
                                JSONObject().put("ok", false).put("error", infoRes.exceptionOrNull()?.message ?: "Inspect failed"),
                                ChatToolChip(call.name, "Social inspect failed", "err"),
                            )
                        } else {
                            AiToolExecutionResult(
                                responseJson = JSONObject()
                                    .put("ok", true)
                                    .put("title", info.title)
                                    .put("uploader", info.uploader)
                                    .put("platform", info.platformName)
                                    .put("durationSec", info.durationSec)
                                    .put("hasSubtitles", info.hasSubtitles)
                                    .put("subtitleLangs", JSONArray(info.subtitleLanguages.take(10)))
                                    .put("thumbnailUrl", info.thumbnailUrl.orEmpty()),
                                chip = ChatToolChip(call.name, "Inspected ${info.platformName} video", "done"),
                            )
                        }
                    } else {
                        val mode = if (a.optString("mode").equals("audio", true)) DownloadMediaMode.AUDIO else DownloadMediaMode.VIDEO
                        val qStr = a.optString("quality", "1080").lowercase(Locale.US)
                        val quality = when {
                            qStr.contains("best") -> VideoQualityOption.BEST
                            qStr.contains("720") -> VideoQualityOption.Q720
                            qStr.contains("480") -> VideoQualityOption.Q480
                            qStr.contains("360") -> VideoQualityOption.Q360
                            else -> VideoQualityOption.Q1080
                        }
                        val aFmt = when (a.optString("audioFormat", "m4a").lowercase(Locale.US)) {
                            "mp3" -> AudioFormatOption.MP3
                            "opus" -> AudioFormatOption.OPUS
                            else -> AudioFormatOption.M4A
                        }
                        val subs = a.optBoolean("downloadSubtitles", false)
                        val autoImport = a.optBoolean("autoImportToTimeline", true)
                        val targetLane = a.optString("targetLane").trim().takeIf { it.isNotBlank() }
                        val wait = a.optBoolean("waitForCompletion", true)

                        val job = AiBackgroundJobManager.launchSocialDownloadJob(
                            context = context,
                            projectId = projectId,
                            url = url,
                            mode = mode,
                            quality = quality,
                            audioFormat = aFmt,
                            downloadSubtitles = subs,
                            autoImportToTimeline = autoImport,
                            targetLane = targetLane,
                            waitForCompletion = wait,
                        )
                        val ok = job.status != "err"
                        AiToolExecutionResult(
                            responseJson = JSONObject()
                                .put("ok", ok)
                                .put("jobId", job.id)
                                .put("status", job.status)
                                .put("detail", job.detail)
                                .put("mediaId", job.mediaId)
                                .put("clipId", job.clipId)
                                .put("fileUri", job.fileUri)
                                .put("error", job.error),
                            chip = ChatToolChip(
                                call.name,
                                when (job.status) {
                                    "done" -> if (mode == DownloadMediaMode.AUDIO) "Downloaded audio" else "Downloaded .mp4"
                                    "err" -> "Social download failed"
                                    else -> "Downloading media…"
                                },
                                job.status.takeIf { it in listOf("done", "err", "run") } ?: "run",
                            ),
                            modifiedLabel = if (job.status == "done" && autoImport) "Downloaded Media" else null,
                        )
                    }
                }

                "wait_for_jobs" -> {
                    val rawIds = a.optString("jobIds").split(',').map { it.trim() }.filter { it.isNotBlank() }
                    val timeoutSec = a.optInt("timeoutSec", 60).coerceIn(2, 180)
                    val finished = AiBackgroundJobManager.awaitJobs(projectId, rawIds, timeoutSec)
                    val anyFailed = finished.any { it.status == "err" }
                    val allDone = finished.all { it.status == "done" }
                    AiToolExecutionResult(
                        responseJson = JSONObject()
                            .put("ok", !anyFailed || finished.any { it.status == "done" })
                            .put("allDone", allDone)
                            .put("jobs", AiBackgroundJobManager.jobsToJsonArray(finished)),
                        chip = ChatToolChip(
                            call.name,
                            if (allDone) "Completed ${finished.size} job(s)" else "Checked ${finished.size} job(s)",
                            if (anyFailed && finished.none { it.status == "done" }) "err" else "done",
                        ),
                    )
                }

                "open_social_downloader" -> {
                    val url = a.optString("url").trim()
                    val mode = if (a.optString("mode").equals("audio", true)) "audio" else "video"
                    val reason = a.optString("reason").trim()
                    StudioRuntime.requestOpenSocialDownloader(projectId, url = url, mode = mode)
                    AiToolExecutionResult(
                        JSONObject()
                            .put("ok", true)
                            .put("opened", true)
                            .put("url", url)
                            .put("mode", mode)
                            .put("reason", reason),
                        ChatToolChip(
                            call.name,
                            if (url.isNotBlank()) "Opened Social Downloader" else "Opened Downloader Modal",
                            "done",
                        ),
                    )
                }

                "run_evals" -> {
                    val scope = a.optString("scope", "all").lowercase(Locale.US).trim()
                    val strict = a.optBoolean("strict", false)
                    val evalJson = runProjectEvals(p, scope = scope, strict = strict)
                    val score = evalJson.optInt("overallScore", 100)
                    val issueCount = evalJson.optJSONArray("issues")?.length() ?: 0
                    AiToolExecutionResult(
                        evalJson,
                        ChatToolChip(call.name, "Evals $score/100 ($issueCount issue${if (issueCount == 1) "" else "s"})", "done"),
                    )
                }

                "open_export" -> {
                    StudioRuntime.requestExportForProject(projectId)
                    val note = a.optString("note", "Ready to export")
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("opened", true).put("note", note),
                        ChatToolChip(call.name, "Opened MP4 Export", "done"),
                    )
                }

                "ask_user_input" -> {
                    fun parseOpts(arr: JSONArray?, prefix: String): List<ChatPollOption> = buildList {
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val o = arr.optJSONObject(i) ?: continue
                                val lbl = o.optString("label").trim()
                                if (lbl.isNotBlank()) {
                                    add(
                                        ChatPollOption(
                                            id = "${prefix}_opt_$i",
                                            label = lbl,
                                            detail = o.optString("detail").trim(),
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    val ts = System.currentTimeMillis()
                    val qArr = a.optJSONArray("questions")
                    val parsedQuestions = buildList {
                        if (qArr != null && qArr.length() > 0) {
                            val maxQ = qArr.length().coerceAtMost(10)
                            for (qIdx in 0 until maxQ) {
                                val qObj = qArr.optJSONObject(qIdx) ?: continue
                                val qText = qObj.optString("question").trim()
                                if (qText.isBlank()) continue
                                val qOpts = parseOpts(qObj.optJSONArray("options"), "q${ts}_$qIdx")
                                add(
                                    com.example.data.ChatPollQuestion(
                                        id = "q_${ts}_$qIdx",
                                        question = qText,
                                        options = qOpts,
                                        multiSelect = qObj.optBoolean("multiSelect", false),
                                        allowCustom = qObj.optBoolean("allowCustom", true),
                                    ),
                                )
                            }
                        }
                    }

                    val finalQuestions = if (parsedQuestions.isNotEmpty()) {
                        parsedQuestions
                    } else {
                        val singleQ = a.optString("question", "How would you like to proceed?").trim()
                        val singleOpts = parseOpts(a.optJSONArray("options"), "s_$ts")
                        listOf(
                            com.example.data.ChatPollQuestion(
                                id = "q_${ts}_0",
                                question = singleQ,
                                options = singleOpts,
                                multiSelect = a.optBoolean("multiSelect", false),
                                allowCustom = a.optBoolean("allowCustom", true),
                            ),
                        )
                    }

                    val first = finalQuestions.first()
                    val poll = ChatPollState(
                        question = first.question,
                        options = first.options,
                        multiSelect = first.multiSelect,
                        allowCustom = first.allowCustom,
                        questions = finalQuestions,
                    )
                    AiToolExecutionResult(
                        responseJson = JSONObject()
                            .put("ok", true)
                            .put("awaitingUserChoice", true)
                            .put("questionCount", finalQuestions.size),
                        chip = ChatToolChip(
                            call.name,
                            if (finalQuestions.size > 1) "Plan poll (${finalQuestions.size} questions)" else "Asked user choice (${first.options.size} options)",
                            "done",
                        ),
                        poll = poll,
                        pauseLoop = true,
                    )
                }

                else -> AiToolExecutionResult(
                    JSONObject().put("ok", false).put("error", "Unknown tool: ${call.name}"),
                    ChatToolChip(call.name, "Unsupported tool", "err"),
                )
            }
        }.getOrElse { err ->
            AiToolExecutionResult(
                JSONObject().put("ok", false).put("error", err.message ?: "Tool error"),
                ChatToolChip(call.name, "${call.name} failed", "err"),
            )
        }
    }

    private data class ScriptSectionSpan(
        val level: Int,
        val heading: String,
        val startOffset: Int,
        val endOffset: Int,
    )

    private fun parseMarkdownSections(body: String): List<ScriptSectionSpan> {
        if (body.isBlank()) return emptyList()
        val headings = mutableListOf<Triple<Int, String, Int>>()
        var offset = 0
        body.lines().forEach { line ->
            val m = Regex("^(#{1,4})\\s+(.+)$").find(line.trim())
            if (m != null) {
                headings.add(Triple(m.groupValues[1].length, m.groupValues[2].trim(), offset))
            }
            offset += line.length + 1
        }
        return headings.mapIndexed { idx, (lvl, title, start) ->
            val end = if (idx + 1 < headings.size) headings[idx + 1].third else body.length
            ScriptSectionSpan(level = lvl, heading = title, startOffset = start, endOffset = end)
        }
    }

    private fun runProjectEvals(
        p: com.example.data.VideoProject,
        scope: String,
        strict: Boolean,
    ): JSONObject {
        val issues = JSONArray()
        fun addIssue(
            category: String,
            severity: String,
            message: String,
            suggestion: String,
            clipId: String? = null,
            scriptId: String? = null,
        ) {
            issues.put(
                JSONObject()
                    .put("category", category)
                    .put("severity", severity)
                    .put("message", message)
                    .put("suggestion", suggestion)
                    .apply {
                        if (!clipId.isNullOrBlank()) put("clipId", clipId)
                        if (!scriptId.isNullOrBlank()) put("scriptId", scriptId)
                    },
            )
        }

        val checkAll = scope == "all" || scope.isBlank()
        var tlScore = 100
        var audioScore = 100
        var capScore = 100
        var mediaScore = 100

        // 1. Timeline continuity, gaps, overlaps, & polish
        if (checkAll || scope == "timeline") {
            if (p.clips.isEmpty()) {
                tlScore -= 40
                addIssue("timeline", "warning", "Timeline has 0 clips.", "Add video, image, audio, or caption clips to the timeline.")
            } else {
                val byLane = p.clips.groupBy { it.trackId }
                byLane.forEach { (lane, laneClips) ->
                    val sorted = laneClips.sortedBy { it.startTimeMs }
                    for (i in 0 until sorted.size - 1) {
                        val cur = sorted[i]
                        val next = sorted[i + 1]
                        val curEnd = cur.startTimeMs + cur.durationMs
                        if (curEnd > next.startTimeMs + 50L) {
                            tlScore -= 10
                            addIssue(
                                "timeline",
                                "warning",
                                "Lane $lane overlap: '${cur.name}' overlaps '${next.name}' by ${curEnd - next.startTimeMs}ms.",
                                "Use move_or_trim_clip or resolve overlap on $lane.",
                                clipId = next.id,
                            )
                        } else if (lane == "V1" && next.startTimeMs - curEnd > 250L) {
                            tlScore -= 8
                            addIssue(
                                "timeline",
                                "warning",
                                "Black gap on V1 between ${curEnd}ms and ${next.startTimeMs}ms (${next.startTimeMs - curEnd}ms).",
                                "Close the V1 gap by adjusting startTimeMs or extending '${cur.name}'.",
                                clipId = next.id,
                            )
                        }
                    }
                }
                if (strict) {
                    p.clips.filter { it.trackType == TrackType.VIDEO && it.animation == "none" && it.keyframes.isEmpty() }.take(3).forEach { c ->
                        tlScore -= 3
                        addIssue(
                            "timeline",
                            "info",
                            "Clip '${c.name}' has no motion animation or keyframes.",
                            "Consider subtle Ken Burns keyframes or animation via apply_clip_style/manage_keyframes.",
                            clipId = c.id,
                        )
                    }
                }
            }
        }

        // 2. Audio mix & loudness
        if (checkAll || scope == "audio") {
            val mutedLanes = p.laneMeta.filterValues { it.muted }.keys
            val audioClips = p.clips.filter { it.trackType == TrackType.AUDIO && it.trackId !in mutedLanes && it.volume > 0f }
            val visualSoundClips = p.clips.filter {
                (it.trackType == TrackType.VIDEO || it.trackType == TrackType.OVERLAY) &&
                    it.mediaKind == "video" &&
                    it.trackId !in mutedLanes &&
                    it.volume > 0f
            }
            if (audioClips.isEmpty() && visualSoundClips.isEmpty() && p.clips.isNotEmpty()) {
                audioScore -= 15
                addIssue("audio", "info", "Project has no active audio/voiceover track.", "Generate TTS voiceover or import music/audio onto A1.")
            }
            (audioClips + visualSoundClips).forEach { c ->
                if (c.volume > 1.35f && !c.normLoudness) {
                    audioScore -= 10
                    addIssue("audio", "warning", "Clip '${c.name}' volume (${(c.volume * 100).toInt()}%) risks clipping without loudness normalization.", "Enable normLoudness=true via set_audio_polish.", clipId = c.id)
                }
                if (strict && c.trackType == TrackType.AUDIO && !c.normLoudness) {
                    audioScore -= 5
                    addIssue("audio", "info", "Audio clip '${c.name}' is not loudness-normalized.", "Apply set_audio_polish(normLoudness=true).", clipId = c.id)
                }
            }
        }

        // 3. Captions & Scripts sync
        if (checkAll || scope == "captions" || scope == "scripts") {
            val t1Clips = p.clips.filter { it.trackType == TrackType.TEXT }
            val capScripts = p.scripts.filter { it.kind == "captions" || CaptionTimecodeParser.parseCues(it.body).isNotEmpty() }
            if (capScripts.isNotEmpty() && t1Clips.isEmpty()) {
                capScore -= 25
                val first = capScripts.first()
                addIssue(
                    "captions",
                    "warning",
                    "Caption cues exist in script '${first.title}' but T1 timeline lane has 0 text clips.",
                    "Call import_script_captions(scriptId='${first.id}') to sync captions onto T1.",
                    scriptId = first.id,
                )
            }
            val longT1 = t1Clips.filter { (it.textContent?.length ?: 0) > 85 }
            if (longT1.isNotEmpty()) {
                capScore -= 10
                addIssue(
                    "captions",
                    "warning",
                    "${longT1.size} caption clip(s) exceed 85 characters and may wrap awkwardly on mobile.",
                    "Split long caption cues into concise 40-60 char lines.",
                    clipId = longT1.first().id,
                )
            }
            if (strict && p.scripts.any { it.body.length > 4000 && !it.body.contains("#") }) {
                addIssue(
                    "scripts",
                    "info",
                    "Long script lacks Markdown section headings (# / ##).",
                    "Use organize_script or write_script to structure sections clearly.",
                    scriptId = p.scripts.first { it.body.length > 4000 && !it.body.contains("#") }.id,
                )
            }
        }

        // 4. Media & Framing integrity
        if (checkAll || scope == "media") {
            fun checkLocalUri(uriStr: String?): Boolean {
                if (uriStr.isNullOrBlank() || !uriStr.startsWith("file:", ignoreCase = true)) return true
                val path = runCatching { Uri.parse(uriStr).path }.getOrNull() ?: return false
                return File(path).exists()
            }
            p.clips.forEach { c ->
                if (!checkLocalUri(c.mediaUri)) {
                    mediaScore -= 25
                    addIssue("media", "error", "Clip '${c.name}' points to missing local file: ${c.mediaUri}", "Re-download or replace media for clip '${c.id}'.", clipId = c.id)
                }
                if (c.cropL + c.cropR >= 90f || c.cropT + c.cropB >= 90f) {
                    mediaScore -= 15
                    addIssue("media", "error", "Clip '${c.name}' has extreme crop (${c.cropL.toInt()},${c.cropT.toInt()},${c.cropR.toInt()},${c.cropB.toInt()})%.", "Reduce crop margins via apply_clip_style.", clipId = c.id)
                }
            }
            p.mediaLibrary.forEach { m ->
                if (!checkLocalUri(m.uri)) {
                    mediaScore -= 10
                    addIssue("media", "warning", "Media library asset '${m.name}' file is missing on disk.", "Remove or re-fetch '${m.name}'.")
                }
            }
        }

        val overall = ((tlScore.coerceIn(0, 100) + audioScore.coerceIn(0, 100) + capScore.coerceIn(0, 100) + mediaScore.coerceIn(0, 100)) / 4)
        return JSONObject()
            .put("ok", true)
            .put("scope", scope.ifBlank { "all" })
            .put("overallScore", overall)
            .put(
                "scores",
                JSONObject()
                    .put("timeline", tlScore.coerceIn(0, 100))
                    .put("audio", audioScore.coerceIn(0, 100))
                    .put("captions", capScore.coerceIn(0, 100))
                    .put("media", mediaScore.coerceIn(0, 100)),
            )
            .put("clipCount", p.clips.size)
            .put("mediaCount", p.mediaLibrary.size)
            .put("scriptCount", p.scripts.size)
            .put("durationMs", maxOf(p.durationMs, p.clips.maxOfOrNull { it.startTimeMs + it.durationMs } ?: 0L))
            .put("issues", issues)
    }

    private fun resolveClipId(projectId: String, requestedId: String?): String? {
        val clean = requestedId?.trim().orEmpty()
        val p = StudioRuntime.getProject(projectId) ?: return null
        if (clean.isNotBlank() && p.clips.any { it.id == clean }) return clean
        val sel = if (StudioRuntime.activeEditorProjectId.value == projectId) StudioRuntime.selectedClipIdHint.value else null
        if (!sel.isNullOrBlank() && p.clips.any { it.id == sel }) return sel
        return p.clips.firstOrNull { it.trackType == TrackType.VIDEO }?.id ?: p.clips.firstOrNull()?.id
    }
}
