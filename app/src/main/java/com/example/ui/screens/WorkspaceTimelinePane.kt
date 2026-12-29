package com.example.ui.screens

import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.data.TrackType
import com.example.data.VideoProject
import com.example.data.isAudioMedia
import com.example.ui.components.ConfirmActionModal
import com.example.ui.components.RenameProjectModal
import com.example.ui.components.StudioIcons
import com.example.ui.components.UrlImportModal
import com.example.ui.theme.AccentGradient
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import java.util.Locale
import kotlin.math.abs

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
    val previewQuality by viewModel.previewQuality.collectAsStateWithLifecycle()
    val previewSource by viewModel.previewSource.collectAsStateWithLifecycle()
    val previewLibItem by viewModel.previewLibraryItem.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val isGeneratingCaptions by viewModel.isGeneratingCaptions.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    var activeToolId by remember { mutableStateOf<String?>(null) }
    var activeSubId by remember { mutableStateOf<String?>(null) }
    var quickBarLaneId by remember { mutableStateOf<String?>(null) }
    var renameLaneTarget by remember { mutableStateOf<TimelineLaneSpec?>(null) }
    var confirmDeleteLaneTarget by remember { mutableStateOf<TimelineLaneSpec?>(null) }
    var showAspectMenu by remember { mutableStateOf(false) }
    var showUrlModal by remember { mutableStateOf(false) }
    var replaceMode by remember { mutableStateOf(false) }
    var holdOriginal by remember { mutableStateOf(false) }
    var editorPanelHeightDp by remember { mutableFloatStateOf(340f) }
    var isDraggingSplitter by remember { mutableStateOf(false) }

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
            "crop", "replace", "quality", "freeze", "reverse", "mask", "keyframes", "link_clip",
            "audio_fx", "transitions", "more_actions",
        )
        if (needsSel) viewModel.ensureSelectedClip()
    }

    val syncToolForLane: (String) -> Unit = { lid ->
        val mapped = when (lid) {
            "OV" -> "overlay"
            "A1" -> "audio"
            "T1" -> "text"
            "FX" -> "effects"
            "ADJ" -> "filters"
            else -> "edit"
        }
        activeToolId = mapped
        quickBarLaneId = null
    }

    val selectedClip = remember(project.clips, selectedClipId) {
        project.clips.firstOrNull { it.id == selectedClipId }
    }

    val snapEnabled by viewModel.snapEnabled.collectAsStateWithLifecycle()

    // Concat-style multi-layer ordering: overlay & extra video layers stack upward above V1 main track,
    // audio below V1, then text, effects, and adjustment filter layers.
    val laneList = remember(project.extraVideoTracks, project.laneMeta, project.clips) {
        val out = mutableListOf<TimelineLaneSpec>()
        // Upper overlays first (top of compositing stack)
        out.add(TimelineLaneSpec("OV", viewModel.laneDisplayName(project, "OV"), StudioIcons.Layers, isOverlay = true))
        // Extra video layers displayed top-down above V1
        viewModel.videoTrackIds(project).asReversed().forEach { tid ->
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
        // Main video track anchored below overlays and above audio
        out.add(TimelineLaneSpec("V1", viewModel.laneDisplayName(project, "V1"), StudioIcons.Film, isVideo = true))
        out.add(TimelineLaneSpec("A1", viewModel.laneDisplayName(project, "A1"), StudioIcons.Music, isAudio = true))
        out.add(TimelineLaneSpec("T1", viewModel.laneDisplayName(project, "T1"), StudioIcons.Type))
        out.add(TimelineLaneSpec("FX", viewModel.laneDisplayName(project, "FX"), StudioIcons.Spark))
        out.add(TimelineLaneSpec("ADJ", viewModel.laneDisplayName(project, "ADJ"), StudioIcons.Rings))
        out
    }

    val totalMs = maxOf(
        9000L,
        project.durationMs,
        project.clips.maxOfOrNull { it.startTimeMs + it.durationMs } ?: 0L,
    )
    val aspectFloat = ED_ASPECTS.firstOrNull { it.key == project.aspectRatio }?.ratio ?: (16f / 9f)
    val paneBg = if (palette.isLight) Color(0xFFEEF2F7) else Color(0xFF0A0D16)
    val headerBg = if (palette.isLight) Color.White else Color(0xFF0C1226)
    val barBg = if (palette.isLight) Color.White else Color(0xFF070A11)

    // Multi-track real A1 audio playback synced with timeline playhead, fade ramps, speed, volume & mute
    val ctx = LocalContext.current
    val activeAudioClips = remember(project.clips, project.laneMeta, playheadMs) {
        project.clips.filter {
            it.visible && project.laneMeta[it.trackId]?.muted != true &&
                it.trackType == TrackType.AUDIO &&
                it.isAudioMedia() && !it.mediaUri.isNullOrBlank() &&
                playheadMs >= it.startTimeMs && playheadMs <= it.startTimeMs + it.durationMs
        }.take(4)
    }

    val audioPool = remember { mutableMapOf<String, MediaPlayer>() }
    val audioPoolPrepared = remember { mutableSetOf<String>() }
    val audioPoolUri = remember { mutableMapOf<String, String>() }
    val audioPoolSpeed = remember { mutableMapOf<String, Float>() }

    DisposableEffect(Unit) {
        onDispose {
            audioPool.values.forEach { mp ->
                runCatching {
                    mp.stop()
                    mp.release()
                }
            }
            audioPool.clear()
            audioPoolPrepared.clear()
            audioPoolUri.clear()
            audioPoolSpeed.clear()
        }
    }

    LaunchedEffect(activeAudioClips.map { it.id + "|" + it.mediaUri }, isPlaying, playheadMs / 80L) {
        val activeIds = activeAudioClips.map { it.id }.toSet()
        // Pause & clean up players for clips no longer under the playhead
        val staleIds = audioPool.keys.filter { it !in activeIds }
        staleIds.forEach { sid ->
            val mp = audioPool.remove(sid)
            audioPoolPrepared.remove(sid)
            audioPoolUri.remove(sid)
            audioPoolSpeed.remove(sid)
            runCatching {
                mp?.stop()
                mp?.release()
            }
        }
        if (!isPlaying) {
            audioPool.forEach { (id, mp) ->
                if (id in audioPoolPrepared && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    runCatching { mp.pause() }
                }
            }
            return@LaunchedEffect
        }

        for (clip in activeAudioClips) {
            val uriStr = clip.mediaUri ?: continue
            val spd = clip.speed.coerceIn(0.25f, 4.0f)
            val rawRelMs = ((playheadMs - clip.startTimeMs).coerceAtLeast(0L) * spd).toInt().coerceAtLeast(0)
            val fadeMult = com.example.data.ClipEffectsEngine.computeFadeMultiplier(clip, playheadMs)
            val treatmentBoost = (if (clip.normLoudness) 1.18f else 1f) * (1f + clip.enhanceVoiceAmount.coerceIn(0f, 1f) * 0.2f)
            val vol = (interpolateClipKeyframes(clip, playheadMs).volume * fadeMult * treatmentBoost).coerceIn(0f, 1f)

            val existing = audioPool[clip.id]
            if (existing == null || audioPoolUri[clip.id] != uriStr) {
                runCatching {
                    existing?.stop()
                    existing?.release()
                }
                val mp = MediaPlayer()
                audioPool[clip.id] = mp
                audioPoolUri[clip.id] = uriStr
                audioPoolPrepared.remove(clip.id)
                audioPoolSpeed.remove(clip.id)
                runCatching {
                    val uri = Uri.parse(uriStr)
                    if (uri.scheme == "file" && uri.path != null) {
                        mp.setDataSource(uri.path)
                    } else {
                        mp.setDataSource(ctx, uri)
                    }
                    mp.setOnPreparedListener { preparedMp ->
                        audioPoolPrepared.add(clip.id)
                        runCatching {
                            preparedMp.setVolume(vol, vol)
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M && abs(spd - 1f) > 0.04f) {
                                val params = preparedMp.playbackParams ?: android.media.PlaybackParams()
                                params.speed = spd
                                preparedMp.playbackParams = params
                                audioPoolSpeed[clip.id] = spd
                            }
                            preparedMp.seekTo(rawRelMs.coerceAtMost(preparedMp.duration.coerceAtLeast(0)))
                            if (isPlaying) preparedMp.start()
                        }
                    }
                    mp.setOnErrorListener { _, _, _ ->
                        audioPoolPrepared.remove(clip.id)
                        true
                    }
                    mp.prepareAsync()
                }
            } else if (clip.id in audioPoolPrepared) {
                runCatching {
                    existing.setVolume(vol, vol)
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                        val prevSpd = audioPoolSpeed[clip.id] ?: 1f
                        if (abs(prevSpd - spd) > 0.05f) {
                            val params = existing.playbackParams ?: android.media.PlaybackParams()
                            params.speed = spd
                            existing.playbackParams = params
                            audioPoolSpeed[clip.id] = spd
                        }
                    }
                    if (abs(existing.currentPosition - rawRelMs) > 360) {
                        existing.seekTo(rawRelMs.coerceAtMost(existing.duration.coerceAtLeast(0)))
                    }
                    if (!existing.isPlaying) existing.start()
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(paneBg),
    ) {
        if (previewLibItem != null) {
            MediaLibraryPreviewModal(
                item = previewLibItem!!,
                onDismiss = { viewModel.closeLibraryItemPreview() },
                onAddToTimeline = {
                    viewModel.addClipFromLibraryItem(previewLibItem!!)
                    viewModel.closeLibraryItemPreview()
                },
            )
        }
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

        // Split Preview Stage + Hand-Draggable Splitter + Transport + Timeline/Tool Pane
        val density = LocalDensity.current
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds(),
        ) {
            val totalAvailDp = maxHeight.value.coerceAtLeast(360f)
            val splitterDp = 18f
            val transportReserveDp = 58f
            val minPreviewDp = 112f
            val minPanelDp = 184f
            val maxPanelDp = (totalAvailDp - minPreviewDp - splitterDp - transportReserveDp).coerceAtLeast(minPanelDp)
            val clampedPanelDp = editorPanelHeightDp.coerceIn(minPanelDp, maxPanelDp)

            Column(modifier = Modifier.fillMaxSize().clipToBounds()) {
                // #edStageWrap (100% full-bleed borderless multi-layer preview stage matching index.html)
                WorkspacePreviewStage(
                    project = project,
                    aspectFloat = aspectFloat,
                    playheadMs = playheadMs,
                    isPlaying = isPlaying,
                    selectedClipId = selectedClipId,
                    activeSubId = activeSubId,
                    activeAudioClip = activeAudioClips.firstOrNull(),
                    safeArea = safeArea,
                    holdOriginal = holdOriginal,
                    previewQuality = previewQuality,
                    previewSource = previewSource,
                    onCloseSourcePreview = { viewModel.closeSourcePreview() },
                    onCycleQuality = { viewModel.cyclePreviewQuality() },
                    onSelectAspect = { viewModel.setAspectRatio(it) },
                    onCanvasBackdropChange = { mode, hex, blur ->
                        viewModel.setCanvasBackdrop(mode, hex, blur)
                    },
                    onSaveFrame = { viewModel.saveCurrentFrameSnapshot(ctx) },
                    onHoldOriginalChange = { holdOriginal = it },
                    onToggleSafeArea = { viewModel.toggleSafeArea() },
                    onSelectClip = { viewModel.selectClip(it) },
                    onDragStartUndo = { viewModel.commitUndoSnapshot() },
                    onMoveClip = { clipId, nx, ny ->
                        viewModel.updateClipTransformAtPlayhead(clipId, x = nx, y = ny)
                    },
                    onTransformClip = { clipId, ns, nr ->
                        viewModel.updateClipTransformAtPlayhead(clipId, scale = ns, rotation = nr)
                    },
                    onCropClip = { clipId, l, t, r, b ->
                        viewModel.updateClipById(clipId) {
                            it.copy(cropL = l, cropT = t, cropR = r, cropB = b)
                        }
                    },
                    onEmptyAddClick = {
                        replaceMode = false
                        viewModel.setUploadTargetTrack("V1")
                        visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clipToBounds(),
                )

                // Mobile-friendly hand-draggable splitter separating preview & tool/timeline pane
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .background(
                            if (isDraggingSplitter) Color(0xFF0E1D33)
                            else if (palette.isLight) Color(0xFFE2E8F0)
                            else Color(0xFF0D111C),
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = { editorPanelHeightDp = 340f })
                        }
                        .pointerInput(minPanelDp, maxPanelDp) {
                            detectVerticalDragGestures(
                                onDragStart = { isDraggingSplitter = true },
                                onDragEnd = { isDraggingSplitter = false },
                                onDragCancel = { isDraggingSplitter = false },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    val deltaDp = with(density) { dragAmount.toDp().value }
                                    editorPanelHeightDp = (editorPanelHeightDp - deltaDp).coerceIn(minPanelDp, maxPanelDp)
                                },
                            )
                        }
                        .testTag("ed_pane_splitter"),
                    contentAlignment = Alignment.Center,
                ) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = if (isDraggingSplitter) Color(0xFF22D3EE) else palette.line,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                    Box(
                        modifier = Modifier
                            .width(if (isDraggingSplitter) 64.dp else 44.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (isDraggingSplitter) Color(0xFF22D3EE)
                                else if (palette.isLight) Color(0xFF94A3B8)
                                else Color(0xFF475569),
                            ),
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = if (isDraggingSplitter) Color(0xFF22D3EE) else palette.line,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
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
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = palette.txt,
                maxLines = 1,
                modifier = Modifier.padding(end = 1.dp),
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                IconButton(
                    onClick = { viewModel.seekToStart() },
                    modifier = Modifier.testTag("ws_seek_start_btn"),
                ) {
                    Icon(StudioIcons.SkipBack, contentDescription = "Go to start", tint = palette.txt, modifier = Modifier.size(14.dp))
                }
                IconButton(
                    onClick = { viewModel.stepFrames(-1) },
                    modifier = Modifier.testTag("ws_step_back_btn"),
                ) {
                    Icon(StudioIcons.StepBack, contentDescription = "Previous frame", tint = palette.txt, modifier = Modifier.size(14.dp))
                }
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
                IconButton(
                    onClick = { viewModel.stepFrames(1) },
                    modifier = Modifier.testTag("ws_step_forward_btn"),
                ) {
                    Icon(StudioIcons.StepForward, contentDescription = "Next frame", tint = palette.txt, modifier = Modifier.size(14.dp))
                }
                IconButton(
                    onClick = { viewModel.seekToEnd() },
                    modifier = Modifier.testTag("ws_seek_end_btn"),
                ) {
                    Icon(StudioIcons.SkipForward, contentDescription = "Go to end", tint = palette.txt, modifier = Modifier.size(14.dp))
                }
                IconButton(onClick = { viewModel.duplicateSelectedClip() }) {
                    Icon(StudioIcons.Duplicate, contentDescription = "Duplicate clip", tint = palette.txt, modifier = Modifier.size(15.dp))
                }
                val hasKfAtPlayhead = selectedClip?.let { sc ->
                    val rel = playheadMs - sc.startTimeMs
                    sc.keyframes.any { abs(it.timeOffsetMs - rel) <= 120L }
                } == true
                val hasAnyKf = selectedClip?.keyframes?.isNotEmpty() == true
                IconButton(
                    onClick = { viewModel.toggleKeyframeAtPlayhead() },
                    modifier = Modifier.testTag("ws_keyframe_btn"),
                ) {
                    Icon(
                        imageVector = if (hasKfAtPlayhead) StudioIcons.KeyframeFilled else StudioIcons.Keyframe,
                        contentDescription = if (hasKfAtPlayhead) "Remove keyframe" else "Add keyframe",
                        tint = when {
                            hasKfAtPlayhead -> Color(0xFFFACC15)
                            hasAnyKf -> Color(0xFF22D3EE)
                            else -> palette.txt
                        },
                        modifier = Modifier.size(15.dp),
                    )
                }
                IconButton(onClick = { viewModel.splitAtPlayhead() }) {
                    Icon(StudioIcons.Split, contentDescription = "Split clip", tint = palette.txt, modifier = Modifier.size(15.dp))
                }
                IconButton(
                    onClick = { viewModel.deleteSideAtPlayhead(keepRight = true) },
                    modifier = Modifier.testTag("ws_delete_left_btn"),
                ) {
                    Icon(StudioIcons.ChevLeft, contentDescription = "Delete left of playhead", tint = palette.txt, modifier = Modifier.size(14.dp))
                }
                IconButton(
                    onClick = { viewModel.deleteSideAtPlayhead(keepRight = false) },
                    modifier = Modifier.testTag("ws_delete_right_btn"),
                ) {
                    Icon(StudioIcons.ChevRight, contentDescription = "Delete right of playhead", tint = palette.txt, modifier = Modifier.size(14.dp))
                }
                IconButton(
                    onClick = { viewModel.toggleSnap() },
                    modifier = Modifier.testTag("ws_snap_toggle_btn"),
                ) {
                    Icon(
                        StudioIcons.Link,
                        contentDescription = if (snapEnabled) "Snap enabled" else "Snap disabled",
                        tint = if (snapEnabled) Color(0xFF2DD4BF) else palette.mut,
                        modifier = Modifier.size(14.dp),
                    )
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

                // #edToolOverlay OR #edTimelineWrap (height controlled by draggable splitter)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(clampedPanelDp.dp)
                        .clipToBounds(),
                ) {
                    if (activeSubId != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                        ) {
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
                        }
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
                            onZoomPercentChange = { viewModel.setZoomPercent(it) },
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
                            onLaneSelectedSyncTool = syncToolForLane,
                            onRequestDeleteLane = { lane ->
                                if (viewModel.isLaneLocked(lane.id)) {
                                    viewModel.showToast("Unlock this layer before deleting")
                                } else if (project.clips.any { it.trackId == lane.id }) {
                                    confirmDeleteLaneTarget = lane
                                } else {
                                    viewModel.clearOrDeleteLane(lane.id)
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }

        // Concat-matched dual context bottom bar:
        // - Nothing selected -> Media, Audio, Text, Effects, Filters, Adjust, Transitions, Captions, Voiceover, Canvas, Project
        // - Clip selected -> Back, Split, Delete, Edit, Canvas, Crop, Blend, ... filtered by clip kind
        HorizontalDivider(thickness = 1.dp, color = palette.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .background(barBg)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val activeClipBar = remember(selectedClip) { selectedClip?.let { concatClipBarFor(it) } }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val items = activeClipBar ?: CONCAT_EMPTY_BAR
                items.forEach { item ->
                    val isSubActive = when (item.id) {
                        "media" -> activeSubId == "media"
                        "audio" -> activeSubId == "volume" || (activeClipBar == null && activeSubId == "voiceover")
                        "audio_fx" -> activeSubId == "audio_fx"
                        "text" -> activeSubId == "text_edit" || activeSubId == "text_style"
                        "effects" -> activeSubId == "fx_presets"
                        "filters" -> activeSubId == "filter_presets"
                        "adjust" -> activeSubId == "adjust_all"
                        "transitions" -> activeSubId == "transitions"
                        "animation" -> activeSubId == "animation"
                        "captions" -> activeSubId == "ai_captions" || activeSubId == "transcript"
                        "voiceover" -> activeSubId == "voiceover"
                        "canvas" -> activeSubId == "aspect"
                        "project" -> activeSubId == "project"
                        "edit" -> activeSubId == "transform"
                        "crop" -> activeSubId == "crop"
                        "blend" -> activeSubId == "opacity"
                        "speed" -> activeSubId == "speed"
                        "mask" -> activeSubId == "mask"
                        "quality" -> activeSubId == "quality"
                        "freeze" -> activeSubId == "freeze"
                        "reverse" -> activeSubId == "reverse"
                        "more_actions" -> activeSubId == "more_actions"
                        else -> false
                    }
                    BottomBarToolItem(
                        label = item.label,
                        icon = item.icon,
                        active = isSubActive,
                        danger = item.danger,
                        onClick = {
                            when (item.id) {
                                "back" -> {
                                    activeSubId = null
                                    activeToolId = null
                                    viewModel.selectClip(null)
                                }
                                "split" -> viewModel.splitAtPlayhead()
                                "delete" -> {
                                    viewModel.deleteSelectedClip()
                                    activeSubId = null
                                }
                                "duplicate" -> viewModel.duplicateSelectedClip()
                                "mirror" -> selectedClip?.let {
                                    viewModel.updateSelectedClip(pushUndo = true) { c -> c.copy(flipH = !c.flipH) }
                                    viewModel.showToast("Mirrored horizontally")
                                }
                                "rotate" -> viewModel.rotateSelectedClip90()
                                "media" -> {
                                    viewModel.setUploadTargetTrack(activeLaneId.ifBlank { "V1" })
                                    openToolSub("edit", "media")
                                }
                                "audio" -> {
                                    if (selectedClip != null) openToolSub("audio", "volume")
                                    else openToolSub("audio", "voiceover")
                                }
                                "audio_fx" -> openToolSub("audio", "audio_fx")
                                "text" -> {
                                    if (selectedClip?.trackType == TrackType.TEXT) openToolSub("text", "text_edit")
                                    else {
                                        viewModel.quickAddText()
                                        openToolSub("text", "text_edit")
                                    }
                                }
                                "effects" -> {
                                    if (selectedClip == null) viewModel.ensureSelectedClip()
                                    openToolSub("effects", "fx_presets")
                                }
                                "filters" -> {
                                    if (selectedClip == null) viewModel.ensureSelectedClip()
                                    openToolSub("filters", "filter_presets")
                                }
                                "adjust" -> {
                                    if (selectedClip == null) viewModel.ensureSelectedClip()
                                    openToolSub("adjust", "adjust_all")
                                }
                                "transitions" -> {
                                    if (selectedClip == null) viewModel.ensureSelectedClip()
                                    openToolSub("edit", "transitions")
                                }
                                "animation" -> openToolSub("edit", "animation")
                                "captions" -> openToolSub("captions", "ai_captions")
                                "voiceover" -> openToolSub("audio", "voiceover")
                                "canvas" -> openToolSub("canvas", "aspect")
                                "project" -> openToolSub("canvas", "project")
                                "edit" -> openToolSub("edit", "transform")
                                "crop" -> openToolSub("edit", "crop")
                                "blend" -> openToolSub("edit", "opacity")
                                "speed" -> openToolSub("edit", "speed")
                                "mask" -> openToolSub("edit", "mask")
                                "quality" -> openToolSub("edit", "quality")
                                "freeze" -> openToolSub("edit", "freeze")
                                "reverse" -> openToolSub("edit", "reverse")
                                "more_actions" -> openToolSub("edit", "more_actions")
                            }
                        },
                    )
                }
            }
        }
    }

    renameLaneTarget?.let { lane ->
        RenameProjectModal(
            currentName = lane.label,
            title = "Rename layer",
            onRename = { viewModel.renameLane(lane.id, it) },
            onDismiss = { renameLaneTarget = null },
        )
    }

    confirmDeleteLaneTarget?.let { lane ->
        val isExtra = lane.isExtraVideo
        ConfirmActionModal(
            title = if (isExtra) "Delete ${lane.label}?" else "Clear ${lane.label}?",
            message = if (isExtra) {
                "Remove this video layer and all clips placed on it?"
            } else {
                "Delete all clips on this layer?"
            },
            confirmLabel = if (isExtra) "Delete layer" else "Clear layer",
            isDanger = true,
            onConfirm = { viewModel.clearOrDeleteLane(lane.id) },
            onDismiss = { confirmDeleteLaneTarget = null },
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

fun formatTimecode(ms: Long): String {
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val centis = (ms % 1000L) / 10L
    return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, centis)
}

@Composable
private fun MediaLibraryPreviewModal(
    item: com.example.data.ProjectMediaItem,
    onDismiss: () -> Unit,
    onAddToTimeline: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSolid,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(StudioIcons.Film, contentDescription = null, tint = palette.acc, modifier = Modifier.size(18.dp))
                Text(text = "Preview: ${item.name}", color = palette.txt, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    if (item.kind == "image" || item.thumbUri != null) {
                        AsyncImage(
                            model = item.uri ?: item.thumbUri,
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(StudioIcons.Play, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
                            Text("Media file (${item.kind})", color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
                Text(
                    text = "Kind: ${item.kind.uppercase()} · Duration: ${(item.durationMs / 1000f)}s",
                    color = palette.mut,
                    fontSize = 12.sp,
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.Button(
                onClick = onAddToTimeline,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = palette.acc, contentColor = Color.White),
            ) {
                Text("Add to Timeline", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text("Close", color = palette.mut)
            }
        },
    )
}


