package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class GeminiToolCall(
    val id: String,
    val name: String,
    val args: JSONObject,
)

data class GeminiTurnResult(
    val ok: Boolean,
    val text: String = "",
    val thoughtText: String = "",
    val toolCalls: List<GeminiToolCall> = emptyList(),
    val rawModelParts: JSONArray? = null,
    val sources: List<GroundingSource> = emptyList(),
    val elapsedSeconds: Float = 0f,
    val modelUsed: String = "",
    val finishReason: String = "",
    val wasTruncated: Boolean = false,
)

/**
 * Full Gemini functionDeclarations covering every real tool in Video-Editor-AI.
 * Keeps GeminiByokClient concise and modular.
 */
object AiEditorTools {

    private fun prop(type: String, description: String, enumVals: List<String>? = null): JSONObject =
        JSONObject().apply {
            put("type", type)
            put("description", description)
            if (!enumVals.isNullOrEmpty()) {
                put("enum", JSONArray().apply { enumVals.forEach { put(it) } })
            }
        }

    private fun decl(
        name: String,
        description: String,
        properties: Map<String, JSONObject>,
        required: List<String> = emptyList(),
    ): JSONObject = JSONObject().apply {
        put("name", name)
        put("description", description)
        put(
            "parameters",
            JSONObject().apply {
                put("type", "OBJECT")
                put("properties", JSONObject().apply { properties.forEach { (k, v) -> put(k, v) } })
                if (required.isNotEmpty()) {
                    put("required", JSONArray().apply { required.forEach { put(it) } })
                }
            },
        )
    }

    fun buildFunctionDeclarations(): JSONArray = JSONArray().apply {
        put(
            decl(
                name = "create_plan",
                description = "Create an autonomous execution plan with steps for this project, displaying a live plan tracker card to the user.",
                properties = mapOf(
                    "goal" to prop("STRING", "Overall goal description"),
                    "stepsJson" to prop("STRING", "JSON array of step titles e.g. [\"Inspect timeline\",\"Write script\",\"Generate clips\"]"),
                ),
                required = listOf("goal", "stepsJson"),
            ),
        )
        put(
            decl(
                name = "update_plan",
                description = "Update the active execution plan step status (pending, in_progress, done, failed, skipped) or add fallback notes.",
                properties = mapOf(
                    "stepIndex" to prop("INTEGER", "Index of step to update"),
                    "status" to prop("STRING", "Status", listOf("pending", "in_progress", "done", "failed", "skipped")),
                    "detail" to prop("STRING", "Optional progress detail or fallback reason"),
                ),
                required = listOf("stepIndex", "status"),
            ),
        )
        put(
            decl(
                name = "get_timeline_state",
                description = "Inspect the current project metadata, aspect ratio, playhead, lanes, clips (id, lane, start/duration, fx, mask, keyframes), and saved scripts.",
                properties = mapOf(
                    "includeScripts" to prop("BOOLEAN", "Include saved script titles and lengths (default true)"),
                ),
            ),
        )
        put(
            decl(
                name = "add_clip",
                description = "Add a new clip to the timeline (video card, overlay, text/caption, audio cue, effect, or filter).",
                properties = mapOf(
                    "trackType" to prop("STRING", "Track type", listOf("VIDEO", "OVERLAY", "TEXT", "AUDIO", "EFFECT", "FILTER")),
                    "name" to prop("STRING", "Short clip title"),
                    "durationMs" to prop("INTEGER", "Clip duration in milliseconds (min 500, default 4000)"),
                    "startTimeMs" to prop("INTEGER", "Optional start time in milliseconds; omit to place at playhead or lane end"),
                    "targetTrackId" to prop("STRING", "Optional lane ID e.g. V1, V2, OV, A1, T1, FX, ADJ"),
                    "colorHex" to prop("STRING", "Optional hex color e.g. #4f46e5"),
                    "textContent" to prop("STRING", "Text/caption copy when trackType is TEXT"),
                    "mediaId" to prop("STRING", "Optional project mediaLibrary item ID to attach to this clip"),
                    "fx" to prop("STRING", "Optional FX/filter key e.g. cinematic, glow, warm, noir"),
                    "animation" to prop("STRING", "Optional animation key e.g. fade_in, zoom_in, pop, slide_up"),
                ),
                required = listOf("trackType", "name"),
            ),
        )
        put(
            decl(
                name = "split_clip",
                description = "Split the selected or target clip at the given timestamp in milliseconds (or current playhead).",
                properties = mapOf(
                    "atTimeMs" to prop("INTEGER", "Optional absolute timeline time in ms where to split"),
                ),
            ),
        )
        put(
            decl(
                name = "duplicate_clip",
                description = "Duplicate the specified or currently selected clip.",
                properties = mapOf(
                    "clipId" to prop("STRING", "Optional clip ID to duplicate; omits to use selected clip"),
                ),
            ),
        )
        put(
            decl(
                name = "delete_clip",
                description = "Delete a clip by ID (or the currently selected clip).",
                properties = mapOf(
                    "clipId" to prop("STRING", "Optional clip ID to delete"),
                ),
            ),
        )
        put(
            decl(
                name = "trim_or_move_clip",
                description = "Move a clip's startTimeMs and/or trim its durationMs.",
                properties = mapOf(
                    "clipId" to prop("STRING", "Target clip ID (omit for selected clip)"),
                    "startTimeMs" to prop("INTEGER", "New start time in milliseconds"),
                    "durationMs" to prop("INTEGER", "New duration in milliseconds (min 200)"),
                ),
            ),
        )
        put(
            decl(
                name = "transform_clip",
                description = "Adjust position (x/y 0..100), scale (25..300), rotation degrees, flipH, flipV, opacity (0..1), or rotate90.",
                properties = mapOf(
                    "clipId" to prop("STRING", "Target clip ID (omit for selected clip)"),
                    "x" to prop("NUMBER", "Horizontal center percentage (0..100, default 50)"),
                    "y" to prop("NUMBER", "Vertical center percentage (0..100, default 50)"),
                    "scale" to prop("NUMBER", "Scale percentage (25..300, default 100)"),
                    "rotation" to prop("NUMBER", "Rotation in degrees"),
                    "rotate90" to prop("BOOLEAN", "Rotate clockwise by 90 degrees"),
                    "flipH" to prop("BOOLEAN", "Mirror horizontally"),
                    "flipV" to prop("BOOLEAN", "Mirror vertically"),
                    "opacity" to prop("NUMBER", "Opacity from 0.0 to 1.0"),
                ),
            ),
        )
        put(
            decl(
                name = "crop_clip",
                description = "Set crop margins (0..45%) on a clip.",
                properties = mapOf(
                    "clipId" to prop("STRING", "Target clip ID"),
                    "cropL" to prop("NUMBER", "Left crop % (0..45)"),
                    "cropT" to prop("NUMBER", "Top crop % (0..45)"),
                    "cropR" to prop("NUMBER", "Right crop % (0..45)"),
                    "cropB" to prop("NUMBER", "Bottom crop % (0..45)"),
                    "cropAspect" to prop("STRING", "Optional crop aspect label e.g. custom, 16:9, 9:16, 1:1"),
                ),
            ),
        )
        put(
            decl(
                name = "set_mask",
                description = "Apply a visual mask shape to a video or overlay clip.",
                properties = mapOf(
                    "clipId" to prop("STRING", "Target clip ID"),
                    "maskShape" to prop(
                        "STRING",
                        "Mask shape key",
                        listOf("none", "circle", "rounded", "split_h", "split_v", "mirror", "filmstrip", "diagonal", "diamond", "heart", "star"),
                    ),
                ),
                required = listOf("maskShape"),
            ),
        )
        put(
            decl(
                name = "set_animation",
                description = "Set an entrance/exit/combo animation preset on a clip or text layer.",
                properties = mapOf(
                    "clipId" to prop("STRING", "Target clip ID"),
                    "animation" to prop(
                        "STRING",
                        "Animation preset key",
                        listOf(
                            "none", "fade_in", "zoom_in", "zoom_out", "pop", "slide_up", "slide_down",
                            "slide_left", "slide_right", "flash", "bounce", "shake", "pulse", "spin",
                            "swing", "drop", "blur_in", "glitch_in", "flip_x", "flip_y", "rotate_zoom",
                            "wipe_left", "wipe_up", "typewriter",
                        ),
                    ),
                    "animMode" to prop("STRING", "Animation timing mode", listOf("in", "out", "combo")),
                    "animDuration" to prop("NUMBER", "Animation duration in seconds (0.2..3.0)"),
                ),
                required = listOf("animation"),
            ),
        )
        put(
            decl(
                name = "set_audio_params",
                description = "Update clip volume (0..2.0), mute toggle, fadeIn/fadeOut seconds, or extract audio onto A1.",
                properties = mapOf(
                    "clipId" to prop("STRING", "Target clip ID"),
                    "volume" to prop("NUMBER", "Volume multiplier (0.0 to 2.0)"),
                    "muted" to prop("BOOLEAN", "True to mute, false to unmute"),
                    "fadeIn" to prop("NUMBER", "Fade-in seconds (0..5)"),
                    "fadeOut" to prop("NUMBER", "Fade-out seconds (0..5)"),
                    "extractAudio" to prop("BOOLEAN", "Extract audio track from selected video clip to A1"),
                ),
            ),
        )
        put(
            decl(
                name = "set_speed",
                description = "Set clip playback speed (0.1..100x), reverse flag, freeze flag, or insert a 2s freeze frame at playhead.",
                properties = mapOf(
                    "clipId" to prop("STRING", "Target clip ID"),
                    "speed" to prop("NUMBER", "Playback speed (0.1..100)"),
                    "reversed" to prop("BOOLEAN", "Reverse clip flag"),
                    "frozen" to prop("BOOLEAN", "Freeze clip flag"),
                    "insertFreezeFrame" to prop("BOOLEAN", "Insert a 2s freeze-frame clip at playhead"),
                ),
            ),
        )
        put(
            decl(
                name = "apply_fx_or_filter",
                description = "Apply a video effect or color filter preset to one clip or all unlocked video clips.",
                properties = mapOf(
                    "clipId" to prop("STRING", "Target clip ID"),
                    "fx" to prop("STRING", "FX or filter key e.g. none, cinematic, warm, cool, pop, vivid, noir, vintage, fade, leak, grim, highlight, glow, blur, glitch, chromatic, camerashake, beatzoom, grain, oldtv, rollfilm"),
                    "fxRange" to prop("NUMBER", "Intensity 0..100"),
                    "fxSpeed" to prop("NUMBER", "Effect speed 0.25..4.0"),
                    "applyToAll" to prop("BOOLEAN", "Apply to all unlocked video/overlay clips"),
                ),
                required = listOf("fx"),
            ),
        )
        put(
            decl(
                name = "adjust_color",
                description = "Set any of the 17 color adjustment sliders on a clip (brightness/contrast/saturation/brilliance/sharpen/clarity/graphs/highlights/shadows/whites/blacks/temp/hue/fade/vignette/grain/hsl) or applySmart/resetAll.",
                properties = mapOf(
                    "clipId" to prop("STRING", "Target clip ID"),
                    "brightness" to prop("INTEGER", "-100..100 delta"),
                    "contrast" to prop("INTEGER", "-100..100 delta"),
                    "saturation" to prop("INTEGER", "-100..100 delta"),
                    "brilliance" to prop("INTEGER", "-100..100"),
                    "sharpen" to prop("INTEGER", "-100..100"),
                    "clarity" to prop("INTEGER", "-100..100"),
                    "graphs" to prop("INTEGER", "-100..100"),
                    "highlights" to prop("INTEGER", "-100..100"),
                    "shadows" to prop("INTEGER", "-100..100"),
                    "whites" to prop("INTEGER", "-100..100"),
                    "blacks" to prop("INTEGER", "-100..100"),
                    "temp" to prop("INTEGER", "-100..100"),
                    "hue" to prop("INTEGER", "-180..180"),
                    "fade" to prop("INTEGER", "-100..100"),
                    "vignette" to prop("INTEGER", "-100..100"),
                    "grain" to prop("INTEGER", "-100..100"),
                    "applySmart" to prop("BOOLEAN", "Apply balanced smart look"),
                    "resetAll" to prop("BOOLEAN", "Reset all color adjustments"),
                ),
            ),
        )
        put(
            decl(
                name = "manage_layers",
                description = "Create a video layer, move a clip to another lane, reorder z-order, rename a lane, toggle mute/hide/lock, or change project aspectRatio.",
                properties = mapOf(
                    "action" to prop("STRING", "Layer action", listOf("add_video_track", "move_clip", "reorder_up", "reorder_down", "rename_lane", "toggle_mute", "toggle_hide", "toggle_lock", "set_aspect_ratio")),
                    "clipId" to prop("STRING", "Target clip ID when moving/reordering"),
                    "laneId" to prop("STRING", "Lane ID e.g. V1, V2, OV, A1, T1"),
                    "label" to prop("STRING", "New name when renaming lane"),
                    "aspectRatio" to prop("STRING", "Project aspect ratio", listOf("16:9", "9:16", "1:1", "4:5")),
                ),
                required = listOf("action"),
            ),
        )
        put(
            decl(
                name = "manage_keyframes",
                description = "Add/update, remove, or clear motion/opacity/volume keyframes on a clip.",
                properties = mapOf(
                    "action" to prop("STRING", "Keyframe action", listOf("add", "remove", "clear")),
                    "clipId" to prop("STRING", "Target clip ID"),
                    "timeOffsetMs" to prop("INTEGER", "Time offset inside the clip in ms"),
                    "x" to prop("NUMBER", "Center X % (0..100)"),
                    "y" to prop("NUMBER", "Center Y % (0..100)"),
                    "scale" to prop("NUMBER", "Scale % (25..300)"),
                    "rotation" to prop("NUMBER", "Rotation degrees"),
                    "opacity" to prop("NUMBER", "Opacity (0..1)"),
                    "volume" to prop("NUMBER", "Volume (0..2)"),
                ),
                required = listOf("action"),
            ),
        )
        put(
            decl(
                name = "read_script",
                description = "Read a saved script, voiceover, caption sheet, web note, or note of ANY length by scriptId, returning its section outline and text slice (supports offsetChars/limitChars pagination for huge multi-hour scripts).",
                properties = mapOf(
                    "scriptId" to prop("STRING", "ID of the script/note to read (from LIVE PROJECT SNAPSHOT or get_timeline_state)"),
                    "offsetChars" to prop("INTEGER", "Character offset to start reading from (default 0)"),
                    "limitChars" to prop("INTEGER", "Max characters per page (default 24000, max 80000)"),
                ),
                required = listOf("scriptId"),
            ),
        )
        put(
            decl(
                name = "organize_script",
                description = "Analyze Markdown headings/sections of a saved script or restructure it (replace a named section, insert content after a section, or generate/update a Table of Contents at the top) without rewriting the whole file.",
                properties = mapOf(
                    "scriptId" to prop("STRING", "ID of the script/note to inspect or reorganize"),
                    "action" to prop(
                        "STRING",
                        "Organization action",
                        listOf("analyze_sections", "replace_section", "insert_after_section", "add_toc"),
                    ),
                    "sectionHeading" to prop("STRING", "Exact or partial Markdown heading text when replacing/inserting around a section"),
                    "newContent" to prop("STRING", "Markdown section body (or complete replacement heading+body) for replace_section / insert_after_section"),
                ),
                required = listOf("scriptId", "action"),
            ),
        )
        put(
            decl(
                name = "write_script",
                description = "Create, update, or append to an entry on the Scripts & Notes page (script, voiceover, captions supporting `MM:SS:FF == Text` and `[0.0s -> 2.5s] Text`, transcription, stt, web, note, or storyboard). For long scripts, pass `scriptId` with `append=true` to seamlessly add subsequent sections without stopping early.",
                properties = mapOf(
                    "scriptId" to prop("STRING", "Optional existing scriptId to update or append to"),
                    "title" to prop("STRING", "Specific title tailored to the user's video topic"),
                    "kind" to prop(
                        "STRING",
                        "Note category matching the Scripts & Notes page",
                        listOf("script", "voiceover", "captions", "transcription", "stt", "web", "note", "storyboard"),
                    ),
                    "body" to prop("STRING", "Complete markdown content: scene-by-scene script for 'script', clean spoken lines for 'voiceover', '`01:00:00 == Caption text`' or '`[0.0s -> 2.5s] Text`' cues for 'captions', facts+URLs for 'web'"),
                    "append" to prop("BOOLEAN", "If true, append `body` onto the existing scriptId (or matching title) instead of replacing previous sections"),
                    "importAsCaptions" to prop("BOOLEAN", "If true, also parse all caption cues onto the T1 timeline lane"),
                ),
                required = listOf("title", "body"),
            ),
        )
        put(
            decl(
                name = "import_script_captions",
                description = "Parse timed cues (`MM:SS:FF == caption text`, `[0.0s -> 2.5s]`, or SRT) from a saved scriptId or raw text directly onto Timeline lane T1.",
                properties = mapOf(
                    "scriptId" to prop("STRING", "Optional saved scriptId to import captions from"),
                    "text" to prop("STRING", "Optional raw caption sheet text if scriptId is not provided"),
                ),
            ),
        )
        put(
            decl(
                name = "delete_script",
                description = "Delete a script or note from the Scripts & Notes page by scriptId.",
                properties = mapOf(
                    "scriptId" to prop("STRING", "ID of the script/note to delete"),
                ),
                required = listOf("scriptId"),
            ),
        )
        put(
            decl(
                name = "web_search",
                description = "Search the live web for up-to-date facts, trends, product specs, tutorials, news, or references. Use autonomously whenever factual/current research helps answer or script accurately.",
                properties = mapOf(
                    "query" to prop("STRING", "Focused web search query"),
                    "maxResults" to prop("INTEGER", "Number of results to fetch (1..8, default 5)"),
                ),
                required = listOf("query"),
            ),
        )
        put(
            decl(
                name = "inspect_youtube_or_web",
                description = "Fetch public YouTube metadata/chapters/transcript or scrape a webpage URL for clean text, outbound page links, images, direct video/audio URLs, and social video links.",
                properties = mapOf(
                    "url" to prop("STRING", "Public http/https YouTube or webpage URL"),
                ),
                required = listOf("url"),
            ),
        )
        put(
            decl(
                name = "download_web_media",
                description = "Download a public scraped image, video, or audio URL directly into the project's offline Media Library and optionally add it onto the timeline.",
                properties = mapOf(
                    "url" to prop("STRING", "Direct public http/https media URL (from inspect_youtube_or_web images list or web result)"),
                    "name" to prop("STRING", "Short descriptive title for the saved asset"),
                    "kind" to prop("STRING", "Media kind hint", listOf("image", "video", "audio")),
                    "addToTimeline" to prop("BOOLEAN", "If true, immediately place the downloaded asset onto V1/OV/A1"),
                    "trackType" to prop("STRING", "Lane when addToTimeline is true", listOf("VIDEO", "OVERLAY", "AUDIO")),
                    "durationMs" to prop("INTEGER", "Clip duration in ms when placed on timeline (default 4000)"),
                ),
                required = listOf("url"),
            ),
        )
        put(
            decl(
                name = "capture_webpage_screenshot",
                description = "Render a real live screenshot (PNG) of a public webpage using Android's offscreen WebView, save it to the project Media Library, and optionally place it on the timeline for B-roll or evidence overlays.",
                properties = mapOf(
                    "url" to prop("STRING", "Public http/https webpage URL to screenshot"),
                    "name" to prop("STRING", "Optional clip/asset title"),
                    "widthPx" to prop("INTEGER", "Viewport width in px (480..1440, default 1080)"),
                    "heightPx" to prop("INTEGER", "Viewport height in px (480..2200, default 1920)"),
                    "scrollPercent" to prop("INTEGER", "Scroll depth before capture (0..95, default 0)"),
                    "addToTimeline" to prop("BOOLEAN", "If true, immediately add the screenshot onto the timeline (default true)"),
                    "trackType" to prop("STRING", "Lane when addToTimeline is true", listOf("VIDEO", "OVERLAY")),
                    "durationMs" to prop("INTEGER", "Clip duration in ms (default 4500)"),
                ),
                required = listOf("url"),
            ),
        )
        put(
            decl(
                name = "analyze_image",
                description = "Analyze a project image, downloaded photo, or webpage screenshot using Gemini Vision. Returns description, detected text, framing notes, and suggested crop margins (cropL/cropT/cropR/cropB 0..45%). Optionally applies the crop immediately.",
                properties = mapOf(
                    "clipId" to prop("STRING", "Optional timeline clip ID containing the image to inspect"),
                    "mediaId" to prop("STRING", "Optional project mediaLibrary item ID to inspect"),
                    "prompt" to prop("STRING", "What to inspect or how to frame/crop (e.g. 'crop tightly around the headline and photo, removing nav bar and ads')"),
                    "autoApplyCrop" to prop("BOOLEAN", "If true and clipId is provided/resolved, apply the recommended crop margins right away"),
                ),
            ),
        )
        put(
            decl(
                name = "set_cutout",
                description = "Apply or adjust background removal / chroma key / luma cutout on a video or overlay clip.",
                properties = mapOf(
                    "clipId" to prop("STRING", "Target clip ID (omit for selected clip)"),
                    "cutoutMode" to prop("STRING", "Cutout algorithm", listOf("none", "chroma", "luma", "remove_black")),
                    "cutoutColorHex" to prop("STRING", "Hex key color for chroma mode e.g. #00ff00"),
                    "threshold" to prop("NUMBER", "Sensitivity threshold (0.02..0.95)"),
                    "softness" to prop("NUMBER", "Edge feather softness (0.01..0.6)"),
                    "invert" to prop("BOOLEAN", "Invert keyed region"),
                ),
                required = listOf("cutoutMode"),
            ),
        )
        put(
            decl(
                name = "set_canvas_and_blend",
                description = "Configure the project canvas backdrop (none/checker/blur/color) and/or a clip's fitMode (fit/fill) & layer blendMode.",
                properties = mapOf(
                    "clipId" to prop("STRING", "Optional clip ID when updating fitMode or blendMode"),
                    "canvasMode" to prop("STRING", "Project backdrop mode", listOf("none", "checker", "blur", "color")),
                    "canvasColorHex" to prop("STRING", "Backdrop hex color when canvasMode is color"),
                    "canvasBlur" to prop("NUMBER", "Backdrop blur amount (0.0..1.0)"),
                    "fitMode" to prop("STRING", "Clip canvas framing", listOf("fit", "fill")),
                    "blendMode" to prop("STRING", "Layer compositing blend mode", listOf("normal", "multiply", "screen", "add", "lighten", "darken")),
                ),
            ),
        )
        put(
            decl(
                name = "set_audio_polish",
                description = "Enhance speech clarity, reduce noise, normalize loudness, or apply an audio FX preset on a clip.",
                properties = mapOf(
                    "clipId" to prop("STRING", "Target clip ID"),
                    "normLoudness" to prop("BOOLEAN", "Normalize audio loudness"),
                    "denoiseAmount" to prop("NUMBER", "Background noise reduction (0.0..1.0)"),
                    "enhanceVoiceAmount" to prop("NUMBER", "Vocal clarity boost (0.0..1.0)"),
                    "audioFxPreset" to prop("STRING", "Audio preset", listOf("none", "eq_voice", "compressor", "deess", "bass_boost", "treble", "reverb")),
                ),
            ),
        )
        put(
            decl(
                name = "generate_tts_voiceover",
                description = "Synthesize natural offline neural or cloned voiceover speech (.wav) into the project Media Library and Audio track A1. Set waitForCompletion=false to run in the background while continuing other edits.",
                properties = mapOf(
                    "text" to prop("STRING", "Clean spoken narration text (no markdown headers or stage brackets)"),
                    "title" to prop("STRING", "Voiceover clip & asset name"),
                    "voiceProfileId" to prop("STRING", "Optional voice clone profile ID"),
                    "ttsModelId" to prop("STRING", "Optional engine ID e.g. android_tts, kokoro-82m-onnx, piper-en-us-lessac, pocket-tts-clone"),
                    "addToTimeline" to prop("BOOLEAN", "Add generated audio onto A1 (default true)"),
                    "startTimeMs" to prop("INTEGER", "Optional timeline start position in ms"),
                    "waitForCompletion" to prop("BOOLEAN", "If true (default), wait for synthesis; if false, returns a background jobId"),
                ),
                required = listOf("text"),
            ),
        )
        put(
            decl(
                name = "generate_auto_captions",
                description = "Generate synchronized captions from script text or voiceover, save as a `captions` script (formatted `MM:SS:FF == Text`), and optionally add onto Timeline lane T1.",
                properties = mapOf(
                    "sourceText" to prop("STRING", "Topic, script, or voiceover copy to time into captions"),
                    "language" to prop("STRING", "Caption language e.g. English, Spanish"),
                    "direction" to prop("STRING", "Optional pacing or style direction"),
                    "targetDurationSec" to prop("NUMBER", "Total target duration in seconds"),
                    "importToTimeline" to prop("BOOLEAN", "Also add generated cues onto Timeline lane T1 (default true)"),
                ),
                required = listOf("sourceText"),
            ),
        )
        put(
            decl(
                name = "generate_ai_image",
                description = "Generate a custom AI visual, poster, or B-roll artwork, save to the Media Library, and optionally place it onto the timeline. Supports waitForCompletion=false for parallel execution.",
                properties = mapOf(
                    "prompt" to prop("STRING", "Detailed visual generation prompt"),
                    "title" to prop("STRING", "Asset / clip title"),
                    "aspectRatio" to prop("STRING", "Target aspect ratio", listOf("16:9", "9:16", "1:1", "4:5")),
                    "addToTimeline" to prop("BOOLEAN", "Place generated image onto timeline (default true)"),
                    "trackType" to prop("STRING", "Timeline track when added", listOf("VIDEO", "OVERLAY")),
                    "durationMs" to prop("INTEGER", "Clip duration in ms (default 4000)"),
                    "waitForCompletion" to prop("BOOLEAN", "Wait for image completion (default true) or run in background"),
                ),
                required = listOf("prompt"),
            ),
        )
        put(
            decl(
                name = "social_download_media",
                description = "Inspect or download real social media videos (.mp4), extracted audio (m4a/mp3/opus), and subtitles from YouTube, TikTok, Instagram, X/Twitter, Reddit, Vimeo, or direct media URLs using the built-in yt-dlp Social Downloader. Can import directly onto timeline & run in background.",
                properties = mapOf(
                    "action" to prop("STRING", "Action mode", listOf("inspect", "download")),
                    "url" to prop("STRING", "Public social post or direct video/audio URL"),
                    "mode" to prop("STRING", "Download video (.mp4) or extract audio", listOf("video", "audio")),
                    "quality" to prop("STRING", "Preferred video height", listOf("best", "1080", "720", "480", "360")),
                    "audioFormat" to prop("STRING", "Audio format when mode is audio", listOf("m4a", "mp3", "opus")),
                    "downloadSubtitles" to prop("BOOLEAN", "Also fetch and import subtitles when available"),
                    "autoImportToTimeline" to prop("BOOLEAN", "Automatically add downloaded .mp4/audio and subtitles onto project timeline (default true)"),
                    "targetLane" to prop("STRING", "Optional timeline lane override e.g. V1, OV, A1"),
                    "waitForCompletion" to prop("BOOLEAN", "Wait up to 90s for download (default true), or false to continue other work and check later via wait_for_jobs"),
                ),
                required = listOf("url"),
            ),
        )
        put(
            decl(
                name = "wait_for_jobs",
                description = "Wait for one or more running background studio jobs (social downloads, TTS voiceover, AI image generation) launched earlier with waitForCompletion=false, and return their finished clipId/mediaId/file paths.",
                properties = mapOf(
                    "jobIds" to prop("STRING", "Comma-separated job IDs to wait for (leave empty to wait for all active jobs in this project)"),
                    "timeoutSec" to prop("INTEGER", "Max seconds to wait (default 60, max 180)"),
                ),
            ),
        )
        put(
            decl(
                name = "open_social_downloader",
                description = "Open the in-app Social Video & Audio Downloader modal pre-filled with a link and mode so the user can pick formats/qualities interactively or inspect subtitle tracks.",
                properties = mapOf(
                    "url" to prop("STRING", "Public social post or media URL to pre-fill in the Social Downloader modal"),
                    "mode" to prop("STRING", "Preferred tab/mode", listOf("video", "audio")),
                    "reason" to prop("STRING", "Optional short note shown in tool status"),
                ),
                required = listOf("url"),
            ),
        )
        put(
            decl(
                name = "run_evals",
                description = "Run comprehensive quality evaluations (evals) across the project: timeline continuity (gaps/overlaps), audio mix & normalization, T1 caption coverage & unimported MM:SS:FF == cues, broken local media URIs, and framing/crops. Returns scores (0..100) and actionable issues so you can inspect and fix them.",
                properties = mapOf(
                    "scope" to prop("STRING", "Eval scope", listOf("all", "timeline", "audio", "captions", "media", "scripts")),
                    "strict" to prop("BOOLEAN", "If true, also flag optional polish opportunities like missing fades or FX"),
                ),
            ),
        )
        put(
            decl(
                name = "open_export",
                description = "Open the on-device MP4 Export dialog so the user can render, save to gallery, or share their video.",
                properties = mapOf(
                    "note" to prop("STRING", "Optional short export recommendation (e.g. 1080p 30fps)"),
                ),
            ),
        )
        put(
            decl(
                name = "ask_user_input",
                description = "Present an interactive option-selection poll with 1 to 10 questions (never numeric/star ratings!) to pick creative, editing, or style options. Set multiSelect=true for checkbox multi-select or false for single choice. Calling this pauses the loop until the user submits.",
                properties = mapOf(
                    "questions" to JSONObject().apply {
                        put("type", "ARRAY")
                        put("description", "Array of 1 to 10 structured planning questions tailored to this project.")
                        put(
                            "items",
                            JSONObject().apply {
                                put("type", "OBJECT")
                                put(
                                    "properties",
                                    JSONObject()
                                        .put("question", prop("STRING", "Clear, concise question text"))
                                        .put("multiSelect", prop("BOOLEAN", "Allow selecting multiple options for this question"))
                                        .put("allowCustom", prop("BOOLEAN", "Allow custom write-in text input (default true)"))
                                        .put(
                                            "options",
                                            JSONObject().apply {
                                                put("type", "ARRAY")
                                                put("description", "2 to 6 concrete options tailored to this question")
                                                put(
                                                    "items",
                                                    JSONObject().apply {
                                                        put("type", "OBJECT")
                                                        put(
                                                            "properties",
                                                            JSONObject()
                                                                .put("label", prop("STRING", "Short option label (under 7 words)"))
                                                                .put("detail", prop("STRING", "Brief 1-line explanation")),
                                                        )
                                                        put("required", JSONArray().put("label"))
                                                    },
                                                )
                                            },
                                        ),
                                )
                                put("required", JSONArray().put("question").put("options"))
                            },
                        )
                    },
                    "question" to prop("STRING", "Fallback single question if not using questions array"),
                    "options" to JSONObject().apply {
                        put("type", "ARRAY")
                        put("description", "Fallback options for single question")
                        put(
                            "items",
                            JSONObject().apply {
                                put("type", "OBJECT")
                                put(
                                    "properties",
                                    JSONObject()
                                        .put("label", prop("STRING", "Short option label (under 7 words)"))
                                        .put("detail", prop("STRING", "Brief 1-line explanation")),
                                )
                                put("required", JSONArray().put("label"))
                            },
                        )
                    },
                    "multiSelect" to prop("BOOLEAN", "Allow selecting multiple options (single-question fallback)"),
                    "allowCustom" to prop("BOOLEAN", "Allow custom write-in text input (default true)"),
                ),
            ),
        )
    }
}
