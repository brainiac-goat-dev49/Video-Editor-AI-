package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CLIPPER_BLEND_OPTIONS
import com.example.data.CLIPPER_FX_OPTIONS
import com.example.data.CLIPPER_MASK_OPTIONS
import com.example.data.CLIPPER_TRANSITION_OPTIONS
import com.example.data.ClipperClip
import com.example.data.ClipperMusicTrack
import com.example.data.ClipperSource
import com.example.data.formatClipperMmSs
import com.example.data.formatClipperTenth
import com.example.ui.components.StageVideoPreviewSurface
import com.example.ui.components.StudioIcons
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sin

private val ClBg = Color(0xFF07080B)
private val ClCyan = Color(0xFF00D5E8)
private val ClCyanText = Color(0xFF041317)
private val ClCyanSoft = Color(0xFF5EEAD4)
private val ClDrawerBg = Color(0xFF101218)
private val ClCtrlBg = Color(0xFF181B24)
private val ClYellow = Color(0xFFFACC15)

private fun maskClipShape(mask: String): Shape = when (mask) {
    "circle" -> CircleShape
    "split" -> GenericShape { size, _ ->
        val x0 = size.width * 0.22f
        val x1 = size.width * 0.78f
        moveTo(x0, 0f)
        lineTo(x1, 0f)
        lineTo(x1, size.height)
        lineTo(x0, size.height)
        close()
    }
    "filmstrip" -> GenericShape { size, _ ->
        val y0 = size.height * 0.13f
        val y1 = size.height * 0.87f
        moveTo(0f, y0)
        lineTo(size.width, y0)
        lineTo(size.width, y1)
        lineTo(0f, y1)
        close()
    }
    "diagonal" -> GenericShape { size, _ ->
        moveTo(size.width * 0.08f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width * 0.92f, size.height)
        lineTo(0f, size.height)
        close()
    }
    "diamond" -> GenericShape { size, _ ->
        moveTo(size.width / 2f, size.height * 0.04f)
        lineTo(size.width * 0.96f, size.height / 2f)
        lineTo(size.width / 2f, size.height * 0.96f)
        lineTo(size.width * 0.04f, size.height / 2f)
        close()
    }
    else -> RectangleShape
}

private fun fxColorMatrixArray(fx: String): FloatArray? = when (fx) {
    "noir" -> ColorMatrix().apply { setToSaturation(0f) }.values
    "pop" -> ColorMatrix().apply { setToSaturation(1.45f) }.values
    "warm" -> floatArrayOf(
        1.12f, 0f, 0f, 0f, 12f,
        0f, 1.02f, 0f, 0f, 4f,
        0f, 0f, 0.88f, 0f, -8f,
        0f, 0f, 0f, 1f, 0f,
    )
    "cool" -> floatArrayOf(
        0.90f, 0f, 0f, 0f, -6f,
        0f, 1.00f, 0f, 0f, 2f,
        0f, 0f, 1.16f, 0f, 14f,
        0f, 0f, 0f, 1f, 0f,
    )
    "glow" -> floatArrayOf(
        1.1f, 0f, 0f, 0f, 14f,
        0f, 1.1f, 0f, 0f, 14f,
        0f, 0f, 1.1f, 0f, 14f,
        0f, 0f, 0f, 1f, 0f,
    )
    "fade" -> floatArrayOf(
        0.92f, 0f, 0f, 0f, 18f,
        0f, 0.92f, 0f, 0f, 18f,
        0f, 0f, 0.92f, 0f, 18f,
        0f, 0f, 0f, 1f, 0f,
    )
    else -> null
}

private fun fxColorFilter(fx: String): ColorFilter? =
    fxColorMatrixArray(fx)?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }

private fun clipperBlendMode(key: String): BlendMode = when (key) {
    "screen" -> BlendMode.Screen
    "multiply" -> BlendMode.Multiply
    "overlay" -> BlendMode.Overlay
    "lighten" -> BlendMode.Lighten
    "darken" -> BlendMode.Darken
    else -> BlendMode.SrcOver
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiClipperEditorView(
    sources: List<ClipperSource>,
    clips: List<ClipperClip>,
    selIdx: Int,
    music: ClipperMusicTrack?,
    resolvedAspect: String,
    directorNote: String,
    playTimeSec: Float,
    totalDurSec: Float,
    playing: Boolean,
    drawerOpen: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onBack: () -> Unit,
    onSaveToTimeline: () -> Unit,
    onExport: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleDrawer: () -> Unit,
    onSeekSec: (Float) -> Unit,
    onSelectClip: (Int) -> Unit,
    onPickMusic: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onUpdateClip: (Int, Boolean, (ClipperClip) -> ClipperClip) -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onDuplicate: () -> Unit,
    onSplit: () -> Unit,
    onDelete: () -> Unit,
) {
    val safeSel = selIdx.coerceIn(0, (clips.size - 1).coerceAtLeast(0))
    val activeClip = clips.getOrNull(safeSel)

    // Determine currently playing clip from playTimeSec
    val hit = remember(clips, playTimeSec) {
        var acc = 0f
        var foundIdx = 0
        var localT = 0f
        clips.forEachIndexed { idx, c ->
            val d = c.effectiveDurationSec
            if (playTimeSec < acc + d || idx == clips.lastIndex) {
                foundIdx = idx
                localT = (playTimeSec - acc).coerceIn(0f, d)
                return@remember Triple(foundIdx, c, localT)
            }
            acc += d
        }
        Triple(0, clips.firstOrNull(), 0f)
    }
    val stageClipIdx = hit.first
    val stageClip = hit.second ?: activeClip
    val localT = hit.third
    val stageSrc = remember(stageClip, sources) {
        sources.firstOrNull { it.id == stageClip?.sourceId } ?: sources.firstOrNull()
    }
    val selSrc = remember(activeClip, sources) {
        sources.firstOrNull { it.id == activeClip?.sourceId } ?: sources.firstOrNull()
    }

    val aspectRatioFloat = remember(resolvedAspect) {
        when (resolvedAspect) {
            "9:16" -> 9f / 16f
            "1:1" -> 1f
            "4:5" -> 4f / 5f
            else -> 16f / 9f
        }
    }

    var inspectorTab by remember { mutableIntStateOf(0) } // 0 Motion | 1 Mask & Blend | 2 Transition | 3 FX & Filter
    var firstVideoFrameReady by remember(stageSrc?.uri) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ClBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top bar (.clEdTop)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ClBg)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0x14FFFFFF))
                    .clickable(onClick = onBack)
                    .testTag("clipper_ed_back_btn"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(StudioIcons.ChevLeft, contentDescription = "Back", tint = Color(0xFFF8FAFC), modifier = Modifier.size(18.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onSaveToTimeline,
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1A1D26),
                    border = BorderStroke(1.dp, Color(0x1AFFFFFF)),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("clipper_save_timeline_btn"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                        Text(
                            "Save to timeline",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF1F5F9),
                        )
                    }
                }
                Surface(
                    onClick = onExport,
                    shape = RoundedCornerShape(10.dp),
                    color = ClCyan,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("clipper_export_mp4_btn"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)) {
                        Text(
                            "Export MP4",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black,
                            color = ClCyanText,
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = Color(0x0FFFFFFF))

        // Stage preview area (.clStageArea)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .aspectRatio(aspectRatioFloat)
                    .shadow(18.dp, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                if (stageClip != null) {
                    val trP = (localT / 0.45f).coerceIn(0f, 1f)
                    val baseScale = (stageClip.scale / 100f).coerceIn(0.5f, 2.0f)
                    val effScale = if (stageClip.transition == "zoomIn" && trP < 1f) baseScale * (1.3f - 0.3f * trP) else baseScale
                    val effTransX = when {
                        stageClip.transition == "slideLeft" && trP < 1f -> (1f - trP) * 90f
                        stageClip.transition == "glitch" && trP < 1f -> sin(trP * 42f) * (1f - trP) * 18f
                        else -> 0f
                    }
                    val trAlpha = if (stageClip.transition == "fade" && trP < 1f) trP else 1f
                    val effAlpha = (stageClip.opacity.coerceIn(0.05f, 1f) * trAlpha).coerceIn(0.05f, 1f)
                    val effBlur = when {
                        stageClip.fx == "blur" -> 4.dp
                        stageClip.transition == "blur" && trP < 1f -> ((1f - trP) * 8f).dp
                        else -> 0.dp
                    }
                    val flashAlpha = if (stageClip.transition == "flash" && trP < 1f) (1f - trP) * 0.85f else 0f

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(maskClipShape(stageClip.mask))
                            .graphicsLayer {
                                scaleX = effScale
                                scaleY = effScale
                                translationX = effTransX
                                alpha = effAlpha
                                compositingStrategy = CompositingStrategy.Offscreen
                                blendMode = clipperBlendMode(stageClip.blendMode)
                            }
                            .let { m -> if (effBlur > 0.dp) m.blur(effBlur) else m },
                    ) {
                        val isVideoSrc = stageSrc?.kind == "video" && !stageSrc.uri.isBlank()
                        val posterUri = stageSrc?.thumbUri?.takeIf { it.isNotBlank() } ?: stageSrc?.uri
                        if (isVideoSrc && stageSrc != null) {
                            val srcPosMs = ((stageClip.trimStartSec + localT * stageClip.speed).coerceAtLeast(0f) * 1000f).toLong()
                            StageVideoPreviewSurface(
                                uriString = stageSrc.uri,
                                positionMs = srcPosMs,
                                isPlaying = playing,
                                speed = stageClip.speed,
                                volume = if (music != null) 0.4f else 1f,
                                fitMode = "fill",
                                colorMatrixValues = fxColorMatrixArray(stageClip.fx),
                                blurRadiusPx = effBlur.value * 2f,
                                onFirstFrameReady = { firstVideoFrameReady = true },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        if (!isVideoSrc || !firstVideoFrameReady) {
                            if (!posterUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = posterUri,
                                    contentDescription = stageClip.title,
                                    contentScale = ContentScale.Crop,
                                    colorFilter = fxColorFilter(stageClip.fx),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(StudioIcons.Film, null, tint = Color(0xFF64748B), modifier = Modifier.size(34.dp))
                                }
                            }
                        }
                    }

                    // Vignette overlay
                    if (stageClip.mask == "vignette") {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        0.45f to Color.Transparent,
                                        1.0f to Color(0xD8000000),
                                    ),
                                ),
                        )
                    }
                    // Flash transition overlay
                    if (flashAlpha > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White.copy(alpha = flashAlpha)),
                        )
                    }
                    // Stage badge pills (.clStageBadgeRow)
                    FlowRow(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StagePill("Clip ${stageClipIdx + 1} / ${clips.size}", isCyan = true)
                        if (stageClip.mask != "none") StagePill("Mask: ${stageClip.mask}")
                        if (stageClip.blendMode != "normal") StagePill("Blend: ${stageClip.blendMode}")
                        if (stageClip.transition != "cut") StagePill("Trans: ${stageClip.transition}")
                        if (stageClip.fx != "none") StagePill("FX: ${stageClip.fx}")
                        if (stageClip.speed != 1f) StagePill("${String.format(Locale.US, "%.2f", stageClip.speed)}×")
                    }
                }
            }

            if (directorNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    directorNote,
                    fontSize = 11.5.sp,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Collapsible Bottom Drawer (.clDrawer)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ClDrawerBg),
        ) {
            HorizontalDivider(color = Color(0x14FFFFFF))
            // Drawer Head
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color(0xFFF8FAFC), fontWeight = FontWeight.ExtraBold)) {
                            append(formatClipperMmSs(playTimeSec))
                        }
                        withStyle(SpanStyle(color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold)) {
                            append(" | ${formatClipperMmSs(totalDurSec)}")
                        }
                    },
                    fontSize = 12.sp,
                )
                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleDrawer)
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        StudioIcons.ChevRight,
                        contentDescription = if (drawerOpen) "Hide" else "Edit",
                        tint = Color(0xFFE2E8F0),
                        modifier = Modifier
                            .size(14.dp)
                            .rotate(if (drawerOpen) 90f else -90f),
                    )
                    Text(if (drawerOpen) "Hide" else "Edit", fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE2E8F0))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    ClipMiniIconBtn(StudioIcons.Undo, "Undo", enabled = canUndo, onClick = onUndo)
                    ClipMiniIconBtn(StudioIcons.Redo, "Redo", enabled = canRedo, onClick = onRedo)
                    ClipMiniIconBtn(if (playing) StudioIcons.Pause else StudioIcons.Play, "Play", enabled = clips.isNotEmpty(), onClick = onTogglePlay)
                }
            }

            // Progress track (.clProgTrack)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(Color(0x1AFFFFFF))
                    .pointerInput(totalDurSec) {
                        detectHorizontalDragGestures { change, _ ->
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onSeekSec(frac * totalDurSec)
                        }
                    },
            ) {
                val frac = if (totalDurSec > 0f) (playTimeSec / totalDurSec).coerceIn(0f, 1f) else 0f
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(frac)
                        .background(ClCyan),
                )
            }

            // Music + Numbered Clip Strip (.clClipStripRow)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Music button
                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .width(64.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (music != null) Color(0x2800D5E8) else Color(0xFF232631))
                        .border(1.dp, if (music != null) ClCyan else Color(0x1AFFFFFF), RoundedCornerShape(9.dp))
                        .clickable(onClick = onPickMusic),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(StudioIcons.Music, null, tint = if (music != null) Color(0xFF7EF6FF) else Color(0xFFF1F5F9), modifier = Modifier.size(14.dp))
                    Text(
                        if (music != null) formatClipperMmSs(music.durationSec) else "Music",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (music != null) Color(0xFF7EF6FF) else Color(0xFFF1F5F9),
                    )
                }

                clips.forEachIndexed { idx, clip ->
                    val cSrc = sources.firstOrNull { it.id == clip.sourceId } ?: sources.firstOrNull()
                    val isSel = idx == safeSel
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1C1F2A))
                            .border(
                                width = if (isSel) 2.dp else 1.dp,
                                color = if (isSel) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                            )
                            .clickable { onSelectClip(idx) },
                    ) {
                        val thumb = cSrc?.thumbUri?.takeIf { it.isNotBlank() } ?: cSrc?.uri
                        if (!thumb.isNullOrBlank()) {
                            AsyncImage(
                                model = thumb,
                                contentDescription = clip.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Text(
                            "${idx + 1}",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x88000000))
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                        Text(
                            String.format(Locale.US, "%.1fs", clip.effectiveDurationSec),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFE2E8F0),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xB8000000))
                                .padding(horizontal = 3.dp, vertical = 1.dp),
                        )
                    }
                }
            }

            // Expandable Concat-style Edit Panel (.clExpandedPanel)
            if (drawerOpen && activeClip != null && selSrc != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 315.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Filmstrip Visual Trimmer with draggable yellow handles
                    val maxD = selSrc.durationSec.coerceAtLeast(1f)
                    val pL = (activeClip.trimStartSec / maxD).coerceIn(0f, 0.94f)
                    val pR = (activeClip.trimEndSec / maxD).coerceIn(pL + 0.06f, 1f)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E212B))
                                .clickable(onClick = onTogglePlay),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(if (playing) StudioIcons.Pause else StudioIcons.Play, "Play clip", tint = Color(0xFFF8FAFC), modifier = Modifier.size(16.dp))
                        }

                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF14161E)),
                        ) {
                            val totalW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                            val density = LocalDensity.current
                            Row(modifier = Modifier.fillMaxSize()) {
                                repeat(7) {
                                    val uri = selSrc.thumbUri?.takeIf { it.isNotBlank() } ?: selSrc.uri
                                    if (!uri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = uri,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .border(0.5.dp, Color(0x14FFFFFF)),
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .fillMaxHeight()
                                    .fillMaxWidth(pL)
                                    .background(Color(0xA8000000)),
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight()
                                    .fillMaxWidth(1f - pR)
                                    .background(Color(0xA8000000)),
                            )
                            val startPx = (pL * totalW).roundToInt()
                            val endPx = (pR * totalW).roundToInt()
                            val winWidthDp = with(density) { (endPx - startPx).coerceAtLeast(24).toDp() }
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(startPx, 0) }
                                    .width(winWidthDp)
                                    .fillMaxHeight()
                                    .border(BorderStroke(3.dp, ClYellow)),
                            ) {
                                var dragStartL by remember(activeClip.id) { mutableFloatStateOf(activeClip.trimStartSec) }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .width(18.dp)
                                        .fillMaxHeight()
                                        .background(ClYellow, RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp))
                                        .pointerInput(activeClip.id, maxD) {
                                            detectHorizontalDragGestures(
                                                onDragStart = { dragStartL = activeClip.trimStartSec },
                                                onHorizontalDrag = { _, dx ->
                                                    val deltaSec = (dx / totalW) * maxD
                                                    val next = (dragStartL + deltaSec).coerceIn(0f, (activeClip.trimEndSec - 0.4f).coerceAtLeast(0f))
                                                    dragStartL = next
                                                    onUpdateClip(safeSel, false) { it.copy(trimStartSec = (next * 100).toInt() / 100f) }
                                                },
                                                onDragEnd = { onUpdateClip(safeSel, true) { it } },
                                            )
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(Modifier.width(2.dp).height(16.dp).background(Color(0xFF18181B), RoundedCornerShape(1.dp)))
                                }
                                var dragStartR by remember(activeClip.id) { mutableFloatStateOf(activeClip.trimEndSec) }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(18.dp)
                                        .fillMaxHeight()
                                        .background(ClYellow, RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                                        .pointerInput(activeClip.id, maxD) {
                                            detectHorizontalDragGestures(
                                                onDragStart = { dragStartR = activeClip.trimEndSec },
                                                onHorizontalDrag = { _, dx ->
                                                    val deltaSec = (dx / totalW) * maxD
                                                    val next = (dragStartR + deltaSec).coerceIn((activeClip.trimStartSec + 0.4f).coerceAtMost(maxD), maxD)
                                                    dragStartR = next
                                                    onUpdateClip(safeSel, false) { it.copy(trimEndSec = (next * 100).toInt() / 100f) }
                                                },
                                                onDragEnd = { onUpdateClip(safeSel, true) { it } },
                                            )
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(Modifier.width(2.dp).height(16.dp).background(Color(0xFF18181B), RoundedCornerShape(1.dp)))
                                }
                            }
                            if (stageClipIdx == safeSel) {
                                val srcT = (activeClip.trimStartSec + localT * activeClip.speed).coerceIn(0f, maxD)
                                val headPx = ((srcT / maxD) * totalW).roundToInt()
                                Box(
                                    modifier = Modifier
                                        .offset { IntOffset(headPx, 0) }
                                        .width(2.dp)
                                        .fillMaxHeight()
                                        .background(Color.White),
                                )
                            }
                        }
                    }

                    // Trim readout
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("In: ${formatClipperTenth(activeClip.trimStartSec)}", fontSize = 11.sp, color = Color(0xFF94A3B8))
                        Text(
                            "Clip ${safeSel + 1} · ${activeClip.title}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE2E8F0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        Text(
                            "Out: ${formatClipperTenth(activeClip.trimEndSec)} (${String.format(Locale.US, "%.1fs", activeClip.effectiveDurationSec)})",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                        )
                    }

                    // Concat-aligned Inspector Category Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("Motion & Crop", "Mask & Blend", "Transition", "Filter & FX").forEachIndexed { idx, label ->
                            val sel = inspectorTab == idx
                            Surface(
                                onClick = { inspectorTab = idx },
                                shape = RoundedCornerShape(9.dp),
                                color = if (sel) Color(0x2800D5E8) else ClCtrlBg,
                                border = BorderStroke(1.dp, if (sel) ClCyan else Color(0x16FFFFFF)),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                    Text(
                                        label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sel) ClCyanSoft else Color(0xFFCBD5E1),
                                    )
                                }
                            }
                        }
                    }

                    // Tab Body using Concat StudioParamRow + Chip selectors
                    when (inspectorTab) {
                        0 -> Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ClCtrlBg)
                                .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            StudioParamRow(
                                label = "Speed",
                                value = activeClip.speed,
                                min = 0.25f,
                                max = 4.0f,
                                step = 0.05f,
                                defaultValue = 1.0f,
                                unit = "×",
                                onValueChange = { v -> onUpdateClip(safeSel, true) { it.copy(speed = v) } },
                            )
                            StudioParamRow(
                                label = "Crop / Zoom",
                                value = activeClip.scale.toFloat(),
                                min = 100f,
                                max = 200f,
                                step = 1f,
                                defaultValue = 100f,
                                unit = "%",
                                onValueChange = { v -> onUpdateClip(safeSel, true) { it.copy(scale = v.roundToInt()) } },
                            )
                            StudioParamRow(
                                label = "Opacity",
                                value = activeClip.opacity * 100f,
                                min = 10f,
                                max = 100f,
                                step = 1f,
                                defaultValue = 100f,
                                unit = "%",
                                onValueChange = { v -> onUpdateClip(safeSel, true) { it.copy(opacity = (v / 100f).coerceIn(0.1f, 1f)) } },
                            )
                        }

                        1 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Mask Shape", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CLIPPER_MASK_OPTIONS.forEach { (key, label) ->
                                    ClipperOptionChip(label, activeClip.mask == key) {
                                        onUpdateClip(safeSel, true) { it.copy(mask = key) }
                                    }
                                }
                            }
                            Text("Blend Mode", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CLIPPER_BLEND_OPTIONS.forEach { (key, label) ->
                                    ClipperOptionChip(label, activeClip.blendMode == key) {
                                        onUpdateClip(safeSel, true) { it.copy(blendMode = key) }
                                    }
                                }
                            }
                        }

                        2 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Clip Entrance Transition", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CLIPPER_TRANSITION_OPTIONS.forEach { (key, label) ->
                                    ClipperOptionChip(label, activeClip.transition == key) {
                                        onUpdateClip(safeSel, true) { it.copy(transition = key) }
                                    }
                                }
                            }
                        }

                        else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Visual Color Filter / Effect", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CLIPPER_FX_OPTIONS.forEach { (key, label) ->
                                    ClipperOptionChip(label, activeClip.fx == key) {
                                        onUpdateClip(safeSel, true) { it.copy(fx = key) }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom action bar (.clActBar)
                    HorizontalDivider(color = Color(0x12FFFFFF))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0D0F14))
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        ClipActButton(StudioIcons.ChevLeft, "Move Left", enabled = safeSel > 0, onClick = onMoveLeft)
                        ClipActButton(StudioIcons.Duplicate, "Duplicate", enabled = true, onClick = onDuplicate)
                        ClipActButton(StudioIcons.Split, "Split", enabled = (activeClip.trimEndSec - activeClip.trimStartSec) >= 0.9f, onClick = onSplit)
                        ClipActButton(StudioIcons.ChevRight, "Move Right", enabled = safeSel < clips.lastIndex, onClick = onMoveRight)
                        ClipActButton(StudioIcons.Trash, "Delete", enabled = clips.size > 1, isDanger = true, onClick = onDelete)
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipperOptionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) Color(0x2800D5E8) else ClCtrlBg,
        border = BorderStroke(1.dp, if (selected) ClCyan else Color(0x18FFFFFF)),
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)) {
            Text(
                label,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) ClCyanSoft else Color(0xFFE2E8F0),
            )
        }
    }
}

@Composable
private fun StagePill(label: String, isCyan: Boolean = false) {
    Text(
        label,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        color = if (isCyan) ClCyanSoft else Color(0xFFE2E8F0),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xB0000000))
            .border(1.dp, if (isCyan) Color(0x6600D5E8) else Color(0x24FFFFFF), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun ClipMiniIconBtn(
    icon: ImageVector,
    contentDesc: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x10FFFFFF))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDesc, tint = Color(0xFFE2E8F0), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ClipActButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    isDanger: Boolean = false,
    onClick: () -> Unit,
) {
    val tint = when {
        !enabled -> Color(0xFF64748B)
        isDanger -> Color(0xFFF87171)
        else -> Color(0xFFCBD5E1)
    }
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = tint, maxLines = 1)
    }
}
