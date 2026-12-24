package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppPermissionsHelper
import com.example.data.ENGINE_ANDROID_STT
import com.example.data.ENGINE_ANDROID_TTS
import com.example.data.OFFLINE_MODEL_LIBRARY
import com.example.data.OfflineModelStatus
import com.example.data.OfflineVoiceModelSpec
import com.example.data.TrackType
import com.example.data.VoiceAndSpeechEngine
import com.example.data.VoiceCloneProfile
import com.example.data.VoiceEngineOption
import com.example.ui.components.MicrophoneRationaleDialog
import com.example.ui.components.StudioGhostButton
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioInputField
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

private val VOICE_TEAL = Color(0xFF14B8A6)
private val VOICE_AMBER = Color(0xFFF59E0B)

private val VOICE_LANG_OPTIONS = listOf(
    "en-US" to "English (US)",
    "en-GB" to "English (UK)",
    "es-ES" to "Spanish (ES)",
    "fr-FR" to "French (FR)",
    "de-DE" to "German (DE)",
    "hi-IN" to "Hindi (IN)",
    "ja-JP" to "Japanese (JP)",
    "pt-BR" to "Portuguese (BR)",
    "zh-CN" to "Chinese (CN)",
    "it-IT" to "Italian (IT)",
)

private fun fmtBytesMb(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorVoiceOverlayPanel(
    viewModel: EditorViewModel,
    onPickAudioMedia: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val project by viewModel.currentProject.collectAsStateWithLifecycle()

    val engine = remember { VoiceAndSpeechEngine(context) }
    val ttsOptions = remember { engine.ttsModelOptions() }
    val sttOptions = remember { engine.sttModelOptions() }

    var selectedTtsModelId by remember { mutableStateOf(engine.getSelectedTtsModelId()) }
    var selectedSttModelId by remember { mutableStateOf(engine.getSelectedSttModelId()) }
    var offlineVoiceCount by remember { mutableIntStateOf(0) }
    val modelStatuses = remember { mutableStateMapOf<String, OfflineModelStatus>() }
    val downloadProgress = remember { mutableStateMapOf<String, Int>() }
    val downloadJobs = remember { mutableStateMapOf<String, Job>() }

    fun refreshModelStatuses() {
        OFFLINE_MODEL_LIBRARY.forEach { spec ->
            modelStatuses[spec.id] = engine.modelStatus(spec)
        }
        offlineVoiceCount = engine.installedOfflineVoiceCount()
    }

    fun startDownload(spec: OfflineVoiceModelSpec) {
        if (downloadJobs[spec.id]?.isActive == true) return
        downloadProgress[spec.id] = 0
        downloadJobs[spec.id] = scope.launch {
            val res = engine.downloadOfflineModel(spec) { pct, _, _ ->
                downloadProgress[spec.id] = pct
            }
            downloadJobs.remove(spec.id)
            downloadProgress.remove(spec.id)
            res.onSuccess {
                refreshModelStatuses()
                viewModel.showToast("${spec.name} ready offline!")
            }.onFailure { err ->
                viewModel.showToast(err.message ?: "Download failed")
            }
        }
    }

    DisposableEffect(Unit) {
        engine.ensureTtsReady {
            offlineVoiceCount = engine.installedOfflineVoiceCount()
        }
        refreshModelStatuses()
        onDispose {
            downloadJobs.values.forEach { it.cancel() }
            engine.release()
        }
    }

    var tab by remember { mutableIntStateOf(0) } // 0 TTS & Dictate, 1 Voice Profiles, 2 Offline Models
    var scriptText by remember { mutableStateOf("") }
    var styleHint by remember { mutableStateOf("") }
    var profiles by remember { mutableStateOf(engine.loadProfiles()) }
    var activeProfileId by remember { mutableStateOf(profiles.firstOrNull()?.id ?: "kore") }

    val activeProfile = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.first()
    var editPitch by remember(activeProfile.id) { mutableFloatStateOf(activeProfile.pitch) }
    var editRate by remember(activeProfile.id) { mutableFloatStateOf(activeProfile.rate) }
    var editLang by remember(activeProfile.id) { mutableStateOf(activeProfile.languageTag) }
    var newProfileName by remember { mutableStateOf("") }

    var showTtsDropdown by remember { mutableStateOf(false) }
    var showSttDropdown by remember { mutableStateOf(false) }
    var showVoiceDropdown by remember { mutableStateOf(false) }
    var showLangDropdown by remember { mutableStateOf(false) }

    val avMedia = remember(project.mediaLibrary, project.clips) {
        val fromLib = project.mediaLibrary.filter { it.kind == "audio" || it.kind == "video" }
            .map { it.id to it.name.ifBlank { it.kind } }
        if (fromLib.isNotEmpty()) {
            fromLib
        } else {
            project.clips
                .filter { it.trackType == TrackType.VIDEO || it.trackType == TrackType.AUDIO }
                .map { it.id to it.name }
        }
    }
    var cloneSourceId by remember(avMedia) { mutableStateOf(avMedia.firstOrNull()?.first.orEmpty()) }
    var showCloneDropdown by remember { mutableStateOf(false) }
    var cloneName by remember { mutableStateOf("") }

    var isBusy by remember { mutableStateOf(false) }
    var isDictating by remember { mutableStateOf(false) }
    var showMicRationale by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("") }

    val selectedTtsOpt = ttsOptions.firstOrNull { it.id == selectedTtsModelId } ?: ttsOptions.first()
    val selectedSttOpt = sttOptions.firstOrNull { it.id == selectedSttModelId } ?: sttOptions.first()
    val selectedTtsStatus = selectedTtsOpt.modelSpec?.let { modelStatuses[it.id] }
    val selectedSttStatus = selectedSttOpt.modelSpec?.let { modelStatuses[it.id] }

    val beginListening: () -> Unit = {
        isDictating = true
        val sttNote = when {
            selectedSttOpt.isBuiltIn -> "Listening offline ($editLang · Android Speech)..."
            selectedSttStatus?.installed == true -> "Listening ($editLang · Android Speech; ${selectedSttOpt.name} weights saved)..."
            else -> "Listening ($editLang · Android Speech; ${selectedSttOpt.name} not downloaded)..."
        }
        statusMsg = sttNote
        engine.startDictation(
            languageTag = editLang,
            preferOffline = true,
            onPartial = { statusMsg = "Hearing: $it" },
            onFinal = { text ->
                isDictating = false
                scriptText = if (scriptText.isBlank()) text else "$scriptText\n$text"
                statusMsg = "Transcribed into script"
            },
            onError = { err ->
                isDictating = false
                statusMsg = err
            },
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            beginListening()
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
            beginListening()
        } else {
            showMicRationale = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 310.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Sub-tabs
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("TTS & Dictate", "Voice Profiles", "Offline Models").forEachIndexed { idx, label ->
                OverlayPillChip(label, tab == idx) {
                    tab = idx
                    if (idx == 2) refreshModelStatuses()
                }
            }
        }

        when (tab) {
            0 -> {
                // Inline Offline Model Selectors (TTS + STT) — front & center!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        ModelSelectorChip(
                            label = "TTS Model",
                            option = selectedTtsOpt,
                            status = selectedTtsStatus,
                            isDownloading = selectedTtsOpt.modelSpec?.let { downloadJobs[it.id]?.isActive == true } == true,
                            progressPct = selectedTtsOpt.modelSpec?.let { downloadProgress[it.id] },
                            modifier = Modifier.testTag("vo_tts_model_selector"),
                            onClick = { showTtsDropdown = true },
                            onDownload = selectedTtsOpt.modelSpec?.let { spec -> { startDownload(spec) } },
                        )
                        DropdownMenu(
                            expanded = showTtsDropdown,
                            onDismissRequest = { showTtsDropdown = false },
                        ) {
                            ttsOptions.forEach { opt ->
                                val st = opt.modelSpec?.let { modelStatuses[it.id] }
                                val statusTxt = when {
                                    opt.isBuiltIn -> "Built-in · $offlineVoiceCount offline voices"
                                    st?.installed == true -> "Downloaded · ${fmtBytesMb(st.bytesOnDisk)}"
                                    else -> "Not downloaded · ${opt.sizeLabel}"
                                }
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = opt.name,
                                                fontWeight = if (opt.id == selectedTtsModelId) FontWeight.Bold else FontWeight.Medium,
                                            )
                                            Text(
                                                text = statusTxt,
                                                fontSize = 11.sp,
                                                color = if (opt.isBuiltIn || st?.installed == true) VOICE_TEAL else VOICE_AMBER,
                                            )
                                        }
                                    },
                                    trailingIcon = if (opt.id == selectedTtsModelId) {
                                        { Icon(StudioIcons.Check, contentDescription = "Selected", tint = VOICE_TEAL, modifier = Modifier.size(16.dp)) }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        selectedTtsModelId = opt.id
                                        engine.setSelectedTtsModelId(opt.id)
                                        showTtsDropdown = false
                                        if (!opt.isBuiltIn && st?.installed != true && opt.modelSpec != null) {
                                            statusMsg = "${opt.name} selected — tap Download on the card to save weights offline."
                                        } else if (!opt.isBuiltIn) {
                                            statusMsg = "${opt.name} weights ready (audio renders via Android offline TTS until ONNX runtime is bundled)."
                                        } else {
                                            statusMsg = "Using Android Built-in Offline TTS."
                                        }
                                    },
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        ModelSelectorChip(
                            label = "STT Model",
                            option = selectedSttOpt,
                            status = selectedSttStatus,
                            isDownloading = selectedSttOpt.modelSpec?.let { downloadJobs[it.id]?.isActive == true } == true,
                            progressPct = selectedSttOpt.modelSpec?.let { downloadProgress[it.id] },
                            modifier = Modifier.testTag("vo_stt_model_selector"),
                            onClick = { showSttDropdown = true },
                            onDownload = selectedSttOpt.modelSpec?.let { spec -> { startDownload(spec) } },
                        )
                        DropdownMenu(
                            expanded = showSttDropdown,
                            onDismissRequest = { showSttDropdown = false },
                        ) {
                            sttOptions.forEach { opt ->
                                val st = opt.modelSpec?.let { modelStatuses[it.id] }
                                val statusTxt = when {
                                    opt.isBuiltIn -> "Built-in · on-device mic"
                                    st?.installed == true -> "Downloaded · ${fmtBytesMb(st.bytesOnDisk)}"
                                    else -> "Not downloaded · ${opt.sizeLabel}"
                                }
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = opt.name,
                                                fontWeight = if (opt.id == selectedSttModelId) FontWeight.Bold else FontWeight.Medium,
                                            )
                                            Text(
                                                text = statusTxt,
                                                fontSize = 11.sp,
                                                color = if (opt.isBuiltIn || st?.installed == true) VOICE_TEAL else VOICE_AMBER,
                                            )
                                        }
                                    },
                                    trailingIcon = if (opt.id == selectedSttModelId) {
                                        { Icon(StudioIcons.Check, contentDescription = "Selected", tint = VOICE_TEAL, modifier = Modifier.size(16.dp)) }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        selectedSttModelId = opt.id
                                        engine.setSelectedSttModelId(opt.id)
                                        showSttDropdown = false
                                        statusMsg = when {
                                            opt.isBuiltIn -> "Using Android Offline Speech Recognition."
                                            st?.installed == true -> "${opt.name} weights ready (dictation runs via Android offline speech until ONNX runtime is bundled)."
                                            else -> "${opt.name} selected — tap Download on the card to save weights offline."
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                // Script textarea (supports multi-line sequential WAV clips, matching index.html:8419)
                StudioInputField(
                    value = scriptText,
                    onValueChange = { scriptText = it },
                    placeholder = "Type script — one line per clip on A1, or tap Dictate...",
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.testTag("vo_script_input"),
                )

                // Voice + Language pickers (matching index.html:8422-8423)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            onClick = { showVoiceDropdown = true },
                            shape = RoundedCornerShape(9.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, palette.line),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("vo_voice_picker"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Voice", fontSize = 9.5.sp, color = palette.mut, fontWeight = FontWeight.SemiBold)
                                    Text(activeProfile.name, fontSize = 11.5.sp, color = palette.txt, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(StudioIcons.ChevDown, contentDescription = "Choose voice", tint = palette.mut, modifier = Modifier.size(16.dp))
                            }
                        }
                        DropdownMenu(expanded = showVoiceDropdown, onDismissRequest = { showVoiceDropdown = false }) {
                            profiles.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${p.name} (${p.languageTag})") },
                                    trailingIcon = if (p.id == activeProfile.id) {
                                        { Icon(StudioIcons.Check, contentDescription = null, tint = VOICE_TEAL, modifier = Modifier.size(16.dp)) }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        activeProfileId = p.id
                                        editLang = p.languageTag
                                        editPitch = p.pitch
                                        editRate = p.rate
                                        showVoiceDropdown = false
                                    },
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(0.85f)) {
                        val langLabel = VOICE_LANG_OPTIONS.firstOrNull { it.first == editLang }?.second ?: editLang
                        Surface(
                            onClick = { showLangDropdown = true },
                            shape = RoundedCornerShape(9.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, palette.line),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("vo_lang_picker"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Language", fontSize = 9.5.sp, color = palette.mut, fontWeight = FontWeight.SemiBold)
                                    Text(langLabel, fontSize = 11.5.sp, color = palette.txt, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(StudioIcons.ChevDown, contentDescription = "Choose language", tint = palette.mut, modifier = Modifier.size(16.dp))
                            }
                        }
                        DropdownMenu(expanded = showLangDropdown, onDismissRequest = { showLangDropdown = false }) {
                            VOICE_LANG_OPTIONS.forEach { (tag, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    trailingIcon = if (editLang == tag) {
                                        { Icon(StudioIcons.Check, contentDescription = null, tint = VOICE_TEAL, modifier = Modifier.size(16.dp)) }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        editLang = tag
                                        showLangDropdown = false
                                    },
                                )
                            }
                        }
                    }
                }

                // Style / emotion hint (matching index.html:8424)
                StudioInputField(
                    value = styleHint,
                    onValueChange = { styleHint = it },
                    placeholder = "Optional tone/style (e.g. warm documentary, excited)...",
                )

                // Primary synthesis / dictation actions
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StudioPrimaryButton(
                        label = if (isBusy) "Synthesizing..." else "Generate Voice → A1",
                        icon = StudioIcons.Mic,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("vo_generate_btn"),
                        onClick = {
                            val lines = scriptText.split(Regex("\\r?\\n+"))
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                            if (lines.isEmpty()) {
                                viewModel.showToast("Enter voiceover script text first")
                                return@StudioPrimaryButton
                            }
                            isBusy = true
                            val pitchAdj = when {
                                styleHint.contains("deep", ignoreCase = true) || styleHint.contains("calm", ignoreCase = true) -> (editPitch - 0.12f).coerceIn(0.6f, 1.6f)
                                styleHint.contains("excited", ignoreCase = true) || styleHint.contains("bright", ignoreCase = true) -> (editPitch + 0.12f).coerceIn(0.6f, 1.6f)
                                else -> editPitch
                            }
                            val rateAdj = when {
                                styleHint.contains("slow", ignoreCase = true) || styleHint.contains("documentary", ignoreCase = true) -> (editRate - 0.1f).coerceIn(0.6f, 1.8f)
                                styleHint.contains("fast", ignoreCase = true) || styleHint.contains("excited", ignoreCase = true) -> (editRate + 0.14f).coerceIn(0.6f, 1.8f)
                                else -> editRate
                            }
                            val chosen = activeProfile.copy(
                                pitch = pitchAdj,
                                rate = rateAdj,
                                languageTag = editLang,
                                styleHint = styleHint.trim().ifEmpty { activeProfile.styleHint },
                            )
                            statusMsg = if (lines.size > 1) "Synthesizing ${lines.size} lines..." else "Synthesizing offline audio..."
                            scope.launch {
                                var created = 0
                                var lastEngine = ""
                                var firstErr = ""
                                lines.forEachIndexed { idx, line ->
                                    statusMsg = "Synthesizing line ${idx + 1}/${lines.size}..."
                                    val res = engine.synthesizeToTimelineWav(line, chosen, selectedTtsModelId)
                                    if (res.ok) {
                                        created++
                                        lastEngine = res.engineUsed
                                        val label = if (lines.size > 1) {
                                            "${chosen.name.substringBefore(" ·")} ${idx + 1}/${lines.size}: ${line.take(18)}"
                                        } else {
                                            "VO: ${line.take(18)}"
                                        }
                                        viewModel.addClipToCurrentProject(
                                            trackType = TrackType.AUDIO,
                                            name = label,
                                            durationMs = res.estimatedDurationMs,
                                            colorHex = "#0e7490",
                                            mediaUri = res.localUri,
                                            mediaKind = "audio",
                                            textContent = line,
                                            targetTrackId = "A1",
                                        )
                                    } else if (firstErr.isEmpty()) {
                                        firstErr = res.error
                                    }
                                }
                                isBusy = false
                                if (created > 0) {
                                    statusMsg = "Added $created clip${if (created == 1) "" else "s"} via $lastEngine"
                                    viewModel.showToast("Voiced $created line${if (created == 1) "" else "s"} onto A1")
                                } else {
                                    statusMsg = firstErr.ifBlank { "Offline voiceover failed." }
                                    viewModel.showToast(statusMsg.take(64))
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
                        Text(statusMsg, fontSize = 11.sp, color = palette.mut, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }

                // Voice Cloning quick row from project video/audio (matching index.html:8451-8473)
                HorizontalDivider(thickness = 1.dp, color = palette.line.copy(alpha = 0.6f))
                Text(
                    "Clone Voice Profile from Project Media",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.txt,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        val pickedLabel = avMedia.firstOrNull { it.first == cloneSourceId }?.second
                            ?: "Add audio/video first"
                        Surface(
                            onClick = { if (avMedia.isNotEmpty()) showCloneDropdown = true },
                            shape = RoundedCornerShape(9.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, palette.line),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(pickedLabel, fontSize = 11.sp, color = if (avMedia.isNotEmpty()) palette.txt else palette.mut, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Icon(StudioIcons.ChevDown, contentDescription = null, tint = palette.mut, modifier = Modifier.size(14.dp))
                            }
                        }
                        DropdownMenu(expanded = showCloneDropdown, onDismissRequest = { showCloneDropdown = false }) {
                            avMedia.forEach { (id, name) ->
                                DropdownMenuItem(
                                    text = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    onClick = {
                                        cloneSourceId = id
                                        showCloneDropdown = false
                                    },
                                )
                            }
                        }
                    }
                    StudioInputField(
                        value = cloneName,
                        onValueChange = { cloneName = it },
                        placeholder = "Profile name",
                        modifier = Modifier.weight(0.85f),
                    )
                    StudioGhostButton(
                        label = "Clone",
                        icon = StudioIcons.Spark,
                        compact = true,
                        onClick = {
                            val src = avMedia.firstOrNull { it.first == cloneSourceId }
                            if (src == null) {
                                viewModel.showToast("Add a video or audio clip first")
                                return@StudioGhostButton
                            }
                            val nm = cloneName.trim().ifEmpty {
                                src.second.substringBeforeLast(".").take(18).ifBlank { "Speaker" } + " Voice"
                            }
                            val created = VoiceCloneProfile(
                                id = "vc_${UUID.randomUUID().toString().take(6)}",
                                name = nm,
                                languageTag = editLang,
                                pitch = editPitch,
                                rate = editRate,
                                styleHint = "From ${src.second.take(20)}",
                                engineId = selectedTtsModelId,
                            )
                            val updated = listOf(created) + profiles
                            profiles = updated
                            activeProfileId = created.id
                            engine.saveProfiles(updated)
                            cloneName = ""
                            statusMsg = "Saved profile \"$nm\" ($editLang) — adjust pitch/pace in Voice Profiles."
                            viewModel.showToast("Saved speaker profile \"$nm\"")
                        },
                    )
                }
            }

            1 -> {
                Text(
                    "Customize speaker pitch, pace, and language tag, then save as a reusable offline voice profile.",
                    fontSize = 11.sp,
                    color = palette.mut,
                    lineHeight = 15.sp,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    VOICE_LANG_OPTIONS.forEach { (tag, _) ->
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
                        placeholder = "Voice profile name (e.g. Studio Host)",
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
                                engineId = selectedTtsModelId,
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
                                modifier = Modifier.heightIn(min = 48.dp).clickable {
                                    activeProfileId = p.id
                                    editLang = p.languageTag
                                    editPitch = p.pitch
                                    editRate = p.rate
                                },
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                    Text(
                                        "${p.name} (${p.languageTag})",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.txt,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Built-in Android offline engine card
                val usingBuiltInTts = selectedTtsModelId == ENGINE_ANDROID_TTS
                val usingBuiltInStt = selectedSttModelId == ENGINE_ANDROID_STT
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = VOICE_TEAL.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, VOICE_TEAL.copy(alpha = 0.4f)),
                ) {
                    Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(VOICE_TEAL))
                            Text(
                                "Built-in Offline Voice & Speech",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.txt,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "$offlineVoiceCount offline voices",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = VOICE_TEAL,
                            )
                        }
                        Text(
                            "No URL or API key needed. System voice & speech packs synthesize real WAV voiceovers and dictate captions 100% offline.",
                            fontSize = 10.sp,
                            color = palette.mut,
                            lineHeight = 14.sp,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioPrimaryButton(
                                label = "Download Voice Packs",
                                icon = StudioIcons.Download,
                                onClick = {
                                    runCatching { context.startActivity(engine.buildInstallTtsVoicesIntent()) }
                                        .onFailure {
                                            runCatching { context.startActivity(engine.buildSpeechSettingsIntent()) }
                                                .onFailure { viewModel.showToast("Open Android Settings → Text-to-speech") }
                                        }
                                },
                            )
                            StudioGhostButton(
                                label = if (usingBuiltInTts) "TTS Active" else "Use Built-in TTS",
                                compact = true,
                                onClick = {
                                    selectedTtsModelId = ENGINE_ANDROID_TTS
                                    engine.setSelectedTtsModelId(ENGINE_ANDROID_TTS)
                                    viewModel.showToast("Active TTS: Android Built-in")
                                },
                            )
                            StudioGhostButton(
                                label = if (usingBuiltInStt) "STT Active" else "Use Built-in STT",
                                compact = true,
                                onClick = {
                                    selectedSttModelId = ENGINE_ANDROID_STT
                                    engine.setSelectedSttModelId(ENGINE_ANDROID_STT)
                                    viewModel.showToast("Active STT: Android Offline Speech")
                                },
                            )
                        }
                    }
                }

                Text(
                    "Open-Weight Models (stored privately on device — Android offline engine executes synthesis until ONNX runtime is bundled)",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.txt,
                    lineHeight = 14.sp,
                )

                OFFLINE_MODEL_LIBRARY.forEach { spec ->
                    val status = modelStatuses[spec.id] ?: OfflineModelStatus(false)
                    val prog = downloadProgress[spec.id]
                    val isDownloading = downloadJobs[spec.id]?.isActive == true
                    val isSelected = (spec.task == "TTS" && selectedTtsModelId == spec.id) ||
                        (spec.task == "STT" && selectedSttModelId == spec.id)

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(9.dp),
                        color = palette.card,
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            when {
                                isSelected -> VOICE_TEAL
                                status.installed -> VOICE_TEAL.copy(alpha = 0.5f)
                                else -> palette.line
                            },
                        ),
                    ) {
                        Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (status.installed) VOICE_TEAL else palette.acc),
                                )
                                Text(
                                    spec.name,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.txt,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    if (status.installed) "Ready · ${fmtBytesMb(status.bytesOnDisk)}" else "${spec.task} · ${spec.sizeLabel}",
                                    fontSize = 9.5.sp,
                                    fontWeight = if (status.installed) FontWeight.Bold else FontWeight.Normal,
                                    color = if (status.installed) VOICE_TEAL else palette.mut,
                                )
                            }
                            Text(spec.languages, fontSize = 10.sp, color = palette.acc, fontWeight = FontWeight.SemiBold)
                            Text(spec.notes, fontSize = 10.sp, color = palette.mut, lineHeight = 14.sp)

                            if (isDownloading) {
                                if (prog != null && prog >= 0) {
                                    LinearProgressIndicator(
                                        progress = { prog / 100f },
                                        color = VOICE_TEAL,
                                        trackColor = palette.line,
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp)),
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        color = VOICE_TEAL,
                                        trackColor = palette.line,
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp)),
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (isDownloading) {
                                    Text(
                                        if (prog != null && prog >= 0) "Downloading $prog%..." else "Downloading...",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = VOICE_TEAL,
                                        modifier = Modifier.weight(1f),
                                    )
                                    StudioGhostButton(
                                        label = "Cancel",
                                        compact = true,
                                        onClick = {
                                            downloadJobs[spec.id]?.cancel()
                                            downloadJobs.remove(spec.id)
                                            downloadProgress.remove(spec.id)
                                            viewModel.showToast("Download cancelled")
                                        },
                                    )
                                } else if (status.installed) {
                                    StudioPrimaryButton(
                                        label = if (isSelected) "Selected" else "Use ${spec.task}",
                                        icon = if (isSelected) StudioIcons.Check else null,
                                        onClick = {
                                            if (spec.task == "TTS") {
                                                selectedTtsModelId = spec.id
                                                engine.setSelectedTtsModelId(spec.id)
                                            } else {
                                                selectedSttModelId = spec.id
                                                engine.setSelectedSttModelId(spec.id)
                                            }
                                            viewModel.showToast("Selected ${spec.name}")
                                        },
                                    )
                                    Text(
                                        "Saved offline",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = VOICE_TEAL,
                                        modifier = Modifier.weight(1f),
                                    )
                                    StudioGhostButton(
                                        label = "Delete",
                                        icon = StudioIcons.Trash,
                                        compact = true,
                                        onClick = {
                                            engine.deleteOfflineModel(spec)
                                            if (selectedTtsModelId == spec.id) {
                                                selectedTtsModelId = ENGINE_ANDROID_TTS
                                                engine.setSelectedTtsModelId(ENGINE_ANDROID_TTS)
                                            }
                                            if (selectedSttModelId == spec.id) {
                                                selectedSttModelId = ENGINE_ANDROID_STT
                                                engine.setSelectedSttModelId(ENGINE_ANDROID_STT)
                                            }
                                            refreshModelStatuses()
                                            viewModel.showToast("Removed ${spec.name}")
                                        },
                                    )
                                } else {
                                    StudioPrimaryButton(
                                        label = "Download",
                                        icon = StudioIcons.Download,
                                        onClick = { startDownload(spec) },
                                    )
                                    StudioGhostButton(
                                        label = if (isSelected) "Selected" else "Select",
                                        compact = true,
                                        onClick = {
                                            if (spec.task == "TTS") {
                                                selectedTtsModelId = spec.id
                                                engine.setSelectedTtsModelId(spec.id)
                                            } else {
                                                selectedSttModelId = spec.id
                                                engine.setSelectedSttModelId(spec.id)
                                            }
                                            viewModel.showToast("Selected ${spec.name} (download to store weights offline)")
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMicRationale) {
        MicrophoneRationaleDialog(
            featureName = "Voiceover Dictation",
            onAllow = {
                showMicRationale = false
                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onOpenSettings = {
                showMicRationale = false
                AppPermissionsHelper.openAppSettings(context)
            },
            onDismiss = { showMicRationale = false },
        )
    }
}

@Composable
private fun ModelSelectorChip(
    label: String,
    option: VoiceEngineOption,
    status: OfflineModelStatus?,
    isDownloading: Boolean,
    progressPct: Int?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDownload: (() -> Unit)?,
) {
    val palette = LocalStudioPalette.current
    val installed = option.isBuiltIn || status?.installed == true
    val badgeColor = if (installed) VOICE_TEAL else VOICE_AMBER
    val statusText = when {
        isDownloading -> if (progressPct != null && progressPct >= 0) "DL $progressPct%" else "DL..."
        option.isBuiltIn -> "Built-in"
        status?.installed == true -> "Ready"
        else -> option.sizeLabel
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = palette.card,
        border = BorderStroke(1.dp, if (installed) VOICE_TEAL.copy(alpha = 0.55f) else VOICE_AMBER.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = palette.mut)
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(badgeColor))
                Text(statusText, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = badgeColor, maxLines = 1)
                Box(modifier = Modifier.weight(1f))
                Icon(StudioIcons.ChevDown, contentDescription = "Select $label", tint = palette.mut, modifier = Modifier.size(14.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = option.name,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.txt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!installed && !isDownloading && onDownload != null) {
                    Surface(
                        onClick = onDownload,
                        shape = RoundedCornerShape(6.dp),
                        color = VOICE_TEAL.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, VOICE_TEAL.copy(alpha = 0.55f)),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(StudioIcons.Download, contentDescription = "Download ${option.name}", tint = VOICE_TEAL, modifier = Modifier.size(11.dp))
                            Text("Get", fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = VOICE_TEAL)
                        }
                    }
                }
            }
            if (isDownloading) {
                LinearProgressIndicator(
                    progress = { if (progressPct != null && progressPct >= 0) progressPct / 100f else 0.5f },
                    color = VOICE_TEAL,
                    trackColor = palette.line,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp)),
                )
            }
        }
    }
}
