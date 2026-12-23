package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.TimelineClip
import com.example.data.TrackType
import com.example.data.VideoProject
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioInputField
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.roundToLong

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
        if (subId !in listOf("fx_presets", "filter_presets", "adjust_all", "speed", "transform", "animation", "crop")) {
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
                IconButton(onClick = onClose) {
                    Icon(StudioIcons.X, contentDescription = "Close overlay", tint = palette.mut, modifier = Modifier.size(16.dp))
                }
            }
            HorizontalDivider(thickness = 1.dp, color = palette.line)
        }

        // Body
        when (subId) {
            "fx_presets" -> FxOrFilterGridOverlay(
                clip = selectedClip,
                isFilter = false,
                onSelectFx = { fx -> viewModel.updateSelectedClip(pushUndo = true) { it.copy(fx = fx) } },
                onChangeFxSpeed = { sp -> viewModel.updateSelectedClip { it.copy(fxSpeed = sp) } },
                onChangeFxRange = { rg -> viewModel.updateSelectedClip { it.copy(fxRange = rg) } },
                onResetSheet = { viewModel.updateSelectedClip(pushUndo = true) { it.copy(fxSpeed = 1f, fxRange = 100f) } },
                onDone = onClose,
            )
            "filter_presets" -> FxOrFilterGridOverlay(
                clip = selectedClip,
                isFilter = true,
                onSelectFx = { fx -> viewModel.updateSelectedClip(pushUndo = true) { it.copy(fx = fx, filterName = fx) } },
                onChangeFxSpeed = {},
                onChangeFxRange = { rg -> viewModel.updateSelectedClip { it.copy(fxRange = rg) } },
                onResetSheet = { viewModel.updateSelectedClip(pushUndo = true) { it.copy(fxRange = 100f) } },
                onOpenSub = onOpenSub,
                onApplyToAll = { viewModel.applyAdjustmentsToAll() },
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
            "layers" -> {
                val rev = remember(project.clips) { project.clips.reversed() }
                if (rev.isEmpty()) {
                    EmptyOverlayNote("No layers yet. Add media, text, or audio from the bottom bar.")
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        rev.forEach { item ->
                            val isSel = selectedClip?.id == item.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (isSel) palette.acc.copy(alpha = 0.2f) else palette.card)
                                    .border(1.dp, if (isSel) palette.acc else palette.line, RoundedCornerShape(9.dp))
                                    .clickable { viewModel.selectClip(item.id) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                IconButton(onClick = { viewModel.toggleClipVisibility(item.id) }) {
                                    Icon(
                                        if (item.visible) StudioIcons.Eye else StudioIcons.EyeOff,
                                        contentDescription = if (item.visible) "Hide" else "Show",
                                        tint = if (item.visible) palette.txt else palette.mut,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = "${item.name} · ${formatTimecode(item.startTimeMs)}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.txt,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                OverlayMiniTextBtn("Up") { viewModel.reorderClip(item.id, true) }
                                OverlayMiniTextBtn("Down") { viewModel.reorderClip(item.id, false) }
                            }
                        }
                    }
                }
            }
            "speed" -> SpeedOverlayPanel(
                clip = selectedClip,
                onApplySpeedWithRipple = { spd, srcDur -> viewModel.changeSelectedClipSpeedWithRipple(spd, srcDur) },
                onTogglePitch = { viewModel.updateSelectedClip(pushUndo = true) { it.copy(pitch = !it.pitch) } },
                onDone = onClose,
            )
            "fade" -> if (selectedClip == null) EmptyOverlayNote("Select a clip on the timeline.") else Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FloatSliderRow("Fade In", selectedClip.fadeIn, 0f, 3f, "s") { v ->
                    viewModel.updateSelectedClip { it.copy(fadeIn = v) }
                }
                FloatSliderRow("Fade Out", selectedClip.fadeOut, 0f, 3f, "s") { v ->
                    viewModel.updateSelectedClip { it.copy(fadeOut = v) }
                }
            }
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
            "volume" -> if (selectedClip == null) EmptyOverlayNote("Select a clip on the timeline.") else Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                LabeledIntSlider("Volume", (selectedClip.volume * 100).roundToInt(), 0, 100, "%") { v ->
                    viewModel.updateSelectedClip { it.copy(volume = v / 100f) }
                }
            }
            "opacity" -> if (selectedClip == null) EmptyOverlayNote("Select a clip on the timeline.") else Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                LabeledIntSlider("Opacity", (selectedClip.opacity * 100).roundToInt(), 0, 100, "%") { v ->
                    viewModel.updateSelectedClip { it.copy(opacity = v / 100f) }
                }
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
            "quality" -> if (selectedClip == null) EmptyOverlayNote("Select a clip first.") else Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QUALITY_PRESETS.forEach { q ->
                    OverlayPillChip(q, selectedClip.qualityPreset == q) {
                        viewModel.updateSelectedClip(pushUndo = true) { it.copy(qualityPreset = q) }
                        viewModel.showToast("Quality preset: $q")
                    }
                }
            }
            "freeze" -> if (selectedClip == null) EmptyOverlayNote("Select a clip first.") else Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OverlayPillChip(
                    if (selectedClip.frozen) "Unfreeze Frame" else "Freeze Frame",
                    selectedClip.frozen,
                ) {
                    viewModel.updateSelectedClip(pushUndo = true) { it.copy(frozen = !it.frozen) }
                    viewModel.showToast(if (!selectedClip.frozen) "Frame frozen" else "Frame unfrozen")
                }
            }
            "reverse" -> if (selectedClip == null) EmptyOverlayNote("Select a clip first.") else Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OverlayPillChip(
                    if (selectedClip.reversed) "Reversed: On" else "Reverse Clip",
                    selectedClip.reversed,
                ) {
                    viewModel.updateSelectedClip(pushUndo = true) { it.copy(reversed = !it.reversed) }
                    viewModel.showToast(if (!selectedClip.reversed) "Clip reversed" else "Playback normal")
                }
            }
            "mask" -> if (selectedClip == null) EmptyOverlayNote("Select a clip first.") else Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MASK_PRESETS.forEach { m ->
                    OverlayPillChip(m.replace("_", " ").replaceFirstChar { it.uppercase() }, selectedClip.maskShape == m) {
                        viewModel.updateSelectedClip(pushUndo = true) { it.copy(maskShape = m) }
                    }
                }
            }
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

        // Custom CapCut / HTML Tick Ruler with Teal Circle Knob
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (palette.isLight) Color(0xFFE2E8F0) else Color(0xFF0E1016))
                .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(speedable, srcDurMs) {
                    if (!speedable) return@pointerInput
                    detectTapGestures(
                        onDoubleTap = {
                            pos = spdPos(1f)
                            onApplySpeedWithRipple(1f, srcDurMs)
                        },
                        onTap = { tap ->
                            val nextP = (tap.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                            pos = nextP
                            onApplySpeedWithRipple(spdFromPos(nextP), srcDurMs)
                        },
                    )
                }
                .pointerInput(speedable, srcDurMs) {
                    if (!speedable) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = { onApplySpeedWithRipple(spdFromPos(pos), srcDurMs) },
                    ) { change, _ ->
                        change.consume()
                        pos = (change.position.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                    }
                }
                .padding(horizontal = 12.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ticks = 50
                val padX = 4.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val cy = size.height / 2f
                val activeX = padX + pos.coerceIn(0f, 1f) * usableW

                for (i in 0..ticks) {
                    val x = padX + (i / ticks.toFloat()) * usableW
                    val isMaj = i % 10 == 0
                    val th = if (isMaj) 15.dp.toPx() else 7.dp.toPx()
                    drawLine(
                        color = if (isMaj) Color(0xFF94A3B8) else Color(0xFF475569),
                        start = Offset(x, cy - th / 2f),
                        end = Offset(x, cy + th / 2f),
                        strokeWidth = if (isMaj) 1.6.dp.toPx() else 1.dp.toPx(),
                    )
                }
                drawLine(
                    color = TEAL,
                    start = Offset(padX, cy),
                    end = Offset(activeX, cy),
                    strokeWidth = 2.5.dp.toPx(),
                )
                drawCircle(
                    color = Color.White,
                    radius = 9.dp.toPx(),
                    center = Offset(activeX, cy),
                )
                drawCircle(
                    color = TEAL,
                    radius = 5.5.dp.toPx(),
                    center = Offset(activeX, cy),
                )
            }
        }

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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OverlayPillChip("Flip horizontal", clip.flipH) { onUpdate { it.copy(flipH = !it.flipH) } }
                    OverlayPillChip("Flip vertical", clip.flipV) { onUpdate { it.copy(flipV = !it.flipV) } }
                }
            }
            1 -> StudioTickRuler(
                label = "Zoom",
                valueText = "${clip.scale.roundToInt()}%",
                value = clip.scale,
                min = 10f,
                max = 300f,
                defaultValue = 100f,
                onValueChange = { v -> onUpdate { it.copy(scale = v.roundToInt().toFloat()) } },
            )
            2 -> StudioTickRuler(
                label = "Rotate",
                valueText = "${clip.rotation.roundToInt()}°",
                value = clip.rotation,
                min = -180f,
                max = 180f,
                defaultValue = 0f,
                onValueChange = { v -> onUpdate { it.copy(rotation = v.roundToInt().toFloat()) } },
            )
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
        // Header strip: Crop | clip duration | Done
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Crop", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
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

@Composable
private fun AnimationOverlayPanel(
    clip: TimelineClip?,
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF14161C))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Header: In | Out | Combo + Done checkmark matching Screenshot_20261119-150336.png
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                listOf("in" to "In", "out" to "Out", "combo" to "Combo").forEach { (id, label) ->
                    val on = modeTab == id
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { modeTab = id }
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

        // Preset tiles grid
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ANIMATION_PRESETS.forEach { anim ->
                val isOn = clip.animation == anim
                Column(
                    modifier = Modifier
                        .width(68.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectAnimation(anim, modeTab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (anim == "none") Color(0xFF1F2937) else Color(0xFF232838))
                            .border(if (isOn) 2.dp else 1.dp, if (isOn) TEAL else palette.line, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (anim == "none") StudioIcons.X else StudioIcons.Anim,
                            contentDescription = anim,
                            tint = if (isOn) TEAL else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = anim.replace("_", " ").replaceFirstChar { it.uppercase() },
                        fontSize = 10.sp,
                        fontWeight = if (isOn) FontWeight.Bold else FontWeight.Medium,
                        color = if (isOn) TEAL else palette.txt,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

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
