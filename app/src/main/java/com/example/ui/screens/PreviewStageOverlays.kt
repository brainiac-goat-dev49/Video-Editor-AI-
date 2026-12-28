package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TimelineClip
import com.example.data.TrackType
import com.example.ui.components.StudioIcons
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val OVERLAY_CYAN = Color(0xFF22D3EE)
private val OVERLAY_AMBER = Color(0xFFFACC15)
private val OVERLAY_MENU_BG = Color(0xFF0F1624)
private val OVERLAY_BORDER = Color(0x33FFFFFF)

val CANVAS_COLOR_SWATCHES = listOf(
    "#000000",
    "#0B1220",
    "#1E293B",
    "#FFFFFF",
    "#E2E8F0",
    "#0891B2",
    "#4F46E5",
    "#7C3AED",
    "#E11D48",
    "#EA580C",
    "#16A34A",
    "#FACC15",
)

@Stable
class StageViewportState {
    var zoom by mutableFloatStateOf(1f)
    var panX by mutableFloatStateOf(0f)
    var panY by mutableFloatStateOf(0f)

    val isFitted: Boolean
        get() = abs(zoom - 1f) < 0.02f && abs(panX) < 1f && abs(panY) < 1f

    fun reset() {
        zoom = 1f
        panX = 0f
        panY = 0f
    }

    fun applyZoomPan(zoomFactor: Float, panDelta: Offset, maxPanX: Float, maxPanY: Float) {
        val nextZoom = (zoom * zoomFactor).coerceIn(1f, 4f)
        zoom = nextZoom
        if (nextZoom <= 1.01f) {
            panX = 0f
            panY = 0f
        } else {
            val limX = (maxPanX * (nextZoom - 1f) * 0.65f).coerceAtLeast(40f)
            val limY = (maxPanY * (nextZoom - 1f) * 0.65f).coerceAtLeast(40f)
            panX = (panX + panDelta.x).coerceIn(-limX, limX)
            panY = (panY + panDelta.y).coerceIn(-limY, limY)
        }
    }
}

@Composable
fun rememberStageViewportState(): StageViewportState = remember { StageViewportState() }

data class StageSnapResult(
    val xPct: Float,
    val yPct: Float,
    val guideXPct: Float? = null,
    val guideYPct: Float? = null,
)

/**
 * Magnetic alignment snapping against stage center, rule-of-thirds edges, and sibling active clips.
 */
fun computeStageSnap(
    rawXPct: Float,
    rawYPct: Float,
    movingClipId: String,
    activeLayers: List<TimelineClip>,
    playheadMs: Long,
    thresholdPct: Float = 2.2f,
): StageSnapResult {
    val xTargets = mutableListOf(50f, 10f, 90f, 33.3f, 66.7f)
    val yTargets = mutableListOf(50f, 10f, 90f, 33.3f, 66.7f)
    activeLayers.forEach { other ->
        if (other.id != movingClipId) {
            val pose = interpolateClipKeyframes(other, playheadMs)
            xTargets.add(pose.x)
            yTargets.add(pose.y)
        }
    }

    var bestX = rawXPct
    var bestXDist = thresholdPct
    var guideX: Float? = null
    for (t in xTargets) {
        val d = abs(rawXPct - t)
        if (d < bestXDist) {
            bestXDist = d
            bestX = t
            guideX = t
        }
    }

    var bestY = rawYPct
    var bestYDist = thresholdPct
    var guideY: Float? = null
    for (t in yTargets) {
        val d = abs(rawYPct - t)
        if (d < bestYDist) {
            bestYDist = d
            bestY = t
            guideY = t
        }
    }

    return StageSnapResult(
        xPct = bestX,
        yPct = bestY,
        guideXPct = guideX,
        guideYPct = guideY,
    )
}

@Composable
fun StageSnapGuidesCanvas(
    guideXPct: Float?,
    guideYPct: Float?,
    modifier: Modifier = Modifier,
) {
    if (guideXPct == null && guideYPct == null) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        val strokeW = 1.3.dp.toPx()
        if (guideXPct != null) {
            val px = size.width * (guideXPct / 100f)
            drawLine(
                color = OVERLAY_CYAN.copy(alpha = 0.9f),
                start = Offset(px, 0f),
                end = Offset(px, size.height),
                strokeWidth = strokeW,
                pathEffect = dash,
            )
        }
        if (guideYPct != null) {
            val py = size.height * (guideYPct / 100f)
            drawLine(
                color = OVERLAY_CYAN.copy(alpha = 0.9f),
                start = Offset(0f, py),
                end = Offset(size.width, py),
                strokeWidth = strokeW,
                pathEffect = dash,
            )
        }
    }
}

@Composable
fun TransparencyCheckerCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val tile = 14.dp.toPx().coerceAtLeast(8f)
        val cols = (size.width / tile).toInt() + 1
        val rows = (size.height / tile).toInt() + 1
        val dark = Color(0xFF1E293B)
        val light = Color(0xFF334155)
        drawRect(color = dark, size = size)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if ((r + c) % 2 == 0) {
                    drawRect(
                        color = light,
                        topLeft = Offset(c * tile, r * tile),
                        size = Size(tile, tile),
                    )
                }
            }
        }
    }
}

/**
 * Concat-inspired rotated selection box with 4 corner scale grips, top rotation stem + handle
 * (snaps to 0° / ±90° / ±180°), live scale/angle badge, and locked-lane indicator.
 */
@Composable
fun StageTransformOverlay(
    clip: TimelineClip,
    playheadMs: Long,
    isLocked: Boolean,
    stageWPx: Float,
    stageHPx: Float,
    onTransformStart: () -> Unit,
    onTransformChange: (scale: Float?, rotation: Float?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pose = interpolateClipKeyframes(clip, playheadMs)
    val latestPose by rememberUpdatedState(pose)
    val latestClip by rememberUpdatedState(clip)

    val cx = stageWPx * (pose.x / 100f)
    val cy = stageHPx * (pose.y / 100f)
    val scaleFactor = (pose.scale / 100f).coerceIn(0.1f, 4f)
    val baseW = when (clip.trackType) {
        TrackType.TEXT -> stageWPx * 0.72f
        TrackType.OVERLAY -> stageWPx * 0.56f
        else -> stageWPx * 0.96f
    }
    val baseH = when (clip.trackType) {
        TrackType.TEXT -> (stageHPx * 0.22f).coerceAtLeast(56f)
        TrackType.OVERLAY -> stageHPx * 0.56f
        else -> stageHPx * 0.96f
    }
    val halfW = (baseW * scaleFactor * 0.5f).coerceIn(22f, stageWPx * 1.4f)
    val halfH = (baseH * scaleFactor * 0.5f).coerceIn(18f, stageHPx * 1.4f)
    val rad = pose.rotation * PI.toFloat() / 180f
    val cosR = cos(rad)
    val sinR = sin(rad)

    fun rotPt(lx: Float, ly: Float): Offset = Offset(
        x = cx + lx * cosR - ly * sinR,
        y = cy + lx * sinR + ly * cosR,
    )

    val tl = rotPt(-halfW, -halfH)
    val tr = rotPt(halfW, -halfH)
    val br = rotPt(halfW, halfH)
    val bl = rotPt(-halfW, halfH)
    val topMid = rotPt(0f, -halfH)
    val rotHandle = rotPt(0f, -halfH - 54f)

    var activeHudText by remember { mutableStateOf<String?>(null) }
    var startScale by remember { mutableFloatStateOf(100f) }
    var startDist by remember { mutableFloatStateOf(100f) }
    var startRot by remember { mutableFloatStateOf(0f) }
    var startAngleDeg by remember { mutableFloatStateOf(0f) }

    val borderCol = if (isLocked) OVERLAY_AMBER.copy(alpha = 0.85f) else OVERLAY_CYAN

    Box(modifier = modifier.fillMaxSize()) {
        // Box border & rotation stem
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dash = if (isLocked) PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f) else null
            val sw = 1.6.dp.toPx()
            drawLine(borderCol, tl, tr, sw, cap = StrokeCap.Round, pathEffect = dash)
            drawLine(borderCol, tr, br, sw, cap = StrokeCap.Round, pathEffect = dash)
            drawLine(borderCol, br, bl, sw, cap = StrokeCap.Round, pathEffect = dash)
            drawLine(borderCol, bl, tl, sw, cap = StrokeCap.Round, pathEffect = dash)
            if (!isLocked) {
                drawLine(OVERLAY_CYAN.copy(alpha = 0.9f), topMid, rotHandle, 1.5.dp.toPx())
            }
        }

        if (isLocked) {
            // Locked lane pill — no draggable handles
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xDD1E293B),
                border = BorderStroke(1.dp, OVERLAY_AMBER.copy(alpha = 0.8f)),
                modifier = Modifier.offset {
                    IntOffset(
                        x = (cx - 46f).roundToInt().coerceIn(8, (stageWPx - 100f).roundToInt().coerceAtLeast(8)),
                        y = (tl.y - 40f).roundToInt().coerceIn(8, (stageHPx - 36f).roundToInt().coerceAtLeast(8)),
                    )
                },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(StudioIcons.Lock, contentDescription = "Lane locked", tint = OVERLAY_AMBER, modifier = Modifier.size(11.dp))
                    Text("Locked", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OVERLAY_AMBER)
                }
            }
            return@Box
        }

        // 4 corner uniform-scale grips (48dp invisible hit area around crisp 12dp handle)
        val corners = listOf(tl, tr, br, bl)
        corners.forEachIndexed { idx, pt ->
            val latestPt by rememberUpdatedState(pt)
            val halfTouch = 24.dp
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (pt.x - halfTouch.toPx()).roundToInt(),
                            y = (pt.y - halfTouch.toPx()).roundToInt(),
                        )
                    }
                    .size(48.dp)
                    .pointerInput(clip.id, idx, stageWPx, stageHPx) {
                        var dragStartPt = Offset.Zero
                        var dragAccum = Offset.Zero
                        detectDragGestures(
                            onDragStart = {
                                val p = latestPose
                                startScale = p.scale.coerceIn(10f, 350f)
                                dragStartPt = latestPt
                                dragAccum = Offset.Zero
                                val c = Offset(stageWPx * (p.x / 100f), stageHPx * (p.y / 100f))
                                startDist = hypot(dragStartPt.x - c.x, dragStartPt.y - c.y).coerceAtLeast(20f)
                                onTransformStart()
                            },
                            onDragEnd = { activeHudText = null },
                            onDragCancel = { activeHudText = null },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragAccum += dragAmount
                                val p = latestPose
                                val c = Offset(stageWPx * (p.x / 100f), stageHPx * (p.y / 100f))
                                val cur = dragStartPt + dragAccum
                                val dist = hypot(cur.x - c.x, cur.y - c.y).coerceAtLeast(10f)
                                val newScale = (startScale * (dist / startDist)).coerceIn(15f, 350f)
                                activeHudText = "${newScale.roundToInt()}% · ${p.rotation.roundToInt()}°"
                                onTransformChange(newScale, null)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.dp, OVERLAY_CYAN, CircleShape),
                )
            }
        }

        // Top rotation handle (48dp touch area)
        val latestRotHandle by rememberUpdatedState(rotHandle)
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (rotHandle.x - 24.dp.toPx()).roundToInt(),
                        y = (rotHandle.y - 24.dp.toPx()).roundToInt(),
                    )
                }
                .size(48.dp)
                .pointerInput(clip.id, stageWPx, stageHPx) {
                    var dragStartPt = Offset.Zero
                    var dragAccum = Offset.Zero
                    detectDragGestures(
                        onDragStart = {
                            val p = latestPose
                            val c = Offset(stageWPx * (p.x / 100f), stageHPx * (p.y / 100f))
                            dragStartPt = latestRotHandle
                            dragAccum = Offset.Zero
                            startRot = p.rotation
                            startAngleDeg = atan2(dragStartPt.y - c.y, dragStartPt.x - c.x) * 180f / PI.toFloat()
                            onTransformStart()
                        },
                        onDragEnd = { activeHudText = null },
                        onDragCancel = { activeHudText = null },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragAccum += dragAmount
                            val p = latestPose
                            val c = Offset(stageWPx * (p.x / 100f), stageHPx * (p.y / 100f))
                            val cur = dragStartPt + dragAccum
                            val curAngle = atan2(cur.y - c.y, cur.x - c.x) * 180f / PI.toFloat()
                            var nextRot = startRot + (curAngle - startAngleDeg)
                            while (nextRot > 180f) nextRot -= 360f
                            while (nextRot < -180f) nextRot += 360f
                            val snapTargets = listOf(0f, 90f, -90f, 180f, -180f)
                            for (st in snapTargets) {
                                if (abs(nextRot - st) < 4.5f) {
                                    nextRot = if (st == -180f) 180f else st
                                    break
                                }
                            }
                            activeHudText = "${latestClip.let { p.scale.roundToInt() }}% · ${nextRot.roundToInt()}°"
                            onTransformChange(null, nextRot)
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0F172A))
                    .border(2.dp, OVERLAY_CYAN, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(Color.White))
            }
        }

        // Live scale & rotation pill HUD while dragging grips
        if (activeHudText != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xE6020617),
                border = BorderStroke(1.dp, OVERLAY_CYAN),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
            ) {
                Text(
                    text = activeHudText.orEmpty(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = OVERLAY_CYAN,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/**
 * Proportional aspect rectangle glyph used in the ratio picker chip and menu items.
 */
@Composable
fun AspectRatioGlyph(
    ratio: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(16.dp)) {
        val maxSide = size.minDimension - 2f
        val w: Float
        val h: Float
        if (ratio >= 1f) {
            w = maxSide
            h = (maxSide / ratio).coerceAtLeast(4f)
        } else {
            h = maxSide
            w = (maxSide * ratio).coerceAtLeast(4f)
        }
        drawRect(
            color = color,
            topLeft = Offset((size.width - w) / 2f, (size.height - h) / 2f),
            size = Size(w, h),
            style = Stroke(width = 1.6.dp.toPx()),
        )
    }
}

@Composable
fun PreviewRatioPicker(
    currentAspect: String,
    onSelectAspect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val activePreset = remember(currentAspect) {
        ED_ASPECTS.firstOrNull { it.key == currentAspect } ?: ED_ASPECTS.first()
    }
    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(8.dp),
            color = Color(0x80020617),
            border = BorderStroke(1.dp, OVERLAY_BORDER),
            modifier = Modifier.testTag("preview_ratio_picker"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                AspectRatioGlyph(ratio = activePreset.ratio, color = OVERLAY_CYAN, modifier = Modifier.size(13.dp))
                Text(
                    text = activePreset.key,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(OVERLAY_MENU_BG)
                .widthIn(min = 210.dp),
        ) {
            ED_ASPECTS.forEach { preset ->
                val selected = preset.key == currentAspect
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AspectRatioGlyph(
                                ratio = preset.ratio,
                                color = if (selected) OVERLAY_CYAN else Color(0xFF94A3B8),
                            )
                            Text(
                                text = preset.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (selected) OVERLAY_CYAN else Color(0xFFE2E8F0),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = preset.resolutionLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF94A3B8),
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectAspect(preset.key)
                    },
                )
            }
        }
    }
}

@Composable
fun PreviewCanvasBackdropButton(
    canvasMode: String,
    canvasColorHex: String,
    canvasBlur: Float,
    onChange: (mode: String, colorHex: String, blur: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val active = canvasMode != "none"
    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(8.dp),
            color = if (active) Color(0x550891B2) else Color(0x80020617),
            border = BorderStroke(1.dp, if (active) OVERLAY_CYAN else OVERLAY_BORDER),
            modifier = Modifier.testTag("preview_canvas_btn"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (canvasMode == "color") {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(parseCssColor(canvasColorHex, Color.Black))
                            .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                    )
                } else {
                    Icon(StudioIcons.Layers, contentDescription = "Canvas backdrop", tint = Color.White, modifier = Modifier.size(12.dp))
                }
                Text(
                    text = when (canvasMode) {
                        "checker" -> "Grid"
                        "blur" -> "Blur"
                        "color" -> "Color"
                        else -> "Canvas"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(OVERLAY_MENU_BG)
                .width(236.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "CANVAS BACKDROP",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    color = Color(0xFF94A3B8),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "none" to "Black",
                        "checker" to "Grid",
                        "blur" to "Blur",
                        "color" to "Color",
                    ).forEach { (key, label) ->
                        val on = canvasMode == key
                        Surface(
                            onClick = { onChange(key, canvasColorHex, canvasBlur) },
                            shape = RoundedCornerShape(7.dp),
                            color = if (on) OVERLAY_CYAN.copy(alpha = 0.22f) else Color(0xFF1E293B),
                            border = BorderStroke(1.dp, if (on) OVERLAY_CYAN else Color(0x22FFFFFF)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 6.dp),
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (on) OVERLAY_CYAN else Color(0xFFE2E8F0),
                                )
                            }
                        }
                    }
                }
                if (canvasMode == "blur") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Softness · ${(canvasBlur * 100f).roundToInt()}%",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFCBD5E1),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { b ->
                                val on = abs(canvasBlur - b) < 0.08f
                                Surface(
                                    onClick = { onChange("blur", canvasColorHex, b) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (on) OVERLAY_CYAN.copy(alpha = 0.22f) else Color(0xFF1E293B),
                                    border = BorderStroke(1.dp, if (on) OVERLAY_CYAN else Color.Transparent),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 5.dp)) {
                                        Text("${(b * 100).toInt()}%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
                if (canvasMode == "color") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CANVAS_COLOR_SWATCHES.chunked(6).forEach { rowHexes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                rowHexes.forEach { hex ->
                                    val selected = canvasColorHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(parseCssColor(hex, Color.Black))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) OVERLAY_CYAN else Color(0x44FFFFFF),
                                                shape = CircleShape,
                                            )
                                            .clickable { onChange("color", hex, canvasBlur) },
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}
