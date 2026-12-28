package com.example.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.TimelineClip
import com.example.data.TrackType
import com.example.ui.components.StudioIcons
import kotlin.math.cos
import kotlin.math.sin

data class AspectPreset(
    val key: String,
    val label: String,
    val ratio: Float,
    val widthPx: Int,
    val heightPx: Int,
) {
    val resolutionLabel: String get() = "$widthPx × $heightPx"
}

val ED_ASPECTS = listOf(
    AspectPreset("16:9", "16:9 Wide", 16f / 9f, 1920, 1080),
    AspectPreset("9:16", "9:16 Vertical", 9f / 16f, 1080, 1920),
    AspectPreset("1:1", "1:1 Square", 1f, 1080, 1080),
    AspectPreset("4:5", "4:5 Portrait", 4f / 5f, 1080, 1350),
    AspectPreset("3:4", "3:4 Classic", 3f / 4f, 1080, 1440),
    AspectPreset("4:3", "4:3 Standard", 4f / 3f, 1440, 1080),
    AspectPreset("21:9", "21:9 Cinema", 21f / 9f, 2560, 1080),
)

data class CropAspectPreset(
    val key: String,
    val label: String,
    val ratio: Float?,
)

val ED_CROP_ASPECTS = listOf(
    CropAspectPreset("custom", "Custom", null),
    CropAspectPreset("9:16", "9:16", 9f / 16f),
    CropAspectPreset("16:9", "16:9", 16f / 9f),
    CropAspectPreset("1:1", "1:1", 1f),
    CropAspectPreset("4:3", "4:3", 4f / 3f),
    CropAspectPreset("2:1", "2:1", 2f),
    CropAspectPreset("5.8:1", "5.8:1", 5.8f),
    CropAspectPreset("2.35:1", "2.35:1", 2.35f),
    CropAspectPreset("3:4", "3:4", 3f / 4f),
    CropAspectPreset("1.85:1", "1.85:1", 1.85f),
)

data class LibraryPreset(
    val name: String,
    val startHex: String,
    val endHex: String,
)

val ED_LIBRARY_PRESETS = listOf(
    LibraryPreset("Sunset", "#f97316", "#db2777"),
    LibraryPreset("Ocean", "#0ea5e9", "#6366f1"),
    LibraryPreset("Neon", "#22d3ee", "#a855f7"),
    LibraryPreset("Mono", "#475569", "#020617"),
)

data class EditorSubTool(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val isOverlay: Boolean = false,
    val danger: Boolean = false,
)

data class EditorToolDef(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val subs: List<EditorSubTool>,
)

/**
 * Concat-matched phone editor tool definitions & ordering (`phone/editor.slint:929-1188`),
 * keeping Video-Editor-AI's own sub-tools under every category.
 */
data class ConcatBarItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val danger: Boolean = false,
)

/** Nothing selected: Media -> Audio -> Text -> Effects -> Filters -> Adjust -> Transitions -> Captions -> Voiceover -> Canvas -> Project */
val CONCAT_EMPTY_BAR = listOf(
    ConcatBarItem("media", "Media", StudioIcons.Film),
    ConcatBarItem("audio", "Audio", StudioIcons.Music),
    ConcatBarItem("text", "Text", StudioIcons.Type),
    ConcatBarItem("effects", "Effects", StudioIcons.Spark),
    ConcatBarItem("filters", "Filters", StudioIcons.Rings),
    ConcatBarItem("adjust", "Adjust", StudioIcons.Sliders),
    ConcatBarItem("transitions", "Transitions", StudioIcons.Anim),
    ConcatBarItem("captions", "Captions", StudioIcons.Captions),
    ConcatBarItem("voiceover", "Voiceover", StudioIcons.Mic),
    ConcatBarItem("canvas", "Canvas", StudioIcons.Gauge),
    ConcatBarItem("project", "Project", StudioIcons.Info),
)

/** Clip selected: filtered by clip kind, matching Concat's exact order from `phone/editor.slint`. */
fun concatClipBarFor(clip: TimelineClip): List<ConcatBarItem> {
    val isVideo = clip.trackType == TrackType.VIDEO || clip.trackType == TrackType.OVERLAY
    val isAudio = clip.trackType == TrackType.AUDIO
    val isText = clip.trackType == TrackType.TEXT
    val isLayer = clip.trackType == TrackType.EFFECT || clip.trackType == TrackType.FILTER
    val isPicture = isVideo
    return buildList {
        add(ConcatBarItem("back", "Back", StudioIcons.ChevLeft))
        add(ConcatBarItem("split", "Split", StudioIcons.Split))
        add(ConcatBarItem("delete", "Delete", StudioIcons.Trash, danger = true))
        if (isPicture) {
            add(ConcatBarItem("edit", "Edit", StudioIcons.Move))
            add(ConcatBarItem("canvas", "Canvas", StudioIcons.Gauge))
            add(ConcatBarItem("crop", "Crop", StudioIcons.Crop))
            add(ConcatBarItem("blend", "Blend", StudioIcons.Eye))
        }
        if (isText) {
            add(ConcatBarItem("text", "Text", StudioIcons.Type))
            add(ConcatBarItem("blend", "Blend", StudioIcons.Eye))
        }
        if (isLayer) {
            add(ConcatBarItem("filters", "Filter", StudioIcons.Rings))
            add(ConcatBarItem("adjust", "Adjust", StudioIcons.Sliders))
            add(ConcatBarItem("effects", "Effects", StudioIcons.Spark))
        }
        if (isVideo || isAudio) {
            add(ConcatBarItem("speed", "Speed", StudioIcons.Clock))
            add(ConcatBarItem("audio", "Audio", StudioIcons.Volume))
            add(ConcatBarItem("audio_fx", "Audio FX", StudioIcons.Music))
        }
        if (isPicture) {
            add(ConcatBarItem("mask", "Mask", StudioIcons.Mask))
            add(ConcatBarItem("adjust", "Adjust", StudioIcons.Sliders))
            add(ConcatBarItem("quality", "Enhance", StudioIcons.Quality))
        }
        if (isPicture || isText) {
            add(ConcatBarItem("effects", "Effects", StudioIcons.Spark))
            add(ConcatBarItem("animation", "Animation", StudioIcons.Anim))
        }
        if (isPicture) {
            add(ConcatBarItem("filters", "Filters", StudioIcons.Rings))
            add(ConcatBarItem("transitions", "Transitions", StudioIcons.Anim))
        }
        add(ConcatBarItem("duplicate", "Duplicate", StudioIcons.Duplicate))
        if (isPicture) {
            add(ConcatBarItem("freeze", "Freeze", StudioIcons.Freeze))
        }
        if (isVideo || isAudio) {
            add(ConcatBarItem("reverse", "Reverse", StudioIcons.Reverse))
        }
        if (isPicture) {
            add(ConcatBarItem("mirror", "Mirror", StudioIcons.FlipH))
            add(ConcatBarItem("rotate", "Rotate", StudioIcons.RotateCw))
        }
        if (isAudio) {
            add(ConcatBarItem("captions", "Captions", StudioIcons.Captions))
        }
        if (isText) {
            add(ConcatBarItem("voiceover", "Speak", StudioIcons.Mic))
        }
        add(ConcatBarItem("more_actions", "More", StudioIcons.ChevUp))
    }
}

val ED_TOOLS = listOf(
    EditorToolDef(
        id = "edit",
        label = "Edit",
        icon = StudioIcons.Split,
        subs = listOf(
            EditorSubTool("split", "Split", StudioIcons.Split),
            EditorSubTool("transform", "Transform", StudioIcons.Move, isOverlay = true),
            EditorSubTool("opacity", "Blend", StudioIcons.Eye, isOverlay = true),
            EditorSubTool("crop", "Crop", StudioIcons.Crop, isOverlay = true),
            EditorSubTool("mask", "Cutout/Mask", StudioIcons.Mask, isOverlay = true),
            EditorSubTool("speed", "Speed", StudioIcons.Clock, isOverlay = true),
            EditorSubTool("volume", "Audio", StudioIcons.Volume, isOverlay = true),
            EditorSubTool("audio_fx", "Audio FX", StudioIcons.Music, isOverlay = true),
            EditorSubTool("animation", "Animation", StudioIcons.Anim, isOverlay = true),
            EditorSubTool("fx_presets", "Effects", StudioIcons.Spark, isOverlay = true),
            EditorSubTool("filter_presets", "Filters", StudioIcons.Rings, isOverlay = true),
            EditorSubTool("adjust_all", "Adjust", StudioIcons.Sliders, isOverlay = true),
            EditorSubTool("quality", "Enhance", StudioIcons.Quality, isOverlay = true),
            EditorSubTool("transitions", "Transitions", StudioIcons.Anim, isOverlay = true),
            EditorSubTool("duplicate", "Duplicate", StudioIcons.Duplicate),
            EditorSubTool("freeze", "Freeze", StudioIcons.Freeze, isOverlay = true),
            EditorSubTool("reverse", "Reverse", StudioIcons.Reverse, isOverlay = true),
            EditorSubTool("extract_audio", "Extract", StudioIcons.ExtractAudio),
            EditorSubTool("replace", "Replace", StudioIcons.Replace, isOverlay = true),
            EditorSubTool("keyframes", "Keyframes", StudioIcons.Keyframe, isOverlay = true),
            EditorSubTool("link_clip", "Link", StudioIcons.Link, isOverlay = true),
            EditorSubTool("add_vid_track", "+ Layer", StudioIcons.Plus),
            EditorSubTool("layers", "Layers", StudioIcons.Layers, isOverlay = true),
            EditorSubTool("delete", "Delete", StudioIcons.Trash, danger = true),
        ),
    ),
    EditorToolDef(
        id = "audio",
        label = "Audio",
        icon = StudioIcons.Music,
        subs = listOf(
            EditorSubTool("volume", "Volume & FX", StudioIcons.Volume, isOverlay = true),
            EditorSubTool("audio_fx", "Audio FX", StudioIcons.Sliders, isOverlay = true),
            EditorSubTool("fade", "Fade", StudioIcons.Fade, isOverlay = true),
            EditorSubTool("voiceover", "Speak / Clone", StudioIcons.Mic, isOverlay = true),
            EditorSubTool("upload_aud", "Upload", StudioIcons.Upload),
            EditorSubTool("extract_audio", "Extract", StudioIcons.ExtractAudio),
            EditorSubTool("mute_clip", "Mute", StudioIcons.VolumeOff),
            EditorSubTool("speed", "Speed", StudioIcons.Clock, isOverlay = true),
            EditorSubTool("keyframes", "Keyframes", StudioIcons.Keyframe, isOverlay = true),
            EditorSubTool("timing", "Timing", StudioIcons.Clock, isOverlay = true),
        ),
    ),
    EditorToolDef(
        id = "text",
        label = "Text",
        icon = StudioIcons.Type,
        subs = listOf(
            EditorSubTool("add_text", "Add Text", StudioIcons.Plus),
            EditorSubTool("text_edit", "Edit Text", StudioIcons.Edit, isOverlay = true),
            EditorSubTool("text_style", "Style", StudioIcons.Spark, isOverlay = true),
            EditorSubTool("opacity", "Blend", StudioIcons.Eye, isOverlay = true),
            EditorSubTool("animation", "Animation", StudioIcons.Anim, isOverlay = true),
            EditorSubTool("transform", "Position", StudioIcons.Move, isOverlay = true),
            EditorSubTool("keyframes", "Keyframes", StudioIcons.Keyframe, isOverlay = true),
            EditorSubTool("timing", "Timing", StudioIcons.Clock, isOverlay = true),
        ),
    ),
    EditorToolDef(
        id = "effects",
        label = "Effects",
        icon = StudioIcons.Spark,
        subs = listOf(
            EditorSubTool("fx_presets", "Clip FX", StudioIcons.Spark, isOverlay = true),
            EditorSubTool("add_fx_clip", "Add FX Layer", StudioIcons.Plus),
            EditorSubTool("ai_frame", "AI Frame", StudioIcons.Image, isOverlay = true),
        ),
    ),
    EditorToolDef(
        id = "filters",
        label = "Filters",
        icon = StudioIcons.Rings,
        subs = listOf(
            EditorSubTool("filter_presets", "Presets", StudioIcons.Rings, isOverlay = true),
            EditorSubTool("add_filter_clip", "Add Filter", StudioIcons.Plus),
            EditorSubTool("adjust_all", "Adjust", StudioIcons.Sliders, isOverlay = true),
        ),
    ),
    EditorToolDef(
        id = "adjust",
        label = "Adjust",
        icon = StudioIcons.Sliders,
        subs = listOf(
            EditorSubTool("adjust_all", "Color Grade", StudioIcons.Sliders, isOverlay = true),
            EditorSubTool("opacity", "Blend", StudioIcons.Eye, isOverlay = true),
            EditorSubTool("reset_adj", "Reset", StudioIcons.Regen),
        ),
    ),
    EditorToolDef(
        id = "overlay",
        label = "Overlay",
        icon = StudioIcons.Layers,
        subs = listOf(
            EditorSubTool("media", "Overlay Media", StudioIcons.Film, isOverlay = true),
            EditorSubTool("library", "Library", StudioIcons.Image, isOverlay = true),
            EditorSubTool("upload_ov", "Upload Overlay", StudioIcons.Upload),
            EditorSubTool("ai_frame", "AI Image", StudioIcons.Spark, isOverlay = true),
            EditorSubTool("opacity", "Blend", StudioIcons.Eye, isOverlay = true),
            EditorSubTool("mask", "Cutout/Mask", StudioIcons.Mask, isOverlay = true),
            EditorSubTool("transform", "Transform", StudioIcons.Move, isOverlay = true),
            EditorSubTool("keyframes", "Keyframes", StudioIcons.Keyframe, isOverlay = true),
        ),
    ),
    EditorToolDef(
        id = "captions",
        label = "Captions",
        icon = StudioIcons.Captions,
        subs = listOf(
            EditorSubTool("add_cap", "Add Caption", StudioIcons.Plus),
            EditorSubTool("ai_captions", "AI Captions", StudioIcons.Spark, isOverlay = true),
            EditorSubTool("transcript", "Transcript", StudioIcons.File, isOverlay = true),
            EditorSubTool("text_style", "Style", StudioIcons.Type, isOverlay = true),
        ),
    ),
    EditorToolDef(
        id = "canvas",
        label = "Canvas",
        icon = StudioIcons.Gauge,
        subs = listOf(
            EditorSubTool("aspect", "Aspect Ratio", StudioIcons.Film, isOverlay = true),
            EditorSubTool("layers", "Layer Order", StudioIcons.Layers, isOverlay = true),
            EditorSubTool("transform", "Transform", StudioIcons.Move, isOverlay = true),
            EditorSubTool("project", "Project", StudioIcons.Info, isOverlay = true),
            EditorSubTool("safe", "Safe Area", StudioIcons.Filter),
            EditorSubTool("export", "Export Video", StudioIcons.Download),
        ),
    ),
)

fun findEditorTool(toolId: String?): EditorToolDef? = ED_TOOLS.firstOrNull { it.id == toolId }

fun findSubToolLabel(toolId: String?, subId: String?): String {
    val t = findEditorTool(toolId) ?: return subId.orEmpty()
    val s = t.subs.firstOrNull { it.id == subId }
    return if (s != null) "${t.label} · ${s.label}" else "${t.label} · ${subId.orEmpty()}"
}

data class FxPresetItem(
    val key: String,
    val label: String,
    val cats: List<String>,
    val c1: Long,
    val c2: Long,
)

val FX_TABS = listOf("Trending", "Black Friday", "Classic", "NEW", "Hits", "Party", "Motion", "3D", "Light", "Edits")
val FILTER_TABS = listOf("Trending", "Black Friday", "Classic", "NEW", "Hits", "Party", "Light", "Edits")

/** All 37 effects verbatim from ED_FX_LIST_V2 (app.js lines 6107-6145). */
val ED_FX_LIST_V2 = listOf(
    FxPresetItem("none", "None", FX_TABS, 0xFF1F2937, 0xFF111827),
    FxPresetItem("camfocus", "Camera Focus", listOf("Trending", "Classic"), 0xFF7DD3FC, 0xFF1E3A8A),
    FxPresetItem("videocam", "Video Cam", listOf("Trending", "Hits", "Black Friday"), 0xFFF59E0B, 0xFFDC2626),
    FxPresetItem("minizoom", "Mini Zoom", listOf("Trending", "Motion"), 0xFFFDA4AF, 0xFFBE185D),
    FxPresetItem("onoff", "On & Off", listOf("Trending", "Party"), 0xFF38BDF8, 0xFF6366F1),
    FxPresetItem("kinetic", "Kinetic Shots", listOf("Trending", "Hits"), 0xFFA5B4FC, 0xFF312E81),
    FxPresetItem("highlight", "Highlight", listOf("Light", "Edits"), 0xFFFEF3C7, 0xFFF59E0B),
    FxPresetItem("camerashake", "Camera Shake", listOf("Trending", "Motion"), 0xFF94A3B8, 0xFF334155),
    FxPresetItem("rollfilm", "Rolling Film", listOf("Classic", "Trending"), 0xFFD6B48C, 0xFF7C5A36),
    FxPresetItem("oldtv", "Old TV", listOf("Classic"), 0xFF6B7280, 0xFF111827),
    FxPresetItem("zoomlens", "Zoom Lens", listOf("Motion", "Trending"), 0xFF67E8F9, 0xFF0369A1),
    FxPresetItem("slowzooms", "Slow Zooms", listOf("Motion", "Light"), 0xFFBAE6FD, 0xFF1D4ED8),
    FxPresetItem("leak", "Leak 2", listOf("Light", "Party", "NEW"), 0xFFFDBA74, 0xFFEA580C),
    FxPresetItem("grim", "Grim Neo", listOf("Hits", "NEW"), 0xFF374151, 0xFF030712),
    FxPresetItem("noir", "Noir", listOf("Classic", "Trending"), 0xFF000000, 0xFF6B7280),
    FxPresetItem("sharpen", "Smart Sharpen", listOf("Edits", "Hits"), 0xFFE0F2FE, 0xFF0284C7),
    FxPresetItem("vintage", "Retro Cinema", listOf("Classic", "Trending"), 0xFFD97706, 0xFF78350F),
    FxPresetItem("beatzoom", "Beat Zoom", listOf("Motion", "Party", "Black Friday"), 0xFFF472B6, 0xFF9D174D),
    FxPresetItem("tunnelzoom", "Tunnel Zoom", listOf("Motion", "3D", "NEW"), 0xFF312E81, 0xFF000000),
    FxPresetItem("motionbg", "Motion BG", listOf("Motion"), 0xFF64748B, 0xFF0F172A),
    FxPresetItem("wobblyflash", "Wobbly Flash", listOf("Party", "Light"), 0xFFFEF9C3, 0xFFEAB308),
    FxPresetItem("flashshake", "Flash Shake", listOf("Party", "Motion"), 0xFFFDE68A, 0xFFB45309),
    FxPresetItem("shake", "Shake", listOf("Party", "Motion"), 0xFFCBD5E1, 0xFF475569),
    FxPresetItem("fade", "Fade", listOf("Light", "Classic"), 0xFF94A3B8, 0xFFF1F5F9),
    FxPresetItem("grain", "Grainy Crackle", listOf("Classic"), 0xFF78716C, 0xFF292524),
    FxPresetItem("chromatic", "Chromatic", listOf("Edits", "3D"), 0xFF22D3EE, 0xFFA855F7),
    FxPresetItem("slamzoom", "Slam Zoom", listOf("Motion", "Hits"), 0xFFF43F5E, 0xFF881337),
    FxPresetItem("pop", "Pop", listOf("Party", "Hits", "Black Friday"), 0xFFF59E0B, 0xFFEF4444),
    FxPresetItem("warm", "Warm", listOf("Light", "Trending"), 0xFFFDE68A, 0xFFB45309),
    FxPresetItem("cool", "Cool", listOf("Light"), 0xFF7DD3FC, 0xFF1E3A8A),
    FxPresetItem("glow", "Glow", listOf("Light", "Party", "Black Friday"), 0xFF67E8F9, 0xFFC4B5FD),
    FxPresetItem("blur", "Blur", listOf("Light"), 0xFF334155, 0xFFA5B4FC),
    FxPresetItem("cinematic", "Cinematic", listOf("Classic", "Trending"), 0xFF1E293B, 0xFF0F766E),
    FxPresetItem("vivid", "Vivid", listOf("Edits", "Party"), 0xFF4ADE80, 0xFF166534),
    FxPresetItem("glitch", "Glitch", listOf("3D", "Edits"), 0xFF22D3EE, 0xFFE879F9),
    FxPresetItem("disco", "Disco", listOf("Party", "NEW"), 0xFFF0ABFC, 0xFF7C3AED),
    FxPresetItem("partyflash", "Party Flash", listOf("Party", "Light"), 0xFFFDE047, 0xFFDB2777),
)

/** All 13 filters verbatim from ED_FILTER_LIST_V2 (app.js lines 6146-6160). */
val ED_FILTER_LIST_V2 = listOf(
    FxPresetItem("none", "None", FILTER_TABS, 0xFF1F2937, 0xFF111827),
    FxPresetItem("cinematic", "Cinematic", listOf("Trending", "Classic"), 0xFF1E293B, 0xFF0F766E),
    FxPresetItem("warm", "Warm", listOf("Light", "Trending"), 0xFFFDE68A, 0xFFB45309),
    FxPresetItem("cool", "Cool", listOf("Light"), 0xFF7DD3FC, 0xFF1E3A8A),
    FxPresetItem("pop", "Pop", listOf("Party", "Hits", "Black Friday"), 0xFFF59E0B, 0xFFEF4444),
    FxPresetItem("vivid", "Vivid", listOf("Edits", "Party"), 0xFF4ADE80, 0xFF166534),
    FxPresetItem("noir", "Noir", listOf("Classic", "Trending"), 0xFF000000, 0xFF6B7280),
    FxPresetItem("vintage", "Vintage", listOf("Classic"), 0xFFD97706, 0xFF78350F),
    FxPresetItem("fade", "Fade", listOf("Light", "Classic"), 0xFF94A3B8, 0xFFF1F5F9),
    FxPresetItem("leak", "Leak", listOf("Light", "Party", "NEW"), 0xFFFDBA74, 0xFFEA580C),
    FxPresetItem("grim", "Grim", listOf("Hits", "NEW"), 0xFF374151, 0xFF030712),
    FxPresetItem("highlight", "Highlight", listOf("Light", "Edits"), 0xFFFEF3C7, 0xFFF59E0B),
    FxPresetItem("camfocus", "Soft Focus", listOf("Light", "Classic"), 0xFF7DD3FC, 0xFF1E3A8A),
)

data class AdjParamDef(
    val id: String,
    val label: String,
    val min: Int,
    val max: Int,
    val tag: String? = null,
)

/** All 17 adjustment parameters verbatim from ED_ADJ_PARAMS (app.js lines 6249-6267). */
val ED_ADJ_PARAMS = listOf(
    AdjParamDef("brightness", "Brightness", -100, 100),
    AdjParamDef("contrast", "Contrast", -100, 100),
    AdjParamDef("saturation", "Saturation", -100, 100),
    AdjParamDef("brilliance", "Brilliance", -100, 100),
    AdjParamDef("sharpen", "Sharpen", -100, 100),
    AdjParamDef("clarity", "Clarity", -100, 100, tag = "Free"),
    AdjParamDef("hsl", "HSL", -100, 100),
    AdjParamDef("graphs", "Graphs", -100, 100),
    AdjParamDef("highlights", "Highlights", -100, 100),
    AdjParamDef("shadows", "Shadows", -100, 100),
    AdjParamDef("whites", "Whites", -100, 100),
    AdjParamDef("blacks", "Blacks", -100, 100),
    AdjParamDef("temp", "Temp", -100, 100),
    AdjParamDef("hue", "Hue", -180, 180),
    AdjParamDef("fade", "Fade", -100, 100),
    AdjParamDef("vignette", "Vignette", -100, 100),
    AdjParamDef("grain", "Grain", -100, 100),
)

fun adjGetValue(c: TimelineClip, id: String): Int = when (id) {
    "brightness" -> (c.brightness - 100).coerceIn(-100, 100)
    "contrast" -> (c.contrast - 100).coerceIn(-100, 100)
    "saturation" -> (c.saturate - 100).coerceIn(-100, 100)
    "brilliance" -> c.brilliance
    "sharpen" -> c.sharpen
    "clarity" -> c.clarity
    "graphs" -> c.graphs
    "highlights" -> c.highlights
    "shadows" -> c.shadows
    "whites" -> c.whites
    "blacks" -> c.blacks
    "temp" -> c.temp
    "hue" -> c.hueAdj
    "fade" -> c.fadeAdj
    "vignette" -> c.vignette
    "grain" -> c.grainAdj
    "hsl" -> c.hslH
    else -> 0
}

fun adjSetValue(c: TimelineClip, id: String, v: Int): TimelineClip = when (id) {
    "brightness" -> c.copy(brightness = 100 + v)
    "contrast" -> c.copy(contrast = 100 + v)
    "saturation" -> c.copy(saturate = 100 + v)
    "brilliance" -> c.copy(brilliance = v)
    "sharpen" -> c.copy(sharpen = v)
    "clarity" -> c.copy(clarity = v)
    "graphs" -> c.copy(graphs = v)
    "highlights" -> c.copy(highlights = v)
    "shadows" -> c.copy(shadows = v)
    "whites" -> c.copy(whites = v)
    "blacks" -> c.copy(blacks = v)
    "temp" -> c.copy(temp = v)
    "hue" -> c.copy(hueAdj = v)
    "fade" -> c.copy(fadeAdj = v)
    "vignette" -> c.copy(vignette = v)
    "grain" -> c.copy(grainAdj = v)
    else -> c
}

fun adjIsModified(c: TimelineClip, id: String): Boolean = if (id == "hsl") {
    c.hslH != 0 || c.hslS != 0 || c.hslL != 0
} else {
    adjGetValue(c, id) != 0
}

val TEXT_COLOR_SWATCHES = listOf("#ffffff", "#fde047", "#38bdf8", "#f472b6", "#4ade80", "#000000")

val TEXT_BG_PRESETS = listOf(
    "None" to "",
    "Dark" to "rgba(2,6,23,.75)",
    "Indigo" to "rgba(79,70,229,.88)",
    "Yellow" to "#facc15",
)

data class AnimPresetItem(
    val key: String,
    val label: String,
    val glyph: String,
    val cats: List<String>,
    val c1: Long,
    val c2: Long,
)

val ANIM_TABS = listOf("Trending", "Basic", "Light", "Glitch", "3D", "Motion")

val ED_ANIMATIONS = listOf(
    AnimPresetItem("none", "None", "⊘", ANIM_TABS, 0xFF1F2937, 0xFF111827),
    AnimPresetItem("fade_in", "Fade", "◐", listOf("Trending", "Basic", "Light"), 0xFF334155, 0xFF0F172A),
    AnimPresetItem("zoom_in", "Zoom In", "⊕", listOf("Trending", "Basic", "Motion"), 0xFF0EA5E9, 0xFF1E3A8A),
    AnimPresetItem("zoom_out", "Zoom Out", "⊖", listOf("Trending", "Basic", "Motion"), 0xFF0284C7, 0xFF312E81),
    AnimPresetItem("pop", "Pop", "✦", listOf("Trending", "Basic"), 0xFFF59E0B, 0xFFBE185D),
    AnimPresetItem("slide_up", "Slide Up", "↑", listOf("Trending", "Basic", "Motion"), 0xFF6366F1, 0xFF1E1B4B),
    AnimPresetItem("slide_down", "Slide Down", "↓", listOf("Basic", "Motion"), 0xFF4F46E5, 0xFF0F172A),
    AnimPresetItem("slide_left", "Slide Left", "←", listOf("Trending", "Basic", "Motion"), 0xFF0D9488, 0xFF164E63),
    AnimPresetItem("slide_right", "Slide Right", "→", listOf("Basic", "Motion"), 0xFF14B8A6, 0xFF1E293B),
    AnimPresetItem("flash", "Flash", "⚡", listOf("Trending", "Light"), 0xFFFDE047, 0xFFB45309),
    AnimPresetItem("bounce", "Bounce", "⤴", listOf("Trending", "Motion"), 0xFFEC4899, 0xFF6D28D9),
    AnimPresetItem("shake", "Shake", "⇄", listOf("Trending", "Motion", "Glitch"), 0xFF64748B, 0xFF1E293B),
    AnimPresetItem("pulse", "Pulse", "◉", listOf("Light", "Motion"), 0xFF22D3EE, 0xFF2563EB),
    AnimPresetItem("spin", "Spin", "↻", listOf("Trending", "3D", "Motion"), 0xFFA855F7, 0xFF1E1B4B),
    AnimPresetItem("swing", "Swing", "∿", listOf("Motion", "3D"), 0xFF38BDF8, 0xFF0F766E),
    AnimPresetItem("drop", "Drop", "⤓", listOf("Motion", "Basic"), 0xFFF97316, 0xFF7C2D12),
    AnimPresetItem("blur_in", "Focus", "◎", listOf("Trending", "Light"), 0xFF7DD3FC, 0xFF1E3A8A),
    AnimPresetItem("glitch_in", "Glitch", "▤", listOf("Trending", "Glitch", "3D"), 0xFF22D3EE, 0xFFE879F9),
    AnimPresetItem("flip_x", "Flip 3D", "⇆", listOf("3D", "Motion"), 0xFF818CF8, 0xFF0F172A),
    AnimPresetItem("flip_y", "Tilt 3D", "⇅", listOf("3D", "Motion"), 0xFFC084FC, 0xFF1E1B4B),
    AnimPresetItem("rotate_zoom", "Vortex", "⟳", listOf("3D", "Trending", "Motion"), 0xFFFB7185, 0xFF4C1D95),
    AnimPresetItem("wipe_left", "Wipe L", "◧", listOf("Basic", "Motion"), 0xFF10B981, 0xFF064E3B),
    AnimPresetItem("wipe_up", "Wipe Up", "⬒", listOf("Basic", "Light"), 0xFF06B6D4, 0xFF164E63),
    AnimPresetItem("typewriter", "Type", "▏", listOf("Basic", "Glitch"), 0xFFE2E8F0, 0xFF334155),
)

val ANIMATION_PRESETS = ED_ANIMATIONS.map { it.key }
val MASK_PRESETS = listOf("none", "circle", "rounded", "split_h", "split_v", "mirror", "filmstrip", "diagonal", "diamond", "heart", "star")
val QUALITY_PRESETS = listOf("Standard (720p)", "Full HD (1080p)", "Ultra HD (4K)", "Denoise + Sharpen")

fun parseCssColor(raw: String, fallback: Color = Color.Transparent): Color {
    if (raw.isBlank()) return fallback
    if (raw.startsWith("rgba(") && raw.endsWith(")")) {
        val parts = raw.removePrefix("rgba(").removeSuffix(")").split(",").map { it.trim() }
        if (parts.size == 4) {
            val r = (parts[0].toIntOrNull() ?: 0).coerceIn(0, 255)
            val g = (parts[1].toIntOrNull() ?: 0).coerceIn(0, 255)
            val b = (parts[2].toIntOrNull() ?: 0).coerceIn(0, 255)
            val a = (parts[3].toFloatOrNull() ?: 1f).coerceIn(0f, 1f)
            return Color(red = r / 255f, green = g / 255f, blue = b / 255f, alpha = a)
        }
    }
    return runCatching { Color(android.graphics.Color.parseColor(raw)) }.getOrDefault(fallback)
}

/**
 * Builds a Compose ColorMatrix combining clip color adjustments and active FX/Filter preset.
 */
fun buildClipColorMatrix(clip: TimelineClip, fxOverride: String? = null): ColorMatrix {
    val activeFx = (fxOverride ?: clip.fx).lowercase()
    val rangeFactor = (clip.fxRange / 100f).coerceIn(0f, 1f)

    var bri = (clip.brightness / 100f) + (clip.brilliance + clip.highlights + clip.shadows * 0.6f + clip.whites * 0.5f - clip.blacks * 0.3f + clip.hslL) / 220f
    var con = (clip.contrast / 100f) + (clip.clarity + clip.sharpen + clip.graphs) / 280f
    var sat = (clip.saturate / 100f) + (clip.hslS) / 140f
    var hueDeg = (clip.hueAdj + clip.hslH).toFloat()
    var sepia = 0f
    val warmShift = clip.temp / 200f

    when (activeFx) {
        "pop" -> { sat *= 1f + 0.45f * rangeFactor; con *= 1f + 0.12f * rangeFactor }
        "noir", "bw" -> { sat *= 1f - rangeFactor; con *= 1f + 0.18f * rangeFactor }
        "warm" -> { sepia = 0.5f * rangeFactor; sat *= 1f + 0.35f * rangeFactor; con *= 1f + 0.05f * rangeFactor }
        "cool" -> { hueDeg -= 20f * rangeFactor; sat *= 1f + 0.3f * rangeFactor }
        "glow" -> { bri *= 1f + 0.18f * rangeFactor; sat *= 1f + 0.6f * rangeFactor }
        "fade" -> { bri *= 1f + 0.12f * rangeFactor; sat *= 1f - 0.3f * rangeFactor }
        "cinematic" -> { con *= 1f + 0.12f * rangeFactor; sat *= 1f + 0.08f * rangeFactor; bri *= 1f - 0.03f * rangeFactor }
        "vivid" -> { sat *= 1f + 0.8f * rangeFactor; con *= 1f + 0.15f * rangeFactor }
        "vintage", "rollfilm" -> { sepia = 0.45f * rangeFactor; sat *= 1f - 0.15f * rangeFactor; con *= 1f + 0.08f * rangeFactor }
        "glitch", "chromatic" -> { con *= 1f + 0.25f * rangeFactor; sat *= 1f + 0.4f * rangeFactor; hueDeg += 18f * rangeFactor }
        "videocam", "kinetic" -> { sat *= 1f + 0.4f * rangeFactor; con *= 1f + 0.24f * rangeFactor }
        "oldtv" -> { sepia = 0.3f * rangeFactor; sat *= 1f - 0.45f * rangeFactor; con *= 1f + 0.22f * rangeFactor }
        "leak" -> { sepia = 0.55f * rangeFactor; hueDeg -= 14f * rangeFactor; sat *= 1f + 0.55f * rangeFactor; bri *= 1f + 0.08f * rangeFactor }
        "grim" -> { sat *= 1f - 0.7f * rangeFactor; con *= 1f + 0.32f * rangeFactor; bri *= 1f - 0.14f * rangeFactor }
        "highlight" -> { bri *= 1f + 0.16f * rangeFactor; con *= 1f + 0.1f * rangeFactor }
        "grain" -> { sepia = 0.2f * rangeFactor; con *= 1f + 0.28f * rangeFactor; bri *= 1f - 0.06f * rangeFactor }
        "disco" -> { sat *= 1f + 0.3f * rangeFactor }
    }

    val m = ColorMatrix()
    // Saturation
    m.setToSaturation(sat.coerceIn(0f, 3f))

    // Contrast + brightness + temperature + fade
    val c = con.coerceIn(0.2f, 2.5f)
    val tOff = (1f - c) * 127.5f + (bri - 1f) * 160f + clip.fadeAdj * 0.45f
    val rScale = (1f + warmShift * 0.25f).coerceIn(0.6f, 1.4f)
    val bScale = (1f - warmShift * 0.25f).coerceIn(0.6f, 1.4f)
    val bc = ColorMatrix(
        floatArrayOf(
            c * rScale, 0f, 0f, 0f, tOff + warmShift * 18f,
            0f, c, 0f, 0f, tOff,
            0f, 0f, c * bScale, 0f, tOff - warmShift * 18f,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
    m.timesAssign(bc)

    if (sepia > 0.01f) {
        val inv = 1f - sepia
        val sepM = ColorMatrix(
            floatArrayOf(
                inv + 0.393f * sepia, 0.769f * sepia, 0.189f * sepia, 0f, 0f,
                0.349f * sepia, inv + 0.686f * sepia, 0.168f * sepia, 0f, 0f,
                0.272f * sepia, 0.534f * sepia, inv + 0.131f * sepia, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        m.timesAssign(sepM)
    }

    if (kotlin.math.abs(hueDeg) > 0.5f) {
        val rad = Math.toRadians(hueDeg.toDouble())
        val cosV = cos(rad).toFloat()
        val sinV = sin(rad).toFloat()
        val lumR = 0.213f
        val lumG = 0.715f
        val lumB = 0.072f
        val hM = ColorMatrix(
            floatArrayOf(
                lumR + cosV * (1 - lumR) + sinV * (-lumR), lumG + cosV * (-lumG) + sinV * (-lumG), lumB + cosV * (-lumB) + sinV * (1 - lumB), 0f, 0f,
                lumR + cosV * (-lumR) + sinV * 0.143f, lumG + cosV * (1 - lumG) + sinV * 0.140f, lumB + cosV * (-lumB) + sinV * (-0.283f), 0f, 0f,
                lumR + cosV * (-lumR) + sinV * (-(1 - lumR)), lumG + cosV * (-lumG) + sinV * lumG, lumB + cosV * (1 - lumB) + sinV * lumB, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        m.timesAssign(hM)
    }

    return m
}

data class KeyframePose(
    val x: Float,
    val y: Float,
    val scale: Float,
    val rotation: Float,
    val opacity: Float,
    val volume: Float,
)

/**
 * Smoothly interpolates clip transform, opacity, and volume across its sorted ClipKeyframes
 * at the given absolute timeline [playheadMs]. Shared by Preview Stage, Audio, and MP4 Export.
 */
fun interpolateClipKeyframes(clip: TimelineClip, playheadMs: Long): KeyframePose {
    val base = KeyframePose(
        x = clip.x,
        y = clip.y,
        scale = clip.scale,
        rotation = clip.rotation,
        opacity = clip.opacity,
        volume = clip.volume,
    )
    if (clip.keyframes.isEmpty()) return base
    val sorted = clip.keyframes.sortedBy { it.timeOffsetMs }
    val relMs = (playheadMs - clip.startTimeMs).coerceIn(0L, clip.durationMs.coerceAtLeast(1L))
    if (relMs <= sorted.first().timeOffsetMs) {
        val k = sorted.first()
        return KeyframePose(k.x, k.y, k.scale, k.rotation, k.opacity, k.volume)
    }
    if (relMs >= sorted.last().timeOffsetMs) {
        val k = sorted.last()
        return KeyframePose(k.x, k.y, k.scale, k.rotation, k.opacity, k.volume)
    }
    for (i in 0 until sorted.lastIndex) {
        val a = sorted[i]
        val b = sorted[i + 1]
        if (relMs in a.timeOffsetMs..b.timeOffsetMs) {
            val span = (b.timeOffsetMs - a.timeOffsetMs).coerceAtLeast(1L).toFloat()
            val tRaw = ((relMs - a.timeOffsetMs) / span).coerceIn(0f, 1f)
            // Smooth ease-in-out cubic curve
            val t = tRaw * tRaw * (3f - 2f * tRaw)
            return KeyframePose(
                x = a.x + (b.x - a.x) * t,
                y = a.y + (b.y - a.y) * t,
                scale = a.scale + (b.scale - a.scale) * t,
                rotation = a.rotation + (b.rotation - a.rotation) * t,
                opacity = a.opacity + (b.opacity - a.opacity) * t,
                volume = a.volume + (b.volume - a.volume) * t,
            )
        }
    }
    return base
}

