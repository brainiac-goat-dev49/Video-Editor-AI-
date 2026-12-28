package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.FilmstripThumbnailCache
import com.example.data.TimelineClip
import com.example.data.TrackType
import com.example.data.VideoProject
import com.example.data.displayThumbUri
import com.example.data.isVideoMedia
import com.example.ui.components.StudioIcons
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

data class TimelineLaneSpec(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val isAudio: Boolean = false,
    val isVideo: Boolean = false,
    val isExtraVideo: Boolean = false,
    val isOverlay: Boolean = false,
)

private val STAGE_PAD_L = 45.dp // Exact #edTlInner { padding-left: 45px } from index.html
private val RAIL_WIDTH = 60.dp
private val RULER_HEIGHT = 28.dp
private val ADD_ROW_HEIGHT = 34.dp
private val TIMELINE_PAD_L = 30.dp // Exact TIMELINE_PAD_L = 30 from index.html

/** Exact collapsed / expanded lane heights matching scratch/canvas/app.css lines 333-348 and 364-370. */
private fun laneTargetHeight(lane: TimelineLaneSpec, expanded: Boolean): Dp = when {
    lane.id == "V1" -> if (expanded) 86.dp else 48.dp
    lane.isOverlay -> if (expanded) 76.dp else 38.dp
    lane.isExtraVideo -> if (expanded) 82.dp else 44.dp
    lane.id == "A1" -> if (expanded) 72.dp else 38.dp
    lane.id == "T1" -> if (expanded) 66.dp else 34.dp
    lane.id == "FX" -> if (expanded) 60.dp else 32.dp
    lane.id == "ADJ" -> if (expanded) 60.dp else 32.dp
    else -> if (expanded) 66.dp else 36.dp
}

private fun laneAcceptsPlus(laneId: String): Boolean =
    laneId.isNotBlank() && laneId != "FX" && laneId != "ADJ"

/** Exact kind gradient matching app.css lines 400-406. */
private fun clipKindBrush(clip: TimelineClip): Brush {
    if (clip.gradientEndHex != null) {
        val c1 = parseCssColor(clip.colorHex, Color(0xFF312E81))
        val c2 = parseCssColor(clip.gradientEndHex, Color(0xFF4F46E5))
        return Brush.linearGradient(listOf(c1, c2))
    }
    val colors = when {
        clip.trackType == TrackType.OVERLAY || clip.trackId == "OV" -> listOf(Color(0xFF15803D), Color(0xFF22C55E))
        clip.trackType == TrackType.TEXT -> listOf(Color(0xFF5B21B6), Color(0xFF7C3AED))
        clip.trackType == TrackType.AUDIO -> listOf(Color(0xFF0F766E), Color(0xFF0D9488))
        clip.trackType == TrackType.EFFECT -> listOf(Color(0xFF4F46E5), Color(0xFF6366F1))
        clip.trackType == TrackType.FILTER -> listOf(Color(0xFFA21CAF), Color(0xFFD946EF))
        clip.mediaUri != null -> listOf(Color(0xFF1E293B), Color(0xFF334155))
        else -> listOf(Color(0xFF312E81), Color(0xFF4F46E5))
    }
    return Brush.linearGradient(colors)
}

/** Deterministic pseudo-waveform peaks mirroring edPeaks(c) for audio clips. */
private fun clipWaveformPeaks(clip: TimelineClip, count: Int): List<Float> {
    val seed = clip.id.hashCode().toDouble()
    return List(count.coerceIn(8, 48)) { idx ->
        val wave = abs(sin((idx * 0.65) + seed * 0.01) * 0.65 + sin(idx * 1.9 + seed * 0.03) * 0.35)
        (0.18f + wave.toFloat() * 0.78f).coerceIn(0.15f, 1f)
    }
}

private fun snapTimeMs(
    rawMs: Long,
    targets: List<Long>,
    toleranceMs: Long,
): Pair<Long, Long?> {
    var best = rawMs
    var bestDiff = toleranceMs
    var hit: Long? = null
    for (pt in targets) {
        val d = abs(pt - rawMs)
        if (d < bestDiff) {
            bestDiff = d
            best = pt
            hit = pt
        }
    }
    val rounded = ((best / 100.0).roundToLong() * 100L).coerceAtLeast(0L)
    return rounded to hit
}

private fun fmtRulerTime(sec: Float): String {
    val total = sec.coerceAtLeast(0f)
    val mins = (total / 60f).toInt()
    val s = (total % 60f).toInt()
    return String.format(Locale.US, "%02d:%02d", mins, s)
}

/**
 * Exact port of #edTimelineWrap / #edTlMainView / #edTrackRail / #edPlayheadEl / .edBlock / .edLaneQuickBar
 * from scratch/canvas/app.js and app.css:
 * - Fixed vertical white playhead pin with pentagon cap + scrubbing timecode badge
 * - Scroll lanes horizontally underneath the fixed playhead (scroll-to-scrub + auto-follow playback)
 * - Direct ruler drag scrubbing
 * - Expanding active lane & rail heights with left gradient indicator bar, V1 thumbnail, and lock/mute badges
 * - Floating .edLaneQuickBar Popup anchored directly beside the tapped lane cell
 * - Layer cards (.edBlock) with filmstrip thumbnails, audio waveforms, FX/speed tag, bottom-left label,
 *   dim-unselected logic, draggable left/right white trim handles, and snap-to-edge drag moving with cyan snap line
 * - Inline white .edTrackPlus button inside the active expanded lane right after the last clip
 * - Bottom dashed .edLaneAddRow to create extra video tracks (V2, V3...)
 */
@Composable
fun TimelineCanvas(
    project: VideoProject,
    laneList: List<TimelineLaneSpec>,
    activeLaneId: String,
    selectedClipId: String?,
    playheadMs: Long,
    isPlaying: Boolean,
    zoomPercent: Int,
    quickBarLaneId: String?,
    viewModel: EditorViewModel,
    onZoomPercentChange: (Int) -> Unit = { viewModel.setZoomPercent(it) },
    onSetQuickBarLane: (String?) -> Unit,
    onRenameLane: (TimelineLaneSpec) -> Unit,
    onOpenLaneSettings: (TimelineLaneSpec) -> Unit,
    onTriggerAddForLane: (String) -> Unit,
    onLaneSelectedSyncTool: (String) -> Unit,
    onRequestDeleteLane: (TimelineLaneSpec) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val laneHScroll = rememberScrollState()
    val laneVScroll = rememberScrollState()

    val clipsMaxEndMs = remember(project.clips) {
        project.clips.maxOfOrNull { it.startTimeMs + it.durationMs } ?: 0L
    }
    val totalMs = maxOf(9000L, project.durationMs, clipsMaxEndMs) // Exact 9s floor + live clips span
    val pxPerSecDp = 48f * (zoomPercent / 100f)
    val pxPerSecPx = with(density) { pxPerSecDp.dp.toPx() }
    val hasSel = selectedClipId != null

    var isScrubbing by remember { mutableStateOf(false) }
    var isProgrammaticScroll by remember { mutableStateOf(false) }
    var lastUserScrollEndMs by remember { mutableLongStateOf(0L) }
    var snapLineMs by remember { mutableStateOf<Long?>(null) }

    // Cross-lane drag & drop state (matching index.html:7914-7992)
    val laneTopYPx = remember { mutableStateMapOf<String, Float>() }
    val laneHeightPx = remember { mutableStateMapOf<String, Float>() }
    var draggingClipId by remember { mutableStateOf<String?>(null) }
    var dragSourceLaneId by remember { mutableStateOf<String?>(null) }
    var hoveredDropLaneId by remember { mutableStateOf<String?>(null) }

    fun resolveDropLaneAtRootY(rootY: Float): String? {
        for ((lid, top) in laneTopYPx) {
            val h = laneHeightPx[lid] ?: continue
            if (rootY >= top && rootY <= top + h) {
                return lid
            }
        }
        return null
    }

    // Ruler scrub drag state
    var rulerDragStartX by remember { mutableFloatStateOf(0f) }
    var rulerDragStartMs by remember { mutableLongStateOf(0L) }

    // Cover thumbnail for V1 rail cell (exact app.js line 5666)
    val coverClip = remember(project.clips) {
        project.clips.firstOrNull {
            it.trackId == "V1" && (it.displayThumbUri() != null || it.isVideoMedia() || it.gradientEndHex != null)
        }
    }

    val snapEnabled by viewModel.snapEnabled.collectAsStateWithLifecycle()

    // Snap targets for clip move/trim (empty when Snap toggle is off)
    val allSnapTargets = remember(project.clips, playheadMs, snapEnabled) {
        if (!snapEnabled) {
            emptyList()
        } else {
            val list = mutableListOf(0L, playheadMs)
            project.clips.forEach {
                list.add(it.startTimeMs)
                list.add(it.startTimeMs + it.durationMs)
            }
            list
        }
    }

    val currentPlayheadMs by rememberUpdatedState(playheadMs)

    // Scroll-to-scrub: scrolling the lanes horizontally underneath the FIXED playhead updates playheadMs
    LaunchedEffect(laneHScroll, pxPerSecPx, totalMs) {
        snapshotFlow { Triple(laneHScroll.value, laneHScroll.isScrollInProgress, isProgrammaticScroll) }
            .distinctUntilChanged()
            .collect { (scrollX, scrolling, prog) ->
                if (prog) return@collect
                if (scrolling) {
                    isScrubbing = true
                    val maxS = laneHScroll.maxValue
                    val tMs = if (maxS > 0 && scrollX >= maxS - 2) {
                        totalMs
                    } else {
                        ((scrollX / pxPerSecPx.coerceAtLeast(1f)) * 1000f)
                            .roundToLong()
                            .coerceIn(0L, totalMs)
                    }
                    if (abs(tMs - currentPlayheadMs) >= 15L) {
                        viewModel.seekTo(nextMsSafe(tMs, totalMs))
                    }
                } else if (isScrubbing) {
                    isScrubbing = false
                    lastUserScrollEndMs = System.currentTimeMillis()
                }
            }
    }

    // Playback / external seek auto-follows the fixed playhead pin (includes maxValue so opening/adding clips always stages cleanly)
    LaunchedEffect(playheadMs, pxPerSecPx, isPlaying, laneHScroll.maxValue) {
        val sinceUserScroll = System.currentTimeMillis() - lastUserScrollEndMs
        if (!laneHScroll.isScrollInProgress && !isScrubbing && (isPlaying || sinceUserScroll > 260L)) {
            val targetPx = ((playheadMs / 1000f) * pxPerSecPx).roundToInt().coerceIn(0, laneHScroll.maxValue)
            if (abs(laneHScroll.value - targetPx) > if (isPlaying) 1 else 2) {
                isProgrammaticScroll = true
                laneHScroll.scrollTo(targetPx)
                isProgrammaticScroll = false
            }
        }
    }

    val panelBg = if (palette.isLight) Color(0xFFEEF2F7) else Color(0xFF0A0D16)
    val railBg = if (palette.isLight) Color(0xFFE2E8F0) else Color(0xFF0A0D16)
    val rulerBg = if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF080B12)

    val currentZoom by rememberUpdatedState(zoomPercent)
    val currentOnZoomChange by rememberUpdatedState(onZoomPercentChange)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .background(panelBg)
            .pointerInput(Unit) {
                // Two-finger hand pinch-to-zoom & pan on layers without stealing 1-finger scroll/drag
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var pinchZoomAcc = currentZoom.toFloat()
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            val zoomFactor = event.calculateZoom()
                            val pan = event.calculatePan()
                            if (abs(zoomFactor - 1f) > 0.008f) {
                                pinchZoomAcc = (pinchZoomAcc * zoomFactor).coerceIn(30f, 400f)
                                currentOnZoomChange(pinchZoomAcc.roundToInt())
                            }
                            if (abs(pan.x) > 0.5f) {
                                val nextX = (laneHScroll.value - pan.x).roundToInt().coerceIn(0, laneHScroll.maxValue)
                                scope.launch { laneHScroll.scrollTo(nextX) }
                            }
                            if (abs(pan.y) > 0.5f) {
                                val nextY = (laneVScroll.value - pan.y).roundToInt().coerceIn(0, laneVScroll.maxValue)
                                scope.launch { laneVScroll.scrollTo(nextY) }
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        val viewportW = maxWidth
        // Exact HTML staging: #edTlInner padding-left 45dp -> sticky 60dp rail -> 30dp TIMELINE_PAD_L -> pinX = 135dp
        val pinX = STAGE_PAD_L + RAIL_WIDTH + TIMELINE_PAD_L
        val scrollXDp = with(density) { laneHScroll.value.toDp() }
        // Sticky rail starts at 45dp on scroll=0 and locks cleanly at 0dp once scrolled >= 45dp
        val railScreenX = (STAGE_PAD_L - scrollXDp).coerceAtLeast(0.dp)
        val rulerLeftPad = railScreenX + RAIL_WIDTH
        val timelineContentW = ((totalMs / 1000f) * pxPerSecDp).dp
        // Trailing room ends EXACTLY at totalMs (max scroll parks playhead pin at totalMs with 100% end clipping)
        val trailingPad = (viewportW - pinX).coerceAtLeast(0.dp)
        val maxScrollDp = timelineContentW

        Column(modifier = Modifier.fillMaxSize().clipToBounds()) {
            // === TOP PINNED HEADER: [Sticky Rail Left Cap] + [Clipped Time Ruler] ===
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(RULER_HEIGHT)
                    .clipToBounds()
                    .background(rulerBg),
            ) {
                // Scrollable Time Ruler underneath (offset by pinX - scrollX so t=0 always aligns with playhead pin!)
                val stepSec = when {
                    pxPerSecDp >= 88f -> 0.5f
                    pxPerSecDp >= 44f -> 1f
                    pxPerSecDp >= 22f -> 2f
                    pxPerSecDp >= 11f -> 5f
                    else -> 10f
                }
                val totalSec = totalMs / 1000f
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .pointerInput(totalMs, pxPerSecPx) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    onSetQuickBarLane(null)
                                    isScrubbing = true
                                    rulerDragStartX = 0f
                                    rulerDragStartMs = currentPlayheadMs
                                },
                                onDragEnd = {
                                    isScrubbing = false
                                    lastUserScrollEndMs = System.currentTimeMillis()
                                },
                                onDragCancel = {
                                    isScrubbing = false
                                    lastUserScrollEndMs = System.currentTimeMillis()
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    rulerDragStartX += dragAmount
                                    val deltaMs = ((-rulerDragStartX / pxPerSecPx.coerceAtLeast(1f)) * 1000f).roundToLong()
                                    val nextMs = (rulerDragStartMs + deltaMs).coerceIn(0L, totalMs)
                                    viewModel.seekTo(nextMs)
                                    scope.launch {
                                        isProgrammaticScroll = true
                                        val targetPx = ((nextMs / 1000f) * pxPerSecPx).roundToInt()
                                        laneHScroll.scrollTo(targetPx.coerceIn(0, laneHScroll.maxValue))
                                        isProgrammaticScroll = false
                                    }
                                },
                            )
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .offset(x = pinX - scrollXDp)
                            .width(timelineContentW + trailingPad)
                            .fillMaxHeight(),
                    ) {
                        var t = 0f
                        while (t <= totalSec + 0.001f) {
                            val xDp = (t * pxPerSecDp).dp
                            Box(
                                modifier = Modifier
                                    .offset(x = xDp)
                                    .fillMaxHeight(),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(Color(0xFF94A3B8).copy(alpha = 0.28f)),
                                )
                                Text(
                                    text = if (stepSec < 1f) String.format(Locale.US, "%.1fs", t) else fmtRulerTime(t),
                                    fontSize = 9.5.sp,
                                    color = palette.mut,
                                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                                )
                            }
                            t += stepSec
                        }
                        val lastStep = kotlin.math.floor(totalSec / stepSec) * stepSec
                        if ((totalSec - lastStep) * pxPerSecDp >= 18f) {
                            val endXDp = (totalSec * pxPerSecDp).dp
                            Box(modifier = Modifier.offset(x = endXDp).fillMaxHeight()) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(Color(0xFF818CF8).copy(alpha = 0.55f)),
                                )
                                Text(
                                    text = fmtRulerTime(totalSec),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.txt,
                                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                                )
                            }
                        }
                    }
                }

                // Opaque stage backing + sticky LAYERS top-left cell masking ruler under the rail
                Box(
                    modifier = Modifier
                        .width(rulerLeftPad + 1.dp)
                        .fillMaxHeight()
                        .background(rulerBg),
                ) {
                    Box(
                        modifier = Modifier
                            .offset(x = railScreenX)
                            .width(RAIL_WIDTH)
                            .fillMaxHeight()
                            .background(rulerBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "LAYERS",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.mut,
                            letterSpacing = 0.6.sp,
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(palette.line),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.line),
                )
            }

            // === SINGLE VERTICALLY SCROLLABLE BODY WITH STAGE PAD + STICKY LEFT RAIL ===
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .verticalScroll(laneVScroll),
            ) {
                // 1) Horizontally scrollable full-width timeline lanes underneath the sticky rail!
                //    Offset by pinX so t=0 always lines up cleanly under the fixed playhead pin.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clipToBounds()
                        .horizontalScroll(laneHScroll)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            if (quickBarLaneId != null) onSetQuickBarLane(null)
                            if (selectedClipId != null) viewModel.selectClip(null)
                        },
                ) {
                    // Exact width = viewportW + timelineContentW so maxValue = timelineContentW pixels!
                    Box(modifier = Modifier.width(viewportW + maxScrollDp)) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            laneList.forEach { lane ->
                                val isAct = activeLaneId == lane.id
                                val isLocked = viewModel.isLaneLocked(lane.id)
                                val isMutedOff = if (lane.isAudio) viewModel.isLaneMuted(lane.id) else viewModel.isLaneHidden(lane.id)
                                val laneH by animateDpAsState(
                                    targetValue = laneTargetHeight(lane, isAct),
                                    animationSpec = tween(durationMillis = 180),
                                    label = "laneHeight_${lane.id}",
                                )
                                val isDropTarget = hoveredDropLaneId == lane.id &&
                                    draggingClipId != null &&
                                    dragSourceLaneId != lane.id &&
                                    (lane.isVideo || lane.isOverlay)
                                val clipsInLane = project.clips.filter { it.trackId == lane.id }
                                val maxEndMs = clipsInLane.maxOfOrNull { it.startTimeMs + it.durationMs } ?: 0L

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(laneH)
                                        .onGloballyPositioned { coords ->
                                            if (lane.isVideo || lane.isOverlay) {
                                                laneTopYPx[lane.id] = coords.positionInRoot().y
                                                laneHeightPx[lane.id] = coords.size.height.toFloat()
                                            }
                                        }
                                        .background(
                                            when {
                                                isDropTarget -> Color(0x2922D3EE)
                                                isAct && palette.isLight -> Color(0x166366F1)
                                                isAct -> Color(0xFF6366F1).copy(alpha = 0.09f)
                                                else -> Color.White.copy(alpha = if (palette.isLight) 0.0f else 0.015f)
                                            },
                                        )
                                        .then(
                                            if (isDropTarget) {
                                                Modifier.border(1.5.dp, Color(0xD922D3EE))
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            onSetQuickBarLane(null)
                                            viewModel.selectLaneById(lane.id)
                                            onLaneSelectedSyncTool(lane.id)
                                        },
                                ) {
                                    if (isLocked) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val step = 16.dp.toPx()
                                            var x = -size.height
                                            while (x < size.width + size.height) {
                                                drawLine(
                                                    color = Color(0x14F59E0B),
                                                    start = Offset(x, 0f),
                                                    end = Offset(x + size.height, size.height),
                                                    strokeWidth = 6.dp.toPx(),
                                                )
                                                x += step
                                            }
                                        }
                                    }

                                    if (isAct && !isDropTarget) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(Color(0x38818CF8)),
                                        )
                                    }
                                    if (!isDropTarget) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(if (isAct) Color(0x38818CF8) else palette.line.copy(alpha = 0.35f)),
                                        )
                                    }

                                    // Layer Cards (.edBlock) positioned relative to pinX (STAGE_PAD_L + RAIL_WIDTH + TIMELINE_PAD_L)
                                    clipsInLane.forEach { clip ->
                                        val isSel = clip.id == selectedClipId
                                        val isBeingDragged = draggingClipId == clip.id
                                        val clipAlpha = when {
                                            isBeingDragged -> 0.88f
                                            isMutedOff -> 0.36f
                                            isLocked -> 0.75f
                                            hasSel && !isSel -> 0.68f
                                            else -> 1f
                                        }
                                        TimelineClipCard(
                                            clip = clip,
                                            playheadMs = playheadMs,
                                            pinX = pinX,
                                            pxPerSecDp = pxPerSecDp,
                                            pxPerSecPx = pxPerSecPx,
                                            isSelected = isSel,
                                            isLocked = isLocked,
                                            alpha = clipAlpha,
                                            allSnapTargets = allSnapTargets.filter {
                                                it != clip.startTimeMs && it != clip.startTimeMs + clip.durationMs
                                            },
                                            onSelect = {
                                                onSetQuickBarLane(null)
                                                viewModel.selectClip(clip.id)
                                                onLaneSelectedSyncTool(clip.trackId)
                                            },
                                            onLockedTap = {
                                                viewModel.showToast("Layer is locked")
                                            },
                                            onStartDrag = {
                                                onSetQuickBarLane(null)
                                                viewModel.commitUndoSnapshot()
                                                draggingClipId = clip.id
                                                dragSourceLaneId = clip.trackId
                                                hoveredDropLaneId = null
                                            },
                                            onDragMove = { newStart, newDur, hit, dragRootY ->
                                                snapLineMs = hit
                                                viewModel.updateClipTiming(clip.id, newStart, newDur, pushUndo = false)
                                                val isVisual = clip.trackType == TrackType.VIDEO || clip.trackType == TrackType.OVERLAY
                                                if (isVisual && dragRootY != null) {
                                                    val target = resolveDropLaneAtRootY(dragRootY)
                                                    hoveredDropLaneId = if (target != null && target != clip.trackId) target else null
                                                } else {
                                                    hoveredDropLaneId = null
                                                }
                                            },
                                            onEndDrag = {
                                                val dropTarget = hoveredDropLaneId
                                                val movedId = draggingClipId
                                                snapLineMs = null
                                                draggingClipId = null
                                                dragSourceLaneId = null
                                                hoveredDropLaneId = null
                                                if (movedId != null && dropTarget != null && dropTarget != clip.trackId) {
                                                    viewModel.moveClipToLane(movedId, dropTarget, desiredStartMs = null, pushUndo = false)
                                                } else if (movedId != null) {
                                                    viewModel.settleClipOverlapOnLane(movedId)
                                                }
                                            },
                                            onTrimMove = { newStart, newDur, hit ->
                                                snapLineMs = hit
                                                viewModel.updateClipTiming(clip.id, newStart, newDur, pushUndo = false)
                                            },
                                            onTrimEnd = {
                                                snapLineMs = null
                                            },
                                        )
                                    }

                                    // Exact inline white .edTrackPlus inside the active expanded lane after the last clip
                                    if (isAct && laneAcceptsPlus(lane.id)) {
                                        val plusX = pinX + ((maxEndMs / 1000f) * pxPerSecDp).dp + if (maxEndMs > 0L) 10.dp else 0.dp
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .offset(x = plusX)
                                                .minimumInteractiveComponentSize()
                                                .size(26.dp)
                                                .shadow(4.dp, RoundedCornerShape(7.dp))
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(Color.White)
                                                .clickable { onTriggerAddForLane(lane.id) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                StudioIcons.Plus,
                                                contentDescription = "Add to ${lane.label}",
                                                tint = Color(0xFF0A0D16),
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            // Exact .edLaneAddRow at the bottom of all lanes (also a valid drag-drop target: NEW_VID!)
                            val isNewVidDrop = hoveredDropLaneId == "NEW_VID" && draggingClipId != null
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(ADD_ROW_HEIGHT)
                                    .onGloballyPositioned { coords ->
                                        laneTopYPx["NEW_VID"] = coords.positionInRoot().y
                                        laneHeightPx["NEW_VID"] = coords.size.height.toFloat()
                                    }
                                    .background(if (isNewVidDrop) Color(0x2E22D3EE) else Color(0xFF6366F1).copy(alpha = 0.04f))
                                    .then(
                                        if (isNewVidDrop) {
                                            Modifier.border(1.5.dp, Color(0xCC22D3EE))
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable {
                                        onSetQuickBarLane(null)
                                        viewModel.addVideoTrack()
                                    },
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                    drawLine(
                                        color = if (isNewVidDrop) Color(0xCC22D3EE) else Color(0x4094A3B8),
                                        start = Offset(0f, size.height - 1f),
                                        end = Offset(size.width, size.height - 1f),
                                        strokeWidth = 1.dp.toPx(),
                                        pathEffect = dash,
                                    )
                                }
                                Text(
                                    text = if (isNewVidDrop) "Drop to create new video layer" else "+ Add video layer (or drag a video clip here)",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isNewVidDrop) Color(0xFF67E8F9) else palette.mut,
                                    modifier = Modifier.padding(start = pinX),
                                )
                            }
                        }

                        // Cyan snap guide line (#edSnapLineEl) during clip drag/trim
                        snapLineMs?.let { sm ->
                            val snapX = pinX + ((sm / 1000f) * pxPerSecDp).dp
                            Box(modifier = Modifier.matchParentSize()) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = snapX)
                                        .width(1.5.dp)
                                        .fillMaxHeight()
                                        .background(Color(0xFF22D3EE)),
                                )
                            }
                        }
                    }
                }

                // 2) Sticky Left Stage Cushion + Rail (#edTlInner padding-left: 45dp -> #edTrackRail sticky left: 0)
                //    Covers scrolling clips cleanly behind the rail!
                Box(
                    modifier = Modifier
                        .width(rulerLeftPad + 1.dp)
                        .background(panelBg),
                ) {
                    Row {
                        if (railScreenX > 0.dp) {
                            Box(
                                modifier = Modifier
                                    .width(railScreenX)
                                    .background(panelBg),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .width(RAIL_WIDTH)
                                .shadow(elevation = if (palette.isLight) 2.dp else 10.dp)
                                .background(railBg),
                        ) {
                    laneList.forEach { lane ->
                        val isAct = activeLaneId == lane.id
                        val isLocked = viewModel.isLaneLocked(lane.id)
                        val isMutedOff = if (lane.isAudio) viewModel.isLaneMuted(lane.id) else viewModel.isLaneHidden(lane.id)
                        val laneH by animateDpAsState(
                            targetValue = laneTargetHeight(lane, isAct),
                            animationSpec = tween(durationMillis = 180),
                            label = "railHeight_${lane.id}",
                        )
                        val icoW by animateDpAsState(
                            targetValue = when {
                                lane.id == "V1" && isAct -> 40.dp
                                lane.id == "V1" -> 34.dp
                                isAct -> 38.dp
                                else -> 30.dp
                            },
                            animationSpec = tween(durationMillis = 180),
                            label = "railIcoW_${lane.id}",
                        )
                        val icoH by animateDpAsState(
                            targetValue = when {
                                lane.id == "V1" && isAct -> 40.dp
                                lane.id == "V1" -> 28.dp
                                isAct -> 36.dp
                                else -> 24.dp
                            },
                            animationSpec = tween(durationMillis = 180),
                            label = "railIcoH_${lane.id}",
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(laneH)
                                .alpha(if (isMutedOff) 0.55f else 1f)
                                .background(
                                    if (isAct) Color(0xFF6366F1).copy(alpha = if (palette.isLight) 0.16f else 0.22f)
                                    else Color.Transparent,
                                )
                                .clickable {
                                    viewModel.selectLaneById(lane.id)
                                    onLaneSelectedSyncTool(lane.id)
                                    onSetQuickBarLane(if (quickBarLaneId == lane.id) null else lane.id)
                                },
                        ) {
                            // Left 3.dp vertical gradient bar (.edRailCell.expanded::before)
                            if (isAct) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(vertical = 4.dp)
                                        .width(3.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                                        .background(Brush.verticalGradient(listOf(Color(0xFF818CF8), Color(0xFFA855F7)))),
                                )
                            }

                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = icoW, height = icoH)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color.White.copy(alpha = if (palette.isLight) 0.65f else 0.08f))
                                        .border(
                                            width = if (lane.id == "V1") 1.dp else 0.dp,
                                            color = when {
                                                lane.id == "V1" && isAct -> Color(0xBFA5B4FC)
                                                lane.id == "V1" -> Color.White.copy(alpha = 0.2f)
                                                else -> Color.Transparent
                                            },
                                            shape = RoundedCornerShape(7.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val coverThumb = coverClip?.displayThumbUri()
                                    if (lane.id == "V1" && coverClip != null) {
                                        if (coverThumb != null) {
                                            AsyncImage(
                                                model = coverThumb,
                                                contentDescription = lane.label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(clipKindBrush(coverClip)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (coverClip.isVideoMedia()) {
                                                    Icon(StudioIcons.Play, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                                }
                                            }
                                        }
                                    } else {
                                        Icon(
                                            lane.icon,
                                            contentDescription = lane.label,
                                            tint = when {
                                                isLocked -> Color(0xFFFBBF24)
                                                isAct -> if (palette.isLight) Color(0xFF0F172A) else Color.White
                                                else -> palette.mut
                                            },
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = lane.label,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isLocked -> Color(0xFFFBBF24)
                                        isAct -> if (palette.isLight) Color(0xFF0F172A) else Color.White
                                        else -> palette.mut
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            // Top-right status badges (.edRailBadges)
                            if (isLocked || isMutedOff) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 2.dp, end = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    if (isLocked) {
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xE0020617))
                                                .border(0.8.dp, Color(0x4D94A3B8), RoundedCornerShape(4.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(StudioIcons.Lock, contentDescription = "Locked", tint = Color(0xFFFBBF24), modifier = Modifier.size(8.dp))
                                        }
                                    }
                                    if (isMutedOff) {
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xE0020617))
                                                .border(0.8.dp, Color(0x4D94A3B8), RoundedCornerShape(4.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                if (lane.isAudio) StudioIcons.VolumeOff else StudioIcons.EyeOff,
                                                contentDescription = if (lane.isAudio) "Muted" else "Hidden",
                                                tint = Color(0xFF94A3B8),
                                                modifier = Modifier.size(8.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .height(0.8.dp)
                                    .background(palette.line.copy(alpha = 0.25f)),
                            )

                            // Floating .edLaneQuickBar Popup anchored vertically centered beside tapped lane cell
                            if (quickBarLaneId == lane.id) {
                                val popupOffsetX = with(density) { (RAIL_WIDTH + 8.dp).roundToPx() }
                                Popup(
                                    alignment = Alignment.CenterStart,
                                    offset = IntOffset(popupOffsetX, 0),
                                    onDismissRequest = { onSetQuickBarLane(null) },
                                    properties = PopupProperties(focusable = true),
                                ) {
                                    FloatingLaneQuickBar(
                                        lane = lane,
                                        isLocked = isLocked,
                                        isMutedOff = isMutedOff,
                                        onRename = { onSetQuickBarLane(null); onRenameLane(lane) },
                                        onSettings = { onSetQuickBarLane(null); onOpenLaneSettings(lane) },
                                        onToggleLock = { viewModel.toggleLaneLocked(lane.id); onSetQuickBarLane(null) },
                                        onToggleMuteOrHide = {
                                            if (lane.isAudio) viewModel.toggleLaneMuted(lane.id)
                                            else viewModel.toggleLaneHidden(lane.id)
                                            onSetQuickBarLane(null)
                                        },
                                        onDuplicate = { viewModel.duplicateLane(lane.id); onSetQuickBarLane(null) },
                                        onDelete = { onSetQuickBarLane(null); onRequestDeleteLane(lane) },
                                    )
                                }
                            }
                        }
                    }

                    // Exact .edRailAdd "+ Video" button at bottom of rail
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(ADD_ROW_HEIGHT)
                            .background(Color(0xFF6366F1).copy(alpha = 0.08f))
                            .clickable {
                                onSetQuickBarLane(null)
                                viewModel.addVideoTrack()
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(StudioIcons.Plus, contentDescription = "Add Video layer", tint = Color(0xFF818CF8), modifier = Modifier.size(13.dp))
                        Text("Video", fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF818CF8))
                    }
                }

                // Vertical divider hairline on right edge of sticky rail
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(palette.line),
                )
                    }
                }
            }
        }

        // 3) Fixed Playhead Scrubber Overlay (#edPlayheadEl + #edPlayheadHead + #edPlayheadTime)
        val badgeAlpha by animateFloatAsState(
            targetValue = if (isScrubbing) 1f else 0f,
            animationSpec = tween(100),
            label = "playheadBadgeAlpha",
        )
        Box(
            modifier = Modifier
                .offset(x = pinX - 1.dp)
                .width(2.dp)
                .fillMaxHeight()
                .background(Color.White),
        )
        // Pentagon white cap pointing down onto the timeline
        Canvas(
            modifier = Modifier
                .offset(x = pinX - 7.dp, y = 2.dp)
                .size(width = 14.dp, height = 16.dp),
        ) {
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height * 0.62f)
                lineTo(size.width / 2f, size.height)
                lineTo(0f, size.height * 0.62f)
                close()
            }
            drawPath(path, color = Color.White)
        }
        // Floating timecode badge (#edPlayheadTime) visible while scrubbing
        if (badgeAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .offset(x = pinX - 30.dp, y = 22.dp)
                    .alpha(badgeAlpha)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0F172A))
                    .border(1.dp, Color(0xA6818CF8), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = formatTimecode(playheadMs),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun nextMsSafe(ms: Long, max: Long): Long = ms.coerceIn(0L, max)

@Composable
private fun FloatingLaneQuickBar(
    lane: TimelineLaneSpec,
    isLocked: Boolean,
    isMutedOff: Boolean,
    onRename: () -> Unit,
    onSettings: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleMuteOrHide: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFA0B1022),
        border = BorderStroke(1.dp, Color(0x6B818CF8)),
        shadowElevation = 14.dp,
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = lane.label,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFC7D2FE),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 3.dp, end = 6.dp),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(Color(0x3394A3B8)),
            )
            QuickBarBtn(StudioIcons.Edit, "Rename layer", active = false, danger = false, onClick = onRename)
            QuickBarBtn(StudioIcons.Sliders, "Edit layer settings", active = false, danger = false, onClick = onSettings)
            QuickBarBtn(
                if (isLocked) StudioIcons.Lock else StudioIcons.Unlock,
                if (isLocked) "Unlock layer" else "Lock layer",
                active = isLocked,
                danger = false,
                onClick = onToggleLock,
            )
            QuickBarBtn(
                if (lane.isAudio) (if (isMutedOff) StudioIcons.VolumeOff else StudioIcons.Volume)
                else (if (isMutedOff) StudioIcons.EyeOff else StudioIcons.Eye),
                if (lane.isAudio) (if (isMutedOff) "Unmute" else "Mute") else (if (isMutedOff) "Show" else "Hide"),
                active = isMutedOff,
                danger = false,
                onClick = onToggleMuteOrHide,
            )
            QuickBarBtn(StudioIcons.Duplicate, "Duplicate layer", active = false, danger = false, onClick = onDuplicate)
            QuickBarBtn(
                StudioIcons.Trash,
                if (lane.isExtraVideo) "Delete video layer" else "Clear clips",
                active = false,
                danger = true,
                onClick = onDelete,
            )
        }
    }
}

@Composable
private fun QuickBarBtn(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    danger: Boolean,
    onClick: () -> Unit,
) {
    val bg = when {
        danger -> Color(0x14EF4444)
        active -> Color(0x33F59E0B)
        else -> Color(0x0AFFFFFF)
    }
    val tint = when {
        danger -> Color(0xFFFCA5A5)
        active -> Color(0xFFFDE68A)
        else -> Color(0xFFCBD5E1)
    }
    val border = if (active) Color(0x73F59E0B) else Color.Transparent
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun TimelineClipCard(
    clip: TimelineClip,
    playheadMs: Long,
    pinX: Dp,
    pxPerSecDp: Float,
    pxPerSecPx: Float,
    isSelected: Boolean,
    isLocked: Boolean,
    alpha: Float,
    allSnapTargets: List<Long>,
    onSelect: () -> Unit,
    onLockedTap: () -> Unit,
    onStartDrag: () -> Unit,
    onDragMove: (newStartMs: Long, newDurMs: Long, snapHitMs: Long?, dragRootY: Float?) -> Unit,
    onEndDrag: () -> Unit,
    onTrimMove: (newStartMs: Long, newDurMs: Long, snapHitMs: Long?) -> Unit,
    onTrimEnd: () -> Unit,
) {
    val startDp = pinX + ((clip.startTimeMs / 1000f) * pxPerSecDp).dp
    val widthDp = ((clip.durationMs / 1000f) * pxPerSecDp).coerceAtLeast(24f).dp
    val tolMs = maxOf(80L, ((8f / pxPerSecPx.coerceAtLeast(1f)) * 1000f).roundToLong())

    val currentClip by rememberUpdatedState(clip)
    val currentSnapTargets by rememberUpdatedState(allSnapTargets)
    var dragAccumPx by remember { mutableFloatStateOf(0f) }
    var dragAccumYPx by remember { mutableFloatStateOf(0f) }
    var origStartMs by remember { mutableLongStateOf(0L) }
    var origDurMs by remember { mutableLongStateOf(0L) }
    var cardRootTopY by remember { mutableFloatStateOf(0f) }
    var cardHeightPx by remember { mutableFloatStateOf(0f) }

    val tagText = remember(clip.fx, clip.speed, clip.trackType, clip.cutoutMode, clip.animation, clip.reversed, clip.frozen, clip.volume) {
        buildList {
            if (clip.cutoutMode != "none") {
                add(
                    when (clip.cutoutMode) {
                        "chroma" -> "Key"
                        "luma" -> "Luma"
                        "remove_black" -> "NoBlk"
                        else -> "Cut"
                    },
                )
            }
            if (clip.fx != "none" && clip.trackType != TrackType.EFFECT && clip.trackType != TrackType.FILTER) {
                add(ED_FX_LIST_V2.firstOrNull { it.key == clip.fx }?.label?.take(8) ?: clip.fx.take(8))
            }
            if (clip.animation != "none" && clip.animation.isNotBlank()) {
                add("Anim")
            }
            if (abs(clip.speed - 1f) > 0.02f) {
                add("${if (clip.speed < 10f) String.format(Locale.US, "%.1f", clip.speed) else clip.speed.roundToInt()}x")
            }
            if (clip.reversed) add("Rev")
            if (clip.frozen) add("Frz")
            if (clip.volume <= 0.01f && (clip.trackType == TrackType.AUDIO || clip.isVideoMedia())) add("Mute")
        }.take(2).joinToString(" · ")
    }

    fun dispatchMove(deltaX: Float, deltaY: Float, pointerLocalY: Float) {
        dragAccumPx += deltaX
        dragAccumYPx += deltaY
        val dtMs = ((dragAccumPx / pxPerSecPx.coerceAtLeast(1f)) * 1000f).roundToLong()
        val rawS = (origStartMs + dtMs).coerceAtLeast(0L)
        val (sL, hL) = snapTimeMs(rawS, currentSnapTargets, tolMs)
        val (sR, hR) = snapTimeMs(rawS + origDurMs, currentSnapTargets, tolMs)
        val (finalS, hit) = when {
            hL != null && (hR == null || abs(hL - rawS) <= abs(hR - (rawS + origDurMs))) -> sL to hL
            hR != null -> (sR - origDurMs).coerceAtLeast(0L) to hR
            else -> rawS to null
        }
        val rootY = if (abs(dragAccumYPx) > 14f) {
            cardRootTopY + pointerLocalY
        } else {
            null
        }
        onDragMove(finalS, origDurMs, hit, rootY)
    }

    Box(
        modifier = Modifier
            .offset(x = startDp)
            .width(widthDp)
            .fillMaxHeight()
            .padding(vertical = 4.dp)
            .onGloballyPositioned { coords ->
                cardRootTopY = coords.positionInRoot().y
                cardHeightPx = coords.size.height.toFloat()
            }
            .alpha(alpha),
    ) {
        // Inner clip body (.edBlock)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(6.dp))
                .background(clipKindBrush(clip))
                .border(
                    width = if (isSelected) 2.dp else 1.5.dp,
                    color = when {
                        isSelected -> Color.White
                        clip.trackType == TrackType.OVERLAY -> Color(0x8086EFAC)
                        else -> Color.White.copy(alpha = 0.16f)
                    },
                    shape = RoundedCornerShape(6.dp),
                )
                .clickable {
                    onSelect()
                    if (isLocked) onLockedTap()
                }
                .then(
                    if (isSelected && !isLocked) {
                        // Selected clip: immediate 2D move + cross-lane drop
                        Modifier.pointerInput(clip.id, pxPerSecPx) {
                            detectDragGestures(
                                onDragStart = {
                                    onSelect()
                                    onStartDrag()
                                    dragAccumPx = 0f
                                    dragAccumYPx = 0f
                                    origStartMs = currentClip.startTimeMs
                                    origDurMs = currentClip.durationMs
                                },
                                onDragEnd = { onEndDrag() },
                                onDragCancel = { onEndDrag() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dispatchMove(dragAmount.x, dragAmount.y, change.position.y)
                                },
                            )
                        }
                    } else {
                        // Unselected clip: long-press to pick up & drag across lanes (keeps normal horizontal scroll smooth!)
                        Modifier.pointerInput(clip.id, isLocked, pxPerSecPx) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    onSelect()
                                    if (isLocked) {
                                        onLockedTap()
                                        return@detectDragGesturesAfterLongPress
                                    }
                                    onStartDrag()
                                    dragAccumPx = 0f
                                    dragAccumYPx = 0f
                                    origStartMs = currentClip.startTimeMs
                                    origDurMs = currentClip.durationMs
                                },
                                onDragEnd = { if (!isLocked) onEndDrag() },
                                onDragCancel = { if (!isLocked) onEndDrag() },
                                onDrag = { change, dragAmount ->
                                    if (isLocked) return@detectDragGesturesAfterLongPress
                                    change.consume()
                                    dispatchMove(dragAmount.x, dragAmount.y, change.position.y)
                                },
                            )
                        }
                    },
                ),
        ) {
            // Real frame-by-frame filmstrip thumbnails for video clips, cover/still tile for images (.edFilm)
            val thumbModel = clip.displayThumbUri()
            val isRealVideo = clip.isVideoMedia() && !clip.mediaUri.isNullOrBlank() && clip.trackType != TrackType.AUDIO
            if (isRealVideo) {
                val context = LocalContext.current
                val mediaUriStr = clip.mediaUri.orEmpty()
                val tileCount = (widthDp.value / 56f).roundToInt().coerceIn(1, 12)
                val frameBitmaps = remember(clip.id, mediaUriStr, tileCount, clip.durationMs, clip.reversed) {
                    mutableStateMapOf<Int, android.graphics.Bitmap>()
                }
                LaunchedEffect(clip.id, mediaUriStr, tileCount, clip.durationMs, clip.reversed) {
                    val dur = clip.durationMs.coerceAtLeast(1000L)
                    for (i in 0 until tileCount) {
                        val frac = if (tileCount == 1) 0f else i.toFloat() / tileCount.toFloat()
                        val effectiveFrac = if (clip.reversed) (1f - frac).coerceIn(0f, 1f) else frac
                        val srcMs = (effectiveFrac * dur).toLong().coerceAtLeast(0L)
                        val bmp = FilmstripThumbnailCache.getFrame(context, mediaUriStr, srcMs, 112, 84)
                        if (bmp != null) {
                            frameBitmaps[i] = bmp
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    repeat(tileCount) { i ->
                        val frame = frameBitmaps[i]
                        if (frame != null && !frame.isRecycled) {
                            Image(
                                bitmap = frame.asImageBitmap(),
                                contentDescription = clip.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(Color.Black),
                            )
                        } else if (thumbModel != null) {
                            AsyncImage(
                                model = thumbModel,
                                contentDescription = clip.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(Color.Black),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(Color(0xFF0F172A)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    StudioIcons.Film,
                                    contentDescription = clip.name,
                                    tint = Color.White.copy(alpha = 0.45f),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            } else if (thumbModel != null && clip.trackType != TrackType.AUDIO) {
                val tileCount = (widthDp.value / 56f).roundToInt().coerceIn(1, 8)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    repeat(tileCount) {
                        AsyncImage(
                            model = thumbModel,
                            contentDescription = clip.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color.Black),
                        )
                    }
                }
            } else if (clip.isVideoMedia() && clip.trackType != TrackType.AUDIO) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        StudioIcons.Film,
                        contentDescription = clip.name,
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else if (clip.trackType == TrackType.AUDIO) {
                // Real decoded PCM waveform bars via AudioWaveformCache (with smooth fallback while loading)
                val context = LocalContext.current
                val bucketCount = (widthDp.value / 4.5f).roundToInt().coerceIn(8, 100)
                val fallbackPeaks = remember(clip.id, bucketCount) {
                    clipWaveformPeaks(clip, bucketCount)
                }
                var realPeaks by remember(clip.id, clip.mediaUri, bucketCount, clip.reversed) {
                    mutableStateOf<List<Float>?>(null)
                }
                LaunchedEffect(clip.id, clip.mediaUri, bucketCount, clip.reversed) {
                    val uri = clip.mediaUri
                    if (!uri.isNullOrBlank()) {
                        realPeaks = com.example.data.AudioWaveformCache.getPeaks(
                            context = context,
                            uriStr = uri,
                            buckets = bucketCount,
                            reversed = clip.reversed,
                        )
                    }
                }
                val peaks = realPeaks ?: fallbackPeaks
                val volScale = clip.volume.coerceIn(0f, 1.5f)
                Box(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                    ) {
                        peaks.forEach { p ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight((p * volScale).coerceIn(0.06f, 0.96f))
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (realPeaks != null) Color(0xF02DD4BF) else Color(0x8899F6E4)),
                            )
                        }
                    }
                    // Subtle horizontal gain line mirroring Concat audio envelopes
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val normY = (1f - clip.volume.coerceIn(0f, 1f)) * (size.height - 6.dp.toPx()) + 3.dp.toPx()
                        drawLine(
                            color = Color.White.copy(alpha = 0.65f),
                            start = Offset(0f, normY),
                            end = Offset(size.width, normY),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                }
            } else {
                // Centered label for Text / FX / Filter (.edBlockTx)
                Text(
                    text = if (clip.trackType == TrackType.TEXT) (clip.textContent ?: clip.name) else clip.name,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(horizontal = 8.dp),
                )
            }

            // Concat-style Fade-In & Fade-Out ramp wedges on media/audio/overlay cards
            if (clip.durationMs > 0L && (clip.fadeIn > 0.04f || clip.fadeOut > 0.04f)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val durSec = (clip.durationMs / 1000f).coerceAtLeast(0.1f)
                    if (clip.fadeIn > 0.04f) {
                        val fw = (clip.fadeIn / durSec).coerceIn(0f, 0.5f) * size.width
                        val tri = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(fw, 0f)
                            lineTo(0f, size.height)
                            close()
                        }
                        drawPath(tri, color = Color(0x7A020617))
                        drawLine(Color.White.copy(alpha = 0.85f), Offset(0f, size.height), Offset(fw, 0f), 1.4.dp.toPx())
                    }
                    if (clip.fadeOut > 0.04f) {
                        val fw = (clip.fadeOut / durSec).coerceIn(0f, 0.5f) * size.width
                        val xStart = size.width - fw
                        val tri = Path().apply {
                            moveTo(xStart, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width, size.height)
                            close()
                        }
                        drawPath(tri, color = Color(0x7A020617))
                        drawLine(Color.White.copy(alpha = 0.85f), Offset(xStart, 0f), Offset(size.width, size.height), 1.4.dp.toPx())
                    }
                }
            }

            // Top-right FX / Key / Anim / Speed / Mute badge (.edFx)
            if (tagText.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xC8020617))
                        .border(0.8.dp, if (clip.cutoutMode != "none") Color(0xCC2DD4BF) else Color.White.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(tagText, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
                }
            }

            // Bottom-left clip name label (.edBlockLb) for video/image/overlay/audio
            if (clip.trackType != TrackType.TEXT && clip.trackType != TrackType.EFFECT && clip.trackType != TrackType.FILTER) {
                Text(
                    text = clip.name.take(18),
                    style = TextStyle(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        shadow = Shadow(color = Color.Black.copy(alpha = 0.9f), offset = Offset(0f, 1f), blurRadius = 3f),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 6.dp, bottom = 2.dp, end = 8.dp),
                )
            }

            // Keyframe diamond markers along the clip timeline
            if (clip.keyframes.isNotEmpty() && clip.durationMs > 0L) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cy = size.height - 9.dp.toPx()
                    val r = 4.2.dp.toPx()
                    val relPlay = playheadMs - clip.startTimeMs
                    clip.keyframes.forEach { kf ->
                        val frac = (kf.timeOffsetMs.toFloat() / clip.durationMs.toFloat()).coerceIn(0.02f, 0.98f)
                        val cx = size.width * frac
                        val atPlayhead = abs(relPlay - kf.timeOffsetMs) <= 85L
                        val path = Path().apply {
                            moveTo(cx, cy - r)
                            lineTo(cx + r, cy)
                            lineTo(cx, cy + r)
                            lineTo(cx - r, cy)
                            close()
                        }
                        drawPath(path, color = if (atPlayhead) Color(0xFFFACC15) else Color(0xFF22D3EE))
                        drawPath(
                            path,
                            color = Color(0xFF0A0D16),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
                        )
                    }
                }
            }
        }

        // Protruding Left & Right WHITE draggable trim handles (.edHdl.L / .edHdl.R) when selected!
        if (isSelected) {
            ClipTrimHandle(
                isLeft = true,
                modifier = Modifier.align(Alignment.CenterStart).offset(x = (-11).dp),
                onStart = {
                    if (!isLocked) {
                        onStartDrag()
                        dragAccumPx = 0f
                        origStartMs = currentClip.startTimeMs
                        origDurMs = currentClip.durationMs
                    }
                },
                onDrag = { deltaPx ->
                    if (!isLocked) {
                        dragAccumPx += deltaPx
                        val dtMs = ((dragAccumPx / pxPerSecPx.coerceAtLeast(1f)) * 1000f).roundToLong()
                        val origEnd = origStartMs + origDurMs
                        val rawL = (origStartMs + dtMs).coerceIn(0L, origEnd - 200L)
                        val (snapped, hit) = snapTimeMs(rawL, currentSnapTargets, tolMs)
                        val finalS = snapped.coerceIn(0L, origEnd - 200L)
                        onTrimMove(finalS, origEnd - finalS, hit)
                    }
                },
                onEnd = onTrimEnd,
            )
            ClipTrimHandle(
                isLeft = false,
                modifier = Modifier.align(Alignment.CenterEnd).offset(x = 11.dp),
                onStart = {
                    if (!isLocked) {
                        onStartDrag()
                        dragAccumPx = 0f
                        origStartMs = currentClip.startTimeMs
                        origDurMs = currentClip.durationMs
                    }
                },
                onDrag = { deltaPx ->
                    if (!isLocked) {
                        dragAccumPx += deltaPx
                        val dtMs = ((dragAccumPx / pxPerSecPx.coerceAtLeast(1f)) * 1000f).roundToLong()
                        val rawE = (origStartMs + origDurMs + dtMs).coerceAtLeast(origStartMs + 200L)
                        val (snapped, hit) = snapTimeMs(rawE, currentSnapTargets, tolMs)
                        val finalDur = (snapped - origStartMs).coerceAtLeast(200L)
                        onTrimMove(origStartMs, finalDur, hit)
                    }
                },
                onEnd = onTrimEnd,
            )
        }
    }
}

@Composable
private fun ClipTrimHandle(
    isLeft: Boolean,
    modifier: Modifier = Modifier,
    onStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onEnd: () -> Unit,
) {
    // 22.dp touch target centered cleanly over the crisp 12.dp white handle pill (.edHdl)
    Box(
        modifier = modifier
            .width(22.dp)
            .fillMaxHeight()
            .pointerInput(isLeft) {
                detectHorizontalDragGestures(
                    onDragStart = { onStart() },
                    onDragEnd = { onEnd() },
                    onDragCancel = { onEnd() },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(12.dp)
                .fillMaxHeight()
                .shadow(4.dp, RoundedCornerShape(4.dp))
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF0F172A)),
            )
        }
    }
}
