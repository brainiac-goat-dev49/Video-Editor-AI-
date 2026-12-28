package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Exact 24x24 Lucide-style stroke icons copied path-for-path from index.html (ICONS map).
 */
private fun strokeIcon(
    name: String,
    strokePaths: List<String> = emptyList(),
    fillPaths: List<String> = emptyList(),
): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    val black = SolidColor(Color.Black)
    strokePaths.forEach { d ->
        builder.addPath(
            pathData = PathParser().parsePathString(d).toNodes(),
            fill = null,
            stroke = black,
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    fillPaths.forEach { d ->
        builder.addPath(
            pathData = PathParser().parsePathString(d).toNodes(),
            fill = black,
            stroke = null,
        )
    }
    return builder.build()
}

private fun circlePath(cx: Float, cy: Float, r: Float): String =
    "M${cx - r},$cy a$r,$r 0 1,0 ${r * 2},0 a$r,$r 0 1,0 -${r * 2},0"

private fun rectPath(x: Float, y: Float, w: Float, h: Float, r: Float): String =
    "M${x + r},$y h${w - 2 * r} a$r,$r 0 0 1 $r,$r v${h - 2 * r} a$r,$r 0 0 1 -$r,$r h-${w - 2 * r} a$r,$r 0 0 1 -$r,-$r v-${h - 2 * r} a$r,$r 0 0 1 $r,-$r z"

object StudioIcons {
    val Home: ImageVector by lazy {
        strokeIcon("home", listOf("M3 10.5 12 3l9 7.5", "M5 9.5V21h14V9.5"))
    }
    val Plus: ImageVector by lazy {
        strokeIcon("plus", listOf("M12 5v14M5 12h14"))
    }
    val Trash: ImageVector by lazy {
        strokeIcon("trash", listOf("M3 6h18", "M8 6V4h8v2", "M19 6l-1 14H6L5 6", "M10 11v6M14 11v6"))
    }
    val Sliders: ImageVector by lazy {
        strokeIcon(
            "sliders",
            listOf(
                "M4 6h9M17 6h3M4 12h3M11 12h9M4 18h11M19 18h1",
                circlePath(15f, 6f, 2f),
                circlePath(9f, 12f, 2f),
                circlePath(17f, 18f, 2f),
            ),
        )
    }
    val Search: ImageVector by lazy {
        strokeIcon("search", listOf(circlePath(11f, 11f, 7f), "m21 21-4.3-4.3"))
    }
    val Dots: ImageVector by lazy {
        strokeIcon(
            "dots",
            fillPaths = listOf(
                circlePath(5f, 12f, 1.6f),
                circlePath(12f, 12f, 1.6f),
                circlePath(19f, 12f, 1.6f),
            ),
        )
    }
    val X: ImageVector by lazy {
        strokeIcon("x", listOf("M18 6 6 18M6 6l12 12"))
    }
    val Check: ImageVector by lazy {
        strokeIcon("check", listOf("M20 6 9 17l-5-5"))
    }
    val Copy: ImageVector by lazy {
        strokeIcon("copy", listOf(rectPath(9f, 9f, 12f, 12f, 2f), "M5 15V5a2 2 0 0 1 2-2h10"))
    }
    val Regen: ImageVector by lazy {
        strokeIcon("regen", listOf("M21 12a9 9 0 1 1-2.6-6.4", "M21 3v6h-6"))
    }
    val Image: ImageVector by lazy {
        strokeIcon(
            "image",
            listOf(rectPath(3f, 3f, 18f, 18f, 2f), circlePath(9f, 9f, 2f), "m21 15-5-5L5 21"),
        )
    }
    val Film: ImageVector by lazy {
        strokeIcon(
            "film",
            listOf(
                rectPath(3f, 4f, 18f, 16f, 2f),
                "M7 4v16M17 4v16M3 9h4M3 15h4M17 9h4M17 15h4",
            ),
        )
    }
    val Mic: ImageVector by lazy {
        strokeIcon("mic", listOf("M9 6a3 3 0 0 1 6 0v5a3 3 0 0 1-6 0z", "M5 11a7 7 0 0 0 14 0M12 18v3"))
    }
    val File: ImageVector by lazy {
        strokeIcon(
            "file",
            listOf("M14 3H6a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V9z", "M14 3v6h6"),
        )
    }
    val Link: ImageVector by lazy {
        strokeIcon(
            "link",
            listOf(
                "M10 13a5 5 0 0 0 7.5.5l3-3a5 5 0 0 0-7-7l-1.7 1.7",
                "M14 11a5 5 0 0 0-7.5-.5l-3 3a5 5 0 0 0 7 7l1.7-1.7",
            ),
        )
    }
    val Back: ImageVector by lazy {
        strokeIcon("back", listOf("M19 12H5M12 19l-7-7 7-7"))
    }
    val Edit: ImageVector by lazy {
        strokeIcon("edit", listOf("M17 3a2.8 2.8 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5z"))
    }
    val Chat: ImageVector by lazy {
        strokeIcon("chat", listOf("M21 12a8 8 0 0 1-8 8H4l2-3a8 8 0 1 1 15-5z"))
    }
    val Type: ImageVector by lazy {
        strokeIcon("type", listOf("M4 7V5h16v2M12 5v14M9 19h6"))
    }
    val Split: ImageVector by lazy {
        strokeIcon(
            "split",
            listOf(
                circlePath(6f, 6f, 2.5f),
                circlePath(6f, 18f, 2.5f),
                "M20 4 8.2 15.8M20 20 8.2 8.2",
            ),
        )
    }
    val Spark: ImageVector by lazy {
        strokeIcon("spark", listOf("M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9z"))
    }
    val Folder: ImageVector by lazy {
        strokeIcon(
            "folder",
            listOf("M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"),
        )
    }
    val Info: ImageVector by lazy {
        strokeIcon("info", listOf(circlePath(12f, 12f, 9f), "M12 11v5M12 8h.01"))
    }
    val Bell: ImageVector by lazy {
        strokeIcon(
            "bell",
            listOf("M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9", "M13.7 21a2 2 0 0 1-3.4 0"),
        )
    }
    val User: ImageVector by lazy {
        strokeIcon("user", listOf(circlePath(12f, 8f, 4f), "M4 21a8 8 0 0 1 16 0"))
    }
    val Sun: ImageVector by lazy {
        strokeIcon(
            "sun",
            listOf(
                circlePath(12f, 12f, 4f),
                "M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4",
            ),
        )
    }
    val Moon: ImageVector by lazy {
        strokeIcon("moon", listOf("M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z"))
    }
    val Upload: ImageVector by lazy {
        strokeIcon("upload", listOf("M12 15V3M7 8l5-5 5 5M4 21h16"))
    }
    val Music: ImageVector by lazy {
        strokeIcon("music", listOf("M9 18V5l12-2v13", circlePath(6f, 18f, 3f), circlePath(18f, 16f, 3f)))
    }
    val ChevRight: ImageVector by lazy {
        strokeIcon("chevRight", listOf("m9 6 6 6-6 6"))
    }
    val ChevLeft: ImageVector by lazy {
        strokeIcon("chevLeft", listOf("m15 18-6-6 6-6"))
    }
    val ChevDown: ImageVector by lazy {
        strokeIcon("chevDown", listOf("m6 9 6 6 6-6"))
    }
    val ChevUp: ImageVector by lazy {
        strokeIcon("chevUp", listOf("m6 15 6-6 6 6"))
    }
    val Send: ImageVector by lazy {
        strokeIcon("send", listOf("M12 19V5M5 12l7-7 7 7"))
    }
    val Globe: ImageVector by lazy {
        strokeIcon(
            "globe",
            listOf(
                circlePath(12f, 12f, 9f),
                "M3 12h18M12 3a15 15 0 0 1 0 18M12 3a15 15 0 0 0 0 18",
            ),
        )
    }
    val Script: ImageVector by lazy {
        strokeIcon(
            "script",
            listOf(
                "M6 3h12a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H8l-4 2V5a2 2 0 0 1 2-2z",
                "M9 8h6M9 12h6M9 16h4",
            ),
        )
    }
    val Download: ImageVector by lazy {
        strokeIcon("download", listOf("M12 3v12M7 10l5 5 5-5M4 21h16"))
    }
    val Play: ImageVector by lazy {
        strokeIcon("play", fillPaths = listOf("M7 4.5v15l13-7.5z"))
    }
    val Pause: ImageVector by lazy {
        strokeIcon("pause", listOf("M9 5v14M15 5v14"))
    }
    val Undo: ImageVector by lazy {
        strokeIcon("undo", listOf("M9 14 4 9l5-5", "M4 9h10a6 6 0 0 1 0 12h-3"))
    }
    val Redo: ImageVector by lazy {
        strokeIcon("redo", listOf("m15 14 5-5-5-5", "M20 9H10a6 6 0 0 0 0 12h3"))
    }
    val ZoomIn: ImageVector by lazy {
        strokeIcon("zoomIn", listOf(circlePath(11f, 11f, 7f), "m21 21-4.3-4.3M11 8v6M8 11h6"))
    }
    val ZoomOut: ImageVector by lazy {
        strokeIcon("zoomOut", listOf(circlePath(11f, 11f, 7f), "m21 21-4.3-4.3M8 11h6"))
    }
    val Layers: ImageVector by lazy {
        strokeIcon(
            "layers",
            listOf(rectPath(3f, 3f, 12f, 12f, 2f), "M9 9h10a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H11a2 2 0 0 1-2-2z"),
        )
    }
    val Captions: ImageVector by lazy {
        strokeIcon(
            "captions",
            listOf(rectPath(3f, 5f, 18f, 14f, 2f), "M7 13h4M13 13h4M7 10h2M11 10h6"),
        )
    }
    val Rings: ImageVector by lazy {
        strokeIcon(
            "rings",
            listOf(
                circlePath(12f, 8f, 4f),
                circlePath(8.5f, 15f, 4f),
                circlePath(15.5f, 15f, 4f),
            ),
        )
    }
    val Eye: ImageVector by lazy {
        strokeIcon(
            "eye",
            listOf("M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7Z", circlePath(12f, 12f, 3f)),
        )
    }
    val EyeOff: ImageVector by lazy {
        strokeIcon(
            "eyeOff",
            listOf(
                "M9.9 4.2A10.7 10.7 0 0 1 12 4c6.5 0 10 8 10 8a18.5 18.5 0 0 1-2.5 3.6",
                "M6.6 6.6A18.3 18.3 0 0 0 2 12s3.5 8 10 8a10.4 10.4 0 0 0 5.4-1.6",
                "m2 2 20 20",
            ),
        )
    }
    val Clock: ImageVector by lazy {
        strokeIcon("clock", listOf(circlePath(12f, 12f, 9f), "M12 7v5l3 2"))
    }
    val Volume: ImageVector by lazy {
        strokeIcon("volume", listOf("M11 5 6 9H3v6h3l5 4z", "M15.5 8.5a5 5 0 0 1 0 7"))
    }
    val VolumeOff: ImageVector by lazy {
        strokeIcon("volumeOff", listOf("M11 5 6 9H3v6h3l5 4z", "m22 9-6 6M16 9l6 6"))
    }
    val Lock: ImageVector by lazy {
        strokeIcon("lock", listOf(rectPath(5f, 11f, 14f, 10f, 2f), "M8 11V7a4 4 0 0 1 8 0v4"))
    }
    val Unlock: ImageVector by lazy {
        strokeIcon("unlock", listOf(rectPath(5f, 11f, 14f, 10f, 2f), "M8 11V7a4 4 0 0 1 7.4-2"))
    }
    val Duplicate: ImageVector by lazy {
        strokeIcon("duplicate", listOf(rectPath(9f, 9f, 11f, 11f, 2f), "M5 15V6a2 2 0 0 1 2-2h9"))
    }
    val Filter: ImageVector by lazy {
        strokeIcon("filter", listOf("M4 5h16l-6 7v6l-4 2v-8z"))
    }
    val Gauge: ImageVector by lazy {
        strokeIcon("gauge", listOf("m12 14 4-4", "M3.3 19A10 10 0 1 1 20.7 19"))
    }
    val Move: ImageVector by lazy {
        strokeIcon("move", listOf("M5 9l-3 3 3 3M9 5l3-3 3 3M15 19l-3 3-3-3M19 9l3 3-3 3M2 12h20M12 2v20"))
    }
    val Anim: ImageVector by lazy {
        strokeIcon(
            "anim",
            listOf(
                circlePath(12f, 12f, 3.5f),
                "M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M19 5l-2 2M7 17l-2 2",
            ),
        )
    }
    val Crop: ImageVector by lazy {
        strokeIcon("crop", listOf("M6 2v14a2 2 0 0 0 2 2h14", "M2 6h14a2 2 0 0 1 2 2v14"))
    }
    val Replace: ImageVector by lazy {
        strokeIcon(
            "replace",
            listOf("M17 3l4 4-4 4", "M21 7H9a5 5 0 0 0-5 5", "M7 21l-4-4 4-4", "M3 17h12a5 5 0 0 0 5-5"),
        )
    }
    val Reverse: ImageVector by lazy {
        strokeIcon("reverse", listOf("M3 12a9 9 0 1 0 2.6-6.4", "M3 4v5h5"))
    }
    val Freeze: ImageVector by lazy {
        strokeIcon("freeze", listOf("M12 2v20M4 6l16 12M20 6L4 18"))
    }
    val Mask: ImageVector by lazy {
        strokeIcon(
            "mask",
            strokePaths = listOf(
                "M4 4h16v11a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4z",
                "M9 15c1 1.2 5 1.2 6 0",
            ),
            fillPaths = listOf(
                circlePath(9f, 10f, 1.2f),
                circlePath(15f, 10f, 1.2f),
            ),
        )
    }
    val Quality: ImageVector by lazy {
        strokeIcon(
            "quality",
            listOf("M12 2l2.9 6.3 6.9.8-5.1 4.7 1.4 6.8-6.1-3.4-6.1 3.4 1.4-6.8L2.2 9.1l6.9-.8z"),
        )
    }
    val Bookmark: ImageVector by lazy {
        strokeIcon("bookmark", listOf("M6 4a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v17l-6-4-6 4z"))
    }
    val BookmarkFill: ImageVector by lazy {
        strokeIcon("bookmarkFill", fillPaths = listOf("M6 4a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v17l-6-4-6 4z"))
    }
    val ExtractAudio: ImageVector by lazy {
        strokeIcon(
            "extractAudio",
            listOf("M4 10v4M8 7v10M12 4v16M16 8v8M20 11v2"),
        )
    }
    val RotateCw: ImageVector by lazy {
        strokeIcon("rotateCw", listOf("M21 12a9 9 0 1 1-2.6-6.4", "M21 4v5h-5"))
    }
    val FlipH: ImageVector by lazy {
        strokeIcon("flipH", listOf("M12 3v18", "M4 8l5 4-5 4z", "M20 8l-5 4 5 4z"))
    }
    val FlipV: ImageVector by lazy {
        strokeIcon("flipV", listOf("M3 12h18", "M8 4l4 5 4-5z", "M8 20l4-5 4 5z"))
    }
    val Contrast: ImageVector by lazy {
        strokeIcon(
            "contrast",
            strokePaths = listOf(circlePath(12f, 12f, 9f)),
            fillPaths = listOf("M12 3a9 9 0 0 1 0 18z"),
        )
    }
    val Droplet: ImageVector by lazy {
        strokeIcon("droplet", listOf("M12 3s6 6.8 6 11a6 6 0 0 1-12 0c0-4.2 6-11 6-11z"))
    }
    val Brilliance: ImageVector by lazy {
        strokeIcon(
            "brilliance",
            listOf(
                circlePath(12f, 12f, 5f),
                "M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M19 5l-2 2M7 17l-2 2",
            ),
            fillPaths = listOf("M12 7a5 5 0 0 1 0 10z"),
        )
    }
    val Triangle: ImageVector by lazy {
        strokeIcon("triangle", listOf("M12 4l9 16H3z"))
    }
    val Clarity: ImageVector by lazy {
        strokeIcon("clarity", listOf("M12 4l9 16H3z", "M12 4v16"))
    }
    val Curve: ImageVector by lazy {
        strokeIcon("curve", listOf(rectPath(4f, 4f, 16f, 16f, 2f), "M6 18c4 0 5-12 12-12"))
    }
    val Highlights: ImageVector by lazy {
        strokeIcon(
            "highlights",
            strokePaths = listOf(circlePath(12f, 12f, 8f), "M6 9h12M5 12h14"),
        )
    }
    val Shadows: ImageVector by lazy {
        strokeIcon(
            "shadows",
            strokePaths = listOf(circlePath(12f, 12f, 8f), "M5 12h14M6 15h12M8 18h8"),
        )
    }
    val Whites: ImageVector by lazy {
        strokeIcon("whites", listOf(rectPath(4f, 5f, 16f, 14f, 2f), "M8 15V9M12 15v-4M16 15v-6"))
    }
    val Blacks: ImageVector by lazy {
        strokeIcon("blacks", listOf(rectPath(4f, 5f, 16f, 14f, 2f), "M8 9v6M12 11v4M16 13v2"))
    }
    val Temp: ImageVector by lazy {
        strokeIcon("temp", listOf("M14 14.8V5a2 2 0 0 0-4 0v9.8a4 4 0 1 0 4 0z", "M12 10v5"))
    }
    val Hue: ImageVector by lazy {
        strokeIcon("hue", listOf(circlePath(12f, 12f, 9f), "M3 12h18", "M12 3a9 9 0 0 0 0 18", "M12 3a9 9 0 0 1 0 18"))
    }
    val Fade: ImageVector by lazy {
        strokeIcon(
            "fade",
            strokePaths = listOf(circlePath(12f, 12f, 8f), "M4 12h16M5.5 16h13"),
            fillPaths = listOf("M4 12a8 8 0 0 1 16 0z"),
        )
    }
    val Vignette: ImageVector by lazy {
        strokeIcon("vignette", listOf(rectPath(3f, 4f, 18f, 16f, 3f), circlePath(12f, 12f, 5f)))
    }
    val Grain: ImageVector by lazy {
        strokeIcon(
            "grain",
            strokePaths = listOf(circlePath(12f, 12f, 9f)),
            fillPaths = listOf(
                circlePath(9f, 9f, 1.1f),
                circlePath(15f, 9f, 1.1f),
                circlePath(12f, 12f, 1.1f),
                circlePath(9f, 15f, 1.1f),
                circlePath(15f, 15f, 1.1f),
                circlePath(12f, 7f, 0.9f),
                circlePath(12f, 17f, 0.9f),
            ),
        )
    }
    val Keyframe: ImageVector by lazy {
        strokeIcon("keyframe", listOf("M12 3l9 9-9 9-9-9z"))
    }
    val KeyframeFilled: ImageVector by lazy {
        strokeIcon(
            "keyframeFilled",
            strokePaths = listOf("M12 3l9 9-9 9-9-9z"),
            fillPaths = listOf("M12 3l9 9-9 9-9-9z"),
        )
    }
    val Share: ImageVector by lazy {
        strokeIcon(
            "share",
            listOf(
                circlePath(18f, 5f, 3f),
                circlePath(6f, 12f, 3f),
                circlePath(18f, 19f, 3f),
                "M8.59 13.51l6.83 3.98",
                "M15.41 6.51l-6.82 3.98",
            ),
        )
    }
    val SkipBack: ImageVector by lazy {
        strokeIcon(
            "skipBack",
            strokePaths = listOf("M19 20L9 12l10-8v16z", "M5 19V5"),
        )
    }
    val SkipForward: ImageVector by lazy {
        strokeIcon(
            "skipForward",
            strokePaths = listOf("M5 4l10 8-10 8V4z", "M19 5v14"),
        )
    }
    val StepBack: ImageVector by lazy {
        strokeIcon(
            "stepBack",
            strokePaths = listOf("M18 20L8 12l10-8v16z", "M6 6v12"),
        )
    }
    val StepForward: ImageVector by lazy {
        strokeIcon(
            "stepForward",
            strokePaths = listOf("M6 4l10 8-10 8V4z", "M18 6v12"),
        )
    }
    val FitView: ImageVector by lazy {
        strokeIcon(
            "fitView",
            strokePaths = listOf(
                "M8 3H5a2 2 0 0 0-2 2v3",
                "M21 8V5a2 2 0 0 0-2-2h-3",
                "M3 16v3a2 2 0 0 0 2 2h3",
                "M16 21h3a2 2 0 0 0 2-2v-3",
            ),
        )
    }
    val Camera: ImageVector by lazy {
        strokeIcon(
            "camera",
            strokePaths = listOf(
                "M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z",
                circlePath(12f, 13f, 4f),
            ),
        )
    }
}


