package com.example.viewmodel

import android.content.Context
import com.example.data.ChatPollOption
import com.example.data.ChatPollState
import com.example.data.ChatToolChip
import com.example.data.GeminiToolCall
import com.example.data.LaneMeta
import com.example.data.StudioRuntime
import com.example.data.TrackType
import com.example.data.WebAndMediaTools
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

data class AiToolExecutionResult(
    val responseJson: JSONObject,
    val chip: ChatToolChip,
    val poll: ChatPollState? = null,
    val pauseLoop: Boolean = false,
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
                    val durMs = a.optLong("durationMs", 4000L).coerceIn(500L, 60_000L)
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
                        AiToolExecutionResult(
                            JSONObject()
                                .put("ok", true)
                                .put("id", found.id)
                                .put("title", found.title)
                                .put("kind", found.kind)
                                .put("body", found.body.take(12_000)),
                            ChatToolChip(call.name, "Read \"${found.title.take(22)}\"", "done"),
                        )
                    }
                }

                "write_script" -> {
                    val existingId = a.optString("scriptId").trim().takeIf { it.isNotBlank() }
                    val title = a.optString("title", "AI Script").take(100)
                    val rawKind = a.optString("kind", "script").lowercase(Locale.US).trim()
                    val kind = if (rawKind == "notes") "note" else rawKind.ifBlank { "script" }
                    val body = a.optString("body")
                    val id = StudioRuntime.addOrUpdateScriptInProject(
                        projectId = projectId,
                        title = title,
                        kind = kind,
                        body = body,
                        existingId = existingId,
                    )
                    val imported = if (a.optBoolean("importAsCaptions", false)) {
                        StudioRuntime.importCaptionsFromScriptBodyInProject(projectId, body)
                    } else {
                        0
                    }
                    val verb = if (existingId != null) "Updated" else "Saved"
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("scriptId", id).put("kind", kind).put("importedCaptions", imported),
                        ChatToolChip(call.name, "$verb $kind \"${title.take(22)}\"", "done"),
                    )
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
                        val payload = JSONObject()
                            .put("ok", true)
                            .put("kind", kindLabel)
                            .put("title", res.title)
                            .put("url", res.finalUrl)
                            .put("author", res.youtubeChannel ?: res.siteName)
                            .put("durationSec", res.durationSec)
                            .put("viewCount", res.viewCountText)
                            .put("chapters", JSONArray(res.chapters.take(20)))
                            .put("tags", JSONArray(res.tags.take(16)))
                            .put("images", imagesArr)
                            .put("mediaCount", res.media.size)
                            .put("transcript", res.transcript.take(6000))
                            .put("text", res.textContent.take(4500))
                        AiToolExecutionResult(
                            payload,
                            ChatToolChip(call.name, "Scraped $kindLabel (${imagesArr.length()} imgs)", "done"),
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
                                durationMs = a.optLong("durationMs", 4000L).coerceIn(1000L, 60_000L),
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
                        val durMs = a.optLong("durationMs", 4500L).coerceIn(1000L, 60_000L)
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
                                )
                            }
                        }
                    }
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

    private fun resolveClipId(projectId: String, requestedId: String?): String? {
        val clean = requestedId?.trim().orEmpty()
        val p = StudioRuntime.getProject(projectId) ?: return null
        if (clean.isNotBlank() && p.clips.any { it.id == clean }) return clean
        val sel = if (StudioRuntime.activeEditorProjectId.value == projectId) StudioRuntime.selectedClipIdHint.value else null
        if (!sel.isNullOrBlank() && p.clips.any { it.id == sel }) return sel
        return p.clips.firstOrNull { it.trackType == TrackType.VIDEO }?.id ?: p.clips.firstOrNull()?.id
    }
}
