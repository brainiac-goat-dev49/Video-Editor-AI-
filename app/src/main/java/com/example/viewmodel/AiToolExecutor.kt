package com.example.viewmodel

import com.example.data.ChatPollOption
import com.example.data.ChatPollState
import com.example.data.ChatToolChip
import com.example.data.GeminiToolCall
import com.example.data.TrackType
import com.example.data.WebAndMediaTools
import org.json.JSONArray
import org.json.JSONObject

data class AiToolExecutionResult(
    val responseJson: JSONObject,
    val chip: ChatToolChip,
    val poll: ChatPollState? = null,
    val pauseLoop: Boolean = false,
)

/**
 * Dispatches Gemini autonomous function calls to live EditorViewModel actions.
 * Covers all 20 declared editor tools cleanly outside EditorViewModel.kt.
 */
object AiToolExecutor {

    suspend fun execute(
        vm: EditorViewModel,
        call: GeminiToolCall,
    ): AiToolExecutionResult {
        val a = call.args
        return runCatching {
            when (call.name) {
                "get_timeline_state" -> {
                    val p = vm.currentProject.value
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
                    p.scripts.take(10).forEach { s ->
                        scriptsArr.put(
                            JSONObject()
                                .put("id", s.id)
                                .put("title", s.title)
                                .put("kind", s.kind)
                                .put("chars", s.body.length),
                        )
                    }
                    val resp = JSONObject()
                        .put("ok", true)
                        .put("title", p.title)
                        .put("aspectRatio", p.aspectRatio)
                        .put("playheadMs", vm.playheadPositionMs.value)
                        .put("durationMs", p.durationMs)
                        .put("selectedClipId", vm.selectedClipId.value ?: "")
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
                    val anim = a.optString("animation").takeIf { it.isNotBlank() }

                    vm.addClipToCurrentProject(
                        trackType = type,
                        name = name,
                        durationMs = durMs,
                        colorHex = colorHex,
                        textContent = textBody,
                        targetTrackId = targetLane,
                        fx = fx,
                    )
                    val newId = vm.selectedClipId.value
                    if (newId != null && (startOverride != null || anim != null)) {
                        vm.updateClipById(newId) { c ->
                            c.copy(
                                startTimeMs = startOverride ?: c.startTimeMs,
                                animation = anim ?: c.animation,
                            )
                        }
                    }
                    AiToolExecutionResult(
                        responseJson = JSONObject().put("ok", true).put("clipId", newId ?: "").put("lane", targetLane),
                        chip = ChatToolChip(call.name, "Added \"$name\" to $targetLane", "done"),
                    )
                }

                "split_clip" -> {
                    if (a.has("atTimeMs")) {
                        vm.seekTo(a.optLong("atTimeMs").coerceAtLeast(0L))
                    }
                    vm.splitAtPlayhead()
                    AiToolExecutionResult(
                        responseJson = JSONObject().put("ok", true).put("playheadMs", vm.playheadPositionMs.value),
                        chip = ChatToolChip(call.name, "Split clip at ${vm.playheadPositionMs.value / 1000f}s", "done"),
                    )
                }

                "duplicate_clip" -> {
                    val id = a.optString("clipId").takeIf { it.isNotBlank() } ?: vm.selectedClipId.value
                    if (id.isNullOrBlank()) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No clip selected"),
                            ChatToolChip(call.name, "No clip to duplicate", "err"),
                        )
                    } else {
                        vm.duplicateClipById(id)
                        AiToolExecutionResult(
                            JSONObject().put("ok", true).put("newClipId", vm.selectedClipId.value ?: ""),
                            ChatToolChip(call.name, "Duplicated clip", "done"),
                        )
                    }
                }

                "delete_clip" -> {
                    val id = a.optString("clipId").takeIf { it.isNotBlank() } ?: vm.selectedClipId.value
                    if (id.isNullOrBlank()) {
                        AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No clip selected"),
                            ChatToolChip(call.name, "No clip to delete", "err"),
                        )
                    } else {
                        vm.deleteClipById(id)
                        AiToolExecutionResult(
                            JSONObject().put("ok", true).put("deletedId", id),
                            ChatToolChip(call.name, "Deleted clip", "done"),
                        )
                    }
                }

                "trim_or_move_clip" -> {
                    val id = resolveClipId(vm, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    val cur = vm.currentProject.value.clips.firstOrNull { it.id == id }
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "Clip missing"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    val start = if (a.has("startTimeMs")) a.optLong("startTimeMs") else cur.startTimeMs
                    val dur = if (a.has("durationMs")) a.optLong("durationMs") else cur.durationMs
                    vm.updateClipTiming(id, start, dur, pushUndo = true)
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("clipId", id).put("startTimeMs", start).put("durationMs", dur),
                        ChatToolChip(call.name, "Moved/trimmed ${cur.name}", "done"),
                    )
                }

                "transform_clip" -> {
                    val id = resolveClipId(vm, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    if (a.optBoolean("rotate90", false)) {
                        vm.selectClip(id)
                        vm.rotateSelectedClip90()
                    }
                    vm.updateClipById(id, pushUndo = true) { c ->
                        c.copy(
                            x = if (a.has("x")) a.optDouble("x", c.x.toDouble()).toFloat().coerceIn(0f, 100f) else c.x,
                            y = if (a.has("y")) a.optDouble("y", c.y.toDouble()).toFloat().coerceIn(0f, 100f) else c.y,
                            scale = if (a.has("scale")) a.optDouble("scale", c.scale.toDouble()).toFloat().coerceIn(25f, 300f) else c.scale,
                            rotation = if (a.has("rotation")) a.optDouble("rotation", c.rotation.toDouble()).toFloat() else c.rotation,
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
                    val id = resolveClipId(vm, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    vm.updateClipById(id, pushUndo = true) { c ->
                        c.copy(
                            cropL = if (a.has("cropL")) a.optDouble("cropL").toFloat().coerceIn(0f, 45f) else c.cropL,
                            cropT = if (a.has("cropT")) a.optDouble("cropT").toFloat().coerceIn(0f, 45f) else c.cropT,
                            cropR = if (a.has("cropR")) a.optDouble("cropR").toFloat().coerceIn(0f, 45f) else c.cropR,
                            cropB = if (a.has("cropB")) a.optDouble("cropB").toFloat().coerceIn(0f, 45f) else c.cropB,
                        )
                    }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("clipId", id),
                        ChatToolChip(call.name, "Updated crop margins", "done"),
                    )
                }

                "set_mask" -> {
                    val id = resolveClipId(vm, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    val shape = a.optString("maskShape", "none")
                    vm.updateClipById(id, pushUndo = true) { it.copy(maskShape = shape) }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("maskShape", shape),
                        ChatToolChip(call.name, "Mask → $shape", "done"),
                    )
                }

                "set_animation" -> {
                    val id = resolveClipId(vm, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    val anim = a.optString("animation", "none")
                    val mode = a.optString("animMode").takeIf { it in listOf("in", "out", "combo") }
                    val dur = if (a.has("animDuration")) a.optDouble("animDuration").toFloat().coerceIn(0.2f, 3f) else null
                    vm.updateClipById(id, pushUndo = true) { c ->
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
                    val id = resolveClipId(vm, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    if (a.optBoolean("extractAudio", false)) {
                        vm.selectClip(id)
                        vm.extractAudioFromSelectedClip()
                        return AiToolExecutionResult(
                            JSONObject().put("ok", true).put("extracted", true),
                            ChatToolChip(call.name, "Extracted audio to A1", "done"),
                        )
                    }
                    vm.updateClipById(id, pushUndo = true) { c ->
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
                    val id = resolveClipId(vm, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    if (a.optBoolean("insertFreezeFrame", false)) {
                        vm.selectClip(id)
                        vm.insertFreezeFrameAtPlayhead()
                        return AiToolExecutionResult(
                            JSONObject().put("ok", true).put("freezeInserted", true),
                            ChatToolChip(call.name, "Inserted 2s freeze frame", "done"),
                        )
                    }
                    val cur = vm.currentProject.value.clips.firstOrNull { it.id == id }
                    if (a.has("speed") && cur != null) {
                        val spd = a.optDouble("speed", 1.0).toFloat().coerceIn(0.1f, 100f)
                        vm.selectClip(id)
                        val srcDur = (cur.durationMs * cur.speed).toLong().coerceAtLeast(200L)
                        vm.changeSelectedClipSpeedWithRipple(spd, srcDur)
                    }
                    if (a.has("reversed") || a.has("frozen")) {
                        vm.updateClipById(id, pushUndo = true) { c ->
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
                        vm.applyFxOrFilterToAll(fx, range, speed)
                        return AiToolExecutionResult(
                            JSONObject().put("ok", true).put("fx", fx).put("appliedToAll", true),
                            ChatToolChip(call.name, "Applied $fx to all clips", "done"),
                        )
                    }
                    val id = resolveClipId(vm, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    vm.updateClipById(id, pushUndo = true) {
                        it.copy(fx = fx, filterName = fx, fxRange = range, fxSpeed = speed)
                    }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("fx", fx).put("clipId", id),
                        ChatToolChip(call.name, "FX/filter → $fx", "done"),
                    )
                }

                "adjust_color" -> {
                    val id = resolveClipId(vm, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    vm.selectClip(id)
                    if (a.optBoolean("resetAll", false)) {
                        vm.resetSelectedAdjustments(includeFx = false)
                        return AiToolExecutionResult(
                            JSONObject().put("ok", true).put("reset", true),
                            ChatToolChip(call.name, "Reset color adjustments", "done"),
                        )
                    }
                    if (a.optBoolean("applySmart", false)) {
                        vm.applySmartAdjustToSelected()
                        return AiToolExecutionResult(
                            JSONObject().put("ok", true).put("smart", true),
                            ChatToolChip(call.name, "Applied smart color grade", "done"),
                        )
                    }
                    vm.updateClipById(id, pushUndo = true) { c ->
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
                    val clipId = a.optString("clipId").takeIf { it.isNotBlank() } ?: vm.selectedClipId.value
                    when (action) {
                        "add_video_track" -> {
                            val newLane = vm.addVideoTrack()
                            AiToolExecutionResult(
                                JSONObject().put("ok", true).put("laneId", newLane),
                                ChatToolChip(call.name, "Added layer $newLane", "done"),
                            )
                        }
                        "move_clip" -> {
                            val ok = if (clipId != null) vm.moveClipToLane(clipId, lane) else false
                            AiToolExecutionResult(
                                JSONObject().put("ok", ok).put("laneId", lane),
                                ChatToolChip(call.name, if (ok) "Moved clip to $lane" else "Move failed", if (ok) "done" else "err"),
                            )
                        }
                        "reorder_up", "reorder_down" -> {
                            if (clipId != null) vm.reorderClip(clipId, moveUp = action == "reorder_up")
                            AiToolExecutionResult(
                                JSONObject().put("ok", clipId != null),
                                ChatToolChip(call.name, "Reordered layer", if (clipId != null) "done" else "err"),
                            )
                        }
                        "rename_lane" -> {
                            val lbl = a.optString("label").trim()
                            if (lbl.isNotBlank()) vm.renameLane(lane, lbl)
                            AiToolExecutionResult(
                                JSONObject().put("ok", lbl.isNotBlank()).put("laneId", lane),
                                ChatToolChip(call.name, "Renamed $lane → $lbl", "done"),
                            )
                        }
                        "toggle_mute" -> {
                            vm.toggleLaneMuted(lane)
                            AiToolExecutionResult(
                                JSONObject().put("ok", true).put("laneId", lane),
                                ChatToolChip(call.name, "Toggled mute on $lane", "done"),
                            )
                        }
                        "toggle_hide" -> {
                            vm.toggleLaneHidden(lane)
                            AiToolExecutionResult(
                                JSONObject().put("ok", true).put("laneId", lane),
                                ChatToolChip(call.name, "Toggled visibility on $lane", "done"),
                            )
                        }
                        "toggle_lock" -> {
                            vm.toggleLaneLocked(lane)
                            AiToolExecutionResult(
                                JSONObject().put("ok", true).put("laneId", lane),
                                ChatToolChip(call.name, "Toggled lock on $lane", "done"),
                            )
                        }
                        "set_aspect_ratio" -> {
                            val ar = a.optString("aspectRatio", "16:9")
                            vm.setAspectRatio(ar)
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
                    val id = resolveClipId(vm, a.optString("clipId"))
                        ?: return AiToolExecutionResult(
                            JSONObject().put("ok", false).put("error", "No matching clip"),
                            ChatToolChip(call.name, "Clip not found", "err"),
                        )
                    when (action) {
                        "clear" -> {
                            vm.selectClip(id)
                            vm.clearKeyframesOnSelected()
                            AiToolExecutionResult(
                                JSONObject().put("ok", true).put("cleared", true),
                                ChatToolChip(call.name, "Cleared keyframes", "done"),
                            )
                        }
                        "remove" -> {
                            val off = a.optLong("timeOffsetMs", 0L)
                            val ok = vm.removeKeyframeNearOffset(id, off)
                            AiToolExecutionResult(
                                JSONObject().put("ok", ok),
                                ChatToolChip(call.name, if (ok) "Removed keyframe" else "No keyframe at ${off}ms", if (ok) "done" else "err"),
                            )
                        }
                        else -> {
                            val off = a.optLong("timeOffsetMs", (vm.playheadPositionMs.value - (vm.currentProject.value.clips.firstOrNull { it.id == id }?.startTimeMs ?: 0L)).coerceAtLeast(0L))
                            vm.addOrUpdateKeyframeOnClip(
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
                                ChatToolChip(call.name, "Keyframe @ ${"%.1f".format(java.util.Locale.US, off / 1000f)}s", "done"),
                            )
                        }
                    }
                }

                "write_script" -> {
                    val title = a.optString("title", "AI Script").take(100)
                    val kind = a.optString("kind", "script")
                    val body = a.optString("body")
                    val id = vm.addOrUpdateScript(title = title, kind = kind, body = body)
                    val imported = if (a.optBoolean("importAsCaptions", false)) {
                        vm.importCaptionsFromScriptBody(body)
                    } else {
                        0
                    }
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("scriptId", id).put("importedCaptions", imported),
                        ChatToolChip(call.name, "Saved script \"$title\"", "done"),
                    )
                }

                "inspect_youtube_or_web" -> {
                    val url = a.optString("url").trim()
                    val isYt = WebAndMediaTools.extractYouTubeId(url) != null
                    val fetched = if (isYt) {
                        WebAndMediaTools.inspectYouTubeUrl(vm.getApplication(), url)
                    } else {
                        WebAndMediaTools.scrapeWebUrl(vm.getApplication(), url)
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
                        val payload = JSONObject()
                            .put("ok", true)
                            .put("kind", kindLabel)
                            .put("title", res.title)
                            .put("author", res.youtubeChannel ?: res.siteName)
                            .put("durationSec", res.durationSec)
                            .put("viewCount", res.viewCountText)
                            .put("chapters", JSONArray(res.chapters.take(20)))
                            .put("tags", JSONArray(res.tags.take(16)))
                            .put("transcript", res.transcript.take(6000))
                            .put("text", res.textContent.take(4500))
                        AiToolExecutionResult(
                            payload,
                            ChatToolChip(call.name, "Analyzed $kindLabel: ${res.title.take(24)}", "done"),
                        )
                    }
                }

                "open_export" -> {
                    vm.requestOpenExport()
                    val note = a.optString("note", "Ready to export")
                    AiToolExecutionResult(
                        JSONObject().put("ok", true).put("opened", true).put("note", note),
                        ChatToolChip(call.name, "Opened MP4 Export", "done"),
                    )
                }

                "ask_user_input" -> {
                    val question = a.optString("question", "How would you like to proceed?")
                    val optsArr = a.optJSONArray("options")
                    val options = buildList {
                        if (optsArr != null) {
                            for (i in 0 until optsArr.length()) {
                                val o = optsArr.optJSONObject(i) ?: continue
                                val lbl = o.optString("label").trim()
                                if (lbl.isNotBlank()) {
                                    add(
                                        ChatPollOption(
                                            id = "opt_${System.currentTimeMillis()}_$i",
                                            label = lbl,
                                            detail = o.optString("detail").trim(),
                                        ),
                                    )
                                }
                            }
                        }
                    }
                    val poll = ChatPollState(
                        question = question,
                        options = options,
                        multiSelect = a.optBoolean("multiSelect", false),
                        allowCustom = a.optBoolean("allowCustom", true),
                    )
                    AiToolExecutionResult(
                        responseJson = JSONObject().put("ok", true).put("awaitingUserChoice", true),
                        chip = ChatToolChip(call.name, "Asked user choice (${options.size} options)", "done"),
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

    private fun resolveClipId(vm: EditorViewModel, requestedId: String?): String? {
        val clean = requestedId?.trim().orEmpty()
        val p = vm.currentProject.value
        if (clean.isNotBlank() && p.clips.any { it.id == clean }) return clean
        val sel = vm.selectedClipId.value
        if (!sel.isNullOrBlank() && p.clips.any { it.id == sel }) return sel
        return p.clips.firstOrNull { it.trackType == TrackType.VIDEO }?.id ?: p.clips.firstOrNull()?.id
    }
}
