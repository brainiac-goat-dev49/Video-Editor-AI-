package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.view.Surface as AndroidSurface
import android.view.TextureView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.ClipEffectsEngine
import com.example.data.CutoutProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.ProjectMediaItem
import com.example.data.TimelineClip
import com.example.data.TrackType
import com.example.data.VideoProject
import com.example.data.displayThumbUri
import com.example.data.isVideoMedia
import com.example.ui.components.StudioIcons
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sin

private val STAGE_WRAP_BG = Color(0xFF04060B) // exact #edStageWrap from index.html
private val STAGE_INNER_BG = Color(0xFF111111) // exact #edStage from index.html
private val SAFE_AREA_CYAN = Color(0xCC22D3EE) // exact #edSafeEl from index.html

private fun layerZOrder(clip: TimelineClip): Int = when {
    clip.trackId == "V1" -> 10
    clip.trackType == TrackType.VIDEO -> {
        val num = clip.trackId.removePrefix("V").toIntOrNull() ?: 2
        10 + num.coerceIn(1, 30)
    }
    clip.trackType == TrackType.OVERLAY || clip.trackId == "OV" -> 50
    clip.trackType == TrackType.TEXT || clip.trackId == "T1" -> 70
    else -> 0
}

/**
 * Full-bleed multi-layer preview stage matching index.html (#edStageWrap + #edStage + .edLayer +
 * .edPrevBar + #edSafeEl + #edCoverAddBtn) with aspect-ratio-preserving TextureView video output,
 * live RenderEffect color grading on API 31+, and direct tap-to-select + drag-to-reposition.
 */
@Composable
fun WorkspacePreviewStage(
    project: VideoProject,
    aspectFloat: Float,
    playheadMs: Long,
    isPlaying: Boolean,
    selectedClipId: String?,
    activeSubId: String?,
    activeAudioClip: TimelineClip?,
    safeArea: Boolean,
    holdOriginal: Boolean,
    previewQuality: Int = 0,
    previewSource: ProjectMediaItem? = null,
    onCloseSourcePreview: () -> Unit = {},
    onCycleQuality: () -> Unit = {},
    onSelectAspect: (String) -> Unit = {},
    onCanvasBackdropChange: (mode: String, colorHex: String, blur: Float) -> Unit = { _, _, _ -> },
    onSaveFrame: () -> Unit = {},
    onHoldOriginalChange: (Boolean) -> Unit,
    onToggleSafeArea: () -> Unit,
    onSelectClip: (String?) -> Unit,
    onDragStartUndo: () -> Unit,
    onMoveClip: (clipId: String, x: Float, y: Float) -> Unit,
    onTransformClip: (clipId: String, scale: Float?, rotation: Float?) -> Unit = { _, _, _ -> },
    onCropClip: (clipId: String, l: Float, t: Float, r: Float, b: Float) -> Unit = { _, _, _, _, _ -> },
    onEmptyAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val viewport = rememberStageViewportState()
    var activeGuideX by remember { mutableStateOf<Float?>(null) }
    var activeGuideY by remember { mutableStateOf<Float?>(null) }

    // Global FX/ADJ lane clips affecting the whole stage (index.html:7205-7211)
    val activeGlobalFxClip = remember(project.clips, project.laneMeta, playheadMs) {
        project.clips.lastOrNull {
            it.visible && project.laneMeta[it.trackId]?.hidden != true &&
                (it.trackType == TrackType.EFFECT || it.trackType == TrackType.FILTER) &&
                it.fx != "none" && playheadMs >= it.startTimeMs && playheadMs < it.startTimeMs + it.durationMs
        }
    }

    // All visible active visual/text layers sorted bottom -> top (V1 -> V2..Vn -> OV -> T1)
    val activeVisualLayers = remember(project.clips, project.laneMeta, playheadMs) {
        project.clips
            .filter {
                it.visible && project.laneMeta[it.trackId]?.hidden != true &&
                    (it.trackType == TrackType.VIDEO || it.trackType == TrackType.OVERLAY || it.trackType == TrackType.TEXT) &&
                    playheadMs >= it.startTimeMs && playheadMs < it.startTimeMs + it.durationMs
            }
            .sortedBy { layerZOrder(it) }
    }

    val topMediaClip = remember(activeVisualLayers) {
        activeVisualLayers.lastOrNull { it.trackType == TrackType.VIDEO || it.trackType == TrackType.OVERLAY }
    }
    val hasAnyVisualClipInProject = remember(project.clips) {
        project.clips.any { it.trackType == TrackType.VIDEO || it.trackType == TrackType.OVERLAY || it.trackType == TrackType.TEXT }
    }

    val stageBgColor = remember(project.canvasMode, project.canvasColorHex) {
        if (project.canvasMode == "color") {
            parseCssColor(project.canvasColorHex, STAGE_INNER_BG)
        } else {
            STAGE_INNER_BG
        }
    }

    // #edStageWrap (zero border radius, exact #04060b) with pinch-to-zoom & pan well
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(STAGE_WRAP_BG)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onSelectClip(null) },
                    onDoubleTap = { viewport.reset() },
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (abs(zoom - 1f) > 0.005f || !viewport.isFitted) {
                        viewport.applyZoomPan(zoom, pan, size.width.toFloat(), size.height.toFloat())
                    }
                }
            },
    ) {
        val boxW = maxWidth
        val boxH = maxHeight
        val stageW = if (boxH > 0.dp && (boxW / boxH) > aspectFloat) boxH * aspectFloat else boxW
        val stageH = if (boxH > 0.dp && (boxW / boxH) > aspectFloat) boxH else boxW / aspectFloat
        val stageWPx = with(density) { stageW.toPx() }.coerceAtLeast(1f)
        val stageHPx = with(density) { stageH.toPx() }.coerceAtLeast(1f)

        // #edStage (exact #111111 or custom canvas backdrop, zero border radius)
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(width = stageW, height = stageH)
                .graphicsLayer {
                    scaleX = viewport.zoom
                    scaleY = viewport.zoom
                    translationX = viewport.panX
                    translationY = viewport.panY
                }
                .clipToBounds()
                .background(stageBgColor)
                .testTag("ed_preview_stage")
                .pointerInput(previewSource) {
                    detectTapGestures(
                        onTap = { if (previewSource == null) onSelectClip(null) },
                        onLongPress = { if (previewSource == null) onHoldOriginalChange(true) },
                        onPress = {
                            tryAwaitRelease()
                            onHoldOriginalChange(false)
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            // Canvas backdrop layer (checker / blurred media fill)
            if (previewSource == null) {
                when (project.canvasMode) {
                    "checker" -> TransparencyCheckerCanvas()
                    "blur" -> {
                        val bgPoster = topMediaClip?.displayThumbUri()
                        if (bgPoster != null) {
                            val blurDp = (10f + project.canvasBlur.coerceIn(0f, 1f) * 28f) *
                                when (previewQuality) {
                                    1 -> 0.7f
                                    2 -> 0.45f
                                    else -> 1f
                                }
                            AsyncImage(
                                model = bgPoster,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .blur(blurDp.dp)
                                    .graphicsLayer {
                                        scaleX = 1.18f
                                        scaleY = 1.18f
                                        alpha = 0.75f
                                    },
                            )
                        }
                    }
                }
            }

            if (previewSource != null) {
                // Source preview mode: inspect a library item directly on the monitor
                val srcUri = previewSource.uri
                val srcPoster = previewSource.thumbUri ?: previewSource.uri?.takeIf { previewSource.kind == "image" }
                if (previewSource.kind == "video" && !srcUri.isNullOrBlank()) {
                    TimelineVideoSurface(
                        uriString = srcUri,
                        positionMs = 0L,
                        isPlaying = true,
                        speed = 1f,
                        volume = 1f,
                        fitMode = "fit",
                        colorMatrixValues = null,
                        blurRadiusPx = 0f,
                        onFirstFrameReady = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (srcPoster != null) {
                    AsyncImage(
                        model = srcPoster,
                        contentDescription = previewSource.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    val c1 = parseCssColor(previewSource.gradientStartHex ?: "#334155", Color(0xFF334155))
                    val c2 = parseCssColor(previewSource.gradientEndHex ?: "#0F172A", Color(0xFF0F172A))
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(listOf(c1, c2))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                if (previewSource.kind == "audio") StudioIcons.Music else StudioIcons.Image,
                                contentDescription = previewSource.name,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp),
                            )
                            Text(previewSource.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else if (activeVisualLayers.isNotEmpty()) {
                activeVisualLayers.forEach { layer ->
                    key(layer.id) {
                        val isSelected = layer.id == selectedClipId
                        val isLaneLocked = project.laneMeta[layer.trackId]?.locked == true
                        if (layer.trackType == TrackType.TEXT) {
                            StageTextLayer(
                                clip = layer,
                                playheadMs = playheadMs,
                                stageW = stageW.value,
                                stageWPx = stageWPx,
                                stageHPx = stageHPx,
                                isSelected = isSelected,
                                isLocked = isLaneLocked,
                                onSelect = { onSelectClip(layer.id) },
                                onDragStart = {
                                    onSelectClip(layer.id)
                                    onDragStartUndo()
                                },
                                onDragEnd = {
                                    activeGuideX = null
                                    activeGuideY = null
                                },
                                onMove = { nx, ny ->
                                    val snap = computeStageSnap(nx, ny, layer.id, activeVisualLayers, playheadMs)
                                    activeGuideX = snap.guideXPct
                                    activeGuideY = snap.guideYPct
                                    onMoveClip(layer.id, snap.xPct, snap.yPct)
                                },
                            )
                        } else {
                            val isMuted = project.laneMeta[layer.trackId]?.muted == true
                            val isCropEditing = activeSubId == "crop" && isSelected
                            StageMediaLayer(
                                clip = layer,
                                globalFxClip = activeGlobalFxClip,
                                playheadMs = playheadMs,
                                isPlaying = isPlaying,
                                isMuted = isMuted,
                                holdOriginal = holdOriginal,
                                isCropEditing = isCropEditing,
                                isLocked = isLaneLocked,
                                previewQuality = previewQuality,
                                stageWPx = stageWPx,
                                stageHPx = stageHPx,
                                isSelected = isSelected,
                                onSelect = { onSelectClip(layer.id) },
                                onDragStart = {
                                    onSelectClip(layer.id)
                                    onDragStartUndo()
                                },
                                onDragEnd = {
                                    activeGuideX = null
                                    activeGuideY = null
                                },
                                onMove = { nx, ny ->
                                    val snap = computeStageSnap(nx, ny, layer.id, activeVisualLayers, playheadMs)
                                    activeGuideX = snap.guideXPct
                                    activeGuideY = snap.guideYPct
                                    onMoveClip(layer.id, snap.xPct, snap.yPct)
                                },
                            )
                        }
                    }
                }

                // Active snap alignment guide lines while dragging
                StageSnapGuidesCanvas(guideXPct = activeGuideX, guideYPct = activeGuideY)

                // Active badges (speed / frozen / reversed / quality / A1 audio)
                if (topMediaClip != null) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 42.dp, start = 6.dp, end = 6.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (abs(topMediaClip.speed - 1f) > 0.05f) {
                            StageBadge("${String.format(Locale.US, "%.2f", topMediaClip.speed)}x", Color(0xCC0F766E))
                        }
                        if (topMediaClip.reversed) {
                            StageBadge("REV", Color(0xCC6D28D9))
                        }
                        if (topMediaClip.frozen) {
                            StageBadge("FREEZE", Color(0xCC0284C7))
                        }
                        if (topMediaClip.fitMode == "fill") {
                            StageBadge("FILL", Color(0xCC0E7490))
                        }
                        if (topMediaClip.qualityPreset != "Full HD (1080p)") {
                            val shortQ = when {
                                topMediaClip.qualityPreset.contains("4K") -> "4K"
                                topMediaClip.qualityPreset.contains("720") -> "720p"
                                else -> "HQ"
                            }
                            StageBadge(shortQ, Color(0xCC334155))
                        }
                        if (activeAudioClip != null) {
                            StageBadge("♪ ${activeAudioClip.name.take(14)}", Color(0xCC0E7490))
                        }
                    }
                }

                // Concat-style on-stage transform box + corner scale grips + rotation handle
                val selectedActiveLayer = activeVisualLayers.firstOrNull { it.id == selectedClipId }
                if (selectedActiveLayer != null && activeSubId != "crop" && !holdOriginal) {
                    val locked = project.laneMeta[selectedActiveLayer.trackId]?.locked == true
                    StageTransformOverlay(
                        clip = selectedActiveLayer,
                        playheadMs = playheadMs,
                        isLocked = locked,
                        stageWPx = stageWPx,
                        stageHPx = stageHPx,
                        onTransformStart = onDragStartUndo,
                        onTransformChange = { newScale, newRot ->
                            onTransformClip(selectedActiveLayer.id, newScale, newRot)
                        },
                    )
                }
            } else if (!hasAnyVisualClipInProject) {
                // Exact #edCoverAddBtn from index.html:298-303
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0x296366F1), Color.Transparent),
                            ),
                        )
                        .clickable(onClick = onEmptyAddClick)
                        .testTag("ed_cover_add_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFFA855F7))))
                                .border(2.dp, Color(0x59FFFFFF), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = StudioIcons.Plus,
                                contentDescription = "Add to Cover",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            text = "Tap + to add to Cover",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE2E8F0),
                            style = TextStyle(shadow = Shadow(Color(0xCC000000), Offset(0f, 2f), 8f)),
                        )
                        Text(
                            text = "video · image · text",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF94A3B8),
                        )
                    }
                }
            } else {
                // Playhead sits in a gap between clips
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(StudioIcons.Film, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(26.dp))
                    Text(
                        text = "Nothing under the playhead",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF94A3B8),
                    )
                    Text(
                        text = formatTimecode(playheadMs),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFCBD5E1),
                    )
                }
            }

            // Interactive on-stage crop overlay (single authoritative crop thirds + drag handles)
            val cropTarget = if (previewSource == null && activeSubId == "crop") {
                activeVisualLayers.firstOrNull {
                    it.id == selectedClipId && (it.trackType == TrackType.VIDEO || it.trackType == TrackType.OVERLAY)
                }
            } else null
            if (cropTarget != null) {
                StageCropOverlay(
                    clip = cropTarget,
                    stageWPx = stageWPx,
                    stageHPx = stageHPx,
                    onDragStart = onDragStartUndo,
                    onCropChange = { l, t, r, b -> onCropClip(cropTarget.id, l, t, r, b) },
                )
            }

            // #edSafeEl exact cyan dashed safe area (left/right 6%, top/bottom 9%)
            if (safeArea && previewSource == null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    val x = size.width * 0.06f
                    val y = size.height * 0.09f
                    drawRoundRect(
                        color = SAFE_AREA_CYAN,
                        topLeft = Offset(x, y),
                        size = Size(size.width * 0.88f, size.height * 0.82f),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx(), pathEffect = dash),
                    )
                }
            }
        }

        // Source preview dismissible banner chip
        if (previewSource != null) {
            Surface(
                onClick = onCloseSourcePreview,
                shape = RoundedCornerShape(999.dp),
                color = Color(0xE60E7490),
                border = BorderStroke(1.dp, SAFE_AREA_CYAN),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .testTag("preview_source_close_chip"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Source · ${previewSource.name.take(24)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(StudioIcons.X, contentDescription = "Close source preview", tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }
        } else {
            // .edPrevBar upgraded top gradient overlay (keeping dark/cyan studio look)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color(0xCC020617), Color.Transparent)),
                    )
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (holdOriginal) {
                    Text(
                        text = "ORIGINAL",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        color = Color(0xFFFACC15),
                        maxLines = 1,
                    )
                } else {
                    PreviewRatioPicker(
                        currentAspect = project.aspectRatio,
                        onSelectAspect = onSelectAspect,
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
                ) {
                    if (!viewport.isFitted) {
                        Surface(
                            onClick = { viewport.reset() },
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0x770891B2),
                            border = BorderStroke(1.dp, SAFE_AREA_CYAN),
                            modifier = Modifier.testTag("preview_fit_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(StudioIcons.FitView, contentDescription = "Fit preview", tint = Color.White, modifier = Modifier.size(11.dp))
                                Text("Fit", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                    // Preview quality tier pill (FULL / HALF / QTR)
                    val qLabel = when (previewQuality) {
                        1 -> "HALF"
                        2 -> "QTR"
                        else -> "FULL"
                    }
                    Surface(
                        onClick = onCycleQuality,
                        shape = RoundedCornerShape(8.dp),
                        color = if (previewQuality == 0) Color(0x80020617) else Color(0x664F46E5),
                        border = BorderStroke(1.dp, if (previewQuality == 0) Color(0x44FFFFFF) else Color(0xFF818CF8)),
                        modifier = Modifier.testTag("preview_quality_btn"),
                    ) {
                        Text(
                            text = qLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                        )
                    }
                    // Canvas backdrop popover (Black / Grid / Blur / Color)
                    PreviewCanvasBackdropButton(
                        canvasMode = project.canvasMode,
                        canvasColorHex = project.canvasColorHex,
                        canvasBlur = project.canvasBlur,
                        onChange = onCanvasBackdropChange,
                    )
                    if (topMediaClip != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (holdOriginal) Color(0x66FACC15) else Color(0x80020617))
                                .border(1.dp, if (holdOriginal) Color(0xFFFACC15) else Color(0x44FFFFFF), RoundedCornerShape(8.dp))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            onHoldOriginalChange(true)
                                            tryAwaitRelease()
                                            onHoldOriginalChange(false)
                                        },
                                    )
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = if (holdOriginal) "Orig" else "Compare",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (holdOriginal) Color(0xFFFACC15) else Color.White,
                            )
                        }
                    }
                    Surface(
                        onClick = onToggleSafeArea,
                        shape = RoundedCornerShape(8.dp),
                        color = if (safeArea) Color(0x660891B2) else Color(0x80020617),
                        border = BorderStroke(1.dp, if (safeArea) SAFE_AREA_CYAN else Color(0x44FFFFFF)),
                        modifier = Modifier.testTag("preview_safe_area_btn"),
                    ) {
                        Text(
                            text = if (safeArea) "Safe On" else "Safe",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                        )
                    }
                    if (activeVisualLayers.isNotEmpty()) {
                        Surface(
                            onClick = onSaveFrame,
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0x80020617),
                            border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                            modifier = Modifier.testTag("preview_snapshot_btn"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                            ) {
                                Icon(StudioIcons.Camera, contentDescription = "Save frame PNG", tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
            }
        }

        // #edHoldHint when editing FX / Filter / Adjust / Quality
        if (previewSource == null && topMediaClip != null && activeSubId in listOf("fx_presets", "filter_presets", "adjust_all", "quality")) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xBB020617),
                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp),
            ) {
                Text(
                    text = if (holdOriginal) "Showing original clip" else "Press and hold to compare original",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (holdOriginal) Color(0xFFFACC15) else Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun StageMediaLayer(
    clip: TimelineClip,
    globalFxClip: TimelineClip?,
    playheadMs: Long,
    isPlaying: Boolean,
    isMuted: Boolean,
    holdOriginal: Boolean,
    isCropEditing: Boolean,
    isLocked: Boolean,
    previewQuality: Int,
    stageWPx: Float,
    stageHPx: Float,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onMove: (x: Float, y: Float) -> Unit,
) {
    val latestClip by rememberUpdatedState(clip)
    val latestPlayhead by rememberUpdatedState(playheadMs)
    var dragStartX by remember { mutableFloatStateOf(50f) }
    var dragStartY by remember { mutableFloatStateOf(50f) }
    var dragDeltaPxX by remember { mutableFloatStateOf(0f) }
    var dragDeltaPxY by remember { mutableFloatStateOf(0f) }

    val rawFx = if (holdOriginal) "none" else (if (clip.fx != "none") clip.fx else globalFxClip?.fx ?: "none")
    val animState = if (holdOriginal) {
        ClipEffectsEngine.ClipAnimState()
    } else {
        ClipEffectsEngine.computeClipAnimation(clip, playheadMs, stageWPx, stageHPx)
    }
    val fxMotion = if (holdOriginal) {
        ClipEffectsEngine.FxMotionState()
    } else {
        ClipEffectsEngine.computeFxMotion(clip.copy(fx = rawFx), playheadMs, baseBlurPx = animState.blurPx)
    }
    val fxKey = fxMotion.fxKey
    val fxStrength = fxMotion.fxStrength
    val phase = fxMotion.phase
    val fadeMult = if (holdOriginal) 1f else ClipEffectsEngine.computeFadeMultiplier(clip, playheadMs)

    val animScale = animState.scale
    val animTransY = animState.transY
    val animTransX = animState.transX
    val animRotZ = animState.rotZ
    val animRotY = animState.rotY
    val animRotX = animState.rotX
    val animAlpha = animState.alpha
    val fxZoom = fxMotion.zoom
    val fxShakeX = fxMotion.shakeX
    val fxShakeY = fxMotion.shakeY
    val fxRot = fxMotion.rotZ
    val fxBlurPx = fxMotion.blurPx
    val animProg = animState.wipeProgress
    val inv = 1f - animProg

    val kfPose = interpolateClipKeyframes(clip, playheadMs)
    val effAlpha = if (holdOriginal) 1f else (kfPose.opacity * fadeMult * animAlpha).coerceIn(0f, 1f)
    val composeColorMatrix: ColorMatrix? = if (holdOriginal) null else buildClipColorMatrix(clip, fxKey)
    val colorFilter = composeColorMatrix?.let { ColorFilter.colorMatrix(it) }
    val maskShape: Shape = if (holdOriginal) RoundedCornerShape(0.dp) else buildMaskShape(clip.maskShape)

    val cropActive = !holdOriginal && !isCropEditing &&
        (clip.cropL > 0.5f || clip.cropT > 0.5f || clip.cropR > 0.5f || clip.cropB > 0.5f)
    val wipeShape: Shape? = when {
        holdOriginal -> null
        animState.wipeMode == "left" -> GenericShape { sz, _ ->
            addRect(Rect(0f, 0f, sz.width * animProg, sz.height))
        }
        animState.wipeMode == "up" -> GenericShape { sz, _ ->
            addRect(Rect(0f, sz.height * inv, sz.width, sz.height))
        }
        else -> null
    }
    val cropShape: Shape = if (cropActive) {
        GenericShape { sz, _ ->
            val l = sz.width * (clip.cropL.coerceIn(0f, 45f) / 100f)
            val t = sz.height * (clip.cropT.coerceIn(0f, 45f) / 100f)
            val r = sz.width * (1f - clip.cropR.coerceIn(0f, 45f) / 100f)
            val b = sz.height * (1f - clip.cropB.coerceIn(0f, 45f) / 100f)
            addRect(Rect(l, t, r.coerceAtLeast(l + 4f), b.coerceAtLeast(t + 4f)))
        }
    } else {
        RoundedCornerShape(0.dp)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val sx = if (holdOriginal) 1f else (kfPose.scale / 100f) * animScale * fxZoom * (if (clip.flipH) -1f else 1f)
                val sy = if (holdOriginal) 1f else (kfPose.scale / 100f) * animScale * fxZoom * (if (clip.flipV) -1f else 1f)
                scaleX = sx
                scaleY = sy
                rotationZ = if (holdOriginal) 0f else kfPose.rotation + fxRot + animRotZ
                rotationX = if (holdOriginal) 0f else animRotX
                rotationY = if (holdOriginal) 0f else animRotY
                cameraDistance = 12f * density
                translationX = if (holdOriginal) 0f else ((kfPose.x - 50f) / 100f) * stageWPx + animTransX + fxShakeX
                translationY = if (holdOriginal) 0f else ((kfPose.y - 50f) / 100f) * stageHPx + animTransY + fxShakeY
                alpha = effAlpha
            }
            .then(
                if (clip.blendMode.lowercase() != "normal" && !holdOriginal) {
                    val bm = when (clip.blendMode.lowercase()) {
                        "multiply" -> androidx.compose.ui.graphics.BlendMode.Multiply
                        "screen" -> androidx.compose.ui.graphics.BlendMode.Screen
                        "add" -> androidx.compose.ui.graphics.BlendMode.Plus
                        "lighten" -> androidx.compose.ui.graphics.BlendMode.Lighten
                        "darken" -> androidx.compose.ui.graphics.BlendMode.Darken
                        else -> androidx.compose.ui.graphics.BlendMode.SrcOver
                    }
                    Modifier.drawWithContent {
                        val paint = androidx.compose.ui.graphics.Paint().apply { blendMode = bm }
                        drawContext.canvas.saveLayer(
                            androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height),
                            paint,
                        )
                        drawContent()
                        drawContext.canvas.restore()
                    }
                } else {
                    Modifier
                },
            )
            .clip(cropShape)
            .then(if (wipeShape != null) Modifier.clip(wipeShape) else Modifier)
            .clip(maskShape)
            .then(
                if (isSelected && clip.trackType == TrackType.OVERLAY) {
                    Modifier.border(2.dp, Color(0xE6FFFFFF), RoundedCornerShape(2.dp))
                } else {
                    Modifier
                },
            )
            .pointerInput(clip.id) {
                detectTapGestures(onTap = { onSelect() })
            }
            .then(
                if (!isLocked) {
                    Modifier.pointerInput(clip.id, stageWPx, stageHPx) {
                        detectDragGestures(
                            onDragStart = {
                                val startPose = interpolateClipKeyframes(latestClip, latestPlayhead)
                                dragStartX = startPose.x
                                dragStartY = startPose.y
                                dragDeltaPxX = 0f
                                dragDeltaPxY = 0f
                                onDragStart()
                            },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragDeltaPxX += dragAmount.x
                                dragDeltaPxY += dragAmount.y
                                val nx = (dragStartX + (dragDeltaPxX / stageWPx) * 100f).coerceIn(0f, 100f)
                                val ny = (dragStartY + (dragDeltaPxY / stageHPx) * 100f).coerceIn(0f, 100f)
                                onMove(nx, ny)
                            },
                        )
                    }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        val clipMediaUri = clip.mediaUri
        val isVideo = clip.isVideoMedia() && !clipMediaUri.isNullOrBlank()
        val posterUri = clip.displayThumbUri()
        val contentScale = if (clip.fitMode == "fill") ContentScale.Crop else ContentScale.Fit
        val qualityBlurScale = when (previewQuality) {
            1 -> 0.7f
            2 -> 0.4f
            else -> 1f
        }
        val effectiveBlurPx = fxBlurPx * qualityBlurScale
        var videoFirstFrameReady by remember(clip.id, clipMediaUri) { mutableStateOf(false) }

        val cutoutActive = !holdOriginal && CutoutProcessor.isCutoutActive(clip)
        val previewContext = LocalContext.current
        val cutoutBucket = if (isVideo) ((playheadMs - clip.startTimeMs).coerceAtLeast(0L) / 140L) else 0L
        var keyedBitmap by remember(
            clip.id,
            clipMediaUri,
            posterUri,
            clip.cutoutMode,
            clip.cutoutColorHex,
            clip.cutoutThreshold,
            clip.cutoutSoftness,
            clip.cutoutInvert,
            cutoutActive,
            cutoutBucket,
        ) { mutableStateOf<Bitmap?>(null) }

        if (cutoutActive) {
            LaunchedEffect(
                clip.id,
                clipMediaUri,
                posterUri,
                clip.cutoutMode,
                clip.cutoutColorHex,
                clip.cutoutThreshold,
                clip.cutoutSoftness,
                clip.cutoutInvert,
                cutoutBucket,
            ) {
                val targetUri = clipMediaUri ?: posterUri ?: return@LaunchedEffect
                val rawRelMs = ((playheadMs - clip.startTimeMs).coerceAtLeast(0L) * clip.speed.coerceIn(0.1f, 4f)).toLong()
                val effMs = if (clip.frozen) 0L else rawRelMs
                val processed = withContext(Dispatchers.IO) {
                    val src = decodePreviewBitmapForCutout(previewContext, targetUri, isVideo, effMs, 480)
                        ?: return@withContext null
                    val keyed = CutoutProcessor.applyCutout(src, clip)
                    if (keyed !== src && !src.isRecycled) src.recycle()
                    keyed
                }
                val prev = keyedBitmap
                keyedBitmap = processed
                if (prev != null && prev !== processed && !prev.isRecycled) prev.recycle()
            }
        }
        DisposableEffect(clip.id) {
            onDispose {
                val b = keyedBitmap
                if (b != null && !b.isRecycled) b.recycle()
            }
        }

        if (cutoutActive && keyedBitmap != null && !keyedBitmap!!.isRecycled) {
            Image(
                bitmap = keyedBitmap!!.asImageBitmap(),
                contentDescription = clip.name,
                contentScale = contentScale,
                colorFilter = colorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (effectiveBlurPx > 0.5f) Modifier.blur((effectiveBlurPx / 2.2f).dp) else Modifier),
            )
        } else if (isVideo && clipMediaUri != null) {
            val rawRelMs = ((playheadMs - clip.startTimeMs).coerceAtLeast(0L) * clip.speed.coerceIn(0.1f, 4f)).toLong()
            val relMs = if (clip.frozen) 0L else rawRelMs
            val videoVol = if (isMuted) 0f else (kfPose.volume * fadeMult).coerceIn(0f, 1f)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                // Poster sits behind only until the TextureView renders its first real frame
                if (posterUri != null && !videoFirstFrameReady) {
                    AsyncImage(
                        model = posterUri,
                        contentDescription = clip.name,
                        contentScale = contentScale,
                        colorFilter = colorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (effectiveBlurPx > 0.5f) Modifier.blur((effectiveBlurPx / 2.2f).dp) else Modifier),
                    )
                }
                TimelineVideoSurface(
                    uriString = clipMediaUri,
                    positionMs = relMs,
                    isPlaying = isPlaying && !clip.frozen,
                    speed = clip.speed,
                    volume = videoVol,
                    fitMode = clip.fitMode,
                    colorMatrixValues = composeColorMatrix?.values,
                    blurRadiusPx = effectiveBlurPx,
                    onFirstFrameReady = { videoFirstFrameReady = true },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else if (posterUri != null) {
            AsyncImage(
                model = posterUri,
                contentDescription = clip.name,
                contentScale = contentScale,
                colorFilter = colorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (effectiveBlurPx > 0.5f) Modifier.blur((effectiveBlurPx / 2.2f).dp) else Modifier),
            )
        } else {
            val c1 = parseCssColor(clip.colorHex, Color(0xFF4F46E5))
            val c2 = parseCssColor(clip.gradientEndHex ?: clip.colorHex, Color(0xFF1E1038))
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(c1, c2))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = clip.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Visual post-process overlays (Vignette, Light Leak, Disco, Flash, Scanlines, Grain)
        if (!holdOriginal) {
            val vigAmount = (clip.vignette / 100f).coerceIn(0f, 1f) +
                if (clip.maskShape == "vignette" || fxKey == "noir") 0.45f else 0f
            if (vigAmount > 0.04f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = (vigAmount * 0.78f).coerceIn(0f, 0.85f)),
                                ),
                            ),
                        ),
                )
            }
            if (fxKey == "leak") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0x66FB923C).copy(alpha = 0.4f * fxStrength),
                                    Color.Transparent,
                                    Color(0x55F43F5E).copy(alpha = 0.3f * fxStrength),
                                ),
                            ),
                        ),
                )
            }
            if (fxKey == "disco") {
                val dCol = if (sin(phase * 1.4f) > 0f) Color(0x44A855F7) else Color(0x4422D3EE)
                Box(modifier = Modifier.fillMaxSize().background(dCol.copy(alpha = 0.28f * fxStrength)))
            }
            if (fxKey == "partyflash" || fxKey == "wobblyflash" || fxKey == "flashshake" || fxKey == "onoff") {
                val pulse = (abs(sin(phase * 2.2f)) - 0.58f).coerceAtLeast(0f) * 1.4f * fxStrength
                if (pulse > 0.02f) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = pulse.coerceIn(0f, 0.5f))))
                }
            }
            if (fxKey == "oldtv" || fxKey == "rollfilm") {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 7f
                    var y = 0f
                    while (y < size.height) {
                        drawLine(Color.Black.copy(alpha = 0.18f * fxStrength), Offset(0f, y), Offset(size.width, y), 1.5f)
                        y += step
                    }
                }
            }
            if (fxKey == "chromatic") {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val ew = (size.width * 0.025f).coerceAtLeast(4f)
                    drawRect(Color(0x5522D3EE).copy(alpha = 0.34f * fxStrength), Offset.Zero, Size(ew, size.height))
                    drawRect(Color(0x55E879F9).copy(alpha = 0.34f * fxStrength), Offset(size.width - ew, 0f), Size(ew, size.height))
                }
            }
            if (fxKey == "glitch" && sin(phase * 6.5f) > 0.55f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(Color(0x6622D3EE).copy(alpha = 0.38f * fxStrength), Offset(0f, size.height * 0.22f), Size(size.width * 0.78f, size.height * 0.04f))
                    drawRect(Color(0x66E879F9).copy(alpha = 0.38f * fxStrength), Offset(size.width * 0.24f, size.height * 0.58f), Size(size.width * 0.76f, size.height * 0.04f))
                }
            }
            if (fxKey == "cinematic") {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(0.09f).background(Color.Black.copy(alpha = 0.86f * fxStrength)))
                    Box(modifier = Modifier.fillMaxWidth().weight(0.82f))
                    Box(modifier = Modifier.fillMaxWidth().weight(0.09f).background(Color.Black.copy(alpha = 0.86f * fxStrength)))
                }
            }
            if (fxKey == "videocam") {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = minOf(size.width, size.height) * 0.06f
                    val arm = minOf(size.width, size.height) * 0.09f
                    val st = 2.dp.toPx()
                    val c = Color.White.copy(alpha = 0.85f)
                    drawLine(c, Offset(pad, pad), Offset(pad + arm, pad), st)
                    drawLine(c, Offset(pad, pad), Offset(pad, pad + arm), st)
                    drawLine(c, Offset(size.width - pad, pad), Offset(size.width - pad - arm, pad), st)
                    drawLine(c, Offset(size.width - pad, pad), Offset(size.width - pad, pad + arm), st)
                    drawLine(c, Offset(pad, size.height - pad), Offset(pad + arm, size.height - pad), st)
                    drawLine(c, Offset(pad, size.height - pad), Offset(pad, size.height - pad - arm), st)
                    drawLine(c, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - arm, size.height - pad), st)
                    drawLine(c, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - arm), st)
                    if (sin(phase * 1.2f) > -0.2f) {
                        drawCircle(Color(0xFFEF4444), radius = arm * 0.16f, center = Offset(pad + arm * 0.45f, pad + arm * 0.45f))
                    }
                }
            }
            val grainAmt = (clip.grainAdj / 100f).coerceIn(0f, 1f) +
                if (fxKey == "grain") 0.55f * fxStrength else 0f
            if (grainAmt > 0.08f && previewQuality == 0) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val count = (grainAmt * 160).toInt()
                    val seedBase = (playheadMs / 90L).toInt()
                    for (i in 0 until count) {
                        val px = (((i * 73 + seedBase * 31) % 997) / 997f) * size.width
                        val py = (((i * 151 + seedBase * 47) % 991) / 991f) * size.height
                        val light = (i + seedBase) % 2 == 0
                        drawCircle(
                            color = if (light) Color.White.copy(alpha = 0.15f * grainAmt) else Color.Black.copy(alpha = 0.2f * grainAmt),
                            radius = 1.4f,
                            center = Offset(px, py),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StageTextLayer(
    clip: TimelineClip,
    playheadMs: Long,
    stageW: Float,
    stageWPx: Float,
    stageHPx: Float,
    isSelected: Boolean,
    isLocked: Boolean,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onMove: (x: Float, y: Float) -> Unit,
) {
    val latestClip by rememberUpdatedState(clip)
    val latestPlayhead by rememberUpdatedState(playheadMs)
    var dragStartX by remember { mutableFloatStateOf(50f) }
    var dragStartY by remember { mutableFloatStateOf(50f) }
    var dragDeltaPxX by remember { mutableFloatStateOf(0f) }
    var dragDeltaPxY by remember { mutableFloatStateOf(0f) }

    val localSec = ((playheadMs - clip.startTimeMs) / 1000f).coerceAtLeast(0f)
    val remSec = ((clip.startTimeMs + clip.durationMs - playheadMs) / 1000f).coerceAtLeast(0f)
    val durSec = (clip.durationMs / 1000f).coerceAtLeast(0.2f)
    val animDur = clip.animDuration.coerceIn(0.2f, 2.5f)
    val inT = (localSec / animDur).coerceIn(0f, 1f)
    val outT = (remSec / animDur).coerceIn(0f, 1f)
    val animT = when (clip.animMode.lowercase()) {
        "out" -> outT
        "combo" -> minOf(inT, outT)
        else -> inT
    }
    val invT = 1f - animT
    val animKey = clip.animation.lowercase()

    val rawTxt = clip.textContent ?: clip.name
    val shownTxt = if (animKey == "typewriter") {
        val frac = (localSec / minOf(durSec * 0.75f, 1.8f)).coerceIn(0f, 1f)
        rawTxt.take(ceil(rawTxt.length * frac).toInt().coerceAtLeast(1))
    } else {
        rawTxt
    }

    val txtScale = when (animKey) {
        "pop" -> if (animT < 0.7f) 0.76f + 0.3f * (animT / 0.7f) else 1.06f - 0.06f * ((animT - 0.7f) / 0.3f)
        "zoomin", "zoom_in" -> 0.8f + 0.2f * animT
        "zoom_out" -> 1.24f - 0.24f * animT
        "pulse" -> 1f + 0.06f * abs(sin(localSec * 5f))
        else -> 1f
    }
    val txtShiftX = when (animKey) {
        "slide_left" -> invT * 36f
        "slide_right" -> -invT * 36f
        "shake" -> sin(localSec * 36f) * invT * 10f
        else -> 0f
    }
    val txtShiftY = when (animKey) {
        "slideup", "slide_up" -> invT * 24f
        "slide_down" -> -invT * 24f
        "drop" -> -invT * invT * 42f
        "bounce" -> -sin(animT * PI.toFloat()) * 16f * invT
        else -> 0f
    }
    val kfPose = interpolateClipKeyframes(clip, playheadMs)
    val txtAlpha = (kfPose.opacity * (if (animKey == "fade" || animKey == "fade_in" || animKey == "blur_in") animT else 1f)).coerceIn(0f, 1f)

    val txtColor = parseCssColor(clip.textColor, Color.White)
    val bgCol = parseCssColor(clip.textBg, Color.Transparent)
    val align = when (clip.textAlign) {
        "left" -> TextAlign.Start
        "right" -> TextAlign.End
        else -> TextAlign.Center
    }
    // Proportional font size matching index.html:7273 -> max(8, fontSize * stageW / 640)
    val propFontSp = (clip.fontSize.toFloat() * (stageW / 380f)).coerceIn(10f, 44f)

    val txtShadow = if (animKey == "karaoke") {
        Shadow(Color(0xF2818CF8), Offset(0f, 0f), 14f)
    } else {
        Shadow(Color(0xD9000000), Offset(0f, 2f), 10f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .graphicsLayer {
                translationX = ((kfPose.x - 50f) / 100f) * stageWPx + txtShiftX
                translationY = ((kfPose.y - 50f) / 100f) * stageHPx + txtShiftY
                scaleX = (kfPose.scale / 100f) * txtScale * (if (clip.flipH) -1f else 1f)
                scaleY = (kfPose.scale / 100f) * txtScale * (if (clip.flipV) -1f else 1f)
                rotationZ = kfPose.rotation
                alpha = txtAlpha
            }
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, Color.White, RoundedCornerShape(10.dp))
                } else {
                    Modifier
                },
            )
            .pointerInput(clip.id) {
                detectTapGestures(onTap = { onSelect() })
            }
            .then(
                if (!isLocked) {
                    Modifier.pointerInput(clip.id, stageWPx, stageHPx) {
                        detectDragGestures(
                            onDragStart = {
                                val startPose = interpolateClipKeyframes(latestClip, latestPlayhead)
                                dragStartX = startPose.x
                                dragStartY = startPose.y
                                dragDeltaPxX = 0f
                                dragDeltaPxY = 0f
                                onDragStart()
                            },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragDeltaPxX += dragAmount.x
                                dragDeltaPxY += dragAmount.y
                                val nx = (dragStartX + (dragDeltaPxX / stageWPx) * 100f).coerceIn(5f, 95f)
                                val ny = (dragStartY + (dragDeltaPxY / stageHPx) * 100f).coerceIn(5f, 95f)
                                onMove(nx, ny)
                            },
                        )
                    }
                } else {
                    Modifier
                },
            ),
        contentAlignment = when (clip.textAlign) {
            "left" -> Alignment.CenterStart
            "right" -> Alignment.CenterEnd
            else -> Alignment.Center
        },
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(bgCol)
                .padding(horizontal = if (bgCol != Color.Transparent) 12.dp else 4.dp, vertical = if (bgCol != Color.Transparent) 6.dp else 4.dp),
        ) {
            Text(
                text = shownTxt,
                color = txtColor,
                fontSize = propFontSp.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = align,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = txtShadow),
            )
        }
    }
}

@Composable
private fun StageBadge(text: String, bg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(text, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
    }
}

private fun buildMaskShape(maskKey: String): Shape = when (maskKey.lowercase()) {
    "circle" -> CircleShape
    "rounded" -> RoundedCornerShape(24.dp)
    "split_h" -> GenericShape { sz, _ ->
        addRect(Rect(0f, sz.height * 0.14f, sz.width, sz.height * 0.86f))
    }
    "split_v" -> GenericShape { sz, _ ->
        addRect(Rect(sz.width * 0.14f, 0f, sz.width * 0.86f, sz.height))
    }
    "mirror" -> GenericShape { sz, _ ->
        addRect(Rect(sz.width * 0.08f, sz.height * 0.08f, sz.width * 0.92f, sz.height * 0.92f))
    }
    "filmstrip" -> GenericShape { sz, _ ->
        addRect(Rect(0f, sz.height * 0.12f, sz.width, sz.height * 0.88f))
    }
    "diagonal" -> GenericShape { sz, _ ->
        moveTo(0f, sz.height * 0.12f)
        lineTo(sz.width, 0f)
        lineTo(sz.width, sz.height * 0.88f)
        lineTo(0f, sz.height)
        close()
    }
    "diamond" -> GenericShape { sz, _ ->
        moveTo(sz.width / 2f, 0f)
        lineTo(sz.width, sz.height / 2f)
        lineTo(sz.width / 2f, sz.height)
        lineTo(0f, sz.height / 2f)
        close()
    }
    "heart" -> GenericShape { sz, _ ->
        val w = sz.width
        val h = sz.height
        moveTo(w * 0.5f, h * 0.92f)
        cubicTo(w * 0.06f, h * 0.62f, w * 0.02f, h * 0.16f, w * 0.30f, h * 0.16f)
        cubicTo(w * 0.44f, h * 0.16f, w * 0.50f, h * 0.28f, w * 0.50f, h * 0.34f)
        cubicTo(w * 0.50f, h * 0.28f, w * 0.56f, h * 0.16f, w * 0.70f, h * 0.16f)
        cubicTo(w * 0.98f, h * 0.16f, w * 0.94f, h * 0.62f, w * 0.5f, h * 0.92f)
        close()
    }
    "star" -> GenericShape { sz, _ ->
        val cx = sz.width / 2f
        val cy = sz.height / 2f
        val outerR = minOf(cx, cy) * 0.98f
        val innerR = outerR * 0.44f
        for (i in 0 until 10) {
            val angle = Math.toRadians((-90.0 + i * 36.0))
            val r = if (i % 2 == 0) outerR else innerR
            val px = cx + (kotlin.math.cos(angle) * r).toFloat()
            val py = cy + (sin(angle) * r).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    else -> RoundedCornerShape(0.dp)
}

/**
 * Interactive draggable crop overlay matching Screenshot_20261119-150903.png:
 * Dimmed outer mask, crisp 3x3 rule-of-thirds grid, white corner L-brackets & edge pills.
 * Drag any corner or edge directly on the stage to update cropL / cropT / cropR / cropB live.
 */
@Composable
private fun StageCropOverlay(
    clip: TimelineClip,
    stageWPx: Float,
    stageHPx: Float,
    onDragStart: () -> Unit,
    onCropChange: (l: Float, t: Float, r: Float, b: Float) -> Unit,
) {
    val latestClip by rememberUpdatedState(clip)
    val latestOnCrop by rememberUpdatedState(onCropChange)
    var dragMode by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(clip.id, stageWPx, stageHPx) {
                detectDragGestures(
                    onDragStart = { start ->
                        val lPx = stageWPx * (latestClip.cropL.coerceIn(0f, 45f) / 100f)
                        val tPx = stageHPx * (latestClip.cropT.coerceIn(0f, 45f) / 100f)
                        val rPx = stageWPx * (1f - latestClip.cropR.coerceIn(0f, 45f) / 100f)
                        val bPx = stageHPx * (1f - latestClip.cropB.coerceIn(0f, 45f) / 100f)
                        val hitPad = 42f
                        val nearL = abs(start.x - lPx) < hitPad
                        val nearR = abs(start.x - rPx) < hitPad
                        val nearT = abs(start.y - tPx) < hitPad
                        val nearB = abs(start.y - bPx) < hitPad
                        dragMode = buildString {
                            if (nearL) append('L') else if (nearR) append('R')
                            if (nearT) append('T') else if (nearB) append('B')
                        }.ifEmpty { "MOVE" }
                        onDragStart()
                    },
                    onDrag = { change, drag ->
                        change.consume()
                        val dxPct = (drag.x / stageWPx) * 100f
                        val dyPct = (drag.y / stageHPx) * 100f
                        var l = latestClip.cropL
                        var t = latestClip.cropT
                        var r = latestClip.cropR
                        var b = latestClip.cropB
                        if (dragMode == "MOVE") {
                            val shiftX = dxPct.coerceIn(-l, r)
                            val shiftY = dyPct.coerceIn(-t, b)
                            l += shiftX; r -= shiftX
                            t += shiftY; b -= shiftY
                        } else {
                            if ('L' in dragMode) l = (l + dxPct).coerceIn(0f, (88f - r).coerceAtMost(45f))
                            if ('R' in dragMode) r = (r - dxPct).coerceIn(0f, (88f - l).coerceAtMost(45f))
                            if ('T' in dragMode) t = (t + dyPct).coerceIn(0f, (88f - b).coerceAtMost(45f))
                            if ('B' in dragMode) b = (b - dyPct).coerceIn(0f, (88f - t).coerceAtMost(45f))
                            val lockedRatio = ED_CROP_ASPECTS.firstOrNull { it.key == latestClip.cropAspect }?.ratio
                            if (lockedRatio != null && stageHPx > 1f && stageWPx > 1f) {
                                val remW = (100f - l - r).coerceAtLeast(12f)
                                val stageRatio = stageWPx / stageHPx
                                val desiredRemH = (remW * stageRatio / lockedRatio).coerceIn(12f, 100f)
                                val curH = 100f - t - b
                                val diffH = desiredRemH - curH
                                if ('T' in dragMode) {
                                    t = (t - diffH).coerceIn(0f, (88f - b).coerceAtMost(45f))
                                } else {
                                    b = (b - diffH).coerceIn(0f, (88f - t).coerceAtMost(45f))
                                }
                            }
                        }
                        latestOnCrop(l, t, r, b)
                    },
                )
            },
    ) {
        val remWPct = (100f - clip.cropL - clip.cropR).coerceIn(10f, 100f).toInt()
        val remHPct = (100f - clip.cropT - clip.cropB).coerceIn(10f, 100f).toInt()
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xD9020617))
                .border(1.dp, SAFE_AREA_CYAN.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                .padding(horizontal = 9.dp, vertical = 3.dp),
        ) {
            Text(
                text = "Crop $remWPct% × $remHPct%${if (clip.cropAspect != "custom") " · ${clip.cropAspect}" else ""}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val l = w * (clip.cropL.coerceIn(0f, 45f) / 100f)
            val t = h * (clip.cropT.coerceIn(0f, 45f) / 100f)
            val r = w * (1f - clip.cropR.coerceIn(0f, 45f) / 100f)
            val b = h * (1f - clip.cropB.coerceIn(0f, 45f) / 100f)
            val cw = (r - l).coerceAtLeast(8f)
            val ch = (b - t).coerceAtLeast(8f)

            // Dimmed outer regions
            val maskCol = Color(0x99000000)
            drawRect(maskCol, Offset.Zero, Size(w, t))
            drawRect(maskCol, Offset(0f, b), Size(w, (h - b).coerceAtLeast(0f)))
            drawRect(maskCol, Offset(0f, t), Size(l, ch))
            drawRect(maskCol, Offset(r, t), Size((w - r).coerceAtLeast(0f), ch))

            // Outer white border
            drawRect(Color.White, Offset(l, t), Size(cw, ch), style = Stroke(width = 1.5.dp.toPx()))

            // 3x3 rule-of-thirds grid
            val gridCol = Color(0xAAFFFFFF)
            val gw = 0.8.dp.toPx()
            for (i in 1..2) {
                val gx = l + cw * (i / 3f)
                val gy = t + ch * (i / 3f)
                drawLine(gridCol, Offset(gx, t), Offset(gx, b), gw)
                drawLine(gridCol, Offset(l, gy), Offset(r, gy), gw)
            }

            // Crisp thick white corner L-brackets & edge pills
            val arm = minOf(20.dp.toPx(), cw * 0.25f, ch * 0.25f)
            val sw = 3.2.dp.toPx()
            drawLine(Color.White, Offset(l, t), Offset(l + arm, t), sw)
            drawLine(Color.White, Offset(l, t), Offset(l, t + arm), sw)
            drawLine(Color.White, Offset(r, t), Offset(r - arm, t), sw)
            drawLine(Color.White, Offset(r, t), Offset(r, t + arm), sw)
            drawLine(Color.White, Offset(l, b), Offset(l + arm, b), sw)
            drawLine(Color.White, Offset(l, b), Offset(l, b - arm), sw)
            drawLine(Color.White, Offset(r, b), Offset(r - arm, b), sw)
            drawLine(Color.White, Offset(r, b), Offset(r, b - arm), sw)
            val midArm = minOf(16.dp.toPx(), cw * 0.2f, ch * 0.2f)
            val cx = (l + r) / 2f
            val cy = (t + b) / 2f
            drawLine(Color.White, Offset(cx - midArm / 2f, t), Offset(cx + midArm / 2f, t), sw)
            drawLine(Color.White, Offset(cx - midArm / 2f, b), Offset(cx + midArm / 2f, b), sw)
            drawLine(Color.White, Offset(l, cy - midArm / 2f), Offset(l, cy + midArm / 2f), sw)
            drawLine(Color.White, Offset(r, cy - midArm / 2f), Offset(r, cy + midArm / 2f), sw)
        }
    }
}

/**
 * Computes an exact FIT_CENTER (CSS `object-fit: contain`) Matrix for TextureView so video frames
 * never stretch or distort regardless of container or source video aspect ratio.
 */
private fun applyTextureContainTransform(view: TextureView, videoW: Int, videoH: Int, fitMode: String = "fit") {
    val viewW = view.width
    val viewH = view.height
    if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) {
        view.setTransform(Matrix())
        return
    }
    val viewRatio = viewW.toFloat() / viewH.toFloat()
    val videoRatio = videoW.toFloat() / videoH.toFloat()
    val scaleX: Float
    val scaleY: Float
    if (fitMode == "fill") {
        // object-fit: cover
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewRatio / videoRatio
        }
    } else {
        // object-fit: contain
        if (videoRatio > viewRatio) {
            scaleX = 1f
            scaleY = viewRatio / videoRatio
        } else {
            scaleX = videoRatio / viewRatio
            scaleY = 1f
        }
    }
    val matrix = Matrix().apply {
        setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
    }
    view.setTransform(matrix)
}

/**
 * Renders real local/cached video frames inside a TextureView with exact Fit/Fill
 * aspect ratio transform (zero stretching!) and live GPU RenderEffect color grading on API 31+.
 */
@Composable
private fun TimelineVideoSurface(
    uriString: String,
    positionMs: Long,
    isPlaying: Boolean,
    speed: Float,
    volume: Float,
    fitMode: String = "fit",
    colorMatrixValues: FloatArray?,
    blurRadiusPx: Float,
    onFirstFrameReady: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val player = remember { MediaPlayer() }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var prepared by remember { mutableStateOf(false) }
    var loadedUri by remember { mutableStateOf<String?>(null) }
    var surfaceReady by remember { mutableStateOf(false) }
    var videoW by remember { mutableIntStateOf(0) }
    var videoH by remember { mutableIntStateOf(0) }
    var firstFrameSent by remember(uriString) { mutableStateOf(false) }
    val latestOnFirstFrame by rememberUpdatedState(onFirstFrameReady)

    fun notifyFirstFrame() {
        if (!firstFrameSent) {
            firstFrameSent = true
            latestOnFirstFrame()
        }
    }

    var lastAppliedSpeed by remember(uriString) { mutableFloatStateOf(-1f) }
    var lastAppliedVolume by remember(uriString) { mutableFloatStateOf(-1f) }
    val latestPositionMs by rememberUpdatedState(positionMs)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val latestSpeed by rememberUpdatedState(speed)
    val latestVolume by rememberUpdatedState(volume)

    fun applyPlaybackState(mp: MediaPlayer, targetPosMs: Long, play: Boolean, spd: Float, vol: Float) {
        try {
            val safeVol = vol.coerceIn(0f, 1f)
            if (abs(lastAppliedVolume - safeVol) > 0.02f) {
                lastAppliedVolume = safeVol
                mp.setVolume(safeVol, safeVol)
            }
            val dur = mp.duration.coerceAtLeast(0)
            val clampedTarget = targetPosMs.coerceAtLeast(0L).toInt().let { if (dur > 0) it.coerceAtMost(dur) else it }
            val curPos = mp.currentPosition
            val drift = abs(curPos - clampedTarget)
            val threshold = if (play) 3500 else 12
            if (drift > threshold) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val mode = if (play) MediaPlayer.SEEK_CLOSEST_SYNC else MediaPlayer.SEEK_CLOSEST
                    mp.seekTo(clampedTarget.toLong(), mode)
                } else {
                    mp.seekTo(clampedTarget)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && play) {
                val safeSpd = spd.coerceIn(0.25f, 4.0f)
                if (abs(lastAppliedSpeed - safeSpd) > 0.05f) {
                    lastAppliedSpeed = safeSpd
                    val params = mp.playbackParams ?: PlaybackParams()
                    params.speed = safeSpd
                    mp.playbackParams = params
                }
            }
            if (play && !mp.isPlaying) {
                mp.start()
            } else if (!play && mp.isPlaying) {
                mp.pause()
            }
        } catch (_: IllegalStateException) {
            // Player is resetting or not yet prepared; ignore safely.
        } catch (_: Throwable) {
        }
    }

    LaunchedEffect(videoW, videoH, fitMode, textureViewRef) {
        textureViewRef?.let { tv ->
            tv.post { applyTextureContainTransform(tv, videoW, videoH, fitMode) }
        }
    }

    // Live GPU color grading + blur directly on TextureView video frames (API 31+)
    LaunchedEffect(colorMatrixValues, blurRadiusPx, textureViewRef) {
        val tv = textureViewRef ?: return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val cmEffect = colorMatrixValues?.let {
                RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(AndroidColorMatrix(it)))
            }
            val blurEffect = if (blurRadiusPx > 0.5f) {
                RenderEffect.createBlurEffect(blurRadiusPx, blurRadiusPx, Shader.TileMode.CLAMP)
            } else {
                null
            }
            val combined = when {
                cmEffect != null && blurEffect != null -> RenderEffect.createChainEffect(blurEffect, cmEffect)
                cmEffect != null -> cmEffect
                blurEffect != null -> blurEffect
                else -> null
            }
            tv.setRenderEffect(combined)
        }
    }

    LaunchedEffect(uriString, surfaceReady) {
        if (!surfaceReady) return@LaunchedEffect
        if (loadedUri != uriString) {
            loadedUri = uriString
            prepared = false
            firstFrameSent = false
            lastAppliedSpeed = -1f
            lastAppliedVolume = -1f
            runCatching {
                player.reset()
                val uri = Uri.parse(uriString)
                if (uri.scheme == "file" && uri.path != null) {
                    player.setDataSource(uri.path)
                } else {
                    player.setDataSource(context, uri)
                }
                player.setOnVideoSizeChangedListener { _, w, h ->
                    if (w > 0 && h > 0) {
                        videoW = w
                        videoH = h
                        textureViewRef?.let { tv -> tv.post { applyTextureContainTransform(tv, w, h, fitMode) } }
                    }
                }
                player.setOnInfoListener { _, what, _ ->
                    if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                        notifyFirstFrame()
                    }
                    false
                }
                player.setOnCompletionListener {
                    // Hold final frame cleanly until timeline loops or advances.
                }
                player.setOnPreparedListener { mp ->
                    prepared = true
                    if (mp.videoWidth > 0 && mp.videoHeight > 0) {
                        videoW = mp.videoWidth
                        videoH = mp.videoHeight
                        textureViewRef?.let { tv -> tv.post { applyTextureContainTransform(tv, mp.videoWidth, mp.videoHeight, fitMode) } }
                    }
                    applyPlaybackState(mp, latestPositionMs, latestIsPlaying, latestSpeed, latestVolume)
                }
                player.setOnErrorListener { _, _, _ ->
                    prepared = false
                    true
                }
                player.prepareAsync()
            }
        }
    }

    val seekBucket = if (isPlaying) positionMs / 500L else positionMs / 16L
    LaunchedEffect(prepared, seekBucket, isPlaying, speed, volume) {
        if (prepared) {
            applyPlaybackState(player, latestPositionMs, latestIsPlaying, latestSpeed, latestVolume)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                player.stop()
                player.release()
            }
        }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                textureViewRef = this
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        runCatching { player.setSurface(AndroidSurface(surface)) }
                        applyTextureContainTransform(this@apply, videoW, videoH, fitMode)
                        surfaceReady = true
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                        applyTextureContainTransform(this@apply, videoW, videoH, fitMode)
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        surfaceReady = false
                        runCatching { player.setSurface(null) }
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
                        if (prepared && videoW > 0 && videoH > 0) {
                            notifyFirstFrame()
                        }
                    }
                }
            }
        },
        update = { tv ->
            textureViewRef = tv
            if (videoW > 0 && videoH > 0) {
                applyTextureContainTransform(tv, videoW, videoH, fitMode)
            }
        },
        modifier = modifier,
    )
}

private fun decodePreviewBitmapForCutout(
    context: android.content.Context,
    uriStr: String,
    isVideo: Boolean,
    relMs: Long,
    maxSide: Int,
): Bitmap? {
    return runCatching {
        val raw = if (isVideo) {
            val retriever = MediaMetadataRetriever()
            try {
                val uri = Uri.parse(uriStr)
                when (uri.scheme) {
                    "file" -> retriever.setDataSource(uri.path.orEmpty())
                    "content" -> retriever.setDataSource(context, uri)
                    else -> {
                        val f = File(uriStr)
                        if (f.exists()) retriever.setDataSource(f.absolutePath) else retriever.setDataSource(context, uri)
                    }
                }
                retriever.getFrameAtTime(relMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } finally {
                runCatching { retriever.release() }
            }
        } else {
            val uri = Uri.parse(uriStr)
            val bytes = when (uri.scheme) {
                "file" -> File(uri.path.orEmpty()).readBytes()
                "content" -> context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                else -> File(uriStr).takeIf { it.exists() }?.readBytes()
            } ?: return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxSide * 2 || bounds.outHeight / sample > maxSide * 2) {
                sample *= 2
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@runCatching null

        val w = raw.width
        val h = raw.height
        val longest = maxOf(w, h)
        if (longest <= maxSide) return@runCatching raw
        val scale = maxSide.toFloat() / longest.toFloat()
        val nw = (w * scale).toInt().coerceAtLeast(16)
        val nh = (h * scale).toInt().coerceAtLeast(16)
        val scaled = Bitmap.createScaledBitmap(raw, nw, nh, true)
        if (scaled !== raw && !raw.isRecycled) raw.recycle()
        scaled
    }.getOrNull()
}
