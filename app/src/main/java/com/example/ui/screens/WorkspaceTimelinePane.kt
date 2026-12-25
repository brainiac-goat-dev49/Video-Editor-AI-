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

    val totalMs = maxOf(
        9000L,
        project.durationMs,
        project.clips.maxOfOrNull { it.startTimeMs + it.durationMs } ?: 0L,
    )
    val aspectFloat = ED_ASPECTS.firstOrNull { it.key == project.aspectRatio }?.ratio ?: (16f / 9f)
    val paneBg = if (palette.isLight) Color(0xFFEEF2F7) else Color(0xFF0A0D16)
    val headerBg = if (palette.isLight) Color.White else Color(0xFF0C1226)
    val barBg = if (palette.isLight) Color.White else Color(0xFF070A11)

    // Active audio clip synced with timeline playhead, volume & mute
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
        val vol = interpolateClipKeyframes(clip, playheadMs).volume.coerceIn(0f, 1f)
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
                    activeAudioClip = activeAudioClip,
                    safeArea = safeArea,
                    holdOriginal = holdOriginal,
                    onHoldOriginalChange = { holdOriginal = it },
                    onToggleSafeArea = { viewModel.toggleSafeArea() },
                    onSelectClip = { viewModel.selectClip(it) },
                    onDragStartUndo = { viewModel.commitUndoSnapshot() },
                    onMoveClip = { clipId, nx, ny ->
                        viewModel.updateClipById(clipId) { it.copy(x = nx, y = ny) }
                    },
                    onCropClip = { clipId, l, t, r, b ->
                        viewModel.updateClipById(clipId) {
                            it.copy(cropL = l, cropT = t, cropR = r, cropB = b, cropAspect = "custom")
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
                                    "duplicate" -> viewModel.duplicateSelectedClip()
                                    "extract_audio" -> viewModel.extractAudioFromSelectedClip()
                                    "mute_clip" -> viewModel.toggleMuteSelectedClip()
                                    "add_vid_track" -> {
                                        val newId = viewModel.addVideoTrack()
                                        viewModel.selectLaneById(newId)
                                    }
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

