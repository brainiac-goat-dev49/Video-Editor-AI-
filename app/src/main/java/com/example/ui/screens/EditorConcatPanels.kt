package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TimelineClip
import com.example.data.TrackType
import com.example.data.VideoProject
import com.example.ui.components.StudioIcons
import com.example.ui.theme.LocalStudioPalette
import kotlin.math.abs

val CONCAT_BLEND_MODES = listOf(
    "normal" to "Normal",
    "multiply" to "Multiply",
    "screen" to "Screen",
    "add" to "Add",
    "lighten" to "Lighten",
    "darken" to "Darken",
)

val CONCAT_AUDIO_FX_PRESETS = listOf(
    Triple("none", "Clean / Off", "Original clip audio with no FX processing"),
    Triple("eq_voice", "Voice EQ", "Presence boost for clear dialogue & narration"),
    Triple("compressor", "Compressor", "Levels loud peaks and raises quiet speech"),
    Triple("deess", "De-Esser", "Tames harsh sibilance on microphones"),
    Triple("bass_boost", "Warm Bass", "Adds low-end body to voices & music"),
    Triple("treble", "Air & Treble", "Crisp high-frequency clarity"),
    Triple("reverb", "Room Reverb", "Subtle studio space & tail"),
)

val CONCAT_TRANSITIONS = listOf(
    "none" to "None",
    "fade_in" to "Dissolve",
    "flash" to "Fade White",
    "slide_left" to "Slide Left",
    "slide_right" to "Slide Right",
    "zoom_in" to "Zoom In",
    "wipe_left" to "Wipe",
)

/**
 * Concat-style Blend section (Opacity Rail + Blend Mode chips + Flip H/V).
 */
@Composable
fun ConcatBlendOverlayPanel(
    clip: TimelineClip?,
    onUpdate: ((TimelineClip) -> TimelineClip) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    if (clip == null) {
        EmptyOverlayNote("Select a video, image, overlay, or text clip to adjust opacity & blend.")
        return
    }
    val pct = (clip.opacity * 100f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF0A0D16))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StudioSubhead(
            title = "Blend",
            summary = "${pct.toInt()}% · ${CONCAT_BLEND_MODES.firstOrNull { it.first == clip.blendMode }?.second ?: "Normal"}",
        )
        StudioParamRow(
            label = "Opacity",
            value = pct,
            min = 0f,
            max = 100f,
            step = 1f,
            defaultValue = 100f,
            unit = "%",
            onValueChange = { v -> onUpdate { it.copy(opacity = (v / 100f).coerceIn(0f, 1f)) } },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CONCAT_BLEND_MODES.forEach { (id, label) ->
                OverlayPillChip(label, clip.blendMode == id) {
                    onUpdate { it.copy(blendMode = id) }
                }
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OverlayPillChip("Flip H", clip.flipH) { onUpdate { it.copy(flipH = !it.flipH) } }
            OverlayPillChip("Flip V", clip.flipV) { onUpdate { it.copy(flipV = !it.flipV) } }
        }
        ConcatPanelFooter(title = "Blend & Opacity", onReset = onReset, onDone = onDone)
    }
}

/**
 * Concat-style Audio panel:
 * - Volume fader in decibels (-60 dB = Silent to +24 dB)
 * - Fade In / Fade Out rails
 * - Pitch switch ("Change pitch with speed")
 * - Promoted Treatments: Normalize loudness, Reduce noise, Enhance voice
 */
@Composable
fun ConcatAudioOverlayPanel(
    clip: TimelineClip?,
    onUpdate: ((TimelineClip) -> TimelineClip) -> Unit,
    onExtractAudio: () -> Unit,
    onOpenAudioFx: () -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    if (clip == null) {
        EmptyOverlayNote("Select a video or audio clip on the timeline.")
        return
    }
    val isVisual = clip.trackType == TrackType.VIDEO || clip.trackType == TrackType.OVERLAY
    val levelDb = linearGainToDb(clip.volume)
    val fadeLimit = ((clip.durationMs / 1000f) / 2f).coerceIn(0.5f, 10f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF0A0D16))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StudioSubhead(title = "Volume", summary = formatParamDb(levelDb))
        StudioParamRow(
            label = "Level",
            value = levelDb,
            min = -60f,
            max = 24f,
            step = 0.5f,
            defaultValue = 0f,
            unit = "dB",
            readoutText = if (levelDb <= -59.5f) "Silent" else null,
            onValueChange = { db -> onUpdate { it.copy(volume = dbToLinearGain(db)) } },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(-60f to "Silent", -12f to "-12 dB", -6f to "-6 dB", 0f to "0 dB", 6f to "+6 dB", 12f to "+12 dB").forEach { (db, lbl) ->
                OverlayPillChip(lbl, abs(levelDb - db) < 0.8f) {
                    onUpdate { it.copy(volume = dbToLinearGain(db)) }
                }
            }
            if (isVisual) {
                OverlayPillChip("Extract Audio", false, onClick = onExtractAudio)
            }
            OverlayPillChip("Audio FX →", clip.audioFxPreset != "none", onClick = onOpenAudioFx)
        }

        StudioSubhead(
            title = "Fades",
            summary = if (clip.fadeIn == 0f && clip.fadeOut == 0f) "None" else "${"%.2f".format(clip.fadeIn)}s / ${"%.2f".format(clip.fadeOut)}s",
        )
        StudioParamRow(
            label = "Fade in",
            value = clip.fadeIn.coerceIn(0f, fadeLimit),
            min = 0f,
            max = fadeLimit,
            step = 0.05f,
            defaultValue = 0f,
            unit = "s",
            onValueChange = { v -> onUpdate { it.copy(fadeIn = v) } },
        )
        StudioParamRow(
            label = "Fade out",
            value = clip.fadeOut.coerceIn(0f, fadeLimit),
            min = 0f,
            max = fadeLimit,
            step = 0.05f,
            defaultValue = 0f,
            unit = "s",
            onValueChange = { v -> onUpdate { it.copy(fadeOut = v) } },
        )

        StudioSubhead(title = "Pitch")
        StudioSwitchRow(
            label = "Change pitch with speed",
            checked = clip.pitch,
            onCheckedChange = { on -> onUpdate { it.copy(pitch = on) } },
        )

        StudioSubhead(
            title = "Treatments",
            summary = buildList {
                if (clip.normLoudness) add("Norm")
                if (clip.denoiseAmount > 0.01f) add("NR ${(clip.denoiseAmount * 100).toInt()}%")
                if (clip.enhanceVoiceAmount > 0.01f) add("Voice ${(clip.enhanceVoiceAmount * 100).toInt()}%")
            }.joinToString(" · ").ifEmpty { "Off" },
        )
        StudioSwitchRow(
            label = "Normalize loudness",
            subtitle = "Balances speech level toward broadcast target (-16 LUFS)",
            checked = clip.normLoudness,
            onCheckedChange = { on -> onUpdate { it.copy(normLoudness = on) } },
        )
        StudioParamRow(
            label = "Reduce noise",
            value = clip.denoiseAmount * 100f,
            min = 0f,
            max = 100f,
            step = 1f,
            defaultValue = 0f,
            unit = "%",
            readoutText = if (clip.denoiseAmount <= 0.01f) "Off" else null,
            onValueChange = { v -> onUpdate { it.copy(denoiseAmount = (v / 100f).coerceIn(0f, 1f)) } },
        )
        StudioParamRow(
            label = "Enhance voice",
            value = clip.enhanceVoiceAmount * 100f,
            min = 0f,
            max = 100f,
            step = 1f,
            defaultValue = 0f,
            unit = "%",
            readoutText = if (clip.enhanceVoiceAmount <= 0.01f) "Off" else null,
            onValueChange = { v -> onUpdate { it.copy(enhanceVoiceAmount = (v / 100f).coerceIn(0f, 1f)) } },
        )
        ConcatPanelFooter(title = "Audio", onReset = onReset, onDone = onDone)
    }
}

/**
 * Concat-style Audio FX preset chain sheet.
 */
@Composable
fun ConcatAudioFxPanel(
    clip: TimelineClip?,
    onUpdate: ((TimelineClip) -> TimelineClip) -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    if (clip == null) {
        EmptyOverlayNote("Select a video or audio clip to apply audio effects.")
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF0A0D16))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StudioSubhead(
            title = "Audio Effects Chain",
            summary = CONCAT_AUDIO_FX_PRESETS.firstOrNull { it.first == clip.audioFxPreset }?.second ?: "Off",
        )
        CONCAT_AUDIO_FX_PRESETS.forEach { (id, title, desc) ->
            val active = clip.audioFxPreset == id
            Surface(
                onClick = { onUpdate { it.copy(audioFxPreset = id) } },
                shape = RoundedCornerShape(10.dp),
                color = if (active) STUDIO_ACCENT_TEAL.copy(alpha = 0.16f) else palette.cardSolid,
                border = BorderStroke(1.dp, if (active) STUDIO_ACCENT_TEAL else palette.line),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (active) StudioIcons.Check else StudioIcons.Music,
                        contentDescription = title,
                        tint = if (active) STUDIO_ACCENT_TEAL else palette.mut,
                        modifier = Modifier.size(16.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) STUDIO_ACCENT_TEAL else palette.txt)
                        Text(desc, fontSize = 10.sp, color = palette.mut)
                    }
                }
            }
        }
        ConcatPanelFooter(
            title = "Audio FX",
            onReset = { onUpdate { it.copy(audioFxPreset = "none") } },
            onDone = onDone,
        )
    }
}

/**
 * Concat-style Transitions sheet tied to clip entry animation/transition duration.
 */
@Composable
fun ConcatTransitionsPanel(
    clip: TimelineClip?,
    onUpdate: ((TimelineClip) -> TimelineClip) -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    if (clip == null) {
        EmptyOverlayNote("Select a picture or overlay clip to apply a transition.")
        return
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF0A0D16))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StudioSubhead(
            title = "Cut Transition",
            summary = "${CONCAT_TRANSITIONS.firstOrNull { it.first == clip.animation }?.second ?: clip.animation} · ${"%.2f".format(clip.animDuration)}s",
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CONCAT_TRANSITIONS.forEach { (key, label) ->
                OverlayPillChip(label, clip.animation == key) {
                    onUpdate { it.copy(animation = key, animMode = "in") }
                }
            }
        }
        StudioParamRow(
            label = "Duration",
            value = clip.animDuration.coerceIn(0.1f, 3.0f),
            min = 0.1f,
            max = 3.0f,
            step = 0.05f,
            defaultValue = 0.55f,
            unit = "s",
            onValueChange = { d -> onUpdate { it.copy(animDuration = d) } },
        )
        ConcatPanelFooter(
            title = "Transitions",
            onReset = { onUpdate { it.copy(animation = "none", animDuration = 0.55f) } },
            onDone = onDone,
        )
    }
}

/**
 * Concat-style Project settings & timeline toggles sheet (Snap, Magnetic, Linkage, Aspect, Layers).
 */
@Composable
fun ConcatProjectPanel(
    project: VideoProject,
    snapEnabled: Boolean,
    magneticEnabled: Boolean,
    linkageEnabled: Boolean,
    onToggleSnap: () -> Unit,
    onToggleMagnetic: () -> Unit,
    onToggleLinkage: () -> Unit,
    onSelectAspect: (String) -> Unit,
    onAddLayerTop: () -> Unit,
    onAddLayerBottom: () -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val totalDurSec = ((project.clips.maxOfOrNull { it.startTimeMs + it.durationMs } ?: project.durationMs).coerceAtLeast(0L)) / 1000f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF0A0D16))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StudioSubhead(title = "Project", summary = "${project.clips.size} clips · ${"%.1f".format(totalDurSec)}s")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ED_ASPECTS.forEach { preset ->
                OverlayPillChip(preset.label, project.aspectRatio == preset.key) {
                    onSelectAspect(preset.key)
                }
            }
        }
        StudioSubhead(title = "Timeline Behaviour")
        StudioSwitchRow(
            label = "Snap edges",
            subtitle = "Snap clips to playhead and neighbouring clip edges",
            checked = snapEnabled,
            onCheckedChange = { onToggleSnap() },
        )
        StudioSwitchRow(
            label = "Magnetic ripple",
            subtitle = "Close gaps on delete left/right and ripple neighbours on duplicate",
            checked = magneticEnabled,
            onCheckedChange = { onToggleMagnetic() },
        )
        StudioSwitchRow(
            label = "Linkage",
            subtitle = "Keep overlays and extracted audio grouped with the main track",
            checked = linkageEnabled,
            onCheckedChange = { onToggleLinkage() },
        )
        StudioSubhead(title = "Multi-Layer Tracks", summary = "${1 + project.extraVideoTracks.size} video")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OverlayPillChip("+ Video Layer Top", false, onClick = onAddLayerTop)
            OverlayPillChip("+ Video Layer Below", false, onClick = onAddLayerBottom)
        }
        ConcatPanelFooter(title = "Project", onReset = null, onDone = onDone)
    }
}

/**
 * Concat-style "More" clip context menu sheet (Copy, Paste, Delete L/R, Extract, Link, Layer Order, Add Track).
 */
@Composable
fun ConcatMoreClipActionsPanel(
    clip: TimelineClip?,
    hasClipboard: Boolean,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onDeleteLeft: () -> Unit,
    onDeleteRight: () -> Unit,
    onExtractAudio: () -> Unit,
    onToggleLink: () -> Unit,
    onMoveLayerUp: () -> Unit,
    onMoveLayerDown: () -> Unit,
    onAddLayerTop: () -> Unit,
    onAddLayerBottom: () -> Unit,
    onOpenKeyframes: () -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    if (clip == null) {
        EmptyOverlayNote("Select a clip on the timeline first.")
        return
    }
    val isVisual = clip.trackType == TrackType.VIDEO || clip.trackType == TrackType.OVERLAY
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF0A0D16))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StudioSubhead(title = "Clipboard & Cuts", summary = clip.name)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MoreActionButton("Copy", StudioIcons.Duplicate, onClick = onCopy)
            MoreActionButton("Paste", StudioIcons.Plus, enabled = hasClipboard, onClick = onPaste)
            MoreActionButton("Delete Left", StudioIcons.ChevLeft, onClick = onDeleteLeft)
            MoreActionButton("Delete Right", StudioIcons.ChevRight, onClick = onDeleteRight)
        }
        StudioSubhead(title = "Layer & Timing")
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (isVisual) MoreActionButton("Extract Audio", StudioIcons.ExtractAudio, onClick = onExtractAudio)
            MoreActionButton(if (clip.linkedGroupId != null) "Unlink" else "Link", StudioIcons.Link, active = clip.linkedGroupId != null, onClick = onToggleLink)
            MoreActionButton("Keyframes", StudioIcons.Keyframe, active = clip.keyframes.isNotEmpty(), onClick = onOpenKeyframes)
            MoreActionButton("Layer Up", StudioIcons.ChevUp, onClick = onMoveLayerUp)
            MoreActionButton("Layer Down", StudioIcons.ChevDown, onClick = onMoveLayerDown)
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MoreActionButton("+ Layer Top", StudioIcons.Layers, onClick = onAddLayerTop)
            MoreActionButton("+ Layer Below", StudioIcons.Plus, onClick = onAddLayerBottom)
        }
        ConcatPanelFooter(title = "More Actions", onReset = null, onDone = onDone)
    }
}

@Composable
private fun MoreActionButton(
    label: String,
    icon: ImageVector,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = if (active) STUDIO_ACCENT_TEAL.copy(alpha = 0.18f) else palette.cardSolid,
        border = BorderStroke(1.dp, if (active) STUDIO_ACCENT_TEAL else palette.line),
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = when {
                    !enabled -> palette.mut.copy(alpha = 0.4f)
                    active -> STUDIO_ACCENT_TEAL
                    else -> palette.txt
                },
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    !enabled -> palette.mut.copy(alpha = 0.4f)
                    active -> STUDIO_ACCENT_TEAL
                    else -> palette.txt
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ConcatPanelFooter(
    title: String,
    onReset: (() -> Unit)?,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    HorizontalDivider(thickness = 1.dp, color = palette.line, modifier = Modifier.padding(top = 4.dp))
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (onReset != null) {
            OverlayPillChip("Reset", false, onClick = onReset)
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
        IconButton(onClick = onDone, modifier = Modifier.testTag("concat_panel_done_btn")) {
            Icon(StudioIcons.Check, contentDescription = "Done", tint = STUDIO_ACCENT_TEAL, modifier = Modifier.size(20.dp))
        }
    }
}
