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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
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
import com.example.data.CLIPPER_CROP_OPTIONS
import com.example.data.CLIPPER_FX_OPTIONS
import com.example.data.CLIPPER_MASK_OPTIONS
import com.example.data.CLIPPER_SPEED_OPTIONS
import com.example.data.CLIPPER_TRANSITION_OPTIONS
import com.example.data.ClipperClip
import com.example.data.ClipperMusicTrack
import com.example.data.ClipperSource
import com.example.data.formatClipperMmSs
import com.example.data.formatClipperTenth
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

private fun fxColorFilter(fx: String): ColorFilter? = when (fx) {
    "noir" -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    "pop" -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.45f) })
    "warm" -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1.12f, 0f, 0f, 0f, 12f,
                0f, 1.02f, 0f, 0f, 4f,
                0f, 0f, 0.88f, 0f, -8f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
    "cool" -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.90f, 0f, 0f, 0f, -6f,
                0f, 1.00f, 0f, 0f, 2f,
                0f, 0f, 1.16f, 0f, 14f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
    "glow" -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1.1f, 0f, 0f, 0f, 14f,
                0f, 1.1f, 0f, 0f, 14f,
                0f, 0f, 1.1f, 0f, 14f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
    "fade" -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.92f, 0f, 0f, 0f, 18f,
                0f, 0.92f, 0f, 0f, 18f,
                0f, 0f, 0.92f, 0f, 18f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
    else -> null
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0x14FFFFFF))
                    .clickable(onClick = onBack),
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
                ) {
                    Text(
                        "Save to timeline",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF1F5F9),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
                Surface(
                    onClick = onExport,
                    shape = RoundedCornerShape(10.dp),
                    color = ClCyan,
                ) {
                    Text(
                        "Export",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Black,
                        color = ClCyanText,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    )
                }
            }
        }
        HorizontalDivider(color = Color(0x0FFFFFFF))

        // Stage preview area (.clStageArea)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    val baseScale = (stageClip.scale / 100f).coerceIn(1f, 1.85f)
                    val effScale = if (stageClip.transition == "zoomIn" && trP < 1f) baseScale * (1.3f - 0.3f * trP) else baseScale
                    val effTransX = when {
                        stageClip.transition == "slideLeft" && trP < 1f -> (1f - trP) * 90f
                        stageClip.transition == "glitch" && trP < 1f -> sin(trP * 42f) * (1f - trP) * 18f
                        else -> 0f
                    }
                    val effAlpha = if (stageClip.transition == "fade" && trP < 1f) trP else 1f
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
                            }
                            .let { m -> if (effBlur > 0.dp) m.blur(effBlur) else m },
                    ) {
                        val previewUri = stageSrc?.thumbUri ?: stageSrc?.uri
                        if (!previewUri.isNullOrBlank()) {
                            AsyncImage(
                                model = previewUri,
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
                        if (stageClip.transition != "cut") StagePill("Trans: ${stageClip.transition}")
                        if (stageClip.fx != "none") StagePill("FX: ${stageClip.fx}")
                        if (stageClip.speed != 1f) StagePill("${stageClip.speed}×")
                    }
                }
            }

            if (directorNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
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
                    .padding(horizontal = 14.dp, vertical = 7.dp),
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
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleDrawer)
                        .padding(horizontal = 14.dp, vertical = 2.dp),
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Music button
                Column(
                    modifier = Modifier
                        .width(62.dp)
                        .height(44.dp)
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
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1C1F2A))
                            .border(
                                width = if (isSel) 2.dp else 1.dp,
                                color = if (isSel) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                            )
                            .clickable { onSelectClip(idx) },
                    ) {
                        val thumb = cSrc?.thumbUri ?: cSrc?.uri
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

            // Expandable Edit Panel (.clExpandedPanel)
            if (drawerOpen && activeClip != null && selSrc != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 285.dp)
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
                                .size(width = 36.dp, height = 46.dp)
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
                            // Repeated preview strip frames
                            Row(modifier = Modifier.fillMaxSize()) {
                                repeat(7) {
                                    val uri = selSrc.thumbUri ?: selSrc.uri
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
                            // Dim left & right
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
                            // Yellow trim border window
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
                                // Left draggable handle
                                var dragStartL by remember(activeClip.id) { mutableFloatStateOf(activeClip.trimStartSec) }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .width(16.dp)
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
                                // Right draggable handle
                                var dragStartR by remember(activeClip.id) { mutableFloatStateOf(activeClip.trimEndSec) }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(16.dp)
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
                            // White playhead needle if this clip is active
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

                    // 5 Per-clip Dropdown Controls (.clCtrlGrid)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ClipperCtrlDropdown("Mask", CLIPPER_MASK_OPTIONS, activeClip.mask) { v ->
                            onUpdateClip(safeSel, true) { it.copy(mask = v) }
                        }
                        ClipperCtrlDropdown("Transition", CLIPPER_TRANSITION_OPTIONS, activeClip.transition) { v ->
                            onUpdateClip(safeSel, true) { it.copy(transition = v) }
                        }
                        ClipperCtrlDropdown("Effect", CLIPPER_FX_OPTIONS, activeClip.fx) { v ->
                            onUpdateClip(safeSel, true) { it.copy(fx = v) }
                        }
                        ClipperCtrlDropdown(
                            "Speed",
                            CLIPPER_SPEED_OPTIONS.map { it.first.toString() to it.second },
                            activeClip.speed.toString(),
                        ) { v ->
                            onUpdateClip(safeSel, true) { it.copy(speed = v.toFloatOrNull() ?: 1f) }
                        }
                        ClipperCtrlDropdown(
                            "Crop / Zoom",
                            CLIPPER_CROP_OPTIONS.map { it.first.toString() to it.second },
                            activeClip.scale.toString(),
                        ) { v ->
                            onUpdateClip(safeSel, true) { it.copy(scale = v.toIntOrNull() ?: 100) }
                        }
                    }

                    // Bottom action bar (.clActBar)
                    HorizontalDivider(color = Color(0x12FFFFFF))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0D0F14))
                            .padding(vertical = 6.dp),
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x10FFFFFF))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDesc, tint = Color(0xFFE2E8F0), modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun ClipperCtrlDropdown(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val display = options.firstOrNull { it.first == selected }?.second ?: selected
    Box {
        Column(
            modifier = Modifier
                .width(126.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ClCtrlBg)
                .border(1.dp, Color(0x12FFFFFF), RoundedCornerShape(10.dp))
                .clickable { expanded = true }
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(label.uppercase(), fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.4.sp, color = Color(0xFF94A3B8))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFF0E1017))
                    .border(1.dp, if (expanded) ClCyan else Color(0x1FFFFFFF), RoundedCornerShape(7.dp))
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(display, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("▾", fontSize = 10.sp, color = ClCyan)
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(Color(0xFF16181F)),
        ) {
            options.forEach { (value, txt) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            txt,
                            fontSize = 12.5.sp,
                            fontWeight = if (value == selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (value == selected) ClCyan else Color(0xFFE2E8F0),
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    },
                )
            }
        }
    }
}

@Composable
private fun ClipActButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = tint, maxLines = 1)
    }
}
