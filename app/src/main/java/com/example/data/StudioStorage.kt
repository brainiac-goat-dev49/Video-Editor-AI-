package com.example.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class PersistedStudioState(
    val projects: List<VideoProject> = emptyList(),
    val folders: List<String> = listOf("General"),
    val filterFolder: String = "",
    val sortMode: ProjectSort = ProjectSort.RECENT,
    val isLightTheme: Boolean = false,
    val globalAiConfig: GlobalAiConfig = GlobalAiConfig(),
)

/**
 * 100% local on-device storage mirroring index.html localStorage ("aiveditor.theme" and "DB").
 */
class StudioStorage(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): PersistedStudioState {
        val isLight = prefs.getString(KEY_THEME, "dark") == "light"
        val raw = prefs.getString(KEY_DB, null) ?: return PersistedStudioState(isLightTheme = isLight)
        return try {
            val root = JSONObject(raw)
            val foldersArr = root.optJSONArray("folders")
            val folders = buildList {
                if (foldersArr != null) {
                    for (i in 0 until foldersArr.length()) {
                        val f = foldersArr.optString(i).trim()
                        if (f.isNotEmpty() && f !in this) add(f)
                    }
                }
            }.ifEmpty { listOf("General") }

            val projectsArr = root.optJSONArray("projects")
            val projects = buildList {
                if (projectsArr != null) {
                    for (i in 0 until projectsArr.length()) {
                        val obj = projectsArr.optJSONObject(i) ?: continue
                        val clipsArr = obj.optJSONArray("clips")
                        val clips = buildList {
                            if (clipsArr != null) {
                                for (j in 0 until clipsArr.length()) {
                                    val c = clipsArr.optJSONObject(j) ?: continue
                                    val type = runCatching {
                                        TrackType.valueOf(c.optString("trackType", "VIDEO"))
                                    }.getOrDefault(TrackType.VIDEO)
                                    add(
                                        TimelineClip(
                                            id = c.optString("id", "c_$j"),
                                            trackType = type,
                                            trackId = c.optString("trackId", type.laneId),
                                            name = c.optString("name", "Clip"),
                                            startTimeMs = c.optLong("startTimeMs", 0L),
                                            durationMs = c.optLong("durationMs", 4000L),
                                            colorHex = c.optString("colorHex", "#3b82f6"),
                                            gradientEndHex = c.optString("gradientEndHex", "").ifBlank { null },
                                            volume = c.optDouble("volume", 1.0).toFloat(),
                                            speed = c.optDouble("speed", 1.0).toFloat(),
                                            pitch = c.optBoolean("pitch", false),
                                            opacity = c.optDouble("opacity", 1.0).toFloat(),
                                            fadeIn = c.optDouble("fadeIn", 0.0).toFloat(),
                                            fadeOut = c.optDouble("fadeOut", 0.0).toFloat(),
                                            visible = c.optBoolean("visible", true),
                                            x = c.optDouble("x", 50.0).toFloat(),
                                            y = c.optDouble("y", 50.0).toFloat(),
                                            scale = c.optDouble("scale", 100.0).toFloat(),
                                            rotation = c.optDouble("rotation", 0.0).toFloat(),
                                            flipH = c.optBoolean("flipH", false),
                                            flipV = c.optBoolean("flipV", false),
                                            cropL = c.optDouble("cropL", 0.0).toFloat(),
                                            cropT = c.optDouble("cropT", 0.0).toFloat(),
                                            cropR = c.optDouble("cropR", 0.0).toFloat(),
                                            cropB = c.optDouble("cropB", 0.0).toFloat(),
                                            cropAspect = c.optString("cropAspect", "custom"),
                                            fx = c.optString("fx", "none"),
                                            fxSpeed = c.optDouble("fxSpeed", 1.0).toFloat(),
                                            fxRange = c.optDouble("fxRange", 100.0).toFloat(),
                                            brightness = c.optInt("brightness", 100),
                                            contrast = c.optInt("contrast", 100),
                                            saturate = c.optInt("saturate", 100),
                                            brilliance = c.optInt("brilliance", 0),
                                            sharpen = c.optInt("sharpen", 0),
                                            clarity = c.optInt("clarity", 0),
                                            graphs = c.optInt("graphs", 0),
                                            highlights = c.optInt("highlights", 0),
                                            shadows = c.optInt("shadows", 0),
                                            whites = c.optInt("whites", 0),
                                            blacks = c.optInt("blacks", 0),
                                            temp = c.optInt("temp", 0),
                                            hueAdj = c.optInt("hueAdj", 0),
                                            fadeAdj = c.optInt("fadeAdj", 0),
                                            vignette = c.optInt("vignette", 0),
                                            grainAdj = c.optInt("grainAdj", 0),
                                            hslH = c.optInt("hslH", 0),
                                            hslS = c.optInt("hslS", 0),
                                            hslL = c.optInt("hslL", 0),
                                            textColor = c.optString("textColor", "#ffffff"),
                                            textBg = c.optString("textBg", ""),
                                            textAlign = c.optString("textAlign", "center"),
                                            fontSize = c.optInt("fontSize", 28),
                                            animation = c.optString("animation", "none"),
                                            animMode = c.optString("animMode", "in"),
                                            animDuration = c.optDouble("animDuration", 0.55).toFloat(),
                                            maskShape = c.optString("maskShape", "none"),
                                            maskFeather = c.optDouble("maskFeather", 0.0).toFloat().coerceIn(0f, 1f),
                                            cutoutMode = c.optString("cutoutMode", "none").let { if (it in listOf("none", "chroma", "luma", "remove_black")) it else "none" },
                                            cutoutColorHex = c.optString("cutoutColorHex", "#00ff00").ifBlank { "#00ff00" },
                                            cutoutThreshold = c.optDouble("cutoutThreshold", 0.28).toFloat().coerceIn(0.02f, 0.95f),
                                            cutoutSoftness = c.optDouble("cutoutSoftness", 0.14).toFloat().coerceIn(0.01f, 0.6f),
                                            cutoutInvert = c.optBoolean("cutoutInvert", false),
                                            qualityPreset = c.optString("qualityPreset", "Full HD (1080p)"),
                                            reversed = c.optBoolean("reversed", false),
                                            frozen = c.optBoolean("frozen", false),
                                            linkedGroupId = c.optString("linkedGroupId", "").ifBlank { null },
                                            filterName = c.optString("filterName", "Normal"),
                                            mediaUri = c.optString("mediaUri", "").ifBlank { null },
                                            mediaKind = c.optString("mediaKind", ""),
                                            thumbUri = c.optString("thumbUri", "").ifBlank { null },
                                            textContent = c.optString("textContent", "").ifBlank { null },
                                            fitMode = c.optString("fitMode", "fit").let { if (it == "fill") "fill" else "fit" },
                                            blendMode = c.optString("blendMode", "normal").ifBlank { "normal" },
                                            normLoudness = c.optBoolean("normLoudness", false),
                                            denoiseAmount = c.optDouble("denoiseAmount", 0.0).toFloat().coerceIn(0f, 1f),
                                            enhanceVoiceAmount = c.optDouble("enhanceVoiceAmount", 0.0).toFloat().coerceIn(0f, 1f),
                                            audioFxPreset = c.optString("audioFxPreset", "none").ifBlank { "none" },
                                            keyframes = buildList {
                                                val kfArr = c.optJSONArray("keyframes")
                                                if (kfArr != null) {
                                                    for (k in 0 until kfArr.length()) {
                                                        val ko = kfArr.optJSONObject(k) ?: continue
                                                        add(
                                                            ClipKeyframe(
                                                                id = ko.optString("id", "kf_$k"),
                                                                timeOffsetMs = ko.optLong("timeOffsetMs", 0L).coerceAtLeast(0L),
                                                                x = ko.optDouble("x", 50.0).toFloat(),
                                                                y = ko.optDouble("y", 50.0).toFloat(),
                                                                scale = ko.optDouble("scale", 100.0).toFloat(),
                                                                rotation = ko.optDouble("rotation", 0.0).toFloat(),
                                                                opacity = ko.optDouble("opacity", 1.0).toFloat(),
                                                                volume = ko.optDouble("volume", 1.0).toFloat(),
                                                            ),
                                                        )
                                                    }
                                                }
                                            }.sortedBy { it.timeOffsetMs },
                                        ),
                                    )
                                }
                            }
                        }

                        val msgsArr = obj.optJSONArray("messages")
                        val messages = buildList {
                            if (msgsArr != null) {
                                for (j in 0 until msgsArr.length()) {
                                    val m = msgsArr.optJSONObject(j) ?: continue
                                    val role = if (m.optString("role") == "user") ChatRole.USER else ChatRole.AI
                                    val srcArr = m.optJSONArray("sources")
                                    val sources = buildList {
                                        if (srcArr != null) {
                                            for (k in 0 until srcArr.length()) {
                                                val s = srcArr.optJSONObject(k) ?: continue
                                                val u = s.optString("url")
                                                if (u.isNotBlank()) {
                                                    add(GroundingSource(s.optString("title", u), u))
                                                }
                                            }
                                        }
                                    }
                                    val attArr = m.optJSONArray("attachments")
                                    val attachments = buildList {
                                        if (attArr != null) {
                                            for (k in 0 until attArr.length()) {
                                                val a = attArr.optJSONObject(k) ?: continue
                                                add(
                                                    ChatAttachment(
                                                        name = a.optString("name", "Media"),
                                                        kind = a.optString("kind", "link"),
                                                        uri = a.optString("uri", "").ifBlank { null },
                                                        durationLabel = a.optString("durationLabel", "").ifBlank { null },
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                    val toolsArr = m.optJSONArray("tools")
                                    val tools = buildList {
                                        if (toolsArr != null) {
                                            for (k in 0 until toolsArr.length()) {
                                                val t = toolsArr.optJSONObject(k) ?: continue
                                                add(
                                                    ChatToolChip(
                                                        name = t.optString("name", "tool"),
                                                        label = t.optString("label", "Step"),
                                                        status = t.optString("status", "done"),
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                    val artArr = m.optJSONArray("artifacts")
                                    val artifacts = buildList {
                                        if (artArr != null) {
                                            for (k in 0 until artArr.length()) {
                                                val a = artArr.optJSONObject(k) ?: continue
                                                add(
                                                    ChatArtifact(
                                                        title = a.optString("title", "Cut"),
                                                        kind = a.optString("kind", "clip"),
                                                        trackType = a.optString("trackType", "VIDEO"),
                                                        durationMs = a.optLong("durationMs", 3500L),
                                                        summary = a.optString("summary", ""),
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                    val blocksArr = m.optJSONArray("blocks")
                                    val blocks = buildList {
                                        if (blocksArr != null) {
                                            for (k in 0 until blocksArr.length()) {
                                                val bo = blocksArr.optJSONObject(k) ?: continue
                                                val kind = runCatching {
                                                    ChatBlockKind.valueOf(bo.optString("kind", "TEXT"))
                                                }.getOrDefault(ChatBlockKind.TEXT)
                                                add(
                                                    ChatTimelineBlock(
                                                        id = bo.optString("id", "blk_$k"),
                                                        kind = kind,
                                                        title = bo.optString("title", ""),
                                                        content = bo.optString("content", ""),
                                                        detail = bo.optString("detail", ""),
                                                        status = bo.optString("status", "done"),
                                                        durationSec = bo.optDouble("durationSec", 0.0).toFloat(),
                                                        toolName = bo.optString("toolName", ""),
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                    val modArr = m.optJSONArray("modifiedLabels")
                                    val modifiedLabels = buildList {
                                        if (modArr != null) {
                                            for (k in 0 until modArr.length()) {
                                                val lbl = modArr.optString(k).trim()
                                                if (lbl.isNotBlank()) add(lbl)
                                            }
                                        }
                                    }
                                    val continuation = m.optJSONObject("continuation")?.let { co ->
                                        ChatContinuationState(
                                            canResume = co.optBoolean("canResume", false),
                                            reason = co.optString("reason", ""),
                                            stepIndex = co.optInt("stepIndex", 0),
                                            completedSummary = co.optString("completedSummary", ""),
                                            originalPrompt = co.optString("originalPrompt", ""),
                                        ).takeIf { it.canResume || it.stepIndex > 0 }
                                    }
                                    add(
                                        ChatMessage(
                                            id = m.optString("id", "m_$j"),
                                            role = role,
                                            text = m.optString("text", ""),
                                            timestamp = m.optLong("timestamp", System.currentTimeMillis()),
                                            seconds = m.optDouble("seconds", 0.0).toFloat(),
                                            error = m.optBoolean("error", false),
                                            thoughtText = m.optString("thoughtText", ""),
                                            blocks = blocks,
                                            modifiedLabels = modifiedLabels,
                                            continuation = continuation,
                                            attachments = attachments,
                                            tools = tools,
                                            artifacts = artifacts,
                                            sources = sources,
                                            poll = m.optJSONObject("poll")?.let { po ->
                                                val optsArr = po.optJSONArray("options")
                                                val opts = buildList {
                                                    if (optsArr != null) {
                                                        for (k in 0 until optsArr.length()) {
                                                            val oo = optsArr.optJSONObject(k) ?: continue
                                                            add(
                                                                ChatPollOption(
                                                                    id = oo.optString("id", "opt_$k"),
                                                                    label = oo.optString("label", "Option"),
                                                                    detail = oo.optString("detail", ""),
                                                                ),
                                                            )
                                                        }
                                                    }
                                                }
                                                val selArr = po.optJSONArray("selectedLabels")
                                                val sels = buildList {
                                                    if (selArr != null) {
                                                        for (k in 0 until selArr.length()) {
                                                            val v = selArr.optString(k)
                                                            if (v.isNotBlank()) add(v)
                                                        }
                                                    }
                                                }
                                                val qsArr = po.optJSONArray("questions")
                                                val qs = buildList {
                                                    if (qsArr != null) {
                                                        for (qi in 0 until qsArr.length()) {
                                                            val qo = qsArr.optJSONObject(qi) ?: continue
                                                            val qOptsArr = qo.optJSONArray("options")
                                                            val qOpts = buildList {
                                                                if (qOptsArr != null) {
                                                                    for (k in 0 until qOptsArr.length()) {
                                                                        val oo = qOptsArr.optJSONObject(k) ?: continue
                                                                        add(
                                                                            ChatPollOption(
                                                                                id = oo.optString("id", "opt_$k"),
                                                                                label = oo.optString("label", "Option"),
                                                                                detail = oo.optString("detail", ""),
                                                                            ),
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                            val qSelArr = qo.optJSONArray("selectedLabels")
                                                            val qSels = buildList {
                                                                if (qSelArr != null) {
                                                                    for (k in 0 until qSelArr.length()) {
                                                                        val v = qSelArr.optString(k)
                                                                        if (v.isNotBlank()) add(v)
                                                                    }
                                                                }
                                                            }
                                                            val qTxt = qo.optString("question", "")
                                                            if (qTxt.isNotBlank()) {
                                                                add(
                                                                    ChatPollQuestion(
                                                                        id = qo.optString("id", "q_$qi"),
                                                                        question = qTxt,
                                                                        options = qOpts,
                                                                        multiSelect = qo.optBoolean("multiSelect", false),
                                                                        allowCustom = qo.optBoolean("allowCustom", true),
                                                                        selectedLabels = qSels,
                                                                        customAnswer = qo.optString("customAnswer", ""),
                                                                    ),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                ChatPollState(
                                                    question = po.optString("question", ""),
                                                    options = opts,
                                                    multiSelect = po.optBoolean("multiSelect", false),
                                                    allowCustom = po.optBoolean("allowCustom", true),
                                                    submitted = po.optBoolean("submitted", false),
                                                    selectedLabels = sels,
                                                    customAnswer = po.optString("customAnswer", ""),
                                                    questions = qs,
                                                ).takeIf { it.question.isNotBlank() || it.questions.isNotEmpty() }
                                            },
                                        ),
                                    )
                                }
                            }
                        }

                        val scriptsArr = obj.optJSONArray("scripts")
                        val scripts = buildList {
                            if (scriptsArr != null) {
                                for (j in 0 until scriptsArr.length()) {
                                    val sc = scriptsArr.optJSONObject(j) ?: continue
                                    add(
                                        ScriptNote(
                                            id = sc.optString("id", "s_$j"),
                                            title = sc.optString("title", "Untitled note"),
                                            kind = sc.optString("kind", "script"),
                                            body = sc.optString("body", ""),
                                            updatedAt = sc.optLong("updatedAt", System.currentTimeMillis()),
                                        ),
                                    )
                                }
                            }
                        }

                        val aiOvObj = obj.optJSONObject("aiOverride")
                        val aiOverride = if (aiOvObj != null) {
                            ProjectAiOverride(
                                model = aiOvObj.optString("model", "").ifBlank { null },
                                imageModel = aiOvObj.optString("imageModel", "").ifBlank { null }?.let { rawImg ->
                                    when (rawImg) {
                                        "gemini-2.5-flash-image", "gemini-2.5-flash-image-preview",
                                        "imagen-4.0-generate-001", "imagen-4.0-fast-generate-001" -> "gemini-nano-banana-3"
                                        "imagen-4.0-ultra-generate-001" -> "gemini-3-pro-image"
                                        "imagen-3.0-generate-002" -> "gemini-3.1-flash-image"
                                        else -> rawImg
                                    }
                                },
                                ttsModel = aiOvObj.optString("ttsModel", "").ifBlank { null },
                                voice = aiOvObj.optString("voice", "").ifBlank { null },
                                maxTokens = if (aiOvObj.has("maxTokens")) aiOvObj.optInt("maxTokens").coerceIn(256, 32768) else null,
                                temperature = if (aiOvObj.has("temperature")) aiOvObj.optDouble("temperature").toFloat().coerceIn(0f, 1.5f) else null,
                                confirmManual = if (aiOvObj.has("confirmManual")) aiOvObj.optBoolean("confirmManual") else null,
                                systemInstruction = aiOvObj.optString("systemInstruction", "").ifBlank { null },
                                apiKey = aiOvObj.optString("apiKey", "").ifBlank { null },
                            )
                        } else {
                            null
                        }

                        val extraVtArr = obj.optJSONArray("extraVideoTracks")
                        val extraVideoTracks = buildList {
                            if (extraVtArr != null) {
                                for (j in 0 until extraVtArr.length()) {
                                    val tid = extraVtArr.optString(j).trim()
                                    if (tid.isNotEmpty() && tid !in this) add(tid)
                                }
                            }
                        }
                        val laneMetaObj = obj.optJSONObject("laneMeta")
                        val laneMeta = buildMap {
                            if (laneMetaObj != null) {
                                val keys = laneMetaObj.keys()
                                while (keys.hasNext()) {
                                    val k = keys.next()
                                    val lm = laneMetaObj.optJSONObject(k) ?: continue
                                    put(
                                        k,
                                        LaneMeta(
                                            label = lm.optString("label", ""),
                                            locked = lm.optBoolean("locked", false),
                                            muted = lm.optBoolean("muted", false),
                                            hidden = lm.optBoolean("hidden", false),
                                        ),
                                    )
                                }
                            }
                        }
                        val mediaLibArr = obj.optJSONArray("mediaLibrary")
                        val mediaLibrary = buildList {
                            if (mediaLibArr != null) {
                                for (j in 0 until mediaLibArr.length()) {
                                    val mm = mediaLibArr.optJSONObject(j) ?: continue
                                    add(
                                        ProjectMediaItem(
                                            id = mm.optString("id", "med_$j"),
                                            name = mm.optString("name", "Media"),
                                            kind = mm.optString("kind", "image"),
                                            uri = mm.optString("uri", "").ifBlank { null },
                                            thumbUri = mm.optString("thumbUri", "").ifBlank { null },
                                            gradientStartHex = mm.optString("gradientStartHex", "").ifBlank { null },
                                            gradientEndHex = mm.optString("gradientEndHex", "").ifBlank { null },
                                            durationMs = mm.optLong("durationMs", 4000L),
                                        ),
                                    )
                                }
                            }
                        }

                        add(
                            VideoProject(
                                id = obj.optString("id", "p_$i"),
                                title = obj.optString("title", "Untitled"),
                                folder = obj.optString("folder", "General").ifBlank { "General" },
                                durationMs = obj.optLong("durationMs", 0L),
                                aspectRatio = obj.optString("aspectRatio", "16:9"),
                                canvasMode = obj.optString("canvasMode", "none").let { if (it in listOf("none", "checker", "blur", "color")) it else "none" },
                                canvasColorHex = obj.optString("canvasColorHex", "#000000").ifBlank { "#000000" },
                                canvasBlur = obj.optDouble("canvasBlur", 0.5).toFloat().coerceIn(0f, 1f),
                                mediaCount = obj.optInt("mediaCount", clips.size),
                                messageCount = messages.size.takeIf { it > 0 } ?: obj.optInt("messageCount", 0),
                                trashed = obj.optBoolean("trashed", false),
                                webSearch = obj.optBoolean("webSearch", false),
                                clips = clips,
                                extraVideoTracks = extraVideoTracks,
                                laneMeta = laneMeta,
                                mediaLibrary = mediaLibrary,
                                messages = messages,
                                scripts = scripts,
                                aiOverride = aiOverride,
                                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                            ),
                        )
                    }
                }
            }

            val sortKey = root.optString("sort", ProjectSort.RECENT.key)
            val sort = ProjectSort.entries.firstOrNull { it.key == sortKey } ?: ProjectSort.RECENT
            val filter = root.optString("filter", "")
            val gObj = root.optJSONObject("global")
            val global = if (gObj != null) {
                val rawModel = gObj.optString("model", "default")
                val validModel = if (TEXT_MODELS.any { it.id == rawModel }) rawModel else "default"
                val rawImageModel = when (val r = gObj.optString("imageModel", "default")) {
                    "gemini-2.5-flash-image", "gemini-2.5-flash-image-preview",
                    "imagen-4.0-generate-001", "imagen-4.0-fast-generate-001" -> "gemini-nano-banana-3"
                    "imagen-4.0-ultra-generate-001" -> "gemini-3-pro-image"
                    "imagen-3.0-generate-002" -> "gemini-3.1-flash-image"
                    else -> r
                }
                val validImageModel = if (IMAGE_MODEL_OPTIONS.any { it.first == rawImageModel }) rawImageModel else "default"
                val rawTtsModel = gObj.optString("ttsModel", "android_tts")
                val validTtsModel = if (TTS_MODEL_OPTIONS.any { it.first == rawTtsModel }) rawTtsModel else "android_tts"
                val rawVoice = gObj.optString("voice", "default")
                val validVoice = rawVoice.ifBlank { "default" }
                GlobalAiConfig(
                    model = validModel,
                    imageModel = validImageModel,
                    ttsModel = validTtsModel,
                    voice = validVoice,
                    maxTokens = gObj.optInt("maxTokens", 16384).coerceIn(256, 32768),
                    temperature = gObj.optDouble("temperature", 0.7).toFloat().coerceIn(0f, 1.5f),
                    confirmManual = gObj.optBoolean("confirmManual", false),
                    systemInstruction = gObj.optString("systemInstruction", DEFAULT_SYSTEM_INSTRUCTION),
                    apiKey = gObj.optString("apiKey", ""),
                )
            } else {
                GlobalAiConfig()
            }

            PersistedStudioState(
                projects = projects,
                folders = folders,
                filterFolder = filter,
                sortMode = sort,
                isLightTheme = isLight,
                globalAiConfig = global,
            )
        } catch (_: Exception) {
            PersistedStudioState(isLightTheme = isLight)
        }
    }

    fun save(state: PersistedStudioState) {
        val foldersArr = JSONArray().apply { state.folders.forEach { put(it) } }
        val projectsArr = JSONArray().apply {
            state.projects.forEach { p ->
                val clipsArr = JSONArray().apply {
                    p.clips.forEach { c ->
                        put(
                            JSONObject().apply {
                                put("id", c.id)
                                put("trackType", c.trackType.name)
                                put("trackId", c.trackId)
                                put("name", c.name)
                                put("startTimeMs", c.startTimeMs)
                                put("durationMs", c.durationMs)
                                put("colorHex", c.colorHex)
                                c.gradientEndHex?.let { put("gradientEndHex", it) }
                                put("volume", c.volume.toDouble())
                                put("speed", c.speed.toDouble())
                                put("pitch", c.pitch)
                                put("opacity", c.opacity.toDouble())
                                put("fadeIn", c.fadeIn.toDouble())
                                put("fadeOut", c.fadeOut.toDouble())
                                put("visible", c.visible)
                                put("x", c.x.toDouble())
                                put("y", c.y.toDouble())
                                put("scale", c.scale.toDouble())
                                put("rotation", c.rotation.toDouble())
                                put("flipH", c.flipH)
                                put("flipV", c.flipV)
                                put("cropL", c.cropL.toDouble())
                                put("cropT", c.cropT.toDouble())
                                put("cropR", c.cropR.toDouble())
                                put("cropB", c.cropB.toDouble())
                                put("cropAspect", c.cropAspect)
                                put("fx", c.fx)
                                put("fxSpeed", c.fxSpeed.toDouble())
                                put("fxRange", c.fxRange.toDouble())
                                put("brightness", c.brightness)
                                put("contrast", c.contrast)
                                put("saturate", c.saturate)
                                put("brilliance", c.brilliance)
                                put("sharpen", c.sharpen)
                                put("clarity", c.clarity)
                                put("graphs", c.graphs)
                                put("highlights", c.highlights)
                                put("shadows", c.shadows)
                                put("whites", c.whites)
                                put("blacks", c.blacks)
                                put("temp", c.temp)
                                put("hueAdj", c.hueAdj)
                                put("fadeAdj", c.fadeAdj)
                                put("vignette", c.vignette)
                                put("grainAdj", c.grainAdj)
                                put("hslH", c.hslH)
                                put("hslS", c.hslS)
                                put("hslL", c.hslL)
                                put("textColor", c.textColor)
                                put("textBg", c.textBg)
                                put("textAlign", c.textAlign)
                                put("fontSize", c.fontSize)
                                put("animation", c.animation)
                                put("animMode", c.animMode)
                                put("animDuration", c.animDuration.toDouble())
                                put("maskShape", c.maskShape)
                                put("maskFeather", c.maskFeather.toDouble())
                                put("cutoutMode", c.cutoutMode)
                                put("cutoutColorHex", c.cutoutColorHex)
                                put("cutoutThreshold", c.cutoutThreshold.toDouble())
                                put("cutoutSoftness", c.cutoutSoftness.toDouble())
                                put("cutoutInvert", c.cutoutInvert)
                                put("qualityPreset", c.qualityPreset)
                                put("reversed", c.reversed)
                                put("frozen", c.frozen)
                                c.linkedGroupId?.let { put("linkedGroupId", it) }
                                put("filterName", c.filterName)
                                c.mediaUri?.let { put("mediaUri", it) }
                                if (c.mediaKind.isNotBlank()) put("mediaKind", c.mediaKind)
                                c.thumbUri?.let { put("thumbUri", it) }
                                c.textContent?.let { put("textContent", it) }
                                put("fitMode", c.fitMode)
                                put("blendMode", c.blendMode)
                                put("normLoudness", c.normLoudness)
                                put("denoiseAmount", c.denoiseAmount.toDouble())
                                put("enhanceVoiceAmount", c.enhanceVoiceAmount.toDouble())
                                put("audioFxPreset", c.audioFxPreset)
                                if (c.keyframes.isNotEmpty()) {
                                    put(
                                        "keyframes",
                                        JSONArray().apply {
                                            c.keyframes.sortedBy { it.timeOffsetMs }.forEach { kf ->
                                                put(
                                                    JSONObject()
                                                        .put("id", kf.id)
                                                        .put("timeOffsetMs", kf.timeOffsetMs)
                                                        .put("x", kf.x.toDouble())
                                                        .put("y", kf.y.toDouble())
                                                        .put("scale", kf.scale.toDouble())
                                                        .put("rotation", kf.rotation.toDouble())
                                                        .put("opacity", kf.opacity.toDouble())
                                                        .put("volume", kf.volume.toDouble()),
                                                )
                                            }
                                        },
                                    )
                                }
                            },
                        )
                    }
                }
                val msgsArr = JSONArray().apply {
                    p.messages.forEach { m ->
                        val srcArr = JSONArray().apply {
                            m.sources.forEach { s ->
                                put(JSONObject().put("title", s.title).put("url", s.url))
                            }
                        }
                        val attArr = JSONArray().apply {
                            m.attachments.forEach { a ->
                                put(
                                    JSONObject().apply {
                                        put("name", a.name)
                                        put("kind", a.kind)
                                        a.uri?.let { put("uri", it) }
                                        a.durationLabel?.let { put("durationLabel", it) }
                                    },
                                )
                            }
                        }
                        val toolsArr = JSONArray().apply {
                            m.tools.forEach { t ->
                                put(JSONObject().put("name", t.name).put("label", t.label).put("status", t.status))
                            }
                        }
                        val artArr = JSONArray().apply {
                            m.artifacts.forEach { a ->
                                put(
                                    JSONObject()
                                        .put("title", a.title)
                                        .put("kind", a.kind)
                                        .put("trackType", a.trackType)
                                        .put("durationMs", a.durationMs)
                                        .put("summary", a.summary),
                                )
                            }
                        }
                        val blocksArr = JSONArray().apply {
                            m.blocks.forEach { b ->
                                put(
                                    JSONObject().apply {
                                        put("id", b.id)
                                        put("kind", b.kind.name)
                                        if (b.title.isNotBlank()) put("title", b.title)
                                        if (b.content.isNotBlank()) put("content", b.content)
                                        if (b.detail.isNotBlank()) put("detail", b.detail)
                                        put("status", b.status)
                                        if (b.durationSec > 0f) put("durationSec", b.durationSec.toDouble())
                                        if (b.toolName.isNotBlank()) put("toolName", b.toolName)
                                    },
                                )
                            }
                        }
                        put(
                            JSONObject().apply {
                                put("id", m.id)
                                put("role", if (m.role == ChatRole.USER) "user" else "ai")
                                put("text", m.text)
                                put("timestamp", m.timestamp)
                                put("seconds", m.seconds.toDouble())
                                put("error", m.error)
                                if (m.thoughtText.isNotBlank()) put("thoughtText", m.thoughtText)
                                if (blocksArr.length() > 0) put("blocks", blocksArr)
                                if (m.modifiedLabels.isNotEmpty()) {
                                    put("modifiedLabels", JSONArray().apply { m.modifiedLabels.forEach { put(it) } })
                                }
                                m.continuation?.let { co ->
                                    put(
                                        "continuation",
                                        JSONObject()
                                            .put("canResume", co.canResume)
                                            .put("reason", co.reason)
                                            .put("stepIndex", co.stepIndex)
                                            .put("completedSummary", co.completedSummary)
                                            .put("originalPrompt", co.originalPrompt),
                                    )
                                }
                                if (attArr.length() > 0) put("attachments", attArr)
                                if (toolsArr.length() > 0) put("tools", toolsArr)
                                if (artArr.length() > 0) put("artifacts", artArr)
                                put("sources", srcArr)
                                m.poll?.let { po ->
                                    put(
                                        "poll",
                                        JSONObject().apply {
                                            put("question", po.question)
                                            put(
                                                "options",
                                                JSONArray().apply {
                                                    po.options.forEach { oo ->
                                                        put(
                                                            JSONObject()
                                                                .put("id", oo.id)
                                                                .put("label", oo.label)
                                                                .put("detail", oo.detail),
                                                        )
                                                    }
                                                },
                                            )
                                            put("multiSelect", po.multiSelect)
                                            put("allowCustom", po.allowCustom)
                                            put("submitted", po.submitted)
                                            put("selectedLabels", JSONArray().apply { po.selectedLabels.forEach { put(it) } })
                                            if (po.customAnswer.isNotBlank()) put("customAnswer", po.customAnswer)
                                            if (po.questions.isNotEmpty()) {
                                                put(
                                                    "questions",
                                                    JSONArray().apply {
                                                        po.questions.forEach { q ->
                                                            put(
                                                                JSONObject().apply {
                                                                    put("id", q.id)
                                                                    put("question", q.question)
                                                                    put("multiSelect", q.multiSelect)
                                                                    put("allowCustom", q.allowCustom)
                                                                    put("selectedLabels", JSONArray().apply { q.selectedLabels.forEach { put(it) } })
                                                                    if (q.customAnswer.isNotBlank()) put("customAnswer", q.customAnswer)
                                                                    put(
                                                                        "options",
                                                                        JSONArray().apply {
                                                                            q.options.forEach { oo ->
                                                                                put(
                                                                                    JSONObject()
                                                                                        .put("id", oo.id)
                                                                                        .put("label", oo.label)
                                                                                        .put("detail", oo.detail),
                                                                                )
                                                                            }
                                                                        },
                                                                    )
                                                                },
                                                            )
                                                        }
                                                    },
                                                )
                                            }
                                        },
                                    )
                                }
                            },
                        )
                    }
                }
                val scriptsArr = JSONArray().apply {
                    p.scripts.forEach { sc ->
                        put(
                            JSONObject().apply {
                                put("id", sc.id)
                                put("title", sc.title)
                                put("kind", sc.kind)
                                put("body", sc.body)
                                put("updatedAt", sc.updatedAt)
                            },
                        )
                    }
                }
                put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("title", p.title)
                        put("folder", p.folder)
                        put("durationMs", p.durationMs)
                        put("aspectRatio", p.aspectRatio)
                        put("canvasMode", p.canvasMode)
                        put("canvasColorHex", p.canvasColorHex)
                        put("canvasBlur", p.canvasBlur.toDouble())
                        put("mediaCount", p.mediaCount)
                        put("messageCount", p.messages.size)
                        put("trashed", p.trashed)
                        put("webSearch", p.webSearch)
                        put("clips", clipsArr)
                        put("extraVideoTracks", JSONArray().apply { p.extraVideoTracks.forEach { put(it) } })
                        put(
                            "laneMeta",
                            JSONObject().apply {
                                p.laneMeta.forEach { (k, lm) ->
                                    put(
                                        k,
                                        JSONObject()
                                            .put("label", lm.label)
                                            .put("locked", lm.locked)
                                            .put("muted", lm.muted)
                                            .put("hidden", lm.hidden),
                                    )
                                }
                            },
                        )
                        put(
                            "mediaLibrary",
                            JSONArray().apply {
                                p.mediaLibrary.forEach { mm ->
                                    put(
                                        JSONObject().apply {
                                            put("id", mm.id)
                                            put("name", mm.name)
                                            put("kind", mm.kind)
                                            mm.uri?.let { put("uri", it) }
                                            mm.thumbUri?.let { put("thumbUri", it) }
                                            mm.gradientStartHex?.let { put("gradientStartHex", it) }
                                            mm.gradientEndHex?.let { put("gradientEndHex", it) }
                                            put("durationMs", mm.durationMs)
                                        },
                                    )
                                }
                            },
                        )
                        put("messages", msgsArr)
                        put("scripts", scriptsArr)
                        p.aiOverride?.let { ov ->
                            put(
                                "aiOverride",
                                JSONObject().apply {
                                    ov.model?.let { put("model", it) }
                                    ov.imageModel?.let { put("imageModel", it) }
                                    ov.ttsModel?.let { put("ttsModel", it) }
                                    ov.voice?.let { put("voice", it) }
                                    ov.maxTokens?.let { put("maxTokens", it) }
                                    ov.temperature?.let { put("temperature", it.toDouble()) }
                                    ov.confirmManual?.let { put("confirmManual", it) }
                                    ov.systemInstruction?.let { put("systemInstruction", it) }
                                    ov.apiKey?.let { put("apiKey", it) }
                                },
                            )
                        }
                        put("createdAt", p.createdAt)
                        put("updatedAt", p.updatedAt)
                    },
                )
            }
        }
        val gObj = JSONObject().apply {
            put("model", state.globalAiConfig.model)
            put("imageModel", state.globalAiConfig.imageModel)
            put("ttsModel", state.globalAiConfig.ttsModel)
            put("voice", state.globalAiConfig.voice)
            put("maxTokens", state.globalAiConfig.maxTokens)
            put("temperature", state.globalAiConfig.temperature.toDouble())
            put("confirmManual", state.globalAiConfig.confirmManual)
            put("systemInstruction", state.globalAiConfig.systemInstruction)
            put("apiKey", state.globalAiConfig.apiKey)
        }
        val root = JSONObject().apply {
            put("folders", foldersArr)
            put("projects", projectsArr)
            put("filter", state.filterFolder)
            put("sort", state.sortMode.key)
            put("global", gObj)
        }
        prefs.edit()
            .putString(KEY_THEME, if (state.isLightTheme) "light" else "dark")
            .putString(KEY_DB, root.toString())
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "aiveditor.studio.prefs"
        const val KEY_THEME = "aiveditor.theme"
        const val KEY_DB = "aiveditor.db.v1"
    }
}
