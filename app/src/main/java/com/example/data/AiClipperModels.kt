package com.example.data

import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

enum class ClipperStage {
    SETUP,
    ANALYZING,
    EDITOR,
}

data class ClipperSource(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val kind: String, // "video" | "image" | "youtube"
    val durationSec: Float,
    val uri: String,
    val thumbUri: String? = null,
    val youtubeId: String? = null,
    val youtubeUrl: String? = null,
)

data class ClipperMusicTrack(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val durationSec: Float,
    val uri: String,
)

data class ClipperClip(
    val id: String = UUID.randomUUID().toString(),
    val sourceId: String,
    val title: String,
    val trimStartSec: Float,
    val trimEndSec: Float,
    val mask: String = "none",
    val transition: String = "cut",
    val fx: String = "none",
    val speed: Float = 1.0f,
    val scale: Int = 100,
    val opacity: Float = 1.0f,
    val blendMode: String = "normal",
    val reason: String = "",
) {
    val effectiveDurationSec: Float
        get() {
            val sp = speed.coerceIn(0.1f, 100f)
            return max(0.3f, (trimEndSec - trimStartSec) / sp)
        }
}

data class ClipperFeatures(
    val masks: Boolean = true,
    val transitions: Boolean = true,
    val effects: Boolean = true,
    val speeds: Boolean = true,
    val beatSync: Boolean = true,
    val autoCaptions: Boolean = false,
) {
    fun enabledKeys(): List<String> = buildList {
        if (masks) add("masks")
        if (transitions) add("transitions")
        if (effects) add("effects")
        if (speeds) add("speeds")
        if (beatSync) add("beatsync")
        if (autoCaptions) add("captions")
    }
}

data class ClipperSnapshot(
    val clips: List<ClipperClip>,
    val selIdx: Int,
    val resolvedAspect: String,
)

data class ClipperSequenceResult(
    val clips: List<ClipperClip>,
    val directorNote: String,
    val recommendedAspect: String,
    val usedAi: Boolean,
)

val CLIPPER_STYLE_PRESETS = listOf(
    "customize" to "Customize",
    "vlog" to "Vlog",
    "montage" to "Montage",
    "talking_head" to "Talking head",
    "tutorial" to "Tutorial",
)

val CLIPPER_DURATION_OPTIONS = listOf("Auto", "0–30s", "30s–1min", "1min+", "3min+", "5min+")
val CLIPPER_EDIT_STYLE_OPTIONS = listOf("Auto", "Chronological", "Story-driven", "Speech-based")
val CLIPPER_ASPECT_OPTIONS = listOf("Auto", "16:9", "9:16", "1:1", "4:5")

val CLIPPER_MASK_OPTIONS = listOf(
    "none" to "None",
    "circle" to "Circle",
    "split" to "Split Horizontal",
    "filmstrip" to "Cinema 2.35:1",
    "diagonal" to "Diagonal Slash",
    "diamond" to "Diamond",
    "vignette" to "Vignette",
)

val CLIPPER_TRANSITION_OPTIONS = listOf(
    "cut" to "Hard Cut",
    "fade" to "Fade In",
    "flash" to "White Flash",
    "zoomIn" to "Whip Zoom",
    "slideLeft" to "Slide Push",
    "glitch" to "Glitch Pulse",
    "blur" to "Blur Dissolve",
)

val CLIPPER_FX_OPTIONS = listOf(
    "none" to "Natural",
    "noir" to "Noir B&W",
    "pop" to "Vibrant Pop",
    "warm" to "Warm Cinema",
    "cool" to "Cool Moody",
    "glow" to "Soft Glow",
    "fade" to "Film Fade",
    "blur" to "Dream Blur",
)

val CLIPPER_BLEND_OPTIONS = listOf(
    "normal" to "Normal",
    "screen" to "Screen",
    "multiply" to "Multiply",
    "overlay" to "Overlay",
    "lighten" to "Lighten",
    "darken" to "Darken",
)

val CLIPPER_SPEED_OPTIONS = listOf(
    0.5f to "0.5× Slow-Mo",
    0.75f to "0.75× Smooth",
    1.0f to "1.0× Normal",
    1.25f to "1.25× Crisp",
    1.5f to "1.5× Fast",
    2.0f to "2.0× Hyper",
    2.5f to "2.5× Ramp",
    3.0f to "3.0× Turbo",
)

val CLIPPER_CROP_OPTIONS = listOf(
    100 to "100% Fit",
    115 to "115% Tight",
    130 to "130% Punch-In",
    150 to "150% Close-Up",
    175 to "175% Extreme",
)

fun formatClipperMmSs(sec: Float): String {
    val s = max(0, sec.toInt())
    val m = s / 60
    val rem = s % 60
    return String.format(Locale.US, "%02d:%02d", m, rem)
}

fun formatClipperTenth(sec: Float): String {
    val clamped = max(0f, sec)
    val m = (clamped / 60f).toInt()
    val rem = clamped % 60f
    return String.format(Locale.US, "%02d:%04.1f", m, rem)
}

/** Smart local/offline fallback generator matching preset aesthetics and user feature toggles. */
fun buildLocalClipperSequence(
    sources: List<ClipperSource>,
    stylePreset: String,
    durationPref: String,
    aspect: String,
    autoArrange: Boolean,
    features: ClipperFeatures,
    reasonNote: String = "Generated locally using $stylePreset preset pacing.",
): ClipperSequenceResult {
    val maskPool = when (stylePreset) {
        "montage" -> listOf("none", "filmstrip", "diagonal", "vignette")
        "vlog" -> listOf("none", "vignette", "filmstrip")
        "talking_head" -> listOf("none", "vignette", "circle")
        "tutorial" -> listOf("none", "split", "filmstrip")
        else -> listOf("none", "filmstrip", "diamond", "vignette", "diagonal")
    }
    val transPool = when (stylePreset) {
        "montage" -> listOf("zoomIn", "flash", "slideLeft", "glitch", "cut")
        "vlog" -> listOf("fade", "cut", "slideLeft", "blur")
        "talking_head" -> listOf("cut", "fade", "zoomIn")
        else -> listOf("fade", "zoomIn", "flash", "slideLeft", "cut")
    }
    val fxPool = when (stylePreset) {
        "montage" -> listOf("pop", "warm", "noir", "cool")
        "vlog" -> listOf("warm", "pop", "glow")
        "talking_head" -> listOf("none", "warm", "cool")
        else -> listOf("none", "pop", "warm", "cool", "fade")
    }
    val speedPool = when (stylePreset) {
        "montage" -> listOf(1.25f, 1.5f, 0.75f, 2.0f)
        "vlog" -> listOf(1.0f, 1.25f, 1.0f)
        "talking_head" -> listOf(1.0f, 1.0f, 1.25f)
        else -> listOf(1.0f, 1.25f, 0.75f, 1.5f)
    }

    val orderedSources = if (autoArrange && sources.size > 2) {
        sources.sortedByDescending { if (it.kind == "video") it.durationSec else 1f }
    } else {
        sources
    }

    val clips = mutableListOf<ClipperClip>()
    val targetPerClip = when (durationPref) {
        "0–30s" -> 2.8f
        "30s–1min" -> 4.0f
        "1min+" -> 5.0f
        "3min+" -> 8.0f
        "5min+" -> 10.0f
        else -> 4.0f
    }

    orderedSources.forEachIndexed { idx, src ->
        val maxD = max(1f, src.durationSec)
        val segDur = min(maxD, targetPerClip)
        val start = if (maxD > segDur + 0.5f) ((maxD - segDur) * 0.25f) else 0f
        val end = min(maxD, max(start + 0.4f, start + segDur))
        clips.add(
            ClipperClip(
                sourceId = src.id,
                title = src.name.substringBeforeLast('.').take(28).ifBlank { "Clip ${idx + 1}" },
                trimStartSec = (start * 100).toInt() / 100f,
                trimEndSec = (end * 100).toInt() / 100f,
                mask = if (features.masks) maskPool[idx % maskPool.size] else "none",
                transition = if (features.transitions) transPool[idx % transPool.size] else "cut",
                fx = if (features.effects) fxPool[idx % fxPool.size] else "none",
                speed = if (features.speeds) speedPool[idx % speedPool.size] else 1.0f,
                scale = if (idx % 3 == 1) 115 else 100,
                reason = "Auto-selected highlight from ${src.name}",
            ),
        )
    }

    // If only 1 video source is long enough, split into dynamic highlight beats like CapCut AutoCut
    if (clips.size == 1 && orderedSources.first().durationSec >= 7f) {
        val s = orderedSources.first()
        val total = s.durationSec
        clips.clear()
        val count = if (total >= 20f) 4 else 3
        val step = total / count
        for (i in 0 until count) {
            val st = i * step
            val en = min(total, st + min(step, targetPerClip))
            clips.add(
                ClipperClip(
                    sourceId = s.id,
                    title = "Highlight ${i + 1}",
                    trimStartSec = (st * 100).toInt() / 100f,
                    trimEndSec = max(st + 0.5f, (en * 100).toInt() / 100f),
                    mask = if (features.masks) maskPool[i % maskPool.size] else "none",
                    transition = if (features.transitions) transPool[i % transPool.size] else "cut",
                    fx = if (features.effects) fxPool[i % fxPool.size] else "none",
                    speed = if (features.speeds) speedPool[i % speedPool.size] else 1.0f,
                    scale = if (i % 2 == 1) 115 else 100,
                    reason = "Beat section ${i + 1}",
                ),
            )
        }
    }

    val recAspect = if (aspect != "Auto") aspect else if (stylePreset == "vlog" || stylePreset == "montage") "9:16" else "16:9"
    return ClipperSequenceResult(
        clips = clips,
        directorNote = reasonNote,
        recommendedAspect = recAspect,
        usedAi = false,
    )
}
