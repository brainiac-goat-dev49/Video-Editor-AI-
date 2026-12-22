package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.OPEN_VOICE_MODEL_CATALOG
import com.example.data.TrackType
import com.example.data.VoiceAndSpeechEngine
import com.example.data.VoiceCloneProfile
import com.example.ui.components.StudioGhostButton
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioInputField
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

private val VOICE_TEAL = Color(0xFF14B8A6)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorVoiceOverlayPanel(
    viewModel: EditorViewModel,
    onPickAudioMedia: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val engine = remember { VoiceAndSpeechEngine(context) }
    DisposableEffect(Unit) {
        engine.ensureTtsReady {}
        onDispose { engine.release() }
    }

    var tab by remember { mutableIntStateOf(0) } // 0 Speak/TTS, 1 Clone Profiles, 2 Open Models (Kokoro/HF)
    var scriptText by remember { mutableStateOf("") }
    var profiles by remember { mutableStateOf(engine.loadProfiles()) }
    var activeProfileId by remember { mutableStateOf(profiles.firstOrNull()?.id ?: "kore") }
    var endpointCfg by remember { mutableStateOf(engine.loadEndpointConfig()) }

    val activeProfile = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.first()
    var editPitch by remember(activeProfile.id) { mutableFloatStateOf(activeProfile.pitch) }
    var editRate by remember(activeProfile.id) { mutableFloatStateOf(activeProfile.rate) }
    var editLang by remember(activeProfile.id) { mutableStateOf(activeProfile.languageTag) }
    var newProfileName by remember { mutableStateOf("") }

    var isBusy by remember { mutableStateOf(false) }
    var isDictating by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("") }
    var testResult by remember { mutableStateOf("") }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            isDictating = true
            statusMsg = "Listening offline (${editLang})..."
            engine.startDictation(
                languageTag = editLang,
                preferOffline = true,
                onPartial = { statusMsg = "Hearing: $it" },
                onFinal = { text ->
                    isDictating = false
                    scriptText = if (scriptText.isBlank()) text else "$scriptText $text"
                    statusMsg = "Transcribed into script"
                },
                onError = { err ->
                    isDictating = false
                    statusMsg = err
                },
            )
        } else {
            statusMsg = "Microphone permission denied — enable it to dictate voiceovers."
        }
    }

    fun startOrStopDictation() {
        if (isDictating) {
            engine.stopDictation()
            isDictating = false
            statusMsg = "Stopped listening"
            return
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            isDictating = true
            statusMsg = "Listening offline (${editLang})..."
            engine.startDictation(
                languageTag = editLang,
                preferOffline = true,
                onPartial = { statusMsg = "Hearing: $it" },
                onFinal = { text ->
                    isDictating = false
                    scriptText = if (scriptText.isBlank()) text else "$scriptText $text"
                    statusMsg = "Transcribed into script"
                },
                onError = { err ->
                    isDictating = false
                    statusMsg = err
                },
            )
        } else {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Sub-tabs
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("TTS & Dictate", "Voice Profiles", "Kokoro / HF Models").forEachIndexed { idx, label ->
                OverlayPillChip(label, tab == idx) { tab = idx }
            }
        }

        when (tab) {
            0 -> {
                StudioInputField(
                    value = scriptText,
                    onValueChange = { scriptText = it },
                    placeholder = "Type or dictate voiceover text to synthesize onto A1...",
                    singleLine = false,
                    minLines = 2,
                )

                // Voice profile strip
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    profiles.forEach { p ->
                        OverlayPillChip(p.name, p.id == activeProfile.id) {
                            activeProfileId = p.id
                        }
                    }
                }

                // Quick actions
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StudioPrimaryButton(
                        label = if (isBusy) "Synthesizing..." else "Generate WAV → A1",
                        icon = StudioIcons.Mic,
                        enabled = !isBusy,
                        onClick = {
                            if (scriptText.isBlank()) {
                                viewModel.showToast("Enter voiceover script text first")
                                return@StudioPrimaryButton
                            }
                            isBusy = true
                            statusMsg = "Synthesizing audio..."
                            val chosen = activeProfile.copy(pitch = editPitch, rate = editRate, languageTag = editLang)
                            scope.launch {
                                val res = engine.synthesizeToTimelineWav(scriptText, chosen, endpointCfg)
                                isBusy = false
                                if (res.ok) {
                                    viewModel.addClipToCurrentProject(
                                        trackType = TrackType.AUDIO,
                                        name = "VO: ${scriptText.trim().take(18)}",
                                        durationMs = res.estimatedDurationMs,
                                        colorHex = "#0e7490",
                                        mediaUri = res.localUri,
                                        textContent = scriptText.trim(),
                                        targetTrackId = "A1",
                                    )
                                    statusMsg = "Saved offline via ${res.engineUsed}"
                                    viewModel.showToast("Voiceover WAV added to A1")
                                } else {
                                    statusMsg = res.error
                                    viewModel.showToast(res.error.take(64))
                                }
                            }
                        },
                    )
                    StudioGhostButton(
                        label = "Preview",
                        icon = StudioIcons.Play,
                        compact = true,
                        onClick = {
                            val chosen = activeProfile.copy(pitch = editPitch, rate = editRate, languageTag = editLang)
                            engine.previewSpeech(scriptText, chosen) { _, msg ->
                                statusMsg = msg
                            }
                        },
                    )
                    StudioGhostButton(
                        label = if (isDictating) "Stop Mic" else "Dictate (STT)",
                        icon = StudioIcons.Mic,
                        compact = true,
                        onClick = ::startOrStopDictation,
                    )
                    StudioGhostButton(
                        label = "Upload Audio",
                        icon = StudioIcons.Upload,
                        compact = true,
                        onClick = onPickAudioMedia,
                    )
                }

                if (statusMsg.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isBusy || isDictating) {
                            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = VOICE_TEAL)
                        }
                        Text(statusMsg, fontSize = 11.sp, color = palette.mut, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            1 -> {
                Text(
                    "Customize speaker pitch, pace, and language tag, then save as a reusable voice profile.",
                    fontSize = 11.sp,
                    color = palette.mut,
                    lineHeight = 15.sp,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("en-US", "en-GB", "es-ES", "fr-FR", "de-DE", "hi-IN", "ja-JP", "pt-BR", "zh-CN").forEach { tag ->
                        OverlayPillChip(tag, editLang == tag) { editLang = tag }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pitch", fontSize = 11.sp, color = palette.mut, modifier = Modifier.width(42.dp))
                    Slider(
                        value = editPitch,
                        onValueChange = { editPitch = it },
                        valueRange = 0.6f..1.6f,
                        colors = SliderDefaults.colors(thumbColor = VOICE_TEAL, activeTrackColor = VOICE_TEAL),
                        modifier = Modifier.weight(1f),
                    )
                    Text(String.format(Locale.US, "%.2fx", editPitch), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt, modifier = Modifier.width(42.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pace", fontSize = 11.sp, color = palette.mut, modifier = Modifier.width(42.dp))
                    Slider(
                        value = editRate,
                        onValueChange = { editRate = it },
                        valueRange = 0.6f..1.8f,
                        colors = SliderDefaults.colors(thumbColor = VOICE_TEAL, activeTrackColor = VOICE_TEAL),
                        modifier = Modifier.weight(1f),
                    )
                    Text(String.format(Locale.US, "%.2fx", editRate), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt, modifier = Modifier.width(42.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioInputField(
                        value = newProfileName,
                        onValueChange = { newProfileName = it },
                        placeholder = "Clone profile name (e.g. Studio Host)",
                        modifier = Modifier.weight(1f),
                    )
                    StudioPrimaryButton(
                        label = "Save",
                        onClick = {
                            val nm = newProfileName.trim().ifEmpty { "Voice ${profiles.size + 1}" }
                            val created = VoiceCloneProfile(
                                id = "vc_${UUID.randomUUID().toString().take(6)}",
                                name = nm,
                                languageTag = editLang,
                                pitch = editPitch,
                                rate = editRate,
                                styleHint = "Custom Profile",
                                engineId = when {
                                    endpointCfg.kokoroBaseUrl.startsWith("http") -> "kokoro_endpoint"
                                    endpointCfg.hfApiToken.isNotBlank() -> "hf_inference"
                                    else -> "android_tts"
                                },
                            )
                            val updated = profiles + created
                            profiles = updated
                            activeProfileId = created.id
                            engine.saveProfiles(updated)
                            newProfileName = ""
                            viewModel.showToast("Saved voice profile \"$nm\"")
                        },
                    )
                }
                if (profiles.size > 1) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        profiles.forEach { p ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (p.id == activeProfile.id) VOICE_TEAL.copy(alpha = 0.2f) else palette.card,
                                border = BorderStroke(1.dp, if (p.id == activeProfile.id) VOICE_TEAL else palette.line),
                                modifier = Modifier.clickable {
                                    activeProfileId = p.id
                                    editLang = p.languageTag
                                    editPitch = p.pitch
                                    editRate = p.rate
                                },
                            ) {
                                Text(
                                    "${p.name} (${p.languageTag})",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.txt,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                Text(
                    "Built-in offline Android TTS/STT work immediately with zero APK bloat. Optionally attach your self-hosted Kokoro-FastAPI URL or HuggingFace token for neural cloning.",
                    fontSize = 10.5.sp,
                    color = palette.mut,
                    lineHeight = 15.sp,
                )
                StudioInputField(
                    value = endpointCfg.kokoroBaseUrl,
                    onValueChange = { endpointCfg = endpointCfg.copy(kokoroBaseUrl = it) },
                    placeholder = "Self-hosted Kokoro URL (optional, e.g. http://192.168.1.5:8880)",
                )
                StudioInputField(
                    value = endpointCfg.hfApiToken,
                    onValueChange = { endpointCfg = endpointCfg.copy(hfApiToken = it) },
                    placeholder = "HuggingFace token (optional, for Whisper / Kokoro Inference)",
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioPrimaryButton(
                        label = "Save Config",
                        onClick = {
                            engine.saveEndpointConfig(endpointCfg)
                            viewModel.showToast("Open voice config saved locally")
                        },
                    )
                    StudioGhostButton(
                        label = "Test Endpoint",
                        compact = true,
                        onClick = {
                            scope.launch {
                                testResult = engine.testOpenEndpoint(endpointCfg)
                            }
                        },
                    )
                }
                if (testResult.isNotBlank()) {
                    Text(testResult, fontSize = 11.sp, color = VOICE_TEAL, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(2.dp))
                OPEN_VOICE_MODEL_CATALOG.forEach { m ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(9.dp),
                        color = palette.card,
                        border = BorderStroke(1.dp, palette.line),
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (m.provider == "Local Device") VOICE_TEAL else palette.acc),
                                )
                                Text(m.name, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.txt, modifier = Modifier.weight(1f))
                                Text("${m.task} · ${m.sizeLabel}", fontSize = 9.5.sp, color = palette.mut)
                            }
                            Text(m.languages, fontSize = 10.sp, color = palette.acc, fontWeight = FontWeight.SemiBold)
                            Text(m.notes, fontSize = 10.sp, color = palette.mut, lineHeight = 14.sp)
                        }
                    }
                }
            }
        }
    }
}
