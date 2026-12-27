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
                description = "Read the full body of a saved script, voiceover, caption sheet, web note, or note by scriptId so you can revise or expand it section by section.",
                properties = mapOf(
                    "scriptId" to prop("STRING", "ID of the script/note to read (from LIVE PROJECT SNAPSHOT or get_timeline_state)"),
                ),
                required = listOf("scriptId"),
            ),
        )
        put(
            decl(
                name = "write_script",
                description = "Create or update a production-ready entry on the Scripts & Notes page (script, voiceover, captions formatted [0.0s -> 2.5s], transcription, stt, web, note, or storyboard). Pass scriptId to edit/expand an existing note section by section.",
                properties = mapOf(
                    "scriptId" to prop("STRING", "Optional existing scriptId to update instead of creating a duplicate"),
                    "title" to prop("STRING", "Specific title tailored to the user's video topic"),
                    "kind" to prop(
                        "STRING",
                        "Note category matching the Scripts & Notes page",
                        listOf("script", "voiceover", "captions", "transcription", "stt", "web", "note", "storyboard"),
                    ),
                    "body" to prop("STRING", "Complete markdown content: scene-by-scene script for 'script', clean spoken lines for 'voiceover', '[0.0s -> 2.5s] Text' cues for 'captions', facts+URLs for 'web'"),
                    "importAsCaptions" to prop("BOOLEAN", "If true, also parse lines onto the T1 caption lane"),
                ),
                required = listOf("title", "body"),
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
                description = "Fetch public YouTube metadata/chapters/transcript or scrape a webpage URL for clean text AND image/media URLs (B-roll candidates).",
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
                description = "Present an interactive planning poll with 1 to 10 questions (each with selectable options and optional custom write-in input) to align with the user on creative direction. Use 1 question for simple choices, or 2-10 questions when deeply planning a full video, script, or edit. Calling this pauses the loop until the user submits.",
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
