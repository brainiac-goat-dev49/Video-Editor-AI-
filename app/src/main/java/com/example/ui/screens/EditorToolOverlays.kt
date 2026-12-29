package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.TimelineClip
import com.example.data.TrackType
import com.example.data.VideoProject
import com.example.data.displayThumbUri
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioInputField
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

private val TEAL = Color(0xFF14B8A6)
private val SPD_MAJ = listOf(0.1f, 1f, 2f, 5f, 10f, 100f)
private val SPD_LBL = listOf("0.1x", "1x", "2x", "5x", "10x", "100x")

private fun spdPos(vRaw: Float): Float {
    val v = vRaw.coerceIn(0.1f, 100f)
    for (i in 0..4) {
        if (v <= SPD_MAJ[i + 1] || i == 4) {
            val sf = ((ln(v.toDouble()) - ln(SPD_MAJ[i].toDouble())) /
                (ln(SPD_MAJ[i + 1].toDouble()) - ln(SPD_MAJ[i].toDouble()))).toFloat().coerceIn(0f, 1f)
            return (i + sf) / 5f
        }
    }
    return 0f
}

private fun spdFromPos(pRaw: Float): Float {
    val p = pRaw.coerceIn(0f, 1f)
    val seg = (p * 5f).toInt().coerceIn(0, 4)
    val fr = p * 5f - seg
    val v = exp(ln(SPD_MAJ[seg].toDouble()) + fr * (ln(SPD_MAJ[seg + 1].toDouble()) - ln(SPD_MAJ[seg].toDouble()))).toFloat()
    return if (v < 10f) (v * 100f).roundToInt() / 100f else v.roundToInt().toFloat()
}

private fun fmtDurSec(ms: Long): String = String.format(Locale.US, "%.1fs", ms / 1000.0)
private fun fmtSpdVal(v: Float): String = if (v < 10f) "${((v * 100f).roundToInt() / 100f)}x" else "${v.roundToInt()}x"

/**
 * Full #edToolOverlay dispatcher implementing EVERY sub-tool from index.html (app.js lines 6401-6982).
 */
@Composable
fun EditorToolOverlayPanel(
    toolId: String?,
    subId: String,
    project: VideoProject,
    selectedClip: TimelineClip?,
    playheadMs: Long,
    uploadTargetTrack: String,
    isGeneratingCaptions: Boolean,
    viewModel: EditorViewModel,
    onOpenSub: (String, String) -> Unit,
    onPickVisualMedia: (replaceSelected: Boolean) -> Unit,
    onPickAudioMedia: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val panelBg = if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF0A0D16)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(panelBg),
    ) {
        // Header row matching #edToolOverlay header (standalone redesigned overlays provide their own footer/check bar)
        if (subId !in listOf("fx_presets", "filter_presets", "adjust_all", "speed", "transform", "animation", "crop", "volume", "opacity", "mask", "freeze", "reverse", "quality", "fade", "audio_fx", "transitions", "project", "more_actions")) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (palette.isLight) Color.White else Color(0xFF0D1220))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = findSubToolLabel(toolId, subId),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.txt,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (selectedClip != null && subId !in listOf("aspect", "media", "library", "layers", "transcript")) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.acc.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = selectedClip.name,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.acc,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Surface(
                    onClick = onClose,
                    shape = RoundedCornerShape(999.dp),
                    color = TEAL.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, TEAL.copy(alpha = 0.55f)),
                    modifier = Modifier.heightIn(min = 36.dp).testTag("ed_overlay_done_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(StudioIcons.Check, contentDescription = "Done", tint = TEAL, modifier = Modifier.size(14.dp))
                        Text("Done", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TEAL)
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = palette.line)
        }

        // Body
        when (subId) {
            "fx_presets" -> FxOrFilterGridOverlay(
                clip = selectedClip,
                isFilter = false,
                playheadMs = playheadMs,
                onSelectFx = { fx -> viewModel.updateSelectedClip(pushUndo = true) { it.copy(fx = fx) } },
                onChangeFxSpeed = { sp -> viewModel.updateSelectedClip { it.copy(fxSpeed = sp) } },
                onChangeFxRange = { rg -> viewModel.updateSelectedClip { it.copy(fxRange = rg) } },
                onResetSheet = { viewModel.updateSelectedClip(pushUndo = true) { it.copy(fxSpeed = 1f, fxRange = 100f) } },
                onDone = onClose,
            )
            "filter_presets" -> FxOrFilterGridOverlay(
                clip = selectedClip,
                isFilter = true,
                playheadMs = playheadMs,
                onSelectFx = { fx -> viewModel.updateSelectedClip(pushUndo = true) { it.copy(fx = fx, filterName = fx) } },
                onChangeFxSpeed = {},
                onChangeFxRange = { rg -> viewModel.updateSelectedClip { it.copy(fxRange = rg) } },
                onResetSheet = { viewModel.updateSelectedClip(pushUndo = true) { it.copy(fxRange = 100f) } },
                onOpenSub = onOpenSub,
                onApplyToAll = {
                    if (selectedClip != null) {
                        viewModel.applyFxOrFilterToAll(selectedClip.fx, selectedClip.fxRange, selectedClip.fxSpeed)
                    } else {
                        viewModel.applyAdjustmentsToAll()
                    }
                },
                onDone = onClose,
            )
            "adjust_all" -> AdjustColorOverlay(
                clip = selectedClip,
                onOpenSub = onOpenSub,
                onApplySmart = { viewModel.applySmartAdjustToSelected() },
                onChangeParam = { id, v -> viewModel.updateSelectedClip { adjSetValue(it, id, v) } },
                onChangeHsl = { h, s, l -> viewModel.updateSelectedClip { it.copy(hslH = h, hslS = s, hslL = l) } },
                onResetAll = { viewModel.resetSelectedAdjustments(false) },
                onApplyToAll = { viewModel.applyAdjustmentsToAll() },
                onDone = onClose,
            )
            "aspect" -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ED_ASPECTS.forEach { preset ->
                    val on = project.aspectRatio == preset.key
                    OverlayPillChip(preset.label, on) { viewModel.setAspectRatio(preset.key) }
                }
            }
            "media" -> MediaLibraryOverlay(
                project = project,
                uploadTargetTrack = uploadTargetTrack,
                videoTracks = viewModel.videoTrackIds(project),
                onPickUpload = { onPickVisualMedia(false) },
                onSelectTarget = { viewModel.setUploadTargetTrack(it) },
                onAddVideoTrack = { viewModel.addVideoTrack() },
                onAddFromLibrary = { viewModel.addClipFromLibraryItem(it) },
                onPreviewMedia = { viewModel.openLibraryItemPreview(it) },
                onDeleteMedia = { viewModel.deleteMediaItem(it.id) },
            )
            "library" -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ED_LIBRARY_PRESETS.forEach { pr ->
                    val c1 = parseCssColor(pr.startHex, Color(0xFF4F46E5))
                    val c2 = parseCssColor(pr.endHex, Color(0xFF9333EA))
                    Column(
                        modifier = Modifier
                            .width(96.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { viewModel.addGradientLibraryPreset(pr.name, pr.startHex, pr.endHex) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(listOf(c1, c2))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(pr.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
            "ai_frame" -> {
                val scope = androidx.compose.runtime.rememberCoroutineScope()
                val context = androidx.compose.ui.platform.LocalContext.current
                var prompt by remember { mutableStateOf("") }
                var isGen by remember { mutableStateOf(false) }
                var errTxt by remember { mutableStateOf("") }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioInputField(
                        value = prompt,
                        onValueChange = { prompt = it; errTxt = "" },
                        placeholder = "Describe a cinematic b-roll frame or overlay...",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StudioPrimaryButton(
                            label = if (isGen) "Generating..." else "Generate Frame",
                            icon = StudioIcons.Spark,
                            enabled = !isGen,
                            onClick = {
                                val eff = viewModel.effectiveAiConfigForCurrentProject()
                                if (eff.apiKey.isBlank()) {
                                    viewModel.showToast("Add your Gemini API key in AI Settings first")
                                    return@StudioPrimaryButton
                                }
                                val q = prompt.trim().ifEmpty { "cinematic neon studio backdrop" }
                                isGen = true
                                errTxt = ""
                                scope.launch {
                                    val res = com.example.data.GeminiByokClient.generatePosterImage(
                                        context = context,
                                        apiKey = eff.apiKey,
                                        selectedImageModelId = eff.imageModel,
                                        prompt = q,
                                        aspectRatio = project.aspectRatio,
                                    )
                                    isGen = false
                                    if (res.ok && res.localUri != null) {
                                        viewModel.addClipToCurrentProject(
                                            trackType = if (uploadTargetTrack == "OV") TrackType.OVERLAY else TrackType.VIDEO,
                                            name = "AI: ${q.take(18)}",
                                            durationMs = 5000L,
                                            colorHex = "#6366f1",
                                            mediaUri = res.localUri,
                                            targetTrackId = uploadTargetTrack.ifBlank { "V1" },
                                        )
                                        viewModel.showToast("AI Frame saved offline & added!")
                                    } else {
                                        errTxt = res.error.ifBlank { "Image model unavailable for this key." }
                                    }
                                }
                            },
                        )
                    }
                    if (errTxt.isNotBlank()) {
                        Text(errTxt, fontSize = 11.sp, color = palette.dangerText, lineHeight = 15.sp)
                    }
                }
            }
            "voiceover" -> EditorVoiceOverlayPanel(
                viewModel = viewModel,
                onPickAudioMedia = onPickAudioMedia,
            )
            "ai_captions" -> {
                var topic by remember(project.title) { mutableStateOf(project.title) }
                var lang by remember { mutableStateOf("Original (Auto-detect)") }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioInputField(
                        value = topic,
                        onValueChange = { topic = it },
                        placeholder = "Topic or script to write captions from...",
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("Original (Auto-detect)", "English", "Spanish", "French", "Japanese").forEach { l ->
                            OverlayPillChip(l, lang == l) { lang = l }
                        }
                    }
                    StudioPrimaryButton(
                        label = if (isGeneratingCaptions) "Writing captions..." else "Write Captions (BYOK)",
                        icon = StudioIcons.Spark,
                        onClick = { viewModel.generateAiCaptions(topic, lang) },
                    )
                }
            }
            "transcript" -> {
                val captions = remember(project.clips) {
                    project.clips.filter { it.trackType == TrackType.TEXT }.sortedBy { it.startTimeMs }
                }
                if (captions.isEmpty()) {
                    EmptyOverlayNote("No captions yet — tap Add Caption or AI Captions.")
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        captions.forEach { item ->
                            Surface(
                                onClick = {
                                    viewModel.selectClip(item.id)
                                    viewModel.seekTo(item.startTimeMs)
                                    onOpenSub("text", "text_edit")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(9.dp),
                                color = palette.card,
                                border = BorderStroke(1.dp, palette.line),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(formatTimecode(item.startTimeMs), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TEAL)
                                    Text(item.textContent ?: item.name, fontSize = 12.sp, color = palette.txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
            "layers" -> LayersOrderOverlayPanel(
                project = project,
                selectedClip = selectedClip,
                viewModel = viewModel,
                onOpenClipLaneTool = { clip ->
                    when {
                        clip.trackType == TrackType.TEXT -> onOpenSub("text", "text_edit")
                        clip.trackType == TrackType.EFFECT -> onOpenSub("effects", "fx_presets")
                        clip.trackType == TrackType.FILTER -> onOpenSub("filters", "filter_presets")
                        clip.trackType == TrackType.AUDIO -> onOpenSub("audio", "volume")
                        else -> onOpenSub(if (clip.trackId == "OV") "overlay" else "edit", "transform")
                    }
                },
            )
            "speed" -> SpeedOverlayPanel(
                clip = selectedClip,
                onApplySpeedWithRipple = { spd, srcDur -> viewModel.changeSelectedClipSpeedWithRipple(spd, srcDur) },
                onTogglePitch = { viewModel.updateSelectedClip(pushUndo = true) { it.copy(pitch = !it.pitch) } },
                onDone = onClose,
            )
            "fade" -> FadeOverlayPanel(
                clip = selectedClip,
                onUpdate = { fn -> viewModel.updateSelectedClip(transform = fn) },
                onReset = { viewModel.updateSelectedClip(pushUndo = true) { it.copy(fadeIn = 0f, fadeOut = 0f) } },
                onDone = onClose,
            )
            "timing" -> if (selectedClip == null) EmptyOverlayNote("Select a clip on the timeline.") else {
                var nameDraft by remember(selectedClip.id, selectedClip.name) { mutableStateOf(selectedClip.name) }
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FloatSliderRow("Start", selectedClip.startTimeMs / 1000f, 0f, 60f, "s") { s ->
                        viewModel.updateSelectedClip { it.copy(startTimeMs = (s * 1000f).roundToLong().coerceAtLeast(0L)) }
                    }
                    FloatSliderRow("Duration", selectedClip.durationMs / 1000f, 0.2f, 30f, "s") { s ->
                        viewModel.updateSelectedClip { it.copy(durationMs = (s * 1000f).roundToLong().coerceAtLeast(200L)) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioInputField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            placeholder = "Clip name",
                            modifier = Modifier.weight(1f),
                        )
                        OverlayPillChip("Rename", false) {
                            viewModel.updateSelectedClip(pushUndo = true) { it.copy(name = nameDraft.trim().ifEmpty { it.name }) }
                        }
                    }
                }
            }
            "transform" -> TransformBasicOverlay(
                clip = selectedClip,
                onUpdate = { fn -> viewModel.updateSelectedClip(transform = fn) },
                onReset = {
                    viewModel.updateSelectedClip(pushUndo = true) {
                        it.copy(x = 50f, y = 50f, scale = 100f, rotation = 0f, flipH = false, flipV = false)
                    }
                },
                onDone = onClose,
            )
            "volume" -> ConcatAudioOverlayPanel(
                clip = selectedClip,
                onUpdate = { fn -> viewModel.updateSelectedClip(transform = fn) },
                onExtractAudio = { viewModel.extractAudioFromSelectedClip() },
                onOpenAudioFx = { onOpenSub("audio", "audio_fx") },
                onReset = {
                    viewModel.updateSelectedClip(pushUndo = true) {
                        it.copy(volume = 1f, fadeIn = 0f, fadeOut = 0f, pitch = false, normLoudness = false, denoiseAmount = 0f, enhanceVoiceAmount = 0f)
                    }
                    viewModel.showToast("Audio settings reset")
                },
                onDone = onClose,
            )
            "opacity" -> ConcatBlendOverlayPanel(
                clip = selectedClip,
                onUpdate = { fn -> viewModel.updateSelectedClip(transform = fn) },
                onReset = {
                    viewModel.updateSelectedClip(pushUndo = true) { it.copy(opacity = 1f, blendMode = "normal", flipH = false, flipV = false) }
                },
                onDone = onClose,
            )
            "audio_fx" -> ConcatAudioFxPanel(
                clip = selectedClip,
                onUpdate = { fn -> viewModel.updateSelectedClip(pushUndo = true, transform = fn) },
                onDone = onClose,
            )
            "transitions" -> ConcatTransitionsPanel(
                clip = selectedClip,
                onUpdate = { fn -> viewModel.updateSelectedClip(transform = fn) },
                onDone = onClose,
            )
            "project" -> {
                val snapOn by viewModel.snapEnabled.collectAsStateWithLifecycle()
                val magOn by viewModel.magneticEnabled.collectAsStateWithLifecycle()
                val linkOn by viewModel.linkageEnabled.collectAsStateWithLifecycle()
                ConcatProjectPanel(
                    project = project,
                    snapEnabled = snapOn,
                    magneticEnabled = magOn,
                    linkageEnabled = linkOn,
                    onToggleSnap = { viewModel.toggleSnap() },
                    onToggleMagnetic = { viewModel.toggleMagnetic() },
                    onToggleLinkage = { viewModel.toggleLinkage() },
                    onSelectAspect = { viewModel.setAspectRatio(it) },
                    onAddLayerTop = { viewModel.addVideoTrack(atTop = true) },
                    onAddLayerBottom = { viewModel.addVideoTrack(atTop = false) },
                    onDone = onClose,
                )
            }
            "more_actions" -> {
                val clipboard by viewModel.clipboardClip.collectAsStateWithLifecycle()
                ConcatMoreClipActionsPanel(
                    clip = selectedClip,
                    hasClipboard = clipboard != null,
                    onCopy = { viewModel.copySelectedClip() },
                    onPaste = { viewModel.pasteClipAtPlayhead() },
                    onDeleteLeft = { viewModel.deleteSideAtPlayhead(keepRight = true) },
                    onDeleteRight = { viewModel.deleteSideAtPlayhead(keepRight = false) },
                    onExtractAudio = { viewModel.extractAudioFromSelectedClip() },
                    onToggleLink = { viewModel.toggleLinkSelectedClip() },
                    onMoveLayerUp = { selectedClip?.let { viewModel.moveClipLayerOrder(it.id, moveUp = true) } },
                    onMoveLayerDown = { selectedClip?.let { viewModel.moveClipLayerOrder(it.id, moveUp = false) } },
                    onAddLayerTop = { viewModel.addVideoTrack(atTop = true) },
                    onAddLayerBottom = { viewModel.addVideoTrack(atTop = false) },
                    onOpenKeyframes = { onOpenSub("edit", "keyframes") },
                    onDone = onClose,
                )
            }
            "text_edit" -> {
                if (selectedClip?.trackType != TrackType.TEXT) {
                    EmptyOverlayNote("Selected layer is not a text clip. Select a Text clip on T1 or tap Add Text.")
                } else {
                    var draft by remember(selectedClip.id) { mutableStateOf(selectedClip.textContent ?: "") }
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudioInputField(
                            value = draft,
                            onValueChange = {
                                draft = it
                                viewModel.updateSelectedClip { c -> c.copy(textContent = it, name = it.take(24).ifBlank { "caption" }) }
                            },
                            placeholder = "Caption / Text Content",
                            singleLine = false,
                            minLines = 3,
                        )
                    }
                }
            }
            "text_style" -> {
                if (selectedClip?.trackType != TrackType.TEXT) {
                    EmptyOverlayNote("Select a Text clip on the timeline to customize font size and style.")
                } else {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LabeledIntSlider("Font Size", selectedClip.fontSize, 10, 96, "px") { sz ->
                            viewModel.updateSelectedClip { it.copy(fontSize = sz) }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Color", fontSize = 11.sp, color = palette.mut)
                            TEXT_COLOR_SWATCHES.forEach { hex ->
                                val col = parseCssColor(hex, Color.White)
                                val on = selectedClip.textColor.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(if (on) 2.5.dp else 1.dp, if (on) TEAL else Color.White.copy(alpha = 0.35f), CircleShape)
                                        .clickable { viewModel.updateSelectedClip(pushUndo = true) { it.copy(textColor = hex) } },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TEXT_BG_PRESETS.forEach { (label, valHex) ->
                                OverlayPillChip(label, selectedClip.textBg == valHex) {
                                    viewModel.updateSelectedClip(pushUndo = true) { it.copy(textBg = valHex) }
                                }
                            }
                            listOf("left", "center", "right").forEach { al ->
                                OverlayPillChip(al.uppercase(), selectedClip.textAlign == al) {
                                    viewModel.updateSelectedClip(pushUndo = true) { it.copy(textAlign = al) }
                                }
                            }
                        }
                    }
                }
            }
            "crop" -> CropOverlayPanel(
                clip = selectedClip,
                playheadMs = playheadMs,
                projectAspect = project.aspectRatio,
                onSeek = { viewModel.seekTo(it) },
                onUpdate = { fn -> viewModel.updateSelectedClip(transform = fn) },
                onReset = {
                    viewModel.updateSelectedClip(pushUndo = true) {
                        it.copy(cropL = 0f, cropT = 0f, cropR = 0f, cropB = 0f, cropAspect = "custom", rotation = 0f)
                    }
                    viewModel.showToast("Crop reset")
                },
                onDone = onClose,
            )
            "animation" -> AnimationOverlayPanel(
                clip = selectedClip,
                playheadMs = playheadMs,
                onSelectAnimation = { anim, mode ->
                    viewModel.updateSelectedClip(pushUndo = true) {
                        it.copy(animation = anim, animMode = mode)
                    }
                    viewModel.showToast("Animation: $anim")
                },
                onChangeDuration = { dur ->
                    viewModel.updateSelectedClip { it.copy(animDuration = dur) }
                },
                onDone = onClose,
            )
            "replace" -> if (selectedClip == null) EmptyOverlayNote("Select a clip first.") else Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudioPrimaryButton(
                    label = "Replace from Gallery",
                    icon = StudioIcons.Replace,
                    onClick = { onPickVisualMedia(true) },
                )
            }
            "quality" -> StudioSheetPanel(
                title = "Video quality",
                onReset = { viewModel.updateSelectedClip(pushUndo = true) { it.copy(qualityPreset = "Full HD (1080p)") } },
                onDone = onClose,
            ) {
                if (selectedClip == null) EmptyOverlayNote("Select a clip first.") else Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QUALITY_PRESETS.forEach { q ->
                        OverlayPillChip(q, selectedClip.qualityPreset == q) {
                            viewModel.updateSelectedClip(pushUndo = true) { it.copy(qualityPreset = q) }
                            viewModel.showToast("Quality preset: $q")
                        }
                    }
                }
            }
            "freeze" -> StudioSheetPanel(
                title = "Freeze",
                onReset = { viewModel.updateSelectedClip(pushUndo = true) { it.copy(frozen = false) } },
                onDone = onClose,
            ) {
                if (selectedClip == null) EmptyOverlayNote("Select a clip first.") else Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OverlayPillChip(
                        if (selectedClip.frozen) "Unfreeze Clip" else "Freeze Clip",
                        selectedClip.frozen,
                    ) {
                        viewModel.updateSelectedClip(pushUndo = true) { it.copy(frozen = !it.frozen) }
                        viewModel.showToast(if (!selectedClip.frozen) "Frame frozen" else "Frame unfrozen")
                    }
                    Surface(
                        onClick = { viewModel.insertFreezeFrameAtPlayhead() },
                        shape = RoundedCornerShape(999.dp),
                        color = TEAL,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(StudioIcons.Freeze, contentDescription = null, tint = Color(0xFF042F2E), modifier = Modifier.size(13.dp))
                            Text("Insert 2s Freeze", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF042F2E))
                        }
                    }
                }
            }
            "reverse" -> StudioSheetPanel(
                title = "Reverse",
                onReset = { viewModel.updateSelectedClip(pushUndo = true) { it.copy(reversed = false) } },
                onDone = onClose,
            ) {
                if (selectedClip == null) EmptyOverlayNote("Select a clip first.") else Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Flags this clip for reversed playback order in timeline badges and project export.",
                        fontSize = 11.sp,
                        color = palette.mut,
                    )
                    OverlayPillChip(
                        if (selectedClip.reversed) "Reversed: On" else "Enable Reverse",
                        selectedClip.reversed,
                    ) {
                        viewModel.updateSelectedClip(pushUndo = true) { it.copy(reversed = !it.reversed) }
                        viewModel.showToast(if (!selectedClip.reversed) "Clip reversed" else "Playback normal")
                    }
                }
            }
            "mask" -> MaskOverlayPanel(
                clip = selectedClip,
                onSelectMask = { m -> viewModel.updateSelectedClip(pushUndo = true) { it.copy(maskShape = m) } },
                onUpdate = { fn -> viewModel.updateSelectedClip(pushUndo = true, fn) },
                onReset = {
                    viewModel.updateSelectedClip(pushUndo = true) {
                        it.copy(
                            maskShape = "none",
                            maskFeather = 0f,
                            cutoutMode = "none",
                            cutoutColorHex = "#00ff00",
                            cutoutThreshold = 0.28f,
                            cutoutSoftness = 0.14f,
                            cutoutInvert = false,
                        )
                    }
                },
                onDone = onClose,
            )
            "keyframes" -> KeyframesOverlayPanel(
                clip = selectedClip,
                playheadMs = playheadMs,
                onToggleAtPlayhead = { viewModel.toggleKeyframeAtPlayhead() },
                onUpdateAtPlayhead = { viewModel.addOrUpdateKeyframeAtPlayhead() },
                onJumpPrev = { viewModel.jumpToKeyframe(next = false) },
                onJumpNext = { viewModel.jumpToKeyframe(next = true) },
                onSeekToKf = { absMs -> viewModel.seekTo(absMs) },
                onRemoveKf = { kfId -> viewModel.removeKeyframeById(kfId) },
                onClearAll = { viewModel.clearKeyframesOnSelected() },
            )
            "link_clip" -> if (selectedClip == null) EmptyOverlayNote("Select a clip first.") else Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OverlayPillChip(
                    if (selectedClip.linkedGroupId != null) "Unlink Clip" else "Link Clip",
                    selectedClip.linkedGroupId != null,
                ) { viewModel.toggleLinkSelectedClip() }
            }
        }
    }
}

@Composable
private fun MediaLibraryOverlay(
    project: VideoProject,
    uploadTargetTrack: String,
    videoTracks: List<String>,
    onPickUpload: () -> Unit,
    onSelectTarget: (String) -> Unit,
    onAddVideoTrack: () -> Unit,
    onAddFromLibrary: (com.example.data.ProjectMediaItem) -> Unit,
    onPreviewMedia: (com.example.data.ProjectMediaItem) -> Unit,
    onDeleteMedia: (com.example.data.ProjectMediaItem) -> Unit,
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = Modifier.padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StudioPrimaryButton(label = "Upload Media", icon = StudioIcons.Upload, onClick = onPickUpload)
            videoTracks.forEach { tid ->
                val label = if (tid == "V1") "Cover (V1)" else "Video ${tid.drop(1)}"
                OverlayPillChip(label, uploadTargetTrack == tid) { onSelectTarget(tid) }
            }
            OverlayPillChip("Overlay", uploadTargetTrack == "OV") { onSelectTarget("OV") }
            OverlayPillChip("+ Video Layer", false, onClick = onAddVideoTrack)
        }
        if (project.mediaLibrary.isEmpty()) {
            Text(
                "No media yet — upload video or image, or pick a Library frame.",
                fontSize = 11.5.sp,
                color = palette.mut,
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                project.mediaLibrary.forEach { m ->
                    Column(
                        modifier = Modifier
                            .width(96.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.card)
                            .border(1.dp, palette.line, RoundedCornerShape(10.dp))
                            .clickable { onAddFromLibrary(m) },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            parseCssColor(m.gradientStartHex.orEmpty(), Color(0xFF334155)),
                                            parseCssColor(m.gradientEndHex.orEmpty(), Color(0xFF0F172A)),
                                        ),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            val libThumb = m.thumbUri ?: m.uri?.takeIf { m.kind != "video" && m.kind != "audio" }
                            if (libThumb != null) {
                                AsyncImage(
                                    model = libThumb,
                                    contentDescription = m.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(54.dp),
                                )
                            } else {
                                Icon(
                                    when (m.kind) {
                                        "video" -> StudioIcons.Film
                                        "audio" -> StudioIcons.Music
                                        else -> StudioIcons.Image
                                    },
                                    contentDescription = m.name,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            // 48dp accessible source-preview touch target
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .minimumInteractiveComponentSize()
                                    .clickable { onPreviewMedia(m) }
                                    .padding(4.dp)
                                    .testTag("media_preview_${m.id}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xBB000000))
                                        .border(1.dp, Color(0x8822D3EE), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(StudioIcons.Eye, contentDescription = "Preview ${m.name}", tint = Color(0xFF67E8F9), modifier = Modifier.size(11.dp))
                                }
                            }
                            // 48dp accessible delete touch target for imported media
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .minimumInteractiveComponentSize()
                                    .clickable { onDeleteMedia(m) }
                                    .padding(4.dp)
                                    .testTag("media_delete_${m.id}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xBB000000))
                                        .border(1.dp, Color(0x66EF4444), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(StudioIcons.X, contentDescription = "Delete ${m.name}", tint = Color(0xFFFCA5A5), modifier = Modifier.size(11.dp))
                                }
                            }
                        }
                        Text(
                            m.name,
                            fontSize = 9.5.sp,
                            color = palette.txt,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedOverlayPanel(
    clip: TimelineClip?,
    onApplySpeedWithRipple: (Float, Long) -> Unit,
    onTogglePitch: () -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    if (clip == null) {
        EmptyOverlayNote("Select a clip on the timeline.")
        return
    }
    val speedable = clip.trackType != TrackType.TEXT && clip.trackType != TrackType.EFFECT && clip.trackType != TrackType.FILTER
    val srcDurMs = remember(clip.id) { (clip.durationMs * clip.speed.coerceIn(0.1f, 100f)).roundToLong().coerceAtLeast(200L) }
    var pos by remember(clip.id, clip.speed) { mutableFloatStateOf(spdPos(clip.speed)) }
    val curSpd = spdFromPos(pos)
    val newDurMs = (srcDurMs / curSpd).roundToLong().coerceAtLeast(200L)
    var trackWidthPx by remember { mutableIntStateOf(1) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF14161C))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Duration:", fontSize = 11.5.sp, color = palette.mut)
            Text(fmtDurSec(srcDurMs), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.txt)
            Text("→", fontSize = 12.sp, color = TEAL)
            Text(fmtDurSec(newDurMs), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = TEAL)
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = TEAL.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, TEAL.copy(alpha = 0.6f)),
            ) {
                Text(
                    fmtSpdVal(curSpd),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TEAL,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }

        // Concat-style Rail + scrub NumberField for speed rate
        StudioParamRow(
            label = "Rate",
            value = curSpd,
            min = 0.1f,
            max = 10f,
            step = 0.05f,
            defaultValue = 1f,
            unit = "x",
            showRail = true,
            enabled = speedable,
            onValueChange = { nextSpd ->
                pos = spdPos(nextSpd)
                onApplySpeedWithRipple(nextSpd, srcDurMs)
            },
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SPD_MAJ.forEachIndexed { idx, v ->
                Text(
                    text = SPD_LBL[idx],
                    fontSize = 10.5.sp,
                    fontWeight = if (abs(curSpd - v) < 0.08f) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (abs(curSpd - v) < 0.08f) TEAL else palette.mut,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(enabled = speedable) {
                            pos = spdPos(v)
                            onApplySpeedWithRipple(v, srcDurMs)
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
        }
        if (!speedable) {
            Text("Speed applies to video & audio clips — select one on the timeline.", fontSize = 11.sp, color = palette.mut)
        }
        HorizontalDivider(thickness = 1.dp, color = palette.line)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Switch(
                    checked = clip.pitch,
                    onCheckedChange = { onTogglePitch() },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = TEAL),
                )
                Text("Change audio pitch", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.txt)
            }
            Text("Speed", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
            IconButton(onClick = onDone) {
                Icon(StudioIcons.Check, contentDescription = "Done", tint = TEAL, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun TransformBasicOverlay(
    clip: TimelineClip?,
    onUpdate: ((TimelineClip) -> TimelineClip) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    if (clip == null) {
        EmptyOverlayNote("Select a clip on the timeline.")
        return
    }
    var tab by remember { mutableIntStateOf(0) } // 0 Position, 1 Zoom, 2 Rotate
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF14161C))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Underline tabs matching Screenshot_20261119-151824.png / 151839 / 151841
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            listOf("Position", "Zoom", "Rotate").forEachIndexed { idx, label ->
                val active = tab == idx
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { tab = idx }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (active) palette.txt else palette.mut,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(2.dp)
                            .background(if (active) TEAL else Color.Transparent),
                    )
                }
            }
        }
        when (tab) {
            0 -> {
                StudioTickRuler(
                    label = "X axis",
                    valueText = "${(clip.x - 50f).roundToInt()}",
                    value = clip.x - 50f,
                    min = -50f,
                    max = 50f,
                    defaultValue = 0f,
                    onValueChange = { v -> onUpdate { it.copy(x = 50f + v.roundToInt()) } },
                )
                StudioTickRuler(
                    label = "Y axis",
                    valueText = "${(clip.y - 50f).roundToInt()}",
                    value = clip.y - 50f,
                    min = -50f,
                    max = 50f,
                    defaultValue = 0f,
                    onValueChange = { v -> onUpdate { it.copy(y = 50f + v.roundToInt()) } },
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OverlayPillChip("Flip horizontal", clip.flipH) { onUpdate { it.copy(flipH = !it.flipH) } }
                    OverlayPillChip("Flip vertical", clip.flipV) { onUpdate { it.copy(flipV = !it.flipV) } }
                    if (clip.trackType != TrackType.TEXT) {
                        OverlayPillChip("Fit", clip.fitMode != "fill") { onUpdate { it.copy(fitMode = "fit") } }
                        OverlayPillChip("Fill", clip.fitMode == "fill") { onUpdate { it.copy(fitMode = "fill") } }
                    }
                }
            }
            1 -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StudioTickRuler(
                    label = "Zoom",
                    valueText = "${clip.scale.roundToInt()}%",
                    value = clip.scale,
                    min = 10f,
                    max = 300f,
                    defaultValue = 100f,
                    onValueChange = { v -> onUpdate { it.copy(scale = v.roundToInt().toFloat()) } },
                )
                if (clip.trackType != TrackType.TEXT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OverlayPillChip("Fit frame", clip.fitMode != "fill") { onUpdate { it.copy(fitMode = "fit") } }
                        OverlayPillChip("Fill frame", clip.fitMode == "fill") { onUpdate { it.copy(fitMode = "fill") } }
                    }
                }
            }
            2 -> {
                StudioTickRuler(
                    label = "Rotate",
                    valueText = "${clip.rotation.roundToInt()}°",
                    value = clip.rotation,
                    min = -180f,
                    max = 180f,
                    defaultValue = 0f,
                    onValueChange = { v -> onUpdate { it.copy(rotation = v.roundToInt().toFloat()) } },
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OverlayPillChip("Rotate 90°", false) {
                        onUpdate { c ->
                            val next = ((c.rotation + 90f) + 540f) % 360f - 180f
                            c.copy(rotation = next)
                        }
                    }
                    OverlayPillChip("Mirror H", clip.flipH) { onUpdate { it.copy(flipH = !it.flipH) } }
                    OverlayPillChip("Mirror V", clip.flipV) { onUpdate { it.copy(flipV = !it.flipV) } }
                    OverlayPillChip("Fit 100%", abs(clip.scale - 100f) < 1f) {
                        onUpdate { it.copy(x = 50f, y = 50f, scale = 100f) }
                    }
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = palette.line)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OverlayPillChip("Reset", false, onClick = onReset)
            Text("Basic", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
            IconButton(onClick = onDone) {
                Icon(StudioIcons.Check, contentDescription = "Done", tint = TEAL, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun CropOverlayPanel(
    clip: TimelineClip?,
    playheadMs: Long,
    projectAspect: String,
    onSeek: (Long) -> Unit,
    onUpdate: ((TimelineClip) -> TimelineClip) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    if (clip == null || (clip.trackType != TrackType.VIDEO && clip.trackType != TrackType.OVERLAY)) {
        EmptyOverlayNote("Crop applies to video and image clips — select one on the timeline.")
        return
    }
    val boxAspect = when (projectAspect) {
        "9:16" -> 9f / 16f
        "1:1" -> 1f
        "4:5" -> 4f / 5f
        else -> 16f / 9f
    }
    val relPos = ((playheadMs - clip.startTimeMs).toFloat() / clip.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF14161C))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Header strip: Crop | live frame % readout | Reset | Done
        val remW = (100f - clip.cropL - clip.cropR).coerceIn(10f, 100f).roundToInt()
        val remH = (100f - clip.cropT - clip.cropB).coerceIn(10f, 100f).roundToInt()
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Crop", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = TEAL.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, TEAL.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "$remW% × $remH%${if (clip.cropAspect != "custom") " · ${clip.cropAspect}" else ""}",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TEAL,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = onReset,
                    shape = RoundedCornerShape(8.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.line),
                ) {
                    Text("Reset", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                }
                IconButton(onClick = onDone) {
                    Icon(StudioIcons.Check, contentDescription = "Done", tint = TEAL, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Clip scrub bar
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("00:00", fontSize = 10.sp, color = palette.mut)
            Slider(
                value = relPos,
                onValueChange = { fr -> onSeek(clip.startTimeMs + (fr * clip.durationMs).roundToLong()) },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = TEAL, activeTrackColor = TEAL),
                modifier = Modifier.weight(1f),
            )
            Text(formatTimecode(clip.durationMs), fontSize = 10.sp, color = palette.mut)
        }

        // Rotate -40..40 tick ruler
        StudioTickRuler(
            label = "Rotate",
            valueText = "${clip.rotation.roundToInt()}°",
            value = clip.rotation.coerceIn(-40f, 40f),
            min = -40f,
            max = 40f,
            defaultValue = 0f,
            onValueChange = { v -> onUpdate { it.copy(rotation = v.roundToInt().toFloat()) } },
        )

        // Visual Aspect Ratio Box Strip matching Screenshot_20261119-150903.png
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            ED_CROP_ASPECTS.forEach { ap ->
                val isOn = clip.cropAspect == ap.key
                val ratio = ap.ratio ?: 1.35f
                val boxW = if (ratio >= 1f) 22.dp else (22f * ratio).coerceAtLeast(10f).dp
                val boxH = if (ratio >= 1f) (22f / ratio).coerceAtLeast(9f).dp else 22.dp
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isOn) TEAL.copy(alpha = 0.16f) else Color.Transparent)
                        .border(1.dp, if (isOn) TEAL else palette.line, RoundedCornerShape(8.dp))
                        .clickable {
                            if (ap.ratio == null) {
                                onUpdate { it.copy(cropAspect = "custom") }
                            } else {
                                val kw: Float
                                val kh: Float
                                if (ap.ratio >= boxAspect) {
                                    kw = 100f
                                    kh = 100f * boxAspect / ap.ratio
                                } else {
                                    kh = 100f
                                    kw = 100f * ap.ratio / boxAspect
                                }
                                val lr = ((100f - kw) / 2f).coerceIn(0f, 45f)
                                val tb = ((100f - kh) / 2f).coerceIn(0f, 45f)
                                onUpdate { it.copy(cropL = lr, cropR = lr, cropT = tb, cropB = tb, cropAspect = ap.key) }
                            }
                        }
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 24.dp, height = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = boxW, height = boxH)
                                .border(1.6.dp, if (isOn) TEAL else palette.txt.copy(alpha = 0.7f), RoundedCornerShape(2.dp)),
                        )
                    }
                    Text(
                        text = ap.label,
                        fontSize = 9.5.sp,
                        fontWeight = if (isOn) FontWeight.Bold else FontWeight.Medium,
                        color = if (isOn) TEAL else palette.mut,
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                StudioTickRuler("Left", "${clip.cropL.roundToInt()}%", clip.cropL, 0f, 42f, 0f, onValueChange = { v ->
                    onUpdate { it.copy(cropL = v.roundToInt().toFloat(), cropAspect = "custom") }
                })
            }
            Column(modifier = Modifier.weight(1f)) {
                StudioTickRuler("Right", "${clip.cropR.roundToInt()}%", clip.cropR, 0f, 42f, 0f, onValueChange = { v ->
                    onUpdate { it.copy(cropR = v.roundToInt().toFloat(), cropAspect = "custom") }
                })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                StudioTickRuler("Top", "${clip.cropT.roundToInt()}%", clip.cropT, 0f, 42f, 0f, onValueChange = { v ->
                    onUpdate { it.copy(cropT = v.roundToInt().toFloat(), cropAspect = "custom") }
                })
            }
            Column(modifier = Modifier.weight(1f)) {
                StudioTickRuler("Bottom", "${clip.cropB.roundToInt()}%", clip.cropB, 0f, 42f, 0f, onValueChange = { v ->
                    onUpdate { it.copy(cropB = v.roundToInt().toFloat(), cropAspect = "custom") }
                })
            }
        }
    }
}

private fun animSummary(key: String, mode: String): String {
    val dir = when (mode.lowercase()) {
        "out" -> "Out"
        "combo" -> "Combo"
        else -> "In"
    }
    val desc = when (key.lowercase()) {
        "none" -> "No motion animation"
        "fade_in" -> "Smooth opacity dissolve"
        "zoom_in" -> "Scales frame smoothly larger"
        "zoom_out" -> "Pulls back from zoomed crop"
        "pop" -> "Snappy scale overshoot pop"
        "slide_up" -> "Glides vertically upward"
        "slide_down" -> "Glides vertically downward"
        "slide_left" -> "Slides horizontally from right"
        "slide_right" -> "Slides horizontally from left"
        "flash" -> "Bright rhythmic exposure flash"
        "bounce" -> "Springy vertical drop bounce"
        "shake" -> "Rapid horizontal energy jitter"
        "pulse" -> "Rhythmic beat-like scale pulse"
        "spin" -> "Full dynamic rotation sweep"
        "swing" -> "Top-hinged pendulum sway"
        "drop" -> "Drops firmly into place"
        "blur_in" -> "Pulls cleanly from blur to sharp"
        "glitch_in" -> "Micro RGB jitter snap"
        "flip_x" -> "3D horizontal card flip"
        "flip_y" -> "3D vertical tilt flip"
        "rotate_zoom" -> "Vortex spin combined with zoom"
        "wipe_left" -> "Crisp horizontal reveal wipe"
        "wipe_up" -> "Crisp vertical reveal wipe"
        "typewriter" -> "Stepped progressive reveal"
        else -> "Custom motion preset"
    }
    return if (key == "none") desc else "$desc ($dir)"
}

@Composable
private fun AnimationOverlayPanel(
    clip: TimelineClip?,
    playheadMs: Long = 0L,
    onSelectAnimation: (String, String) -> Unit,
    onChangeDuration: (Float) -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    if (clip == null) {
        EmptyOverlayNote("Select a clip on the timeline to animate it.")
        return
    }
    var modeTab by remember(clip.id, clip.animMode) { mutableStateOf(clip.animMode.ifBlank { "in" }) }
    var catTab by remember { mutableStateOf("Trending") }
    var savedAnims by remember { mutableStateOf(setOf<String>()) }
    var favsOnly by remember { mutableStateOf(false) }
    val (activeFrameBitmap, thumbUri) = rememberActiveClipPreviewFrame(clip = clip, playheadMs = playheadMs)

    val animTransition = rememberInfiniteTransition(label = "anim_card_preview")
    val animPhaseRaw by animTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "anim_phase",
    )

    val filtered = remember(catTab, favsOnly, savedAnims) {
        ED_ANIMATIONS.filter { item ->
            if (favsOnly) item.key == "none" || item.key in savedAnims
            else item.cats.contains(catTab)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF14161C))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Header: Bookmark | In | Out | Combo + Done checkmark matching Screenshot_20261119-150336.png
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconButton(onClick = { favsOnly = !favsOnly }) {
                    Icon(
                        imageVector = if (favsOnly) StudioIcons.BookmarkFill else StudioIcons.Bookmark,
                        contentDescription = if (favsOnly) "Show all" else "Show saved",
                        tint = if (favsOnly) TEAL else palette.mut,
                        modifier = Modifier.size(17.dp),
                    )
                }
                listOf("in" to "In", "out" to "Out", "combo" to "Combo").forEach { (id, label) ->
                    val on = modeTab == id
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                modeTab = id
                                onSelectAnimation(clip.animation, id)
                            }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.5.sp,
                            fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (on) palette.txt else palette.mut,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(2.5.dp)
                                .background(if (on) TEAL else Color.Transparent),
                        )
                    }
                }
            }
            IconButton(onClick = onDone) {
                Icon(StudioIcons.Check, contentDescription = "Done", tint = TEAL, modifier = Modifier.size(20.dp))
            }
        }

        // Category strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ANIM_TABS.forEach { tab ->
                val active = !favsOnly && catTab == tab
                Text(
                    text = tab,
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (active) palette.txt else palette.mut,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { favsOnly = false; catTab = tab }
                        .padding(horizontal = 3.dp, vertical = 2.dp),
                )
            }
        }

        // 4-Column thumbnail grid
        val rows = filtered.chunked(4)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 148.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { item ->
                        val isOn = clip.animation == item.key
                        val isSaved = item.key in savedAnims
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectAnimation(item.key, modeTab) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0A0D16))
                                    .border(if (isOn) 2.dp else 1.dp, if (isOn) TEAL else Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                val motionMod = if (item.key == "none") {
                                    Modifier.fillMaxSize()
                                } else {
                                    Modifier
                                        .fillMaxSize()
                                        .then(if (item.key == "blur_in" && (isOn || animPhaseRaw < 0.55f)) Modifier.blur(1.5.dp) else Modifier)
                                        .graphicsLayer {
                                            // Map 0..0.75 as active animation motion and 0.75..1 as settle hold
                                            val rawT = (animPhaseRaw / 0.72f).coerceIn(0f, 1f)
                                            val p = when (modeTab) {
                                                "out" -> 1f - rawT
                                                "combo" -> if (animPhaseRaw < 0.5f) animPhaseRaw * 2f else (1f - animPhaseRaw) * 2f
                                                else -> rawT
                                            }
                                            val ease = 1f - (1f - p) * (1f - p)
                                            when (item.key) {
                                                "fade_in" -> alpha = 0.18f + 0.82f * ease
                                                "zoom_in" -> {
                                                    val s = 0.62f + 0.48f * ease
                                                    scaleX = s; scaleY = s
                                                }
                                                "zoom_out" -> {
                                                    val s = 1.32f - 0.34f * ease
                                                    scaleX = s; scaleY = s
                                                }
                                                "pop" -> {
                                                    val s = if (p < 0.65f) 0.55f + (p / 0.65f) * 0.62f else 1.17f - ((p - 0.65f) / 0.35f) * 0.17f
                                                    scaleX = s; scaleY = s
                                                }
                                                "slide_up" -> translationY = (1f - ease) * size.height * 0.65f
                                                "slide_down" -> translationY = -(1f - ease) * size.height * 0.65f
                                                "slide_left" -> translationX = (1f - ease) * size.width * 0.65f
                                                "slide_right" -> translationX = -(1f - ease) * size.width * 0.65f
                                                "drop" -> {
                                                    translationY = -(1f - ease) * size.height * 0.8f
                                                    val s = 0.9f + 0.1f * ease
                                                    scaleX = s; scaleY = s
                                                }
                                                "flash" -> alpha = if (animPhaseRaw in 0.1f..0.24f || animPhaseRaw in 0.42f..0.52f) 0.35f else 1f
                                                "bounce" -> {
                                                    val hop = abs(sin(rawT * PI * 2.5)).toFloat() * (1f - rawT * 0.7f)
                                                    translationY = -hop * size.height * 0.32f
                                                }
                                                "shake" -> translationX = sin(animPhaseRaw * PI * 10).toFloat() * 6f
                                                "pulse" -> {
                                                    val s = 0.92f + 0.18f * abs(sin(animPhaseRaw * PI * 2)).toFloat()
                                                    scaleX = s; scaleY = s
                                                }
                                                "spin" -> rotationZ = ease * 360f
                                                "swing" -> {
                                                    transformOrigin = TransformOrigin(0.5f, 0f)
                                                    rotationZ = sin(animPhaseRaw * PI * 2).toFloat() * 16f
                                                }
                                                "blur_in" -> {
                                                    val s = 1.08f - 0.08f * ease
                                                    scaleX = s; scaleY = s
                                                    alpha = 0.45f + 0.55f * ease
                                                }
                                                "glitch_in" -> {
                                                    translationX = if (animPhaseRaw > 0.2f && animPhaseRaw < 0.38f) 6f else if (animPhaseRaw > 0.56f && animPhaseRaw < 0.68f) -5f else 0f
                                                }
                                                "flip_x" -> {
                                                    cameraDistance = 8f * density
                                                    rotationY = (1f - ease) * 180f
                                                }
                                                "flip_y" -> {
                                                    cameraDistance = 8f * density
                                                    rotationX = (1f - ease) * 180f
                                                }
                                                "rotate_zoom" -> {
                                                    rotationZ = (1f - ease) * -180f
                                                    val s = 0.5f + 0.5f * ease
                                                    scaleX = s; scaleY = s
                                                }
                                                "wipe_left" -> {
                                                    translationX = -(1f - ease) * size.width * 0.35f
                                                    alpha = 0.25f + 0.75f * ease
                                                }
                                                "wipe_up" -> {
                                                    translationY = (1f - ease) * size.height * 0.4f
                                                    alpha = 0.25f + 0.75f * ease
                                                }
                                                "typewriter" -> {
                                                    val steps = (ease * 5f).toInt().coerceAtLeast(1) / 5f
                                                    alpha = 0.3f + 0.7f * steps
                                                }
                                            }
                                        }
                                }
                                if (activeFrameBitmap != null) {
                                    Image(
                                        bitmap = activeFrameBitmap,
                                        contentDescription = "${item.label} animation preview",
                                        contentScale = ContentScale.Crop,
                                        alpha = if (item.key == "none") 0.6f else 1f,
                                        modifier = motionMod,
                                    )
                                } else if (thumbUri != null) {
                                    AsyncImage(
                                        model = thumbUri,
                                        contentDescription = "${item.label} animation preview",
                                        contentScale = ContentScale.Crop,
                                        alpha = if (item.key == "none") 0.6f else 1f,
                                        modifier = motionMod,
                                    )
                                } else {
                                    Box(
                                        modifier = motionMod.background(
                                            Brush.linearGradient(listOf(Color(item.c1), Color(item.c2))),
                                        ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = (clip.textContent ?: clip.name).take(8),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White.copy(alpha = 0.92f),
                                            maxLines = 1,
                                        )
                                    }
                                }
                                if (item.key == "glitch_in") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.horizontalGradient(listOf(Color(0x3322D3EE), Color.Transparent, Color(0x33E879F9)))),
                                    )
                                } else if (item.key == "flash") {
                                    Box(modifier = Modifier.fillMaxSize().background(Color(0x28FDE047)))
                                }
                                if (item.key != "none") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.verticalGradient(listOf(Color(0x10000000), Color(0x55000000)))),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(4.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x99000000))
                                            .padding(horizontal = 4.dp, vertical = 1.dp),
                                    ) {
                                        Text(
                                            text = item.glyph,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isOn) TEAL else Color.White,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(3.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x88000000))
                                            .clickable {
                                                savedAnims = if (isSaved) savedAnims - item.key else savedAnims + item.key
                                            }
                                            .padding(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isSaved) StudioIcons.BookmarkFill else StudioIcons.Bookmark,
                                            contentDescription = if (isSaved) "Unsave" else "Save",
                                            tint = if (isSaved) TEAL else Color.White.copy(alpha = 0.75f),
                                            modifier = Modifier.size(8.dp),
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0x88000000))
                                            .padding(horizontal = 5.dp, vertical = 1.dp),
                                    ) {
                                        Text("None", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE2E8F0))
                                    }
                                }
                            }
                            Text(
                                text = item.label,
                                fontSize = 9.5.sp,
                                fontWeight = if (isOn) FontWeight.Bold else FontWeight.Medium,
                                color = if (isOn) TEAL else palette.txt,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    repeat(4 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }

        // Concise summary of the active animation
        val activeAnimItem = ED_ANIMATIONS.firstOrNull { it.key == clip.animation }
        Text(
            text = "${activeAnimItem?.label ?: "None"} · ${animSummary(clip.animation, modeTab)}",
            fontSize = 10.sp,
            color = palette.mut,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        // Bottom Duration slider
        StudioTickRuler(
            label = "Duration",
            valueText = String.format(Locale.US, "%.1fs", clip.animDuration),
            value = clip.animDuration,
            min = 0.2f,
            max = 3.0f,
            defaultValue = 0.55f,
            onValueChange = { v -> onChangeDuration(((v * 10f).roundToInt() / 10f).coerceIn(0.2f, 3.0f)) },
        )
    }
}

@Composable
private fun StudioSheetPanel(
    title: String,
    onReset: () -> Unit,
    onDone: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF14161C))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
        HorizontalDivider(thickness = 1.dp, color = palette.line)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onReset)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(StudioIcons.Regen, contentDescription = "Reset", tint = palette.mut, modifier = Modifier.size(13.dp))
                Text("Reset", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.mut)
            }
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
            IconButton(onClick = onDone) {
                Icon(StudioIcons.Check, contentDescription = "Done", tint = TEAL, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun VolumeOverlayPanel(
    clip: TimelineClip?,
    onUpdate: ((TimelineClip) -> TimelineClip) -> Unit,
    onExtractAudio: () -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    if (clip == null) {
        EmptyOverlayNote("Select a clip on the timeline to adjust volume.")
        return
    }
    val pct = (clip.volume * 100f).roundToInt()
    val dbLabel = when {
        pct <= 0 -> "Muted"
        pct == 100 -> "0 dB"
        pct > 100 -> "+${String.format(Locale.US, "%.1f", 20.0 * kotlin.math.log10(clip.volume.toDouble()))} dB"
        else -> "${String.format(Locale.US, "%.1f", 20.0 * kotlin.math.log10(clip.volume.toDouble()))} dB"
    }
    val isVisual = clip.trackType == TrackType.VIDEO || clip.trackType == TrackType.OVERLAY

    StudioSheetPanel(title = "Volume", onReset = onReset, onDone = onDone) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (pct == 0) StudioIcons.VolumeOff else StudioIcons.Volume,
                contentDescription = null,
                tint = if (pct == 0) palette.dangerText else TEAL,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "$pct%",
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (pct == 0) palette.dangerText else TEAL,
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Text(dbLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.mut, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
            }
            Spacer(modifier = Modifier.weight(1f))
            if (isVisual) {
                Surface(
                    onClick = onExtractAudio,
                    shape = RoundedCornerShape(8.dp),
                    color = TEAL.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, TEAL.copy(alpha = 0.45f)),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(StudioIcons.ExtractAudio, contentDescription = null, tint = TEAL, modifier = Modifier.size(13.dp))
                        Text("Extract", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TEAL)
                    }
                }
            }
        }

        StudioTickRuler(
            label = "Gain (0% – 200%)",
            valueText = "$pct%",
            value = pct.toFloat().coerceIn(0f, 200f),
            min = 0f,
            max = 200f,
            defaultValue = 100f,
            onValueChange = { v -> onUpdate { it.copy(volume = (v.roundToInt() / 100f).coerceIn(0f, 2f)) } },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(0 to "Mute", 25 to "25%", 50 to "50%", 100 to "100%", 150 to "150%", 200 to "200%").forEach { (valPct, lbl) ->
                OverlayPillChip(lbl, pct == valPct) {
                    onUpdate { it.copy(volume = valPct / 100f) }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                StudioTickRuler(
                    label = "Fade in",
                    valueText = "${"%.1f".format(clip.fadeIn)}s",
                    value = clip.fadeIn,
                    min = 0f,
                    max = 3f,
                    defaultValue = 0f,
                    onValueChange = { v -> onUpdate { it.copy(fadeIn = (v * 10f).roundToInt() / 10f) } },
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                StudioTickRuler(
                    label = "Fade out",
                    valueText = "${"%.1f".format(clip.fadeOut)}s",
                    value = clip.fadeOut,
                    min = 0f,
                    max = 3f,
                    defaultValue = 0f,
                    onValueChange = { v -> onUpdate { it.copy(fadeOut = (v * 10f).roundToInt() / 10f) } },
                )
            }
        }
    }
}

@Composable
private fun FadeOverlayPanel(
    clip: TimelineClip?,
    onUpdate: ((TimelineClip) -> TimelineClip) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    if (clip == null) {
        EmptyOverlayNote("Select a clip on the timeline.")
        return
    }
    StudioSheetPanel(title = "Fade", onReset = onReset, onDone = onDone) {
        StudioTickRuler(
            label = "Fade in",
            valueText = "${"%.1f".format(clip.fadeIn)}s",
            value = clip.fadeIn,
            min = 0f,
            max = 3f,
            defaultValue = 0f,
            onValueChange = { v -> onUpdate { it.copy(fadeIn = (v * 10f).roundToInt() / 10f) } },
        )
        StudioTickRuler(
            label = "Fade out",
            valueText = "${"%.1f".format(clip.fadeOut)}s",
            value = clip.fadeOut,
            min = 0f,
            max = 3f,
            defaultValue = 0f,
            onValueChange = { v -> onUpdate { it.copy(fadeOut = (v * 10f).roundToInt() / 10f) } },
        )
    }
}

@Composable
private fun OpacityOverlayPanel(
    clip: TimelineClip?,
    onUpdate: ((TimelineClip) -> TimelineClip) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    if (clip == null) {
        EmptyOverlayNote("Select a clip on the timeline.")
        return
    }
    val pct = (clip.opacity * 100f).roundToInt()
    StudioSheetPanel(title = "Opacity", onReset = onReset, onDone = onDone) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF334155))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(6.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(TEAL.copy(alpha = clip.opacity.coerceIn(0f, 1f))),
                )
            }
            Text("$pct%", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = TEAL)
            Spacer(modifier = Modifier.weight(1f))
            listOf(25, 50, 75, 100).forEach { v ->
                OverlayPillChip("$v%", pct == v) { onUpdate { it.copy(opacity = v / 100f) } }
            }
        }
        StudioTickRuler(
            label = "Opacity",
            valueText = "$pct%",
            value = pct.toFloat(),
            min = 0f,
            max = 100f,
            defaultValue = 100f,
            onValueChange = { v -> onUpdate { it.copy(opacity = (v.roundToInt() / 100f).coerceIn(0f, 1f)) } },
        )
    }
}

@Composable
private fun MaskOverlayPanel(
    clip: TimelineClip?,
    onSelectMask: (String) -> Unit,
    onUpdate: ((TimelineClip) -> TimelineClip) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    if (clip == null) {
        EmptyOverlayNote("Select a video or overlay clip to apply a mask or cutout.")
        return
    }
    StudioSheetPanel(title = "Mask & Cutout", onReset = onReset, onDone = onDone) {
        // 1) Concat-inspired Offline Cutouts & Keying (Chroma Key, Luma Key, Remove Black)
        Text("Cutout & Keying (Free Offline)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                "none" to "Off",
                "chroma" to "Chroma Key",
                "luma" to "Luma Key",
                "remove_black" to "Remove Black",
            ).forEach { (key, label) ->
                OverlayPillChip(label, clip.cutoutMode == key) {
                    onUpdate { it.copy(cutoutMode = key) }
                }
            }
        }
        if (clip.cutoutMode != "none") {
            if (clip.cutoutMode == "chroma") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Key color", fontSize = 10.5.sp, color = palette.mut)
                    listOf(
                        "#00ff00" to "Green",
                        "#0000ff" to "Blue",
                        "#00ffff" to "Cyan",
                        "#ff00ff" to "Magenta",
                        "#111111" to "Dark",
                    ).forEach { (hex, label) ->
                        val active = clip.cutoutColorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(parseCssColor(hex, Color.Green))
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) Color.White else palette.line,
                                    shape = CircleShape,
                                )
                                .clickable { onUpdate { it.copy(cutoutColorHex = hex) } },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) {
                                Icon(StudioIcons.Check, contentDescription = label, tint = Color.Black, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    StudioTickRuler(
                        label = "Threshold",
                        valueText = "${(clip.cutoutThreshold * 100f).roundToInt()}%",
                        value = clip.cutoutThreshold * 100f,
                        min = 4f,
                        max = 90f,
                        defaultValue = 28f,
                        onValueChange = { v -> onUpdate { it.copy(cutoutThreshold = (v / 100f).coerceIn(0.04f, 0.9f)) } },
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    StudioTickRuler(
                        label = "Softness",
                        valueText = "${(clip.cutoutSoftness * 100f).roundToInt()}%",
                        value = clip.cutoutSoftness * 100f,
                        min = 2f,
                        max = 55f,
                        defaultValue = 14f,
                        onValueChange = { v -> onUpdate { it.copy(cutoutSoftness = (v / 100f).coerceIn(0.02f, 0.55f)) } },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OverlayPillChip(
                    if (clip.cutoutInvert) "Invert: On" else "Invert Key",
                    clip.cutoutInvert,
                ) {
                    onUpdate { it.copy(cutoutInvert = !it.cutoutInvert) }
                }
                Text(
                    "Synced live in Preview & MP4 Export",
                    fontSize = 9.5.sp,
                    color = TEAL,
                )
            }
        }

        HorizontalDivider(color = palette.line.copy(alpha = 0.6f))
        Text("Shape Mask", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MASK_PRESETS.forEach { m ->
                val active = clip.maskShape == m
                Column(
                    modifier = Modifier
                        .width(62.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) TEAL.copy(alpha = 0.16f) else if (palette.isLight) Color(0xFFE2E8F0) else Color(0xFF1D2230))
                        .border(if (active) 1.5.dp else 1.dp, if (active) TEAL else palette.line, RoundedCornerShape(10.dp))
                        .clickable { onSelectMask(m) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Canvas(modifier = Modifier.size(26.dp)) {
                        val col = if (active) TEAL else Color.White
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        when (m) {
                            "none" -> {
                                drawCircle(col.copy(alpha = 0.55f), radius = 9.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx()))
                                drawLine(col.copy(alpha = 0.7f), Offset(6.dp.toPx(), 20.dp.toPx()), Offset(20.dp.toPx(), 6.dp.toPx()), 1.6.dp.toPx())
                            }
                            "circle" -> drawCircle(col, radius = 10.dp.toPx())
                            "rounded" -> drawRoundRect(col, Offset(3.dp.toPx(), 4.dp.toPx()), androidx.compose.ui.geometry.Size(20.dp.toPx(), 18.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()))
                            "split_h" -> drawRect(col, Offset(1.dp.toPx(), 6.dp.toPx()), androidx.compose.ui.geometry.Size(24.dp.toPx(), 14.dp.toPx()))
                            "split_v" -> drawRect(col, Offset(6.dp.toPx(), 1.dp.toPx()), androidx.compose.ui.geometry.Size(14.dp.toPx(), 24.dp.toPx()))
                            "mirror" -> {
                                drawRect(col, Offset(4.dp.toPx(), 4.dp.toPx()), androidx.compose.ui.geometry.Size(18.dp.toPx(), 18.dp.toPx()))
                                drawLine(Color(0xFF14161C), Offset(cx, 3.dp.toPx()), Offset(cx, 23.dp.toPx()), 1.5.dp.toPx())
                            }
                            "filmstrip" -> {
                                drawRect(col, Offset(1.dp.toPx(), 5.dp.toPx()), androidx.compose.ui.geometry.Size(24.dp.toPx(), 16.dp.toPx()))
                                drawLine(Color(0xFF14161C), Offset(1.dp.toPx(), 9.dp.toPx()), Offset(25.dp.toPx(), 9.dp.toPx()), 1.4.dp.toPx())
                                drawLine(Color(0xFF14161C), Offset(1.dp.toPx(), 17.dp.toPx()), Offset(25.dp.toPx(), 17.dp.toPx()), 1.4.dp.toPx())
                            }
                            "diagonal" -> {
                                val p = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(2.dp.toPx(), 6.dp.toPx())
                                    lineTo(24.dp.toPx(), 2.dp.toPx())
                                    lineTo(24.dp.toPx(), 20.dp.toPx())
                                    lineTo(2.dp.toPx(), 24.dp.toPx())
                                    close()
                                }
                                drawPath(p, col)
                            }
                            "diamond" -> {
                                val p = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(cx, 2.dp.toPx())
                                    lineTo(24.dp.toPx(), cy)
                                    lineTo(cx, 24.dp.toPx())
                                    lineTo(2.dp.toPx(), cy)
                                    close()
                                }
                                drawPath(p, col)
                            }
                            "heart" -> {
                                val w = size.width; val h = size.height
                                val p = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(w * 0.5f, h * 0.88f)
                                    cubicTo(w * 0.08f, h * 0.6f, w * 0.05f, h * 0.18f, w * 0.32f, h * 0.18f)
                                    cubicTo(w * 0.45f, h * 0.18f, w * 0.5f, h * 0.3f, w * 0.5f, h * 0.35f)
                                    cubicTo(w * 0.5f, h * 0.3f, w * 0.55f, h * 0.18f, w * 0.68f, h * 0.18f)
                                    cubicTo(w * 0.95f, h * 0.18f, w * 0.92f, h * 0.6f, w * 0.5f, h * 0.88f)
                                    close()
                                }
                                drawPath(p, col)
                            }
                            "star" -> {
                                val outerR = 11.dp.toPx()
                                val innerR = 4.8.dp.toPx()
                                val p = androidx.compose.ui.graphics.Path().apply {
                                    for (i in 0 until 10) {
                                        val ang = Math.toRadians(-90.0 + i * 36.0)
                                        val r = if (i % 2 == 0) outerR else innerR
                                        val px = cx + (kotlin.math.cos(ang) * r).toFloat()
                                        val py = cy + (kotlin.math.sin(ang) * r).toFloat()
                                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                                    }
                                    close()
                                }
                                drawPath(p, col)
                            }
                        }
                    }
                    Text(
                        text = m.replace("_", " ").replaceFirstChar { it.uppercase() },
                        fontSize = 9.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) TEAL else palette.txt,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (clip.maskShape != "none" && clip.maskShape != "vignette") {
            StudioTickRuler(
                label = "Mask feather",
                valueText = "${(clip.maskFeather * 100f).roundToInt()}%",
                value = clip.maskFeather * 100f,
                min = 0f,
                max = 100f,
                defaultValue = 0f,
                onValueChange = { v -> onUpdate { it.copy(maskFeather = (v / 100f).coerceIn(0f, 1f)) } },
            )
        }
    }
}

@Composable
private fun FloatSliderRow(
    label: String,
    value: Float,
    min: Float,
    max: Float,
    unit: String,
    onValueChange: (Float) -> Unit,
) {
    val palette = LocalStudioPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, fontSize = 11.sp, color = palette.mut, modifier = Modifier.width(56.dp))
        Slider(
            value = value.coerceIn(min, max),
            onValueChange = onValueChange,
            valueRange = min..max,
            colors = SliderDefaults.colors(thumbColor = TEAL, activeTrackColor = TEAL),
            modifier = Modifier.weight(1f),
        )
        Text("${"%.1f".format(value)}$unit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt, modifier = Modifier.width(42.dp))
    }
}

@Composable
fun OverlayPillChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (active) TEAL.copy(alpha = 0.2f) else palette.card,
        border = BorderStroke(1.dp, if (active) TEAL else palette.line),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) TEAL else palette.txt,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun OverlayMiniTextBtn(
    label: String,
    onClick: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(7.dp),
        color = palette.optionBg,
        border = BorderStroke(1.dp, palette.line),
    ) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.txt, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
    }
}

private fun layerBadgeColor(clip: TimelineClip): Color = when {
    clip.trackId == "OV" || clip.trackType == TrackType.OVERLAY -> Color(0xFF16A34A)
    clip.trackType == TrackType.AUDIO -> Color(0xFF0D9488)
    clip.trackType == TrackType.TEXT -> Color(0xFF7C3AED)
    clip.trackType == TrackType.EFFECT -> Color(0xFF4F46E5)
    clip.trackType == TrackType.FILTER -> Color(0xFFC026D3)
    else -> Color(0xFF2563EB)
}

@Composable
private fun LayersOrderOverlayPanel(
    project: VideoProject,
    selectedClip: TimelineClip?,
    viewModel: EditorViewModel,
    onOpenClipLaneTool: (TimelineClip) -> Unit,
) {
    val palette = LocalStudioPalette.current
    val rev = remember(project.clips) { project.clips.reversed() }
    val videoTracks = remember(project.extraVideoTracks, project.clips) {
        viewModel.videoTrackIds(project)
    }

    if (rev.isEmpty()) {
        EmptyOverlayNote("No layers yet. Add media, text, or audio from the bottom bar.")
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        rev.forEach { item ->
            val isSel = selectedClip?.id == item.id
            val isLocked = project.laneMeta[item.trackId]?.locked == true
            val isVisual = item.trackType == TrackType.VIDEO || item.trackType == TrackType.OVERLAY
            val laneClips = project.clips.filter { it.trackId == item.trackId }
            val laneIdx = laneClips.indexOfFirst { it.id == item.id }
            val canMoveUp = !isLocked && laneIdx in 0 until (laneClips.size - 1)
            val canMoveDown = !isLocked && laneIdx > 0
            val badgeCol = layerBadgeColor(item)
            var showMoveMenu by remember(item.id) { mutableStateOf(false) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSel) palette.acc.copy(alpha = 0.18f) else palette.card)
                    .border(
                        width = if (isSel) 1.5.dp else 1.dp,
                        color = if (isSel) TEAL else palette.line,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable {
                        viewModel.selectClip(item.id)
                        viewModel.selectLaneById(item.trackId)
                    }
                    .padding(start = 2.dp, end = 6.dp, top = 2.dp, bottom = 4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = { viewModel.toggleClipVisibility(item.id) },
                        modifier = Modifier.testTag("layer_vis_${item.id}"),
                    ) {
                        Icon(
                            imageVector = if (item.visible) StudioIcons.Eye else StudioIcons.EyeOff,
                            contentDescription = if (item.visible) "Hide ${item.name}" else "Show ${item.name}",
                            tint = if (item.visible) palette.txt else palette.mut.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    // Thumbnail / color swatch chip
                    val thumb = item.displayThumbUri()
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        parseCssColor(item.colorHex, badgeCol),
                                        parseCssColor(item.gradientEndHex ?: item.colorHex, badgeCol.copy(alpha = 0.72f)),
                                    ),
                                ),
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (thumb != null) {
                            AsyncImage(
                                model = thumb,
                                contentDescription = item.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = when (item.trackType) {
                                    TrackType.AUDIO -> StudioIcons.Music
                                    TrackType.TEXT -> StudioIcons.Type
                                    TrackType.EFFECT, TrackType.FILTER -> StudioIcons.Spark
                                    TrackType.OVERLAY -> StudioIcons.Layers
                                    TrackType.VIDEO -> StudioIcons.Film
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }

                    // Name, lane pill, lock indicator, timecode
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                viewModel.selectClip(item.id)
                                viewModel.selectLaneById(item.trackId)
                                onOpenClipLaneTool(item)
                            },
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = badgeCol.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, badgeCol.copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = item.trackId,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = badgeCol,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                            Text(
                                text = item.name,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (item.visible) palette.txt else palette.mut,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isLocked) {
                                Icon(
                                    StudioIcons.Lock,
                                    contentDescription = "Layer locked",
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                            if (!item.visible) {
                                Text("Hidden", fontSize = 9.sp, color = palette.mut, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text(
                            text = "${formatTimecode(item.startTimeMs)} · ${fmtDurSec(item.durationMs)}",
                            fontSize = 10.sp,
                            color = palette.mut,
                            maxLines = 1,
                        )
                    }
                }

                // Compact action row with 48dp accessible touch targets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    if (isVisual) {
                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                onClick = {
                                    if (isLocked) viewModel.showToast("Layer is locked")
                                    else showMoveMenu = true
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = palette.optionBg,
                                border = BorderStroke(1.dp, palette.line),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("layer_move_${item.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Move: ${viewModel.laneDisplayName(project, item.trackId)}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLocked) palette.mut else palette.txt,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Icon(
                                        StudioIcons.ChevDown,
                                        contentDescription = "Choose layer",
                                        tint = if (isLocked) palette.mut else palette.txt,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showMoveMenu,
                                onDismissRequest = { showMoveMenu = false },
                            ) {
                                videoTracks.forEach { tid ->
                                    val lbl = viewModel.laneDisplayName(project, tid)
                                    val current = item.trackId == tid
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (current) "$lbl (current)" else lbl,
                                                fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                                            )
                                        },
                                        onClick = {
                                            showMoveMenu = false
                                            if (!current) viewModel.moveClipToLane(item.id, tid)
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = {
                                        val ovLabel = viewModel.laneDisplayName(project, "OV")
                                        Text(
                                            text = if (item.trackId == "OV") "$ovLabel (current)" else ovLabel,
                                            fontWeight = if (item.trackId == "OV") FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    onClick = {
                                        showMoveMenu = false
                                        if (item.trackId != "OV") viewModel.moveClipToLane(item.id, "OV")
                                    },
                                )
                                HorizontalDivider(color = palette.line)
                                DropdownMenuItem(
                                    text = { Text("+ New video layer", fontWeight = FontWeight.Bold, color = TEAL) },
                                    onClick = {
                                        showMoveMenu = false
                                        viewModel.moveClipToLane(item.id, "NEW_VID")
                                    },
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    IconButton(
                        onClick = { viewModel.reorderClip(item.id, true) },
                        enabled = canMoveUp,
                        modifier = Modifier.testTag("layer_up_${item.id}"),
                    ) {
                        Icon(
                            StudioIcons.ChevUp,
                            contentDescription = "Bring forward",
                            tint = if (canMoveUp) palette.txt else palette.mut.copy(alpha = 0.35f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = { viewModel.reorderClip(item.id, false) },
                        enabled = canMoveDown,
                        modifier = Modifier.testTag("layer_down_${item.id}"),
                    ) {
                        Icon(
                            StudioIcons.ChevDown,
                            contentDescription = "Send backward",
                            tint = if (canMoveDown) palette.txt else palette.mut.copy(alpha = 0.35f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = { viewModel.duplicateClipById(item.id) },
                        modifier = Modifier.testTag("layer_dup_${item.id}"),
                    ) {
                        Icon(
                            StudioIcons.Duplicate,
                            contentDescription = "Duplicate ${item.name}",
                            tint = if (isLocked) palette.mut.copy(alpha = 0.45f) else palette.txt,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    IconButton(
                        onClick = { viewModel.deleteClipById(item.id) },
                        modifier = Modifier.testTag("layer_del_${item.id}"),
                    ) {
                        Icon(
                            StudioIcons.Trash,
                            contentDescription = "Delete ${item.name}",
                            tint = if (isLocked) palette.mut.copy(alpha = 0.45f) else palette.dangerText,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyframesOverlayPanel(
    clip: TimelineClip?,
    playheadMs: Long,
    onToggleAtPlayhead: () -> Unit,
    onUpdateAtPlayhead: () -> Unit,
    onJumpPrev: () -> Unit,
    onJumpNext: () -> Unit,
    onSeekToKf: (Long) -> Unit,
    onRemoveKf: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    if (clip == null) {
        EmptyOverlayNote("Select a clip on the timeline to animate keyframes.")
        return
    }
    val relMs = (playheadMs - clip.startTimeMs).coerceIn(0L, clip.durationMs.coerceAtLeast(1L))
    val sorted = remember(clip.keyframes) { clip.keyframes.sortedBy { it.timeOffsetMs } }
    val pose = interpolateClipKeyframes(clip, playheadMs)
    val onKf = sorted.firstOrNull { abs(it.timeOffsetMs - relMs) <= 120L }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                onClick = onJumpPrev,
                shape = RoundedCornerShape(10.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
                enabled = sorted.isNotEmpty(),
            ) {
                Row(
                    modifier = Modifier.heightIn(min = 42.dp).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(StudioIcons.ChevLeft, contentDescription = "Previous keyframe", tint = palette.txt, modifier = Modifier.size(14.dp))
                    Text("Prev", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                }
            }
            Surface(
                onClick = { if (onKf != null) onToggleAtPlayhead() else onUpdateAtPlayhead() },
                shape = RoundedCornerShape(10.dp),
                color = if (onKf != null) Color(0x33FACC15) else Color(0x2E22D3EE),
                border = BorderStroke(1.dp, if (onKf != null) Color(0xFFFACC15) else Color(0xFF22D3EE)),
                modifier = Modifier.weight(1f).testTag("kf_add_toggle_btn"),
            ) {
                Row(
                    modifier = Modifier.heightIn(min = 42.dp).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (onKf != null) StudioIcons.KeyframeFilled else StudioIcons.Keyframe,
                        contentDescription = null,
                        tint = if (onKf != null) Color(0xFFFACC15) else Color(0xFF22D3EE),
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (onKf != null) "Remove @ ${fmtDurSec(relMs)}" else "+ Keyframe @ ${fmtDurSec(relMs)}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.txt,
                        maxLines = 1,
                    )
                }
            }
            Surface(
                onClick = onJumpNext,
                shape = RoundedCornerShape(10.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
                enabled = sorted.isNotEmpty(),
            ) {
                Row(
                    modifier = Modifier.heightIn(min = 42.dp).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Next", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                    Icon(StudioIcons.ChevRight, contentDescription = "Next keyframe", tint = palette.txt, modifier = Modifier.size(14.dp))
                }
            }
        }

        // Live interpolated readout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.inputBg)
                .border(1.dp, palette.line, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("X ${pose.x.roundToInt()}%", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = palette.txt)
            Text("Y ${pose.y.roundToInt()}%", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = palette.txt)
            Text("Scale ${pose.scale.roundToInt()}%", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF22D3EE))
            Text("Rot ${pose.rotation.roundToInt()}°", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = palette.txt)
            Text("Opacity ${(pose.opacity * 100).roundToInt()}%", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = palette.txt)
            Text("Vol ${(pose.volume * 100).roundToInt()}%", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TEAL)
        }

        if (sorted.isEmpty()) {
            Text(
                text = "Move the clip or adjust Transform / Opacity / Volume, then tap + Keyframe at two timestamps for smooth eased motion.",
                fontSize = 11.sp,
                color = palette.mut,
                lineHeight = 16.sp,
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                sorted.forEach { kf ->
                    val active = abs(kf.timeOffsetMs - relMs) <= 120L
                    Surface(
                        onClick = { onSeekToKf(clip.startTimeMs + kf.timeOffsetMs) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) Color(0x33FACC15) else palette.card,
                        border = BorderStroke(1.dp, if (active) Color(0xFFFACC15) else palette.line),
                    ) {
                        Row(
                            modifier = Modifier.heightIn(min = 38.dp).padding(start = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                StudioIcons.KeyframeFilled,
                                contentDescription = null,
                                tint = if (active) Color(0xFFFACC15) else Color(0xFF22D3EE),
                                modifier = Modifier.size(11.dp),
                            )
                            Text(fmtDurSec(kf.timeOffsetMs), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                            IconButton(
                                onClick = { onRemoveKf(kf.id) },
                                modifier = Modifier.minimumInteractiveComponentSize().size(28.dp),
                            ) {
                                Icon(StudioIcons.X, contentDescription = "Delete keyframe", tint = palette.mut, modifier = Modifier.size(11.dp))
                            }
                        }
                    }
                }
                Surface(
                    onClick = onClearAll,
                    shape = RoundedCornerShape(999.dp),
                    color = palette.dangerBg,
                    border = BorderStroke(1.dp, palette.dangerBorder),
                ) {
                    Text(
                        "Clear all",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.dangerText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    )
                }
            }
        }
    }
}

