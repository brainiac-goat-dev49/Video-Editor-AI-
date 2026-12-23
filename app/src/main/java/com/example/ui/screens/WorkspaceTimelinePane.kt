package com.example.ui.screens

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.view.Surface as AndroidSurface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.TimelineClip
import com.example.data.TrackType
import com.example.data.VideoProject
import com.example.data.displayThumbUri
import com.example.data.isAudioMedia
import com.example.data.isVideoMedia
import com.example.ui.components.RenameProjectModal
import com.example.ui.components.StudioIcons
import com.example.ui.components.UrlImportModal
import com.example.ui.theme.AccentGradient
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun WorkspaceTimelinePane(
    viewModel: EditorViewModel,
    project: VideoProject,
    showMobileBack: Boolean,
    onBack: () -> Unit,
    onExportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val playheadMs by viewModel.playheadPositionMs.collectAsStateWithLifecycle()
    val selectedClipId by viewModel.selectedClipId.collectAsStateWithLifecycle()
    val activeLaneId by viewModel.activeLaneId.collectAsStateWithLifecycle()
    val uploadTargetTrack by viewModel.uploadTargetTrack.collectAsStateWithLifecycle()
    val zoomPercent by viewModel.zoomPercent.collectAsStateWithLifecycle()
    val safeArea by viewModel.safeAreaEnabled.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val isGeneratingCaptions by viewModel.isGeneratingCaptions.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    var activeToolId by remember { mutableStateOf<String?>(null) }
    var activeSubId by remember { mutableStateOf<String?>(null) }
    var quickBarLaneId by remember { mutableStateOf<String?>(null) }
    var renameLaneTarget by remember { mutableStateOf<TimelineLaneSpec?>(null) }
    var showAspectMenu by remember { mutableStateOf(false) }
    var showUrlModal by remember { mutableStateOf(false) }
    var replaceMode by remember { mutableStateOf(false) }
    var holdOriginal by remember { mutableStateOf(false) }

    val visualPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            if (replaceMode) {
                viewModel.replaceSelectedClipMedia(uri.toString())
                replaceMode = false
            } else {
                val targetLane = uploadTargetTrack.ifBlank { "V1" }
                val type = if (targetLane == "OV") TrackType.OVERLAY else TrackType.VIDEO
                viewModel.cacheAndAddLocalClip(
                    trackType = type,
                    name = if (type == TrackType.OVERLAY) "Overlay" else "Media clip",
                    durationMs = 5000L,
                    colorHex = if (type == TrackType.OVERLAY) "#7c3aed" else "#4f46e5",
                    sourceUri = uri.toString(),
                    targetTrackId = targetLane,
                )
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            viewModel.cacheAndAddLocalClip(
                trackType = TrackType.AUDIO,
                name = "Audio clip",
                durationMs = 6000L,
                colorHex = "#0891b2",
                sourceUri = uri.toString(),
                targetTrackId = "A1",
            )
        }
    }

    val openToolSub: (String, String) -> Unit = { tid, sid ->
        activeToolId = tid
        activeSubId = sid
        quickBarLaneId = null
        val needsSel = sid in listOf(
            "timing", "transform", "speed", "fade", "volume", "opacity", "text_edit",
            "text_style", "fx_presets", "filter_presets", "adjust_all", "animation",
            "crop", "replace", "quality", "freeze", "reverse", "mask", "link_clip",
        )
        if (needsSel) viewModel.ensureSelectedClip()
    }

    val selectedClip = remember(project.clips, selectedClipId) {
        project.clips.firstOrNull { it.id == selectedClipId }
    }

    val laneList = remember(project.extraVideoTracks, project.laneMeta, project.clips) {
        val out = mutableListOf(
            TimelineLaneSpec("V1", viewModel.laneDisplayName(project, "V1"), StudioIcons.Film, isVideo = true),
            TimelineLaneSpec("OV", viewModel.laneDisplayName(project, "OV"), StudioIcons.Layers, isOverlay = true),
        )
        viewModel.videoTrackIds(project).forEach { tid ->
            if (tid != "V1") {
                out.add(
                    TimelineLaneSpec(
                        id = tid,
                        label = viewModel.laneDisplayName(project, tid),
                        icon = StudioIcons.Film,
                        isVideo = true,
                        isExtraVideo = true,
                    ),
                )
            }
        }
        out.add(TimelineLaneSpec("A1", viewModel.laneDisplayName(project, "A1"), StudioIcons.Music, isAudio = true))
        out.add(TimelineLaneSpec("T1", viewModel.laneDisplayName(project, "T1"), StudioIcons.Type))
        out.add(TimelineLaneSpec("FX", viewModel.laneDisplayName(project, "FX"), StudioIcons.Spark))
        out.add(TimelineLaneSpec("ADJ", viewModel.laneDisplayName(project, "ADJ"), StudioIcons.Rings))
        out
    }

    val totalMs = project.durationMs.coerceAtLeast(5000L)
    val aspectFloat = ED_ASPECTS.firstOrNull { it.key == project.aspectRatio }?.ratio ?: (16f / 9f)
    val paneBg = if (palette.isLight) Color(0xFFEEF2F7) else Color(0xFF0A0D16)
    val headerBg = if (palette.isLight) Color.White else Color(0xFF0C1226)
    val barBg = if (palette.isLight) Color.White else Color(0xFF070A11)

    // Active clips on stage (respecting lane hidden & clip visible)
    val activeVideoClip = remember(project.clips, project.laneMeta, playheadMs) {
        project.clips.lastOrNull {
            it.visible && project.laneMeta[it.trackId]?.hidden != true &&
                (it.trackType == TrackType.VIDEO || it.trackType == TrackType.OVERLAY) &&
                playheadMs >= it.startTimeMs && playheadMs <= it.startTimeMs + it.durationMs
        }
    }
    val activeFxClip = remember(project.clips, project.laneMeta, playheadMs) {
        project.clips.lastOrNull {
            it.visible && project.laneMeta[it.trackId]?.hidden != true &&
                (it.trackType == TrackType.EFFECT || it.trackType == TrackType.FILTER) &&
                it.fx != "none" && playheadMs >= it.startTimeMs && playheadMs <= it.startTimeMs + it.durationMs
        }
    }
    val activeTextClip = remember(project.clips, project.laneMeta, playheadMs) {
        project.clips.lastOrNull {
            it.visible && project.laneMeta[it.trackId]?.hidden != true &&
                it.trackType == TrackType.TEXT &&
                playheadMs >= it.startTimeMs && playheadMs <= it.startTimeMs + it.durationMs
        }
    }
    val activeAudioClip = remember(project.clips, project.laneMeta, playheadMs) {
        project.clips.lastOrNull {
            it.visible && project.laneMeta[it.trackId]?.muted != true &&
                it.trackType == TrackType.AUDIO &&
                playheadMs >= it.startTimeMs && playheadMs <= it.startTimeMs + it.durationMs
        }
    }

    // Real A1 audio clip playback synced with timeline playhead, volume & mute
    val ctx = LocalContext.current
    val audioPlayer = remember { MediaPlayer() }
    var loadedAudioUri by remember { mutableStateOf<String?>(null) }
    var audioPrepared by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                audioPlayer.stop()
                audioPlayer.release()
            }
        }
    }

    LaunchedEffect(activeAudioClip?.mediaUri, activeAudioClip?.id, isPlaying, playheadMs / 120L) {
        val clip = activeAudioClip
        val uriStr = clip?.mediaUri?.takeIf { clip.isAudioMedia() && it.isNotBlank() }
        if (uriStr == null || !isPlaying) {
            if (audioPrepared && runCatching { audioPlayer.isPlaying }.getOrDefault(false)) {
                runCatching { audioPlayer.pause() }
            }
            return@LaunchedEffect
        }
        val relMs = (playheadMs - clip.startTimeMs).coerceAtLeast(0L).toInt()
        val vol = clip.volume.coerceIn(0f, 1f)
        if (loadedAudioUri != uriStr) {
            loadedAudioUri = uriStr
            audioPrepared = false
            runCatching {
                audioPlayer.reset()
                audioPlayer.setDataSource(ctx, Uri.parse(uriStr))
                audioPlayer.setOnPreparedListener { mp ->
                    audioPrepared = true
                    runCatching {
                        mp.setVolume(vol, vol)
                        mp.seekTo(relMs.coerceAtMost(mp.duration.coerceAtLeast(0)))
                        mp.start()
                    }
                }
                audioPlayer.setOnErrorListener { _, _, _ ->
                    audioPrepared = false
                    true
                }
                audioPlayer.prepareAsync()
            }
        } else if (audioPrepared) {
            runCatching {
                audioPlayer.setVolume(vol, vol)
                if (abs(audioPlayer.currentPosition - relMs) > 380) {
                    audioPlayer.seekTo(relMs.coerceAtMost(audioPlayer.duration.coerceAtLeast(0)))
                }
                if (!audioPlayer.isPlaying) audioPlayer.start()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(paneBg),
    ) {
        // .edPaneHeader
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBg)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (showMobileBack) {
                IconButton(onClick = onBack) {
                    Icon(StudioIcons.Back, contentDescription = "Back to Home", tint = palette.txt, modifier = Modifier.size(18.dp))
                }
            }
            Icon(StudioIcons.Film, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
            Text(
                text = "Timeline Editor",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = palette.txt,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box {
                Surface(
                    onClick = { showAspectMenu = true },
                    shape = RoundedCornerShape(8.dp),
                    color = palette.acc.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, palette.acc.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = project.aspectRatio,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.txt,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }
                DropdownMenu(expanded = showAspectMenu, onDismissRequest = { showAspectMenu = false }) {
                    ED_ASPECTS.forEach { preset ->
                        DropdownMenuItem(
                            text = { Text(preset.label, fontWeight = if (preset.key == project.aspectRatio) FontWeight.Bold else FontWeight.Normal) },
                            onClick = {
                                viewModel.setAspectRatio(preset.key)
                                showAspectMenu = false
                            },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                onClick = { showUrlModal = true },
                shape = RoundedCornerShape(10.dp),
                color = palette.optionBg,
                border = BorderStroke(1.dp, palette.line),
                modifier = Modifier.testTag("ed_import_url_btn"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(StudioIcons.Link, contentDescription = "YouTube / Web", tint = palette.acc, modifier = Modifier.size(13.dp))
                    Text("Web", color = palette.txt, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(AccentGradient))
                    .clickable(onClick = onExportClick)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("ws_export_btn"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(StudioIcons.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    Text("Export", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = palette.line)

        // #edStageWrap (100% full-bleed borderless preview stage matching index.html)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black),
        ) {
            val boxW = maxWidth
            val boxH = maxHeight
            val stagePair = if (boxH > 0.dp && (boxW / boxH) > aspectFloat) {
                (boxH * aspectFloat) to boxH
            } else {
                boxW to (boxW / aspectFloat)
            }
            val stageW = stagePair.first
            val stageH = stagePair.second

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(width = stageW, height = stageH)
                    .clipToBounds()
                    .background(Brush.linearGradient(listOf(Color(0xFF141B38), Color(0xFF1E1038))))
                    .pointerInput(activeVideoClip?.id) {
                        if (activeVideoClip != null) {
                            detectTapGestures(
                                onPress = {
                                    holdOriginal = true
                                    tryAwaitRelease()
                                    holdOriginal = false
                                },
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (activeVideoClip != null) {
                    val elapsedSec = ((playheadMs - activeVideoClip.startTimeMs) / 1000f).coerceAtLeast(0f)
                    val remSec = ((activeVideoClip.startTimeMs + activeVideoClip.durationMs - playheadMs) / 1000f).coerceAtLeast(0f)
                    val fxKey = if (holdOriginal) "none" else (if (activeVideoClip.fx != "none") activeVideoClip.fx else activeFxClip?.fx ?: "none").lowercase()
                    val fxSpeed = activeVideoClip.fxSpeed.coerceIn(0.25f, 4f)
                    val fxStrength = (activeVideoClip.fxRange / 100f).coerceIn(0f, 1f)
                    val phase = elapsedSec * fxSpeed * 6.283f

                    val fadeInAlpha = if (activeVideoClip.fadeIn > 0.05f) (elapsedSec / activeVideoClip.fadeIn).coerceIn(0f, 1f) else 1f
                    val fadeOutAlpha = if (activeVideoClip.fadeOut > 0.05f) (remSec / activeVideoClip.fadeOut).coerceIn(0f, 1f) else 1f
                    val clipAnim = if (holdOriginal) "none" else activeVideoClip.animation.lowercase()

                    // Entry animation math
                    val animProg = (elapsedSec / 0.55f).coerceIn(0f, 1f)
                    val animScale = when (clipAnim) {
                        "zoom_in", "zoomin" -> 0.85f + 0.15f * animProg
                        "pop" -> if (animProg < 0.7f) 0.78f + 0.3f * (animProg / 0.7f) else 1.08f - 0.08f * ((animProg - 0.7f) / 0.3f)
                        else -> 1f
                    }
                    val animTransY = when (clipAnim) {
                        "slide_up" -> (1f - animProg) * 52f
                        "bounce" -> -abs(sin(elapsedSec * 7f)) * (1f - animProg) * 28f
                        else -> 0f
                    }
                    val animTransX = when (clipAnim) {
                        "slideleft" -> (1f - animProg) * 60f
                        "shake" -> sin(elapsedSec * 36f) * (1f - animProg) * 14f
                        else -> 0f
                    }
                    val animAlpha = when (clipAnim) {
                        "fade_in", "fade" -> animProg
                        else -> 1f
                    }

                    // Dynamic FX motion
                    val fxZoom = when (fxKey) {
                        "minizoom" -> 1f + 0.06f * fxStrength * (0.5f + 0.5f * sin(phase))
                        "beatzoom" -> 1f + 0.12f * fxStrength * abs(sin(phase * 1.6f))
                        "slamzoom" -> 1f + 0.18f * fxStrength * (1f - (elapsedSec * fxSpeed % 1f))
                        "tunnelzoom", "slowzooms" -> 1f + 0.16f * fxStrength * ((elapsedSec * 0.25f * fxSpeed) % 1f)
                        "zoomlens" -> 1f + 0.1f * fxStrength * abs(sin(phase * 0.8f))
                        else -> 1f
                    }
                    val fxShakeX = when (fxKey) {
                        "shake", "camerashake", "flashshake", "kinetic" -> sin(phase * 5.2f) * 8f * fxStrength
                        "glitch", "chromatic" -> if (sin(phase * 7.5f) > 0.78f) 6f * fxStrength else 0f
                        else -> 0f
                    }
                    val fxShakeY = when (fxKey) {
                        "camerashake", "flashshake" -> sin(phase * 4.3f) * 5f * fxStrength
                        else -> 0f
                    }
                    val fxRot = when (fxKey) {
                        "wobblyflash" -> sin(phase * 2.5f) * 2.5f * fxStrength
                        else -> 0f
                    }
                    val fxBlurDp = when (fxKey) {
                        "blur" -> (6f * fxStrength).dp
                        "camfocus" -> (2.5f * fxStrength * abs(sin(phase * 0.4f))).dp
                        else -> 0.dp
                    }

                    val effAlpha = if (holdOriginal) 1f else (activeVideoClip.opacity * fadeInAlpha * fadeOutAlpha * animAlpha).coerceIn(0f, 1f)
                    val colorFilter = if (holdOriginal) null else ColorFilter.colorMatrix(buildClipColorMatrix(activeVideoClip, fxKey))
                    val maskShape: Shape = if (holdOriginal) RoundedCornerShape(0.dp) else buildMaskShape(activeVideoClip.maskShape)

                    // Real crop rect applied via GenericShape when any crop edge > 0
                    val cropActive = !holdOriginal && activeSubId != "crop" &&
                        (activeVideoClip.cropL > 0.5f || activeVideoClip.cropT > 0.5f || activeVideoClip.cropR > 0.5f || activeVideoClip.cropB > 0.5f)
                    val cropShape: Shape = if (cropActive) {
                        GenericShape { sz, _ ->
                            val l = sz.width * (activeVideoClip.cropL.coerceIn(0f, 45f) / 100f)
                            val t = sz.height * (activeVideoClip.cropT.coerceIn(0f, 45f) / 100f)
                            val r = sz.width * (1f - activeVideoClip.cropR.coerceIn(0f, 45f) / 100f)
                            val b = sz.height * (1f - activeVideoClip.cropB.coerceIn(0f, 45f) / 100f)
                            addRect(Rect(l, t, r.coerceAtLeast(l + 4f), b.coerceAtLeast(t + 4f)))
                        }
                    } else {
                        RoundedCornerShape(0.dp)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(cropShape)
                            .clip(maskShape)
                            .graphicsLayer {
                                val sx = if (holdOriginal) 1f else (activeVideoClip.scale / 100f) * animScale * fxZoom * (if (activeVideoClip.flipH) -1f else 1f)
                                val sy = if (holdOriginal) 1f else (activeVideoClip.scale / 100f) * animScale * fxZoom * (if (activeVideoClip.flipV) -1f else 1f)
                                scaleX = sx
                                scaleY = sy
                                rotationZ = if (holdOriginal) 0f else activeVideoClip.rotation + fxRot
                                translationX = if (holdOriginal) 0f else (activeVideoClip.x - 50f) * 2.5f + animTransX + fxShakeX
                                translationY = if (holdOriginal) 0f else (activeVideoClip.y - 50f) * 2.0f + animTransY + fxShakeY
                                alpha = effAlpha
                            }
                            .then(if (fxBlurDp > 0.dp) Modifier.blur(fxBlurDp) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        val clipMediaUri = activeVideoClip.mediaUri
                        val isVideo = activeVideoClip.isVideoMedia() && !clipMediaUri.isNullOrBlank()
                        val posterUri = activeVideoClip.displayThumbUri()
                        if (isVideo && clipMediaUri != null) {
                            val relMs = (playheadMs - activeVideoClip.startTimeMs).coerceAtLeast(0L)
                            val videoVol = if (project.laneMeta[activeVideoClip.trackId]?.muted == true) 0f else activeVideoClip.volume.coerceIn(0f, 1f)
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (posterUri != null) {
                                    AsyncImage(
                                        model = posterUri,
                                        contentDescription = activeVideoClip.name,
                                        contentScale = ContentScale.Crop,
                                        colorFilter = colorFilter,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                TimelineVideoSurface(
                                    uriString = clipMediaUri,
                                    positionMs = relMs,
                                    isPlaying = isPlaying && !activeVideoClip.frozen,
                                    speed = activeVideoClip.speed,
                                    volume = videoVol,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        } else if (posterUri != null) {
                            AsyncImage(
                                model = posterUri,
                                contentDescription = activeVideoClip.name,
                                contentScale = ContentScale.Crop,
                                colorFilter = colorFilter,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            val c1 = parseCssColor(activeVideoClip.colorHex, Color(0xFF4F46E5))
                            val c2 = parseCssColor(activeVideoClip.gradientEndHex ?: activeVideoClip.colorHex, Color(0xFF1E1038))
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.linearGradient(listOf(c1, c2))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = activeVideoClip.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                )
                            }
                        }
                    }

                    // Visual post-process overlays (Vignette, Grain, Light Leak, Old TV, Flash, Chromatic)
                    if (!holdOriginal) {
                        val vigAmount = ((activeVideoClip.vignette / 100f).coerceIn(0f, 1f)) +
                            if (activeVideoClip.maskShape == "vignette" || fxKey == "noir") 0.45f else 0f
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
                        val grainAmt = (activeVideoClip.grainAdj / 100f).coerceIn(0f, 1f) +
                            if (fxKey == "grain") 0.55f * fxStrength else 0f
                        if (grainAmt > 0.08f) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val count = (grainAmt * 180).toInt()
                                val seedBase = (playheadMs / 90L).toInt()
                                for (i in 0 until count) {
                                    val px = (((i * 73 + seedBase * 31) % 997) / 997f) * size.width
                                    val py = (((i * 151 + seedBase * 47) % 991) / 991f) * size.height
                                    val light = (i + seedBase) % 2 == 0
                                    drawCircle(
                                        color = if (light) Color.White.copy(alpha = 0.16f * grainAmt) else Color.Black.copy(alpha = 0.2f * grainAmt),
                                        radius = 1.4f,
                                        center = Offset(px, py),
                                    )
                                }
                            }
                        }
                    }

                    // Active status badges (speed / frozen / reversed / quality / A1 audio)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (abs(activeVideoClip.speed - 1f) > 0.05f) {
                            StageBadge("${String.format(Locale.US, "%.2f", activeVideoClip.speed)}x", Color(0xCC0F766E))
                        }
                        if (activeVideoClip.reversed) {
                            StageBadge("REV", Color(0xCC6D28D9))
                        }
                        if (activeVideoClip.frozen) {
                            StageBadge("FREEZE", Color(0xCC0284C7))
                        }
                        if (activeVideoClip.qualityPreset != "Full HD (1080p)") {
                            val shortQ = when {
                                activeVideoClip.qualityPreset.contains("4K") -> "4K"
                                activeVideoClip.qualityPreset.contains("720") -> "720p"
                                else -> "HQ"
                            }
                            StageBadge(shortQ, Color(0xCC334155))
                        }
                        if (activeAudioClip != null) {
                            StageBadge("♪ ${activeAudioClip.name.take(14)}", Color(0xCC0E7490))
                        }
                    }

                    // Crop guide thirds overlay when Crop sub-tool is open
                    if (activeSubId == "crop" && selectedClip?.id == activeVideoClip.id) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val l = size.width * (activeVideoClip.cropL / 100f)
                            val t = size.height * (activeVideoClip.cropT / 100f)
                            val r = size.width * (1f - activeVideoClip.cropR / 100f)
                            val b = size.height * (1f - activeVideoClip.cropB / 100f)
                            val w = (r - l).coerceAtLeast(10f)
                            val h = (b - t).coerceAtLeast(10f)
                            val guide = Color(0xCCFFFFFF)
                            drawLine(guide, Offset(l, t), Offset(r, t), 2.5f)
                            drawLine(guide, Offset(l, b), Offset(r, b), 2.5f)
                            drawLine(guide, Offset(l, t), Offset(l, b), 2.5f)
                            drawLine(guide, Offset(r, t), Offset(r, b), 2.5f)
                            drawLine(guide.copy(alpha = 0.5f), Offset(l + w / 3f, t), Offset(l + w / 3f, b), 1f)
                            drawLine(guide.copy(alpha = 0.5f), Offset(l + 2f * w / 3f, t), Offset(l + 2f * w / 3f, b), 1f)
                            drawLine(guide.copy(alpha = 0.5f), Offset(l, t + h / 3f), Offset(r, t + h / 3f), 1f)
                            drawLine(guide.copy(alpha = 0.5f), Offset(l, t + 2f * h / 3f), Offset(r, t + 2f * h / 3f), 1f)
                        }
                    }
                } else if (project.clips.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                replaceMode = false
                                viewModel.setUploadTargetTrack("V1")
                                visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0x336366F1))
                                .border(1.dp, Color(0xFF6366F1), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(StudioIcons.Plus, contentDescription = "Add to Cover", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Text("Tap + to add to Cover", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("video · image · text", fontSize = 10.sp, color = Color(0xFF94A3B8))
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(StudioIcons.Film, contentDescription = null, tint = Color(0xFF818CF8), modifier = Modifier.size(24.dp))
                        Text(formatTimecode(playheadMs), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                // Styled text overlay on stage
                if (activeTextClip != null) {
                    val txtColor = parseCssColor(activeTextClip.textColor, Color.White)
                    val bgCol = parseCssColor(activeTextClip.textBg, Color.Transparent)
                    val align = when (activeTextClip.textAlign) {
                        "left" -> TextAlign.Start
                        "right" -> TextAlign.End
                        else -> TextAlign.Center
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp, start = 10.dp, end = 10.dp)
                            .graphicsLayer {
                                translationX = (activeTextClip.x - 50f) * 2.0f
                                translationY = (activeTextClip.y - 78f) * 1.4f
                                alpha = activeTextClip.opacity.coerceIn(0f, 1f)
                                rotationZ = activeTextClip.rotation
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .background(bgCol)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = activeTextClip.textContent ?: activeTextClip.name,
                            color = txtColor,
                            fontSize = (activeTextClip.fontSize * 0.52f).coerceIn(11f, 34f).sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = align,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (safeArea) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        val strokeColor = Color(0x88FACC15)
                        drawLine(strokeColor, Offset(size.width * 0.1f, size.height * 0.1f), Offset(size.width * 0.9f, size.height * 0.1f), 1.5f, pathEffect = dash)
                        drawLine(strokeColor, Offset(size.width * 0.1f, size.height * 0.9f), Offset(size.width * 0.9f, size.height * 0.9f), 1.5f, pathEffect = dash)
                        drawLine(strokeColor, Offset(size.width * 0.1f, size.height * 0.1f), Offset(size.width * 0.1f, size.height * 0.9f), 1.5f, pathEffect = dash)
                        drawLine(strokeColor, Offset(size.width * 0.9f, size.height * 0.1f), Offset(size.width * 0.9f, size.height * 0.9f), 1.5f, pathEffect = dash)
                    }
                }
            }

            // Overlaid .edPrevBar with subtle scrim so controls float cleanly over 100% full-bleed preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x99000000), Color.Transparent),
                        ),
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (holdOriginal) "ORIGINAL (Unedited)" else "Preview · ${project.aspectRatio}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (holdOriginal) Color(0xFFFACC15) else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (activeVideoClip != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (holdOriginal) Color(0x66FACC15) else Color(0x55000000))
                            .border(1.dp, if (holdOriginal) Color(0xFFFACC15) else Color(0x44FFFFFF), RoundedCornerShape(8.dp))
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        holdOriginal = true
                                        tryAwaitRelease()
                                        holdOriginal = false
                                    },
                                )
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = if (holdOriginal) "Original" else "Compare",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (holdOriginal) Color(0xFFFACC15) else Color.White,
                        )
                    }
                }
                Surface(
                    onClick = { viewModel.toggleSafeArea() },
                    shape = RoundedCornerShape(8.dp),
                    color = if (safeArea) Color(0x666366F1) else Color(0x55000000),
                    border = BorderStroke(1.dp, if (safeArea) Color(0xFF818CF8) else Color(0x44FFFFFF)),
                ) {
                    Text(
                        text = if (safeArea) "Safe: On" else "Safe: Off",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // #edHoldHint matching index.html when FX / Filter / Adjust / Quality is active
            if (activeVideoClip != null && activeSubId in listOf("fx_presets", "filter_presets", "adjust_all", "quality")) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xAA000000),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp),
                ) {
                    Text(
                        text = if (holdOriginal) "Showing original clip" else "Press and hold to see original version",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (holdOriginal) Color(0xFFFACC15) else Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
        }

        // #edTransport
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (palette.isLight) Color.White else Color(0xFF090C14))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = "${formatTimecode(playheadMs)} / ${formatTimecode(totalMs)}",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.txt,
                maxLines = 1,
                modifier = Modifier.padding(end = 2.dp),
            )
            IconButton(onClick = { viewModel.togglePlayPause() }, modifier = Modifier.testTag("ws_play_btn")) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (palette.isLight) Color(0xFF0F172A) else Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) StudioIcons.Pause else StudioIcons.Play,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = if (palette.isLight) Color.White else Color(0xFF090C14),
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(onClick = { viewModel.duplicateSelectedClip() }) {
                    Icon(StudioIcons.Duplicate, contentDescription = "Duplicate clip", tint = palette.txt, modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = { viewModel.splitAtPlayhead() }) {
                    Icon(StudioIcons.Split, contentDescription = "Split clip", tint = palette.txt, modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = { viewModel.undo() }, enabled = canUndo) {
                    Icon(StudioIcons.Undo, contentDescription = "Undo", tint = if (canUndo) palette.txt else palette.mut.copy(alpha = 0.4f), modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = { viewModel.redo() }, enabled = canRedo) {
                    Icon(StudioIcons.Redo, contentDescription = "Redo", tint = if (canRedo) palette.txt else palette.mut.copy(alpha = 0.4f), modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = { viewModel.zoomOut() }) {
                    Icon(StudioIcons.ZoomOut, contentDescription = "Zoom out", tint = palette.txt, modifier = Modifier.size(15.dp))
                }
                Surface(
                    onClick = { viewModel.resetZoom() },
                    shape = RoundedCornerShape(999.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.line),
                ) {
                    Text(
                        text = "$zoomPercent%",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.txt,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
                IconButton(onClick = { viewModel.zoomIn() }) {
                    Icon(StudioIcons.ZoomIn, contentDescription = "Zoom in", tint = palette.txt, modifier = Modifier.size(15.dp))
                }
                IconButton(
                    onClick = {
                        when (activeLaneId) {
                            "OV" -> { viewModel.setUploadTargetTrack("OV"); openToolSub("overlay", "media") }
                            "A1" -> openToolSub("audio", "voiceover")
                            "T1" -> { viewModel.quickAddText(); openToolSub("text", "text_edit") }
                            else -> { viewModel.setUploadTargetTrack(activeLaneId.ifBlank { "V1" }); openToolSub("edit", "media") }
                        }
                    },
                ) {
                    Icon(StudioIcons.Plus, contentDescription = "Quick add to layer", tint = palette.acc, modifier = Modifier.size(17.dp))
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = palette.line)

        // #edToolOverlay OR #edTimelineWrap
        if (activeSubId != null) {
            EditorToolOverlayPanel(
                toolId = activeToolId,
                subId = activeSubId.orEmpty(),
                project = project,
                selectedClip = selectedClip,
                playheadMs = playheadMs,
                uploadTargetTrack = uploadTargetTrack,
                isGeneratingCaptions = isGeneratingCaptions,
                viewModel = viewModel,
                onOpenSub = openToolSub,
                onPickVisualMedia = { isReplace ->
                    replaceMode = isReplace
                    visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                },
                onPickAudioMedia = { audioPicker.launch("audio/*") },
                onClose = { activeSubId = null },
            )
        } else {
            TimelineCanvas(
                project = project,
                laneList = laneList,
                activeLaneId = activeLaneId,
                selectedClipId = selectedClipId,
                playheadMs = playheadMs,
                isPlaying = isPlaying,
                zoomPercent = zoomPercent,
                quickBarLaneId = quickBarLaneId,
                viewModel = viewModel,
                onSetQuickBarLane = { quickBarLaneId = it },
                onRenameLane = { renameLaneTarget = it },
                onOpenLaneSettings = { lane ->
                    val hasClip = project.clips.any { it.trackId == lane.id }
                    when {
                        lane.isVideo -> { viewModel.setUploadTargetTrack(lane.id); openToolSub("edit", if (hasClip) "transform" else "media") }
                        lane.isOverlay -> { viewModel.setUploadTargetTrack("OV"); openToolSub("overlay", if (hasClip) "transform" else "media") }
                        lane.id == "A1" -> openToolSub("audio", "voiceover")
                        lane.id == "T1" -> openToolSub("text", "text_edit")
                        lane.id == "FX" -> openToolSub("effects", "fx_presets")
                        lane.id == "ADJ" -> openToolSub("filters", "filter_presets")
                    }
                },
                onTriggerAddForLane = { lid ->
                    if (viewModel.isLaneLocked(lid)) {
                        viewModel.showToast("Unlock this layer first")
                    } else when (lid) {
                        "OV" -> { viewModel.setUploadTargetTrack("OV"); openToolSub("overlay", "media") }
                        "A1" -> openToolSub("audio", "voiceover")
                        "T1" -> { viewModel.quickAddText(); openToolSub("text", "text_edit") }
                        else -> { viewModel.setUploadTargetTrack(lid); openToolSub("edit", "media") }
                    }
                },
            )
        }

        // Exact 2-level #edBottomBar (ED_TOOLS <-> back arrow + active tool's subs)
        HorizontalDivider(thickness = 1.dp, color = palette.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .background(barBg)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val activeTool = findEditorTool(activeToolId)
            if (activeTool != null) {
                IconButton(
                    onClick = {
                        activeSubId = null
                        activeToolId = null
                    },
                    modifier = Modifier.testTag("ed_bar_back_btn"),
                ) {
                    Icon(StudioIcons.ChevLeft, contentDescription = "Back to tools", tint = palette.txt, modifier = Modifier.size(18.dp))
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(palette.line),
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (activeTool == null) {
                    ED_TOOLS.forEach { tool ->
                        BottomBarToolItem(
                            label = tool.label,
                            icon = tool.icon,
                            active = false,
                            danger = false,
                            onClick = {
                                activeToolId = tool.id
                                val laneMap = mapOf(
                                    "overlay" to "OV",
                                    "audio" to "A1",
                                    "text" to "T1",
                                    "captions" to "T1",
                                    "effects" to "FX",
                                    "filters" to "ADJ",
                                )
                                val mappedLane = laneMap[tool.id]
                                if (mappedLane != null) {
                                    viewModel.selectLaneById(mappedLane)
                                } else if (tool.id == "edit") {
                                    val vLane = if (activeLaneId.matches(Regex("^V\\d+$"))) activeLaneId else "V1"
                                    viewModel.selectLaneById(vLane)
                                }
                            },
                        )
                    }
                } else {
                    activeTool.subs.forEach { sub ->
                        val isSubOpen = activeSubId == sub.id
                        BottomBarToolItem(
                            label = sub.label,
                            icon = sub.icon,
                            active = isSubOpen,
                            danger = sub.danger,
                            onClick = {
                                when (sub.id) {
                                    "split" -> viewModel.splitAtPlayhead()
                                    "delete" -> { viewModel.deleteSelectedClip(); if (activeSubId != null) activeSubId = null }
                                    "overlay_go" -> openToolSub("overlay", "media")
                                    "upload_aud" -> audioPicker.launch("audio/*")
                                    "add_text", "add_cap" -> { viewModel.quickAddText(); openToolSub("text", "text_edit") }
                                    "add_fx_clip" -> { viewModel.addFxClip(false, "glow", "Glow FX"); openToolSub("effects", "fx_presets") }
                                    "upload_ov" -> {
                                        viewModel.setUploadTargetTrack("OV")
                                        replaceMode = false
                                        visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                    }
                                    "add_filter_clip" -> { viewModel.addFxClip(true, "warm", "Warm Filter"); openToolSub("filters", "filter_presets") }
                                    "reset_adj" -> { viewModel.ensureSelectedClip(); viewModel.resetSelectedAdjustments(includeFx = true) }
                                    "safe" -> viewModel.toggleSafeArea()
                                    "export" -> onExportClick()
                                    else -> {
                                        if (sub.id == "media") {
                                            if (activeTool.id == "overlay") viewModel.setUploadTargetTrack("OV")
                                            else if (uploadTargetTrack == "OV") viewModel.setUploadTargetTrack("V1")
                                        }
                                        if (activeSubId == sub.id) {
                                            activeSubId = null
                                        } else {
                                            openToolSub(activeTool.id, sub.id)
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    renameLaneTarget?.let { lane ->
        RenameProjectModal(
            currentName = lane.label,
            onRename = { viewModel.renameLane(lane.id, it) },
            onDismiss = { renameLaneTarget = null },
        )
    }

    if (showUrlModal) {
        UrlImportModal(
            isOnline = isOnline,
            onAttachTextToChat = { title, url, content ->
                viewModel.addScrapedContextToChat(title, url, content)
            },
            onAddMediaToTimeline = { name, kind, localUri, durMs ->
                viewModel.addImportedWebMediaClip(name, kind, localUri, durMs)
            },
            onShowToast = { viewModel.showToast(it) },
            onDismiss = { showUrlModal = false },
        )
    }
}

@Composable
private fun BottomBarToolItem(
    label: String,
    icon: ImageVector,
    active: Boolean,
    danger: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val tint = when {
        danger -> palette.dangerText
        active -> Color(0xFF14B8A6)
        else -> palette.txt
    }
    Column(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) Color(0x2214B8A6) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(17.dp))
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (danger) palette.dangerText else if (active) Color(0xFF14B8A6) else palette.mut,
            maxLines = 1,
        )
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
    else -> RoundedCornerShape(0.dp)
}

fun formatTimecode(ms: Long): String {
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val centis = (ms % 1000L) / 10L
    return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, centis)
}

/**
 * Renders real local/cached video frames inside a TextureView so Compose clip(), mask shapes,
 * crop, scale, rotation, opacity, vignette, and caption overlays all composite cleanly on top.
 */
@Composable
private fun TimelineVideoSurface(
    uriString: String,
    positionMs: Long,
    isPlaying: Boolean,
    speed: Float,
    volume: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val player = remember { MediaPlayer() }
    var prepared by remember { mutableStateOf(false) }
    var loadedUri by remember { mutableStateOf<String?>(null) }
    var surfaceReady by remember { mutableStateOf(false) }

    fun applyPlaybackState(mp: MediaPlayer, targetPosMs: Long, play: Boolean, spd: Float, vol: Float) {
        runCatching {
            val safeVol = vol.coerceIn(0f, 1f)
            mp.setVolume(safeVol, safeVol)
            val dur = mp.duration.coerceAtLeast(0)
            val clampedTarget = targetPosMs.coerceAtLeast(0L).toInt().let { if (dur > 0) it.coerceAtMost(dur) else it }
            if (abs(mp.currentPosition - clampedTarget) > if (play) 420 else 120) {
                mp.seekTo(clampedTarget)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && play) {
                val safeSpd = spd.coerceIn(0.25f, 4.0f)
                val params = mp.playbackParams ?: PlaybackParams()
                if (abs(params.speed - safeSpd) > 0.05f) {
                    params.speed = safeSpd
                    mp.playbackParams = params
                }
            }
            if (play && !mp.isPlaying) {
                mp.start()
            } else if (!play && mp.isPlaying) {
                mp.pause()
            }
        }
    }

    LaunchedEffect(uriString, surfaceReady) {
        if (!surfaceReady) return@LaunchedEffect
        if (loadedUri != uriString) {
            loadedUri = uriString
            prepared = false
            runCatching {
                player.reset()
                val uri = Uri.parse(uriString)
                if (uri.scheme == "file" && uri.path != null) {
                    player.setDataSource(uri.path)
                } else {
                    player.setDataSource(context, uri)
                }
                player.setOnPreparedListener { mp ->
                    prepared = true
                    applyPlaybackState(mp, positionMs, isPlaying, speed, volume)
                }
                player.setOnErrorListener { _, _, _ ->
                    prepared = false
                    true
                }
                player.prepareAsync()
            }
        }
    }

    LaunchedEffect(prepared, positionMs / 100L, isPlaying, speed, volume) {
        if (prepared) {
            applyPlaybackState(player, positionMs, isPlaying, speed, volume)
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
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        runCatching { player.setSurface(AndroidSurface(surface)) }
                        surfaceReady = true
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {}

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        surfaceReady = false
                        runCatching { player.setSurface(null) }
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                }
            }
        },
        modifier = modifier,
    )
}

