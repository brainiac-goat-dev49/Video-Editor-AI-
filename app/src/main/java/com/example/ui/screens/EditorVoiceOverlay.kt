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
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.CatalogVoice
import com.example.data.ENGINE_ANDROID_STT
import com.example.data.ENGINE_ANDROID_TTS
import com.example.data.OFFLINE_MODEL_LIBRARY
import com.example.data.OfflineModelStatus
import com.example.data.OfflineVoiceModelSpec
import com.example.data.SampleAnalysisResult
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

private val VOICE_TEAL = Color(0xFF14B8A6)
private val VOICE_AMBER = Color(0xFFF59E0B)
private val VOICE_RED = Color(0xFFEF4444)

private fun fmtBytesMb(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}

private fun fmtSec(ms: Long): String =
    String.format(Locale.US, "%.1fs", (ms.coerceAtLeast(0L)) / 1000f)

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
    var ttsEngineLabel by remember { mutableStateOf(engine.installedEngineName) }
    var offlineVoiceCount by remember { mutableIntStateOf(0) }
    var totalVoiceCount by remember { mutableIntStateOf(0) }
    var voiceRefreshTick by remember { mutableIntStateOf(0) }

    val modelStatuses = remember { mutableStateMapOf<String, OfflineModelStatus>() }
    val downloadProgress = remember { mutableStateMapOf<String, Int>() }
    val downloadStages = remember { mutableStateMapOf<String, String>() }
    val downloadJobs = remember { mutableStateMapOf<String, Job>() }

    var bookmarkedIds by remember { mutableStateOf(engine.loadBookmarkedVoiceIds()) }
    var profiles by remember { mutableStateOf(engine.loadProfiles()) }

    fun refreshVoicesAndModels(forceRebind: Boolean = false) {
        OFFLINE_MODEL_LIBRARY.forEach { spec ->
            modelStatuses[spec.id] = engine.modelStatus(spec)
        }
        engine.ensureTtsReady(forceRebind = forceRebind) {
            ttsEngineLabel = engine.installedEngineName
            offlineVoiceCount = engine.installedOfflineVoiceCount()
            totalVoiceCount = engine.totalDeviceVoiceCount()
            voiceRefreshTick++
        }
    }

    fun startDownload(spec: OfflineVoiceModelSpec) {
        if (downloadJobs[spec.id]?.isActive == true) return
        downloadProgress[spec.id] = 0
        downloadStages[spec.id] = "Starting…"
        downloadJobs[spec.id] = scope.launch {
            val res = engine.downloadOfflineModel(
                spec = spec,
                onStage = { stage -> downloadStages[spec.id] = stage },
                onProgress = { pct, _, _ -> downloadProgress[spec.id] = pct },
            )
            downloadJobs.remove(spec.id)
            downloadProgress.remove(spec.id)
            downloadStages.remove(spec.id)
            res.onSuccess {
                refreshVoicesAndModels()
                viewModel.showToast("${spec.name} ready offline!")
            }.onFailure { err ->
                viewModel.showToast(err.message ?: "Download failed")
            }
        }
    }

    DisposableEffect(Unit) {
        refreshVoicesAndModels()
        onDispose {
            downloadJobs.values.forEach { it.cancel() }
            engine.release()
        }
    }

    // Dynamic voice catalog based strictly on the selected TTS model
    val modelVoices = remember(selectedTtsModelId, voiceRefreshTick) {
        engine.voicesForModel(selectedTtsModelId)
    }

    // Saved custom profiles also selectable
    val allLanguageTags = remember(modelVoices) {
        modelVoices.map { it.languageTag }.distinct().sorted()
    }

    var tab by remember { mutableIntStateOf(0) } // 0 TTS & Dictate, 1 Voices & Clone, 2 Offline Models
    var scriptText by remember { mutableStateOf("") }
    var styleHint by remember { mutableStateOf("") }

    var selectedCatalogVoiceId by remember(selectedTtsModelId, modelVoices) {
        mutableStateOf(
            modelVoices.firstOrNull { it.id in bookmarkedIds }?.id
                ?: modelVoices.firstOrNull { it.isOffline && it.languageTag.startsWith("en", ignoreCase = true) }?.id
                ?: modelVoices.firstOrNull()?.id.orEmpty(),
        )
    }
    var selectedProfileId by remember { mutableStateOf<String?>(null) }

    val activeCatalogVoice: CatalogVoice? = modelVoices.firstOrNull { it.id == selectedCatalogVoiceId }
    val activeSavedProfile: VoiceCloneProfile? = selectedProfileId?.let { id -> profiles.firstOrNull { it.id == id } }

    var editPitch by remember(selectedCatalogVoiceId, selectedProfileId) {
        mutableFloatStateOf(activeSavedProfile?.pitch ?: activeCatalogVoice?.pitch ?: 1.0f)
    }
    var editRate by remember(selectedCatalogVoiceId, selectedProfileId) {
        mutableFloatStateOf(activeSavedProfile?.rate ?: activeCatalogVoice?.rate ?: 1.0f)
    }
    var editLang by remember(selectedCatalogVoiceId, selectedProfileId) {
        mutableStateOf(activeSavedProfile?.languageTag ?: activeCatalogVoice?.languageTag ?: "en-US")
    }

    var voiceSearch by remember { mutableStateOf("") }
    var langFilter by remember { mutableStateOf("ALL") }
    var onlyBookmarked by remember { mutableStateOf(false) }
    var onlyOffline by remember { mutableStateOf(false) }

    var showTtsDropdown by remember { mutableStateOf(false) }
    var showSttDropdown by remember { mutableStateOf(false) }
    var showVoiceDropdown by remember { mutableStateOf(false) }

    // Voice Cloning state: 0 = Record, 1 = Library, 2 = Upload
    var cloneSourceMode by remember { mutableIntStateOf(0) }
    var isRecordingSample by remember { mutableStateOf(false) }
    var recordingElapsedMs by remember { mutableIntStateOf(0) }
    var pendingSampleUri by remember { mutableStateOf("") }
    var pendingRawSourceUri by remember { mutableStateOf("") }
    var pendingSourceTotalSec by remember { mutableFloatStateOf(0f) }
    var pendingWindowOffsetSec by remember { mutableFloatStateOf(0f) }
    var pendingSampleLabel by remember { mutableStateOf("") }
    var pendingSampleKind by remember { mutableStateOf("") }
    var sampleAnalysis by remember { mutableStateOf<SampleAnalysisResult?>(null) }
    var playingSampleUri by remember { mutableStateOf<String?>(null) }
    var cloneName by remember { mutableStateOf("") }
    var cloneDesc by remember { mutableStateOf("") }
    var showCloneDropdown by remember { mutableStateOf(false) }

    val avMedia = remember(project.mediaLibrary, project.clips) {
        val fromLib = project.mediaLibrary
            .filter { (it.kind == "audio" || it.kind == "video") && !it.uri.isNullOrBlank() }
            .map { Triple(it.id, it.name.ifBlank { it.kind }, it.uri.orEmpty()) }
        if (fromLib.isNotEmpty()) {
            fromLib
        } else {
            project.clips
                .filter { (it.trackType == TrackType.VIDEO || it.trackType == TrackType.AUDIO) && !it.mediaUri.isNullOrBlank() }
                .map { Triple(it.id, it.name, it.mediaUri.orEmpty()) }
        }
    }
    var cloneLibraryId by remember(avMedia) { mutableStateOf(avMedia.firstOrNull()?.first.orEmpty()) }

    LaunchedEffect(isRecordingSample) {
        if (isRecordingSample) {
            recordingElapsedMs = 0
            while (isRecordingSample) {
                delay(150L)
                recordingElapsedMs += 150
            }
        }
    }

    var isBusy by remember { mutableStateOf(false) }
    var isPreviewBusy by remember { mutableStateOf(false) }
    var isDictating by remember { mutableStateOf(false) }
    var showMicRationale by remember { mutableStateOf(false) }
    var micPurposeIsClone by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("") }

    fun attachSampleUri(uriStr: String, label: String, kind: String) {
        pendingRawSourceUri = uriStr
        pendingSampleUri = uriStr
        pendingSampleLabel = label
        pendingSampleKind = kind
        statusMsg = "Finding cleanest 12s speech window & converting to 24 kHz WAV…"
        scope.launch {
            val analysis = engine.analyzeSampleForClone(uriStr)
            sampleAnalysis = analysis
            if (analysis.trimmedWavUri.isNotBlank()) {
                pendingSampleUri = analysis.trimmedWavUri
            }
            pendingWindowOffsetSec = analysis.trimmedOffsetSec
            pendingSourceTotalSec = maxOf(
                analysis.trimmedDurationSec + analysis.trimmedOffsetSec,
                analysis.durationMs / 1000f,
            )
            editRate = analysis.suggestedRate
            editPitch = analysis.suggestedPitch
            statusMsg = "Clean sample ready: ${analysis.summary}"
        }
    }

    val cloneUploadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            attachSampleUri(uri.toString(), uri.lastPathSegment?.substringAfterLast("/") ?: "Uploaded audio", "uploaded")
        }
    }

    val beginSampleRecord: () -> Unit = {
        val res = engine.startRecordingSample()
        res.onSuccess {
            isRecordingSample = true
            statusMsg = "Recording voice sample… speak naturally for 5–15 seconds."
        }.onFailure {
            statusMsg = "Could not start recorder: ${it.message}"
        }
    }

    val beginListening: () -> Unit = {
        isDictating = true
        val selectedSttOpt = sttOptions.firstOrNull { it.id == selectedSttModelId } ?: sttOptions.first()
        val sttNote = when {
            selectedSttOpt.isBuiltIn -> "Listening offline ($editLang · Android Speech)..."
            modelStatuses[selectedSttOpt.id]?.installed == true -> "Live mic uses Android Speech; open Auto Captions → Transcribe for offline ${selectedSttOpt.name}."
            else -> "Live mic uses Android Speech — download ${selectedSttOpt.name} for offline file transcription."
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
            if (micPurposeIsClone) beginSampleRecord() else beginListening()
        } else {
            statusMsg = "Microphone permission denied."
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
            micPurposeIsClone = false
            showMicRationale = true
        }
    }

    fun startOrStopCloneRecord() {
        if (isRecordingSample) {
            isRecordingSample = false
            val file = engine.stopRecordingSample()
            if (file != null) {
                attachSampleUri(file.toURI().toString(), file.name, "recorded")
            } else {
                statusMsg = "Recording was too short — try again."
            }
            return
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            beginSampleRecord()
        } else {
            micPurposeIsClone = true
            showMicRationale = true
        }
    }

    fun toggleSamplePlay(uri: String) {
        if (playingSampleUri == uri) {
            engine.stopSamplePlayback()
            playingSampleUri = null
        } else {
            playingSampleUri = uri
            engine.playSampleUri(uri) { _, msg ->
                playingSampleUri = null
                if (msg.isNotBlank()) statusMsg = msg
            }
        }
    }

    fun runRealPreview(text: String, profile: VoiceCloneProfile, modelId: String = selectedTtsModelId) {
        if (playingSampleUri != null && playingSampleUri?.contains("voice_previews") == true) {
            engine.stopSamplePlayback()
            playingSampleUri = null
            statusMsg = "Preview stopped"
            return
        }
        if (isPreviewBusy) return
        val cleanText = text.trim().ifBlank { "Hello, this is a real generated preview of ${profile.name}." }
        isPreviewBusy = true
        statusMsg = "Generating real preview WAV (${profile.name})…"
        scope.launch {
            val res = engine.generatePreviewWav(
                text = cleanText,
                profile = profile,
                selectedTtsModelId = modelId,
                onChunkProgress = { done, total ->
                    if (total > 1) statusMsg = "Generating preview ($done/$total)…"
                },
            )
            isPreviewBusy = false
            if (res.ok && res.localUri.isNotBlank()) {
                playingSampleUri = res.localUri
                statusMsg = "Playing preview · ${res.engineUsed} (${fmtSec(res.estimatedDurationMs)})"
                engine.playSampleUri(res.localUri) { ok, msg ->
                    playingSampleUri = null
                    statusMsg = if (ok) "Preview ready · ${res.engineUsed}" else msg
                }
            } else {
                statusMsg = res.error.ifBlank { "Could not generate preview." }
                viewModel.showToast(statusMsg.take(64))
            }
        }
    }

    fun buildActiveVoiceProfile(): VoiceCloneProfile {
        return activeSavedProfile?.copy(
            pitch = editPitch,
            rate = editRate,
            languageTag = editLang,
            styleHint = styleHint.trim().ifEmpty { activeSavedProfile.styleHint },
        ) ?: VoiceCloneProfile(
            id = activeCatalogVoice?.id ?: "sys_default",
            name = activeCatalogVoice?.name ?: "System Voice",
            languageTag = editLang,
            pitch = editPitch,
            rate = editRate,
            styleHint = styleHint.trim().ifEmpty { activeCatalogVoice?.genderOrStyle ?: "Default" },
            deviceVoiceName = activeCatalogVoice?.deviceVoiceName,
            engineId = selectedTtsModelId,
            sampleUri = if (selectedTtsModelId == "pocket-tts-clone") pendingSampleUri else "",
        )
    }

    val selectedTtsOpt = ttsOptions.firstOrNull { it.id == selectedTtsModelId } ?: ttsOptions.first()
    val selectedSttOpt = sttOptions.firstOrNull { it.id == selectedSttModelId } ?: sttOptions.first()
    val selectedTtsStatus = selectedTtsOpt.modelSpec?.let { modelStatuses[it.id] }
    val selectedSttStatus = selectedSttOpt.modelSpec?.let { modelStatuses[it.id] }
    val activeVoiceDisplayName = activeSavedProfile?.let { "★ ${it.name}" }
        ?: activeCatalogVoice?.name
        ?: if (totalVoiceCount == 0 && selectedTtsModelId == ENGINE_ANDROID_TTS) "Loading voices…" else "Select a voice"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Sub-tabs
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                "TTS & Dictate",
                "Voices & Clone (${modelVoices.size})",
                "Models",
            ).forEachIndexed { idx, label ->
                OverlayPillChip(label, tab == idx) {
                    tab = idx
                    if (idx == 2) refreshVoicesAndModels()
                }
            }
            Surface(
                onClick = {
                    refreshVoicesAndModels(forceRebind = true)
                    viewModel.showToast("Refreshed $ttsEngineLabel voices")
                },
                shape = RoundedCornerShape(999.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(StudioIcons.Regen, contentDescription = "Refresh voices", tint = VOICE_TEAL, modifier = Modifier.size(12.dp))
                    Text("Refresh", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = VOICE_TEAL)
                }
            }
        }

        when (tab) {
            0 -> {
                // Model Selectors (TTS + STT)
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
                                val countForOpt = engine.voicesForModel(opt.id).size
                                val statusTxt = when {
                                    opt.isBuiltIn -> "$ttsEngineLabel · $offlineVoiceCount offline ($totalVoiceCount total)"
                                    st?.installed == true -> "$countForOpt voices · Downloaded ${fmtBytesMb(st.bytesOnDisk)}"
                                    else -> "$countForOpt voices · ${opt.sizeLabel}"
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
                                        selectedProfileId = null
                                        langFilter = "ALL"
                                        engine.setSelectedTtsModelId(opt.id)
                                        showTtsDropdown = false
                                        val nextVoices = engine.voicesForModel(opt.id)
                                        selectedCatalogVoiceId = nextVoices.firstOrNull()?.id.orEmpty()
                                        statusMsg = when {
                                            opt.isBuiltIn -> "Switched to $ttsEngineLabel ($offlineVoiceCount offline voices loaded)."
                                            st?.installed == true -> "${opt.name}: ready offline (${nextVoices.size} voices). Previews & clips use real sherpa-onnx synthesis."
                                            else -> "${opt.name}: tap Get to download free offline weights (never silently swaps to Android TTS)."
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
                                            opt.isBuiltIn -> "Using Android Offline Speech Recognition for live mic."
                                            st?.installed == true -> "${opt.name} ready — use Auto Captions → Transcribe (Whisper) for real offline video/audio captions."
                                            else -> "${opt.name} selected — tap Get to download free offline Whisper weights."
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                // Script input
                StudioInputField(
                    value = scriptText,
                    onValueChange = { scriptText = it },
                    placeholder = "Type narration (one line per clip on A1), or tap Dictate...",
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.testTag("vo_script_input"),
                )

                // Voice Picker (reflects selected model voices + bookmarked + saved clone profiles)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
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
                                    Text(
                                        text = "${selectedTtsOpt.name} · $editLang",
                                        fontSize = 9.5.sp,
                                        color = VOICE_TEAL,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = activeVoiceDisplayName,
                                        fontSize = 11.5.sp,
                                        color = palette.txt,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(StudioIcons.ChevDown, contentDescription = "Choose voice", tint = palette.mut, modifier = Modifier.size(16.dp))
                            }
                        }
                        DropdownMenu(
                            expanded = showVoiceDropdown,
                            onDismissRequest = { showVoiceDropdown = false },
                            modifier = Modifier.heightIn(max = 320.dp),
                        ) {
                            if (profiles.isNotEmpty()) {
                                profiles.forEach { p ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text("★ ${p.name}", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("Cloned/Custom · ${p.languageTag} ${if (p.sampleSourceKind.isNotBlank()) "· ${p.sampleSourceKind}" else ""}", fontSize = 10.sp, color = VOICE_TEAL)
                                            }
                                        },
                                        onClick = {
                                            selectedProfileId = p.id
                                            editLang = p.languageTag
                                            editPitch = p.pitch
                                            editRate = p.rate
                                            showVoiceDropdown = false
                                        },
                                    )
                                }
                                HorizontalDivider()
                            }
                            val previewList = modelVoices.sortedByDescending { it.id in bookmarkedIds }.take(60)
                            previewList.forEach { v ->
                                val isBm = v.id in bookmarkedIds
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = (if (isBm) "★ " else "") + v.name,
                                                fontWeight = if (v.id == selectedCatalogVoiceId && selectedProfileId == null) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text("${v.localeLabel} · ${v.genderOrStyle}", fontSize = 10.sp, color = if (v.isOffline) VOICE_TEAL else palette.mut)
                                        }
                                    },
                                    onClick = {
                                        selectedProfileId = null
                                        selectedCatalogVoiceId = v.id
                                        editLang = v.languageTag
                                        editPitch = v.pitch
                                        editRate = v.rate
                                        showVoiceDropdown = false
                                    },
                                )
                            }
                            if (modelVoices.size > 60) {
                                DropdownMenuItem(
                                    text = { Text("Browse all ${modelVoices.size} voices in \"Voices & Clone\" tab →", color = palette.acc, fontWeight = FontWeight.Bold) },
                                    onClick = {
                                        showVoiceDropdown = false
                                        tab = 1
                                    },
                                )
                            }
                        }
                    }

                    // Bookmark button for currently active voice
                    val activeBmId = activeSavedProfile?.id ?: activeCatalogVoice?.id
                    val activeIsBm = activeBmId != null && (activeSavedProfile?.isBookmarked == true || activeBmId in bookmarkedIds)
                    Surface(
                        onClick = {
                            if (activeSavedProfile != null) {
                                val updated = profiles.map {
                                    if (it.id == activeSavedProfile.id) it.copy(isBookmarked = !it.isBookmarked) else it
                                }
                                profiles = updated
                                engine.saveProfiles(updated)
                                viewModel.showToast(if (!activeSavedProfile.isBookmarked) "Bookmarked ${activeSavedProfile.name}" else "Removed bookmark")
                            } else if (activeCatalogVoice != null) {
                                bookmarkedIds = engine.toggleBookmarkVoice(activeCatalogVoice.id)
                                viewModel.showToast(if (activeCatalogVoice.id in bookmarkedIds) "Bookmarked ${activeCatalogVoice.name}" else "Removed bookmark")
                            }
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = if (activeIsBm) VOICE_AMBER.copy(alpha = 0.18f) else palette.card,
                        border = BorderStroke(1.dp, if (activeIsBm) VOICE_AMBER else palette.line),
                        modifier = Modifier.size(48.dp).testTag("vo_bookmark_active_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (activeIsBm) StudioIcons.BookmarkFill else StudioIcons.Bookmark,
                                contentDescription = if (activeIsBm) "Remove voice bookmark" else "Bookmark voice",
                                tint = if (activeIsBm) VOICE_AMBER else palette.mut,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Style hint
                StudioInputField(
                    value = styleHint,
                    onValueChange = { styleHint = it },
                    placeholder = "Optional tone/style (e.g. warm documentary, excited, calm)...",
                )

                // Pitch / Pace quick tune
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pitch ${String.format(Locale.US, "%.2fx", editPitch)}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.mut, modifier = Modifier.width(64.dp))
                    Slider(
                        value = editPitch,
                        onValueChange = { editPitch = it },
                        valueRange = 0.6f..1.6f,
                        colors = SliderDefaults.colors(thumbColor = VOICE_TEAL, activeTrackColor = VOICE_TEAL),
                        modifier = Modifier.weight(1f),
                    )
                    Text("Pace ${String.format(Locale.US, "%.2fx", editRate)}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.mut, modifier = Modifier.width(60.dp))
                    Slider(
                        value = editRate,
                        onValueChange = { editRate = it },
                        valueRange = 0.6f..1.8f,
                        colors = SliderDefaults.colors(thumbColor = VOICE_TEAL, activeTrackColor = VOICE_TEAL),
                        modifier = Modifier.weight(1f),
                    )
                }

                // Actions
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
                                styleHint.contains("deep", true) || styleHint.contains("calm", true) -> (editPitch - 0.10f).coerceIn(0.6f, 1.6f)
                                styleHint.contains("excited", true) || styleHint.contains("bright", true) -> (editPitch + 0.10f).coerceIn(0.6f, 1.6f)
                                else -> editPitch
                            }
                            val rateAdj = when {
                                styleHint.contains("slow", true) || styleHint.contains("documentary", true) -> (editRate - 0.10f).coerceIn(0.6f, 1.8f)
                                styleHint.contains("fast", true) || styleHint.contains("excited", true) -> (editRate + 0.12f).coerceIn(0.6f, 1.8f)
                                else -> editRate
                            }
                            val chosen = buildActiveVoiceProfile().copy(pitch = pitchAdj, rate = rateAdj)
                            statusMsg = if (lines.size > 1) "Synthesizing ${lines.size} lines..." else "Synthesizing offline audio..."
                            scope.launch {
                                var created = 0
                                var lastEngine = ""
                                var firstErr = ""
                                lines.forEachIndexed { idx, line ->
                                    val res = engine.synthesizeToTimelineWav(
                                        text = line,
                                        profile = chosen,
                                        selectedTtsModelId = selectedTtsModelId,
                                        onChunkProgress = { done, total ->
                                            if (total > 1) {
                                                statusMsg = "Synthesizing line ${idx + 1}/${lines.size} · chunk $done/$total…"
                                            }
                                        },
                                    )
                                    if (res.ok) {
                                        created++
                                        lastEngine = res.engineUsed
                                        val label = if (lines.size > 1) {
                                            "${chosen.name.substringBefore(" ·").take(12)} ${idx + 1}/${lines.size}"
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
                    val isPreviewPlaying = playingSampleUri?.contains("voice_previews") == true
                    StudioGhostButton(
                        label = when {
                            isPreviewBusy -> "Generating…"
                            isPreviewPlaying -> "Stop Preview"
                            else -> "Preview"
                        },
                        icon = if (isPreviewPlaying) StudioIcons.Pause else StudioIcons.Play,
                        compact = true,
                        modifier = Modifier.testTag("vo_preview_btn"),
                        onClick = {
                            val chosen = buildActiveVoiceProfile()
                            runRealPreview(scriptText, chosen, selectedTtsModelId)
                        },
                    )
                    StudioGhostButton(
                        label = if (isDictating) "Stop Mic" else "Dictate",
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
                        if (isBusy || isPreviewBusy || isDictating) {
                            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = VOICE_TEAL)
                        }
                        Text(statusMsg, fontSize = 11.sp, color = palette.mut, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            1 -> {
                // ==================== VOICES CATALOG + REAL VOICE CLONING LAB ====================
                Text(
                    "Voice Cloning Studio (listens to Recorded, Library, or Uploaded audio)",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.txt,
                )

                // Source Mode Toggle: Record / Library / Upload
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Record", "Library", "Upload").forEachIndexed { idx, label ->
                        OverlayPillChip(label, cloneSourceMode == idx) { cloneSourceMode = idx }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, if (pendingSampleUri.isNotBlank()) VOICE_TEAL.copy(alpha = 0.6f) else palette.line),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (cloneSourceMode) {
                            0 -> {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StudioPrimaryButton(
                                        label = if (isRecordingSample) "Stop (${fmtSec(recordingElapsedMs.toLong())})" else "Record Sample",
                                        icon = if (isRecordingSample) StudioIcons.Pause else StudioIcons.Mic,
                                        onClick = ::startOrStopCloneRecord,
                                        modifier = Modifier.testTag("vo_clone_record_btn"),
                                    )
                                    if (isRecordingSample) {
                                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(VOICE_RED))
                                        Text("Listening…", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = VOICE_RED)
                                    }
                                }
                            }
                            1 -> {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    val pickedLabel = avMedia.firstOrNull { it.first == cloneLibraryId }?.second
                                        ?: "No project audio/video with file URI"
                                    Surface(
                                        onClick = { if (avMedia.isNotEmpty()) showCloneDropdown = true },
                                        shape = RoundedCornerShape(9.dp),
                                        color = palette.optionBg,
                                        border = BorderStroke(1.dp, palette.line),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(pickedLabel, fontSize = 11.sp, color = palette.txt, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Icon(StudioIcons.ChevDown, contentDescription = "Pick media", tint = palette.mut, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                    DropdownMenu(expanded = showCloneDropdown, onDismissRequest = { showCloneDropdown = false }) {
                                        avMedia.forEach { (id, name, uri) ->
                                            DropdownMenuItem(
                                                text = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                onClick = {
                                                    cloneLibraryId = id
                                                    showCloneDropdown = false
                                                    attachSampleUri(uri, name, "library")
                                                },
                                            )
                                        }
                                    }
                                }
                                if (avMedia.isNotEmpty() && pendingSampleUri.isBlank()) {
                                    StudioGhostButton(
                                        label = "Use Selected Media",
                                        icon = StudioIcons.Check,
                                        compact = true,
                                        onClick = {
                                            avMedia.firstOrNull { it.first == cloneLibraryId }?.let {
                                                attachSampleUri(it.third, it.second, "library")
                                            }
                                        },
                                    )
                                }
                            }
                            2 -> {
                                StudioPrimaryButton(
                                    label = "Upload Audio File",
                                    icon = StudioIcons.Upload,
                                    onClick = { cloneUploadLauncher.launch("audio/*") },
                                    modifier = Modifier.testTag("vo_clone_upload_btn"),
                                )
                            }
                        }

                        if (pendingSampleUri.isNotBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    StudioGhostButton(
                                        label = if (playingSampleUri == pendingSampleUri) "Stop" else "Play Sample",
                                        icon = if (playingSampleUri == pendingSampleUri) StudioIcons.Pause else StudioIcons.Play,
                                        compact = true,
                                        onClick = { toggleSamplePlay(pendingSampleUri) },
                                    )
                                    StudioGhostButton(
                                        label = if (isPreviewBusy) "Generating…" else "Test Clone Voice",
                                        icon = StudioIcons.Mic,
                                        compact = true,
                                        modifier = Modifier.testTag("vo_test_clone_btn"),
                                        onClick = {
                                            val testProf = buildActiveVoiceProfile().copy(
                                                name = cloneName.trim().ifBlank { pendingSampleLabel.substringBeforeLast(".").ifBlank { "Clone Preview" } },
                                                sampleUri = pendingSampleUri,
                                            )
                                            runRealPreview(
                                                text = scriptText.ifBlank { "This is a real generated preview of my cloned voice." },
                                                profile = testProf,
                                                modelId = "pocket-tts-clone",
                                            )
                                        },
                                    )
                                }
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(pendingSampleLabel.ifBlank { "Sample" }, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val isShort = (sampleAnalysis?.trimmedDurationSec ?: 0f) in 0.1f..4.99f
                                    Text(
                                        sampleAnalysis?.summary ?: "Ready ($pendingSampleKind)",
                                        fontSize = 10.sp,
                                        color = if (isShort) VOICE_AMBER else VOICE_TEAL,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (pendingSourceTotalSec > 13f && pendingRawSourceUri.isNotBlank()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        val maxStart = (pendingSourceTotalSec - 12f).coerceAtLeast(1f)
                                        Text(
                                            "Auto-picked cleanest 12s window · Start at ${String.format(Locale.US, "%.1fs", pendingWindowOffsetSec)}",
                                            fontSize = 9.5.sp,
                                            color = palette.mut,
                                        )
                                        Slider(
                                            value = pendingWindowOffsetSec.coerceIn(0f, maxStart),
                                            onValueChange = { pendingWindowOffsetSec = it },
                                            onValueChangeFinished = {
                                                scope.launch {
                                                    statusMsg = "Re-trimming 12s WAV window…"
                                                    val updated = engine.retrimSampleAtOffset(pendingRawSourceUri, pendingWindowOffsetSec)
                                                    if (updated != null) {
                                                        sampleAnalysis = sampleAnalysis?.copy(
                                                            durationMs = updated.durationMs,
                                                            summary = updated.summary,
                                                            trimmedWavUri = updated.trimmedWavUri,
                                                            trimmedOffsetSec = updated.trimmedOffsetSec,
                                                            trimmedDurationSec = updated.trimmedDurationSec,
                                                            speechCoveragePct = updated.speechCoveragePct,
                                                        ) ?: updated
                                                        pendingSampleUri = updated.trimmedWavUri
                                                        statusMsg = "Updated sample: ${updated.summary}"
                                                    }
                                                }
                                            },
                                            valueRange = 0f..maxStart,
                                            colors = SliderDefaults.colors(thumbColor = VOICE_TEAL, activeTrackColor = VOICE_TEAL),
                                        )
                                    }
                                }
                            }
                        }

                        StudioInputField(
                            value = cloneDesc,
                            onValueChange = { cloneDesc = it },
                            placeholder = "Optional notes (e.g. calm documentary narrator)",
                            singleLine = true,
                        )

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioInputField(
                                value = cloneName,
                                onValueChange = { cloneName = it },
                                placeholder = "Profile name (e.g. My Narrator)",
                                modifier = Modifier.weight(1f),
                            )
                            StudioPrimaryButton(
                                label = "Save Clone",
                                icon = StudioIcons.Check,
                                enabled = pendingSampleUri.isNotBlank() || cloneName.isNotBlank(),
                                onClick = {
                                    val nm = cloneName.trim().ifEmpty {
                                        pendingSampleLabel.substringBeforeLast(".").take(18).ifBlank { "Speaker ${profiles.size + 1}" }
                                    }
                                    val created = VoiceCloneProfile(
                                        id = "vc_${UUID.randomUUID().toString().take(8)}",
                                        name = nm,
                                        languageTag = editLang,
                                        pitch = editPitch,
                                        rate = editRate,
                                        styleHint = cloneDesc.trim().ifBlank { sampleAnalysis?.summary ?: "Custom voice profile" },
                                        deviceVoiceName = activeCatalogVoice?.deviceVoiceName,
                                        engineId = selectedTtsModelId,
                                        sampleUri = pendingSampleUri,
                                        sampleDurationMs = sampleAnalysis?.durationMs ?: 0L,
                                        sampleSourceKind = pendingSampleKind,
                                        isBookmarked = true,
                                    )
                                    val updated = listOf(created) + profiles
                                    profiles = updated
                                    selectedProfileId = created.id
                                    engine.saveProfiles(updated)
                                    cloneName = ""
                                    cloneDesc = ""
                                    viewModel.showToast("Saved cloned profile \"$nm\"")
                                },
                            )
                        }
                    }
                }

                // Saved Cloned Profiles
                if (profiles.isNotEmpty()) {
                    Text("Saved Voice Profiles (${profiles.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                    profiles.forEach { p ->
                        val isSel = selectedProfileId == p.id
                        Surface(
                            onClick = {
                                selectedProfileId = p.id
                                editLang = p.languageTag
                                editPitch = p.pitch
                                editRate = p.rate
                                viewModel.showToast("Active profile: ${p.name}")
                            },
                            shape = RoundedCornerShape(9.dp),
                            color = if (isSel) VOICE_TEAL.copy(alpha = 0.14f) else palette.card,
                            border = BorderStroke(1.dp, if (isSel) VOICE_TEAL else palette.line),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${p.languageTag} · ${if (p.sampleSourceKind.isNotBlank()) p.sampleSourceKind else "custom"}${if (p.sampleDurationMs > 0) " · ${fmtSec(p.sampleDurationMs)}" else ""}",
                                        fontSize = 10.sp,
                                        color = palette.mut,
                                    )
                                }
                                if (p.sampleUri.isNotBlank()) {
                                    IconButton(onClick = { toggleSamplePlay(p.sampleUri) }) {
                                        Icon(
                                            if (playingSampleUri == p.sampleUri) StudioIcons.Pause else StudioIcons.Play,
                                            contentDescription = "Play voice sample",
                                            tint = VOICE_TEAL,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val updated = profiles.map { if (it.id == p.id) it.copy(isBookmarked = !it.isBookmarked) else it }
                                        profiles = updated
                                        engine.saveProfiles(updated)
                                    },
                                ) {
                                    Icon(
                                        if (p.isBookmarked) StudioIcons.BookmarkFill else StudioIcons.Bookmark,
                                        contentDescription = "Bookmark profile",
                                        tint = if (p.isBookmarked) VOICE_AMBER else palette.mut,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val updated = profiles.filterNot { it.id == p.id }
                                        profiles = updated
                                        if (selectedProfileId == p.id) selectedProfileId = null
                                        engine.saveProfiles(updated)
                                    },
                                ) {
                                    Icon(StudioIcons.Trash, contentDescription = "Delete profile", tint = palette.mut, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = palette.line.copy(alpha = 0.6f))

                // Model Voice Browser with Search, Bookmarked filter, Offline filter, Language/Accent filter
                Text(
                    "${selectedTtsOpt.name} Voices (${modelVoices.size}${if (selectedTtsModelId == ENGINE_ANDROID_TTS) " · $offlineVoiceCount offline" else ""})",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.txt,
                )
                StudioInputField(
                    value = voiceSearch,
                    onValueChange = { voiceSearch = it },
                    placeholder = "Search voice, language, or accent (e.g. en-GB, hindi, adam)...",
                    singleLine = true,
                    modifier = Modifier.testTag("vo_voice_search_input"),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OverlayPillChip("★ Saved (${bookmarkedIds.size})", onlyBookmarked) { onlyBookmarked = !onlyBookmarked }
                    if (selectedTtsModelId == ENGINE_ANDROID_TTS) {
                        OverlayPillChip("Offline only", onlyOffline) { onlyOffline = !onlyOffline }
                    }
                    OverlayPillChip("All (${allLanguageTags.size})", langFilter == "ALL") { langFilter = "ALL" }
                    allLanguageTags.take(24).forEach { tag ->
                        OverlayPillChip(tag, langFilter == tag) { langFilter = tag }
                    }
                }

                val filteredVoices = remember(modelVoices, voiceSearch, langFilter, onlyBookmarked, onlyOffline, bookmarkedIds) {
                    val q = voiceSearch.trim().lowercase(Locale.US)
                    modelVoices.filter { v ->
                        (!onlyBookmarked || v.id in bookmarkedIds) &&
                            (!onlyOffline || v.isOffline) &&
                            (langFilter == "ALL" || v.languageTag == langFilter) &&
                            (q.isEmpty() || v.name.lowercase(Locale.US).contains(q) || v.localeLabel.lowercase(Locale.US).contains(q) || v.languageTag.lowercase(Locale.US).contains(q))
                    }.sortedByDescending { it.id in bookmarkedIds }
                }

                if (filteredVoices.isEmpty()) {
                    Text(
                        text = if (modelVoices.isEmpty()) {
                            "No device voices returned yet. Tap Refresh above or open Models → Download Voice Packs (Speech Recognition & Synthesis from Google)."
                        } else {
                            "No voices match your filters."
                        },
                        fontSize = 11.sp,
                        color = palette.mut,
                    )
                } else {
                    Text(
                        text = "Showing ${filteredVoices.size.coerceAtMost(80)} of ${filteredVoices.size} matching voices",
                        fontSize = 10.sp,
                        color = palette.mut,
                    )
                    filteredVoices.take(80).forEach { v ->
                        val isBm = v.id in bookmarkedIds
                        val isSelected = selectedProfileId == null && selectedCatalogVoiceId == v.id
                        Surface(
                            onClick = {
                                selectedProfileId = null
                                selectedCatalogVoiceId = v.id
                                editLang = v.languageTag
                                editPitch = v.pitch
                                editRate = v.rate
                                viewModel.showToast("Selected ${v.name}")
                            },
                            shape = RoundedCornerShape(9.dp),
                            color = if (isSelected) VOICE_TEAL.copy(alpha = 0.14f) else palette.card,
                            border = BorderStroke(1.dp, if (isSelected) VOICE_TEAL else palette.line),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(v.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${v.localeLabel} · ${v.genderOrStyle}", fontSize = 9.5.sp, color = if (v.isOffline) VOICE_TEAL else palette.mut, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    onClick = {
                                        val testProfile = VoiceCloneProfile(
                                            id = v.id,
                                            name = v.name,
                                            languageTag = v.languageTag,
                                            pitch = v.pitch,
                                            rate = v.rate,
                                            deviceVoiceName = v.deviceVoiceName,
                                            engineId = v.engineModelId,
                                            sampleUri = if (v.engineModelId == "pocket-tts-clone") pendingSampleUri else "",
                                        )
                                        runRealPreview(
                                            text = scriptText.ifBlank { "Hello, this is a preview of ${v.name}." },
                                            profile = testProfile,
                                            modelId = v.engineModelId,
                                        )
                                    },
                                ) {
                                    Icon(StudioIcons.Play, contentDescription = "Preview ${v.name}", tint = VOICE_TEAL, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        bookmarkedIds = engine.toggleBookmarkVoice(v.id)
                                    },
                                ) {
                                    Icon(
                                        if (isBm) StudioIcons.BookmarkFill else StudioIcons.Bookmark,
                                        contentDescription = if (isBm) "Remove bookmark" else "Bookmark ${v.name}",
                                        tint = if (isBm) VOICE_AMBER else palette.mut,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Built-in Google / Android offline engine card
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
                                "Bound Engine: $ttsEngineLabel",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.txt,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "$offlineVoiceCount offline / $totalVoiceCount total",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = VOICE_TEAL,
                            )
                        }
                        Text(
                            "Directly bound to Speech Recognition & Synthesis from Google when installed so all your downloaded offline voice packs appear here.",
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
                                label = if (usingBuiltInTts) "TTS Active" else "Use Google/Android TTS",
                                compact = true,
                                onClick = {
                                    selectedTtsModelId = ENGINE_ANDROID_TTS
                                    engine.setSelectedTtsModelId(ENGINE_ANDROID_TTS)
                                    refreshVoicesAndModels(forceRebind = true)
                                    viewModel.showToast("Active TTS: $ttsEngineLabel")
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

                // Free, open-source, zero-token offline sherpa-onnx runtime status card
                val runtimeBundled = remember { engine.isOfflineNeuralRuntimeBundled() }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, if (runtimeBundled) VOICE_TEAL.copy(alpha = 0.55f) else VOICE_AMBER.copy(alpha = 0.55f)),
                ) {
                    Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (runtimeBundled) VOICE_TEAL else VOICE_AMBER),
                            )
                            Text(
                                "Offline Neural Engine (sherpa-onnx)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.txt,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                if (runtimeBundled) "Ready · Free" else "GitHub APK",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (runtimeBundled) VOICE_TEAL else VOICE_AMBER,
                            )
                        }
                        Text(
                            if (runtimeBundled) {
                                "100% free, open-source, and offline — zero API keys or HuggingFace tokens. Download any model below once to generate neural speech or zero-shot cloned voices directly on your device."
                            } else {
                                "100% free & zero-token (no HuggingFace token needed). This preview build omits the native sherpa-onnx AAR to stay lightweight; GitHub Actions APKs automatically bundle it so downloaded models run offline on-device."
                            },
                            fontSize = 10.sp,
                            color = palette.mut,
                            lineHeight = 14.sp,
                        )
                    }
                }

                Text(
                    "Free Offline Open-Source Models (downloaded directly from sherpa-onnx GitHub Releases — zero tokens, never silently swapped with Android TTS)",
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
                                val stageLabel = downloadStages[spec.id].orEmpty()
                                if (isDownloading) {
                                    Text(
                                        when {
                                            stageLabel.startsWith("Extracting", ignoreCase = true) -> stageLabel
                                            prog != null && prog >= 0 -> "Downloading $prog%..."
                                            stageLabel.isNotBlank() -> stageLabel
                                            else -> "Downloading..."
                                        },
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
                                            downloadStages.remove(spec.id)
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
                                                selectedProfileId = null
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
                                            refreshVoicesAndModels()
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
                                                selectedProfileId = null
                                                engine.setSelectedTtsModelId(spec.id)
                                            } else {
                                                selectedSttModelId = spec.id
                                                engine.setSelectedSttModelId(spec.id)
                                            }
                                            viewModel.showToast("Selected ${spec.name}")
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
            featureName = if (micPurposeIsClone) "Voice Sample Recording" else "Voiceover Dictation",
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
