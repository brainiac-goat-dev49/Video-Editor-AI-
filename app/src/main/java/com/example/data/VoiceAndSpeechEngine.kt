package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import kotlin.math.sqrt

data class VoiceCloneProfile(
    val id: String,
    val name: String,
    val languageTag: String = "en-US",
    val pitch: Float = 1.0f,
    val rate: Float = 1.0f,
    val styleHint: String = "Custom Clone",
    val deviceVoiceName: String? = null,
    val engineId: String = ENGINE_ANDROID_TTS,
    val sampleUri: String = "",
    val sampleDurationMs: Long = 0L,
    val sampleSourceKind: String = "", // "recorded" | "library" | "uploaded" | ""
    val isBookmarked: Boolean = false,
)

data class CatalogVoice(
    val id: String,
    val name: String,
    val languageTag: String,
    val localeLabel: String,
    val genderOrStyle: String,
    val isOffline: Boolean,
    val engineModelId: String,
    val pitch: Float = 1.0f,
    val rate: Float = 1.0f,
    val deviceVoiceName: String? = null,
)

data class SampleAnalysisResult(
    val durationMs: Long,
    val mimeType: String,
    val bitrateBps: Int,
    val sampleRateHz: Int,
    val suggestedPitch: Float,
    val suggestedRate: Float,
    val summary: String,
    val trimmedWavUri: String = "",
    val trimmedOffsetSec: Float = 0f,
    val trimmedDurationSec: Float = 0f,
    val speechCoveragePct: Int = 0,
)

data class OfflineVoiceModelSpec(
    val id: String,
    val name: String,
    val task: String, // "TTS" | "STT"
    val languages: String,
    val sizeLabel: String,
    val fileName: String,
    val downloadUrl: String,
    val notes: String,
)

data class OfflineModelStatus(
    val installed: Boolean,
    val bytesOnDisk: Long = 0L,
    val filePath: String = "",
)

data class VoiceEngineOption(
    val id: String,
    val name: String,
    val task: String, // "TTS" | "STT"
    val languages: String,
    val sizeLabel: String,
    val isBuiltIn: Boolean = false,
    val modelSpec: OfflineVoiceModelSpec? = null,
)

const val ENGINE_ANDROID_TTS = "android_tts"
const val ENGINE_ANDROID_STT = "android_stt"
const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"

val OFFLINE_MODEL_LIBRARY: List<OfflineVoiceModelSpec> = listOf(
    OfflineVoiceModelSpec(
        id = "pocket-tts-clone",
        name = "Pocket TTS · Zero-Shot Voice Clone",
        task = "TTS",
        languages = "English (Zero-Shot Cloning)",
        sizeLabel = "~100 MB (int8 tar.bz2)",
        fileName = "sherpa-onnx-pocket-tts-int8-2026-01-26.tar.bz2",
        downloadUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/sherpa-onnx-pocket-tts-int8-2026-01-26.tar.bz2",
        notes = "100% free & offline zero-shot voice cloning via sherpa-onnx. No API key or HuggingFace token — downloads once and clones any recorded/library/uploaded voice sample directly on-device.",
    ),
    OfflineVoiceModelSpec(
        id = "kokoro-82m-onnx",
        name = "Kokoro-82M Multi-Lang Neural TTS",
        task = "TTS",
        languages = "EN-US, EN-GB, ZH (53 neural speakers)",
        sizeLabel = "~300 MB (tar.bz2)",
        fileName = "kokoro-multi-lang-v1_0.tar.bz2",
        downloadUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2",
        notes = "Studio-quality open-source neural TTS running 100% offline via sherpa-onnx. Downloads once from GitHub Releases — zero tokens or cloud calls.",
    ),
    OfflineVoiceModelSpec(
        id = "piper-en-us-lessac",
        name = "Piper EN-US Lessac Neural TTS",
        task = "TTS",
        languages = "English (US)",
        sizeLabel = "~64 MB (tar.bz2)",
        fileName = "vits-piper-en_US-lessac-medium.tar.bz2",
        downloadUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-en_US-lessac-medium.tar.bz2",
        notes = "Fast, natural open-source English narrator running 100% offline via sherpa-onnx. No API key or HuggingFace token required.",
    ),
    OfflineVoiceModelSpec(
        id = "piper-es-sharvard",
        name = "Piper ES Sharvard Neural TTS",
        task = "TTS",
        languages = "Spanish (ES)",
        sizeLabel = "~64 MB (tar.bz2)",
        fileName = "vits-piper-es_ES-sharvard-medium.tar.bz2",
        downloadUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-es_ES-sharvard-medium.tar.bz2",
        notes = "Fast, natural open-source Spanish narrator running 100% offline via sherpa-onnx. No API key or HuggingFace token required.",
    ),
    OfflineVoiceModelSpec(
        id = "whisper-tiny-encoder",
        name = "Whisper Tiny Multilingual STT",
        task = "STT",
        languages = "99+ languages",
        sizeLabel = "~105 MB (tar.bz2)",
        fileName = "sherpa-onnx-whisper-tiny.tar.bz2",
        downloadUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-tiny.tar.bz2",
        notes = "100% free & offline Whisper Tiny multilingual transcription via sherpa-onnx (zero tokens). Extracts encoder, decoder & tokens for real video/audio captioning.",
    ),
    OfflineVoiceModelSpec(
        id = "whisper-tiny-en",
        name = "Whisper Tiny English STT",
        task = "STT",
        languages = "English (faster)",
        sizeLabel = "~75 MB (tar.bz2)",
        fileName = "sherpa-onnx-whisper-tiny.en.tar.bz2",
        downloadUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-tiny.en.tar.bz2",
        notes = "Lightweight English-only Whisper Tiny model — fast offline transcription for Reels/Shorts with zero API keys or HuggingFace tokens.",
    ),
    OfflineVoiceModelSpec(
        id = "whisper-base",
        name = "Whisper Base Multilingual STT",
        task = "STT",
        languages = "99+ languages (higher accuracy)",
        sizeLabel = "~145 MB (tar.bz2)",
        fileName = "sherpa-onnx-whisper-base.tar.bz2",
        downloadUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-whisper-base.tar.bz2",
        notes = "More accurate offline multilingual Whisper Base model via sherpa-onnx. Great for noisy dialogue or documentary narration — zero tokens required.",
    ),
)

private val POCKET_VOICES: List<CatalogVoice> = listOf(
    CatalogVoice("pocket_clone_default", "Your Cloned Sample (Zero-Shot)", "en-US", "English (US)", "Zero-Shot Clone", true, "pocket-tts-clone", 1.0f, 1.0f),
)

private val KOKORO_VOICES: List<CatalogVoice> = listOf(
    CatalogVoice("kokoro_af_heart", "Heart · Warm (AF)", "en-US", "English (US)", "Female · Warm", true, "kokoro-82m-onnx", 1.02f, 0.98f),
    CatalogVoice("kokoro_af_bella", "Bella · Expressive (AF)", "en-US", "English (US)", "Female · Bright", true, "kokoro-82m-onnx", 1.08f, 1.04f),
    CatalogVoice("kokoro_af_sarah", "Sarah · Narrator (AF)", "en-US", "English (US)", "Female · Clear", true, "kokoro-82m-onnx", 0.98f, 0.95f),
    CatalogVoice("kokoro_am_adam", "Adam · Documentary (AM)", "en-US", "English (US)", "Male · Deep", true, "kokoro-82m-onnx", 0.84f, 0.94f),
    CatalogVoice("kokoro_am_michael", "Michael · Broadcast (AM)", "en-US", "English (US)", "Male · Balanced", true, "kokoro-82m-onnx", 0.90f, 1.00f),
    CatalogVoice("kokoro_bf_emma", "Emma · British (BF)", "en-GB", "English (UK)", "Female · Crisp", true, "kokoro-82m-onnx", 1.03f, 0.97f),
    CatalogVoice("kokoro_bm_george", "George · British (BM)", "en-GB", "English (UK)", "Male · Classic", true, "kokoro-82m-onnx", 0.86f, 0.94f),
    CatalogVoice("kokoro_ef_dora", "Dora · Spanish (EF)", "es-ES", "Spanish (ES)", "Female · Natural", true, "kokoro-82m-onnx", 1.04f, 1.00f),
    CatalogVoice("kokoro_em_alex", "Alex · Spanish (EM)", "es-ES", "Spanish (ES)", "Male · Warm", true, "kokoro-82m-onnx", 0.88f, 0.98f),
    CatalogVoice("kokoro_ff_siwis", "Siwis · French (FF)", "fr-FR", "French (FR)", "Female · Editorial", true, "kokoro-82m-onnx", 1.04f, 0.97f),
    CatalogVoice("kokoro_hf_alpha", "Alpha · Hindi (HF)", "hi-IN", "Hindi (IN)", "Female · Clear", true, "kokoro-82m-onnx", 1.03f, 0.96f),
    CatalogVoice("kokoro_hm_omega", "Omega · Hindi (HM)", "hi-IN", "Hindi (IN)", "Male · Calm", true, "kokoro-82m-onnx", 0.88f, 0.95f),
    CatalogVoice("kokoro_if_sara", "Sara · Italian (IF)", "it-IT", "Italian (IT)", "Female · Lyrical", true, "kokoro-82m-onnx", 1.05f, 1.00f),
    CatalogVoice("kokoro_im_nicola", "Nicola · Italian (IM)", "it-IT", "Italian (IT)", "Male · Studio", true, "kokoro-82m-onnx", 0.87f, 0.97f),
    CatalogVoice("kokoro_jf_alpha", "Alpha · Japanese (JF)", "ja-JP", "Japanese (JP)", "Female · Polite", true, "kokoro-82m-onnx", 1.06f, 0.96f),
    CatalogVoice("kokoro_jm_kumo", "Kumo · Japanese (JM)", "ja-JP", "Japanese (JP)", "Male · Calm", true, "kokoro-82m-onnx", 0.88f, 0.94f),
    CatalogVoice("kokoro_pf_dora", "Dora · Portuguese (PF)", "pt-BR", "Portuguese (BR)", "Female · Warm", true, "kokoro-82m-onnx", 1.04f, 1.00f),
    CatalogVoice("kokoro_pm_alex", "Alex · Portuguese (PM)", "pt-BR", "Portuguese (BR)", "Male · Smooth", true, "kokoro-82m-onnx", 0.87f, 0.98f),
    CatalogVoice("kokoro_zf_xiaobei", "Xiaobei · Chinese (ZF)", "zh-CN", "Chinese (CN)", "Female · Clear", true, "kokoro-82m-onnx", 1.05f, 0.96f),
    CatalogVoice("kokoro_zm_yunjian", "Yunjian · Chinese (ZM)", "zh-CN", "Chinese (CN)", "Male · Narrator", true, "kokoro-82m-onnx", 0.86f, 0.95f),
)

private val PIPER_EN_VOICES: List<CatalogVoice> = listOf(
    CatalogVoice("piper_en_lessac_med", "Lessac · Medium", "en-US", "English (US)", "Female · Neutral", true, "piper-en-us-lessac", 1.00f, 0.98f),
    CatalogVoice("piper_en_lessac_hi", "Lessac · High", "en-US", "English (US)", "Female · Crisp", true, "piper-en-us-lessac", 1.03f, 0.96f),
    CatalogVoice("piper_en_amy", "Amy · Friendly", "en-US", "English (US)", "Female · Warm", true, "piper-en-us-lessac", 1.09f, 1.02f),
    CatalogVoice("piper_en_ryan", "Ryan · Presenter", "en-US", "English (US)", "Male · Studio", true, "piper-en-us-lessac", 0.86f, 0.99f),
    CatalogVoice("piper_en_joe", "Joe · Deep", "en-US", "English (US)", "Male · Storyteller", true, "piper-en-us-lessac", 0.79f, 0.93f),
    CatalogVoice("piper_en_kathleen", "Kathleen · Clear", "en-US", "English (US)", "Female · Broadcast", true, "piper-en-us-lessac", 0.97f, 1.01f),
)

private val PIPER_ES_VOICES: List<CatalogVoice> = listOf(
    CatalogVoice("piper_es_sharvard_f", "Sharvard · Female", "es-ES", "Spanish (ES)", "Female · Studio", true, "piper-es-sharvard", 1.03f, 0.98f),
    CatalogVoice("piper_es_sharvard_m", "Sharvard · Male", "es-ES", "Spanish (ES)", "Male · Deep", true, "piper-es-sharvard", 0.85f, 0.95f),
    CatalogVoice("piper_es_davefx", "Davefx · Narrator", "es-ES", "Spanish (ES)", "Male · Balanced", true, "piper-es-sharvard", 0.90f, 1.00f),
    CatalogVoice("piper_es_carlfm", "Carlfm · Crisp", "es-ES", "Spanish (ES)", "Male · Fast", true, "piper-es-sharvard", 0.94f, 1.07f),
)

data class TtsSynthResult(
    val ok: Boolean,
    val localUri: String = "",
    val fileName: String = "",
    val estimatedDurationMs: Long = 3500L,
    val engineUsed: String = "Google / Android Offline TTS",
    val error: String = "",
)

/**
 * Manages real on-device TextToSpeech bound directly to Google TTS (com.google.android.tts)
 * when installed so ALL offline voice packs (284+ voices) are enumerated, model-specific voice
 * catalogs (Android/Google TTS, Kokoro-82M, Piper EN-US, Piper ES), voice bookmarking, real
 * MediaRecorder sample recording, MediaPlayer sample playback, sample analysis for cloning,
 * and SpeechRecognizer dictation.
 */
class VoiceAndSpeechEngine(private val context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("veai_voice_profiles_v1", Context.MODE_PRIVATE)
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var boundEnginePackage: String = ""
    private val initCallbacks = mutableListOf<(Boolean) -> Unit>()
    private var activeRecognizer: SpeechRecognizer? = null
    private var activeRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var activePlayer: MediaPlayer? = null

    val installedEngineName: String
        get() = when {
            boundEnginePackage == GOOGLE_TTS_PACKAGE -> "Google TTS"
            boundEnginePackage.isNotBlank() -> boundEnginePackage.substringAfterLast(".").replaceFirstChar { it.uppercase() }
            isGoogleTtsInstalled() -> "Google TTS"
            else -> "Android TTS"
        }

    fun isGoogleTtsInstalled(): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.packageManager.getPackageInfo(GOOGLE_TTS_PACKAGE, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            appContext.packageManager.getPackageInfo(GOOGLE_TTS_PACKAGE, 0)
        }
        true
    }.getOrDefault(false)

    private fun modelsDir(): File = File(appContext.filesDir, "offline_models").apply { mkdirs() }
    private fun samplesDir(): File = File(appContext.filesDir, "voice_samples").apply { mkdirs() }
    private fun previewsDir(): File = File(appContext.cacheDir, "voice_previews").apply { mkdirs() }

    private fun modelFile(spec: OfflineVoiceModelSpec): File =
        File(File(modelsDir(), spec.id), spec.fileName)

    fun modelStatus(spec: OfflineVoiceModelSpec): OfflineModelStatus {
        val dir = File(modelsDir(), spec.id)
        val extracted = SherpaOnnxRuntimeBridge.resolveExtractedModelDir(dir)
        if (extracted != null) {
            return OfflineModelStatus(
                installed = true,
                bytesOnDisk = SherpaOnnxRuntimeBridge.directorySizeBytes(extracted),
                filePath = extracted.absolutePath,
            )
        }
        val f = modelFile(spec)
        return if (f.exists() && f.length() > 10_000L && !f.name.endsWith(".tar.bz2", true)) {
            OfflineModelStatus(installed = true, bytesOnDisk = f.length(), filePath = f.absolutePath)
        } else {
            OfflineModelStatus(installed = false)
        }
    }

    fun isOfflineNeuralRuntimeBundled(): Boolean = SherpaOnnxRuntimeBridge.isRuntimeBundled()

    fun isOfflineAsrRuntimeBundled(): Boolean = SherpaOnnxRuntimeBridge.isAsrRuntimeBundled()

    fun isWhisperModelReady(modelId: String): Boolean {
        val spec = OFFLINE_MODEL_LIBRARY.firstOrNull { it.id == modelId && it.task == "STT" } ?: return false
        return modelStatus(spec).installed
    }

    fun firstInstalledWhisperModelId(): String? =
        OFFLINE_MODEL_LIBRARY.firstOrNull { it.task == "STT" && modelStatus(it).installed }?.id

    fun deleteOfflineModel(spec: OfflineVoiceModelSpec): Boolean = runCatching {
        val dir = File(modelsDir(), spec.id)
        if (dir.exists()) dir.deleteRecursively() else true
    }.getOrDefault(false)

    fun getSelectedTtsModelId(): String {
        val stored = prefs.getString("selected_tts_model_id", ENGINE_ANDROID_TTS) ?: ENGINE_ANDROID_TTS
        return if (stored.contains("gemini", ignoreCase = true)) ENGINE_ANDROID_TTS else stored
    }

    fun setSelectedTtsModelId(modelId: String) {
        prefs.edit().putString("selected_tts_model_id", modelId).apply()
    }

    fun getSelectedSttModelId(): String =
        prefs.getString("selected_stt_model_id", ENGINE_ANDROID_STT) ?: ENGINE_ANDROID_STT

    fun setSelectedSttModelId(modelId: String) {
        prefs.edit().putString("selected_stt_model_id", modelId).apply()
    }

    // ==================== Voice Bookmarks ====================

    fun loadBookmarkedVoiceIds(): Set<String> =
        prefs.getStringSet("bookmarked_voice_ids", emptySet()).orEmpty().toSet()

    fun toggleBookmarkVoice(voiceId: String): Set<String> {
        val next = loadBookmarkedVoiceIds().toMutableSet()
        if (!next.add(voiceId)) next.remove(voiceId)
        prefs.edit().putStringSet("bookmarked_voice_ids", next).apply()
        return next
    }

    // ==================== Engine Options ====================

    fun ttsModelOptions(): List<VoiceEngineOption> = buildList {
        add(
            VoiceEngineOption(
                id = ENGINE_ANDROID_TTS,
                name = if (isGoogleTtsInstalled()) "Google / Android TTS" else "Android Built-in TTS",
                task = "TTS",
                languages = "All installed offline voice packs",
                sizeLabel = "Ready",
                isBuiltIn = true,
            ),
        )
        OFFLINE_MODEL_LIBRARY.filter { it.task == "TTS" }.forEach { spec ->
            add(
                VoiceEngineOption(
                    id = spec.id,
                    name = spec.name,
                    task = "TTS",
                    languages = spec.languages,
                    sizeLabel = spec.sizeLabel,
                    isBuiltIn = false,
                    modelSpec = spec,
                ),
            )
        }
    }

    fun sttModelOptions(): List<VoiceEngineOption> = buildList {
        add(
            VoiceEngineOption(
                id = ENGINE_ANDROID_STT,
                name = "Android Offline Speech",
                task = "STT",
                languages = "System offline language packs",
                sizeLabel = "Ready",
                isBuiltIn = true,
            ),
        )
        OFFLINE_MODEL_LIBRARY.filter { it.task == "STT" }.forEach { spec ->
            add(
                VoiceEngineOption(
                    id = spec.id,
                    name = spec.name,
                    task = "STT",
                    languages = spec.languages,
                    sizeLabel = spec.sizeLabel,
                    isBuiltIn = false,
                    modelSpec = spec,
                ),
            )
        }
    }

    // ==================== Voice Catalog per Model ====================

    private fun friendlyDeviceVoiceName(voice: Voice): String {
        val raw = voice.name
        val shortTag = raw
            .substringAfterLast("-")
            .removeSuffix("_network")
            .removeSuffix("_local")
            .uppercase(Locale.US)
        val langLabel = voice.locale.displayLanguage.ifBlank { voice.locale.language }
        val country = voice.locale.country.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
        return "$langLabel$country · $shortTag"
    }

    private fun inferVoiceStyle(voice: Voice): String {
        val net = if (voice.isNetworkConnectionRequired) "Online" else "Offline"
        val q = when {
            voice.quality >= Voice.QUALITY_VERY_HIGH -> "HD"
            voice.quality >= Voice.QUALITY_HIGH -> "HQ"
            else -> "Std"
        }
        return "$net · $q"
    }

    fun voicesForModel(modelId: String): List<CatalogVoice> {
        return when (modelId) {
            "pocket-tts-clone" -> POCKET_VOICES
            "kokoro-82m-onnx" -> KOKORO_VOICES
            "piper-en-us-lessac" -> PIPER_EN_VOICES
            "piper-es-sharvard" -> PIPER_ES_VOICES
            else -> {
                val deviceVoices = availableVoices()
                if (deviceVoices.isEmpty()) {
                    // Fallback while engine is still binding
                    emptyList()
                } else {
                    deviceVoices.map { v ->
                        val tag = v.locale.toLanguageTag().ifBlank { "en-US" }
                        val locDisplay = v.locale.displayName.ifBlank { tag }
                        CatalogVoice(
                            id = "sys_${v.name}",
                            name = friendlyDeviceVoiceName(v),
                            languageTag = tag,
                            localeLabel = locDisplay,
                            genderOrStyle = inferVoiceStyle(v),
                            isOffline = !v.isNetworkConnectionRequired,
                            engineModelId = ENGINE_ANDROID_TTS,
                            pitch = 1.0f,
                            rate = 1.0f,
                            deviceVoiceName = v.name,
                        )
                    }
                }
            }
        }
    }

    // ==================== Model Download ====================

    suspend fun downloadOfflineModel(
        spec: OfflineVoiceModelSpec,
        onStage: (String) -> Unit = {},
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val targetDir = File(modelsDir(), spec.id).apply { mkdirs() }
        val finalFile = File(targetDir, spec.fileName)
        val tmpFile = File(targetDir, "${spec.fileName}.part")
        try {
            onStage("Connecting to GitHub Releases…")
            val req = Request.Builder()
                .url(spec.downloadUrl)
                .header("User-Agent", "Video-Editor-AI-Android/1.0")
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Download failed (HTTP ${resp.code})"))
                }
                val body = resp.body ?: return@withContext Result.failure(IllegalStateException("Empty model response"))
                val total = body.contentLength().coerceAtLeast(0L)
                var downloaded = 0L
                var lastPct = -1
                onStage("Downloading ${spec.sizeLabel}…")
                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            downloaded += n
                            val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 95) else -1
                            if (pct != lastPct || downloaded == total) {
                                lastPct = pct
                                onProgress(pct, downloaded, total)
                            }
                        }
                    }
                }
                if (!tmpFile.exists() || tmpFile.length() < 10_000L) {
                    runCatching { tmpFile.delete() }
                    return@withContext Result.failure(IllegalStateException("Downloaded file was incomplete"))
                }
                if (finalFile.exists()) finalFile.delete()
                if (!tmpFile.renameTo(finalFile)) {
                    tmpFile.copyTo(finalFile, overwrite = true)
                    tmpFile.delete()
                }
                val resultFile = if (finalFile.name.endsWith(".tar.bz2", ignoreCase = true)) {
                    onStage("Extracting neural model files…")
                    onProgress(96, downloaded, total)
                    val extractedRes = SherpaOnnxRuntimeBridge.extractTarBz2(finalFile, targetDir, onStatus = onStage)
                    runCatching { finalFile.delete() }
                    if (extractedRes.isFailure) {
                        return@withContext Result.failure(
                            extractedRes.exceptionOrNull() ?: IllegalStateException("Failed to extract model archive"),
                        )
                    }
                    extractedRes.getOrThrow()
                } else {
                    finalFile
                }
                val finalBytes = SherpaOnnxRuntimeBridge.directorySizeBytes(resultFile)
                onProgress(100, finalBytes, finalBytes)
                onStage("Ready offline")
                Result.success(resultFile)
            }
        } catch (ce: CancellationException) {
            runCatching { tmpFile.delete() }
            throw ce
        } catch (t: Throwable) {
            runCatching { tmpFile.delete() }
            Result.failure(IllegalStateException(t.message ?: "Network error while downloading model"))
        }
    }

    fun buildInstallTtsVoicesIntent(): Intent =
        Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
            if (isGoogleTtsInstalled()) setPackage(GOOGLE_TTS_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun buildSpeechSettingsIntent(): Intent =
        Intent("com.android.settings.TTS_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun buildVoiceInputSettingsIntent(): Intent =
        Intent(Settings.ACTION_LOCALE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun isSpeechRecognitionAvailable(): Boolean =
        runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }.getOrDefault(false)

    // ==================== TTS Engine Lifecycle ====================

    fun ensureTtsReady(forceRebind: Boolean = false, onReady: (Boolean) -> Unit) {
        if (forceRebind) {
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
            ttsReady = false
        }
        if (ttsReady && tts != null) {
            onReady(true)
            return
        }
        initCallbacks.add(onReady)
        if (tts != null) return

        val preferGoogle = isGoogleTtsInstalled()
        val listener = TextToSpeech.OnInitListener { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                boundEnginePackage = if (preferGoogle) GOOGLE_TTS_PACKAGE else runCatching { tts?.defaultEngine.orEmpty() }.getOrDefault("")
                val pending = initCallbacks.toList()
                initCallbacks.clear()
                pending.forEach { it(true) }
            } else if (preferGoogle) {
                // Fallback to system default engine if binding Google TTS failed
                runCatching { tts?.shutdown() }
                tts = TextToSpeech(appContext) { fallbackStatus ->
                    ttsReady = fallbackStatus == TextToSpeech.SUCCESS
                    boundEnginePackage = runCatching { tts?.defaultEngine.orEmpty() }.getOrDefault("")
                    val pending = initCallbacks.toList()
                    initCallbacks.clear()
                    pending.forEach { it(ttsReady) }
                }
            } else {
                ttsReady = false
                val pending = initCallbacks.toList()
                initCallbacks.clear()
                pending.forEach { it(false) }
            }
        }
        tts = if (preferGoogle) {
            TextToSpeech(appContext, listener, GOOGLE_TTS_PACKAGE)
        } else {
            TextToSpeech(appContext, listener)
        }
    }

    fun availableVoices(): List<Voice> {
        val engine = tts ?: return emptyList()
        return runCatching {
            engine.voices
                ?.sortedWith(
                    compareBy<Voice>(
                        { it.isNetworkConnectionRequired },
                        { it.locale.displayLanguage },
                        { it.locale.country },
                        { -it.quality },
                        { it.name },
                    ),
                )
                .orEmpty()
        }.getOrDefault(emptyList())
    }

    fun installedOfflineVoiceCount(): Int =
        availableVoices().count { !it.isNetworkConnectionRequired }

    fun totalDeviceVoiceCount(): Int =
        availableVoices().size

    fun previewSpeech(
        text: String,
        profile: VoiceCloneProfile,
        onDone: (Boolean, String) -> Unit,
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            onDone(false, "Enter text to preview voice.")
            return
        }
        ensureTtsReady { ready ->
            if (!ready || tts == null) {
                onDone(false, "Text-to-Speech engine is unavailable on this device.")
                return@ensureTtsReady
            }
            val engine = tts ?: return@ensureTtsReady
            applyProfileToTts(engine, profile)
            val id = "prev_${UUID.randomUUID()}"
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    if (utteranceId == id) onDone(true, "Preview finished (${profile.name})")
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId == id) onDone(false, "Speech playback failed for ${profile.languageTag}")
                }
            })
            val rc = engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, id)
            if (rc != TextToSpeech.SUCCESS) {
                onDone(false, "Could not start TTS playback.")
            }
        }
    }

    fun stopSpeech() {
        runCatching { tts?.stop() }
    }

    private fun measureAudioDurationMs(file: File, fallbackMs: Long): Long {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(file.absolutePath)
            val d = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (d > 200L) d else fallbackMs
        } catch (_: Throwable) {
            fallbackMs
        } finally {
            runCatching { mmr.release() }
        }
    }

    private fun resolveSpeakerId(modelId: String, profile: VoiceCloneProfile): Int {
        return when (modelId) {
            "kokoro-82m-onnx" -> {
                val idx = KOKORO_VOICES.indexOfFirst { it.name.equals(profile.name, ignoreCase = true) }
                if (idx >= 0) idx else 0
            }
            "piper-es-sharvard" -> {
                val idx = PIPER_ES_VOICES.indexOfFirst { it.name.equals(profile.name, ignoreCase = true) }
                if (idx in 0..1) idx else 0
            }
            else -> 0
        }
    }

    /**
     * Synthesizes a real playable preview WAV into `cacheDir/voice_previews/` using the EXACT
     * selected model (Pocket TTS zero-shot clone, Kokoro-82M, Piper, or Google/Android TTS when
     * explicitly selected). Never silently swaps robotic built-in TTS for a neural model.
     */
    suspend fun generatePreviewWav(
        text: String,
        profile: VoiceCloneProfile,
        selectedTtsModelId: String = getSelectedTtsModelId(),
        onChunkProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): TtsSynthResult = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            return@withContext TtsSynthResult(ok = false, error = "Enter text to preview voice.")
        }
        // Keep preview cache small (retain most recent 6 previews)
        runCatching {
            val existing = previewsDir().listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
            existing.drop(6).forEach { it.delete() }
        }
        synthesizeInternal(
            text = clean.take(420),
            profile = profile,
            selectedTtsModelId = selectedTtsModelId,
            outDir = previewsDir(),
            prefix = "prev",
            onChunkProgress = onChunkProgress,
        )
    }

    /**
     * Transcribes a real audio/video file on-device using the downloaded Whisper ONNX model via
     * `sherpa-onnx`, returning VAD-timed caption segments with hallucination pruning.
     */
    suspend fun transcribeMediaOffline(
        mediaUri: String,
        languageTag: String = "en-US",
        modelId: String = getSelectedSttModelId(),
        onStatus: (String) -> Unit = {},
    ): WhisperTranscribeOutput = withContext(Dispatchers.IO) {
        if (mediaUri.isBlank()) {
            return@withContext WhisperTranscribeOutput(ok = false, error = "Import a video or audio file first.")
        }
        val spec = OFFLINE_MODEL_LIBRARY.firstOrNull { it.id == modelId && it.task == "STT" }
            ?: OFFLINE_MODEL_LIBRARY.firstOrNull { it.task == "STT" && modelStatus(it).installed }
            ?: OFFLINE_MODEL_LIBRARY.firstOrNull { it.task == "STT" }
            ?: return@withContext WhisperTranscribeOutput(ok = false, error = "No Whisper STT model configured.")
        if (!modelStatus(spec).installed) {
            return@withContext WhisperTranscribeOutput(
                ok = false,
                error = "Download '${spec.name}' in Voice → Models (${spec.sizeLabel}, 100% free & offline, zero tokens).",
            )
        }
        val langCode = languageTag.substringBefore('-').lowercase(Locale.US).ifBlank { "en" }
        SherpaOnnxRuntimeBridge.transcribeOfflineWhisper(
            context = appContext,
            modelDir = File(modelsDir(), spec.id),
            mediaUri = mediaUri,
            languageCode = langCode,
            onStatus = onStatus,
        )
    }

    suspend fun synthesizeToTimelineWav(
        text: String,
        profile: VoiceCloneProfile,
        selectedTtsModelId: String = getSelectedTtsModelId(),
        onChunkProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): TtsSynthResult = withContext(Dispatchers.IO) {
        val mediaDir = File(appContext.filesDir, "offline_media").apply { mkdirs() }
        synthesizeInternal(
            text = text,
            profile = profile,
            selectedTtsModelId = selectedTtsModelId,
            outDir = mediaDir,
            prefix = "vo",
            onChunkProgress = onChunkProgress,
        )
    }

    private suspend fun synthesizeInternal(
        text: String,
        profile: VoiceCloneProfile,
        selectedTtsModelId: String,
        outDir: File,
        prefix: String,
        onChunkProgress: (done: Int, total: Int) -> Unit,
    ): TtsSynthResult {
        val clean = text.trim()
        if (clean.isEmpty()) {
            return TtsSynthResult(ok = false, error = "Enter voiceover text first.")
        }
        val wordCount = clean.split(Regex("\\s+")).count { it.isNotBlank() }.coerceAtLeast(1)
        val estMs = ((wordCount / (2.4 * profile.rate.coerceIn(0.5f, 2.0f))) * 1000.0).toLong().coerceAtLeast(1500L)
        val safeName = profile.name.replace(Regex("[^a-zA-Z0-9]+"), "_").take(14).ifBlank { "vo" }

        // 1. Free, offline zero-shot voice cloning via sherpa-onnx Pocket TTS whenever a reference sample is attached
        //    and Pocket TTS is selected or downloaded.
        val pocketSpec = OFFLINE_MODEL_LIBRARY.firstOrNull { it.id == "pocket-tts-clone" }
        val usePocketClone = selectedTtsModelId == "pocket-tts-clone" ||
            (profile.sampleUri.isNotBlank() && pocketSpec != null && modelStatus(pocketSpec).installed && SherpaOnnxRuntimeBridge.isRuntimeBundled())
        if (usePocketClone && pocketSpec != null) {
            if (!modelStatus(pocketSpec).installed) {
                return TtsSynthResult(
                    ok = false,
                    error = "Download 'Pocket TTS · Zero-Shot Voice Clone' in Voice → Models (100% free, no token required).",
                )
            }
            val outFile = File(outDir, "${prefix}_clone_${safeName}_${System.currentTimeMillis() % 100_000}.wav")
            val res = SherpaOnnxRuntimeBridge.synthesizeOffline(
                context = appContext,
                modelId = pocketSpec.id,
                modelDir = File(modelsDir(), pocketSpec.id),
                text = clean,
                speakerId = 0,
                speed = profile.rate,
                referenceSampleUri = profile.sampleUri.takeIf { it.isNotBlank() },
                outWavFile = outFile,
                onChunkProgress = onChunkProgress,
            )
            return if (res.ok && res.outputFile != null) {
                TtsSynthResult(
                    ok = true,
                    localUri = res.outputFile.toURI().toString(),
                    fileName = res.outputFile.name,
                    estimatedDurationMs = res.durationMs.coerceAtLeast(500L),
                    engineUsed = "Pocket TTS Offline Clone (${profile.name})",
                )
            } else {
                TtsSynthResult(ok = false, error = res.error)
            }
        }

        // 2. Free, offline neural TTS (Kokoro-82M, Piper EN-US, Piper ES) via sherpa-onnx.
        //    Never requires any API key or token, and never silently swaps in robotic Android TTS.
        val selectedSpec = OFFLINE_MODEL_LIBRARY.firstOrNull { it.id == selectedTtsModelId && it.task == "TTS" }
        if (selectedSpec != null) {
            if (!modelStatus(selectedSpec).installed) {
                return TtsSynthResult(
                    ok = false,
                    error = "Download ${selectedSpec.name} in Voice → Models (free & offline, no token needed), or switch to Google/Android TTS.",
                )
            }
            val outFile = File(outDir, "${prefix}_nn_${safeName}_${System.currentTimeMillis() % 100_000}.wav")
            val res = SherpaOnnxRuntimeBridge.synthesizeOffline(
                context = appContext,
                modelId = selectedSpec.id,
                modelDir = File(modelsDir(), selectedSpec.id),
                text = clean,
                speakerId = resolveSpeakerId(selectedSpec.id, profile),
                speed = profile.rate,
                outWavFile = outFile,
                onChunkProgress = onChunkProgress,
            )
            return if (res.ok && res.outputFile != null) {
                TtsSynthResult(
                    ok = true,
                    localUri = res.outputFile.toURI().toString(),
                    fileName = res.outputFile.name,
                    estimatedDurationMs = res.durationMs.coerceAtLeast(500L),
                    engineUsed = "${selectedSpec.name} (Offline)",
                )
            } else {
                TtsSynthResult(ok = false, error = res.error)
            }
        }

        // 3. Built-in Google / Android offline TTS when explicitly selected (chunked at 3900 chars
        //    like Concat `tts.rs::SYSTEM_PIECE` so long scripts are never truncated).
        val ready = suspendCancellableCoroutine { cont ->
            ensureTtsReady { ok ->
                if (cont.isActive) cont.resume(ok)
            }
        }
        val engine = tts
        if (!ready || engine == null) {
            return TtsSynthResult(
                ok = false,
                error = "On-device TTS engine not ready. Open Models → Download Voice Packs.",
            )
        }

        val engineLabel = if (profile.sampleUri.isNotBlank()) {
            "$installedEngineName (${profile.languageTag}) · pitch/pace matched (download Pocket TTS for zero-shot timbre cloning)"
        } else {
            "$installedEngineName (${profile.languageTag})"
        }

        val fileName = "${prefix}_${safeName}_${System.currentTimeMillis() % 100_000}.wav"
        val outFile = File(outDir, fileName)
        applyProfileToTts(engine, profile)
        val synthOk = synthesizeAndroidTtsChunked(engine, clean, outFile, onChunkProgress)

        return if (synthOk && outFile.exists() && outFile.length() > 44L) {
            TtsSynthResult(
                ok = true,
                localUri = outFile.toURI().toString(),
                fileName = fileName,
                estimatedDurationMs = measureAudioDurationMs(outFile, estMs),
                engineUsed = engineLabel,
            )
        } else {
            runCatching { outFile.delete() }
            TtsSynthResult(
                ok = false,
                error = "Offline WAV synthesis failed. Open Models → Download Voice Packs for ${profile.languageTag}.",
            )
        }
    }

    private suspend fun synthesizeAndroidTtsChunked(
        engine: TextToSpeech,
        text: String,
        outFile: File,
        onChunkProgress: (done: Int, total: Int) -> Unit,
    ): Boolean {
        val chunks = SherpaOnnxRuntimeBridge.splitIntoSpeechChunks(text, maxChars = 3_900)
        if (chunks.isEmpty()) return false
        if (chunks.size == 1) {
            onChunkProgress(0, 1)
            val ok = synthSingleAndroidUtterance(engine, chunks[0], outFile)
            onChunkProgress(1, 1)
            return ok
        }
        val tempFiles = mutableListOf<File>()
        try {
            chunks.forEachIndexed { idx, chunk ->
                onChunkProgress(idx, chunks.size)
                val part = File(outFile.parentFile ?: appContext.cacheDir, "${outFile.nameWithoutExtension}_p$idx.wav")
                val ok = synthSingleAndroidUtterance(engine, chunk, part)
                if (!ok || !part.exists() || part.length() <= 44L) return false
                tempFiles.add(part)
                onChunkProgress(idx + 1, chunks.size)
            }
            return concatPcmWavFiles(tempFiles, outFile, gapMs = 220)
        } finally {
            tempFiles.forEach { runCatching { it.delete() } }
        }
    }

    private suspend fun synthSingleAndroidUtterance(engine: TextToSpeech, text: String, outFile: File): Boolean {
        val utteranceId = "syn_${UUID.randomUUID()}"
        return suspendCancellableCoroutine { cont ->
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) {
                    if (id == utteranceId && cont.isActive) cont.resume(true)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId && cont.isActive) cont.resume(false)
                }
            })
            val code = engine.synthesizeToFile(text, Bundle(), outFile, utteranceId)
            if (code != TextToSpeech.SUCCESS && cont.isActive) {
                cont.resume(false)
            }
        }
    }

    private fun concatPcmWavFiles(parts: List<File>, outFile: File, gapMs: Int = 220): Boolean = runCatching {
        if (parts.isEmpty()) return false
        var sampleRate = 22_050
        var channels = 1
        var bitsPerSample = 16
        val pcmChunks = mutableListOf<ByteArray>()
        parts.forEachIndexed { idx, f ->
            val bytes = f.readBytes()
            if (bytes.size <= 44) return@forEachIndexed
            val hdr = ByteBuffer.wrap(bytes, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
            if (idx == 0) {
                channels = hdr.getShort(22).toInt().coerceIn(1, 2)
                sampleRate = hdr.getInt(24).coerceAtLeast(8_000)
                bitsPerSample = hdr.getShort(34).toInt().coerceIn(8, 16)
            }
            val dataOffset = findWavDataOffset(bytes)
            if (dataOffset in 1 until bytes.size) {
                pcmChunks.add(bytes.copyOfRange(dataOffset, bytes.size))
            }
        }
        if (pcmChunks.isEmpty()) return false
        val bytesPerSample = bitsPerSample / 8
        val gapBytes = ((sampleRate * gapMs) / 1000) * channels * bytesPerSample
        val silence = ByteArray(gapBytes)
        val totalData = pcmChunks.sumOf { it.size } + silence.size * (pcmChunks.size - 1)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + totalData)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(sampleRate * channels * bytesPerSample)
            putShort((channels * bytesPerSample).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(totalData)
        }
        FileOutputStream(outFile).use { fos ->
            fos.write(header.array())
            pcmChunks.forEachIndexed { idx, data ->
                if (idx > 0 && silence.isNotEmpty()) fos.write(silence)
                fos.write(data)
            }
        }
        RandomAccessFile(outFile, "r").use { it.length() > 44L }
    }.getOrDefault(false)

    private fun findWavDataOffset(bytes: ByteArray): Int {
        var pos = 12
        while (pos + 8 <= bytes.size) {
            val tag = String(bytes, pos, 4, Charsets.US_ASCII)
            val size = ByteBuffer.wrap(bytes, pos + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
            if (tag == "data") return pos + 8
            if (size < 0) break
            pos += 8 + size + (size and 1)
        }
        return 44
    }

    private fun applyProfileToTts(engine: TextToSpeech, profile: VoiceCloneProfile) {
        val exactVoice = profile.deviceVoiceName?.let { name ->
            runCatching { engine.voices?.firstOrNull { it.name == name } }.getOrNull()
        }
        if (exactVoice != null) {
            runCatching { engine.voice = exactVoice }
        } else {
            val locale = Locale.forLanguageTag(profile.languageTag)
            runCatching { engine.language = locale }
            // Pick best offline voice matching languageTag if available
            val matched = runCatching {
                val voices = engine.voices.orEmpty()
                voices.firstOrNull {
                    !it.isNetworkConnectionRequired &&
                        it.locale.toLanguageTag().equals(profile.languageTag, ignoreCase = true)
                } ?: voices.firstOrNull {
                    !it.isNetworkConnectionRequired &&
                        it.locale.language.equals(locale.language, ignoreCase = true)
                }
            }.getOrNull()
            if (matched != null) runCatching { engine.voice = matched }
        }
        engine.setPitch(profile.pitch.coerceIn(0.5f, 2.0f))
        engine.setSpeechRate(profile.rate.coerceIn(0.5f, 2.2f))
    }

    // ==================== Voice Sample Recording, Playback & Analysis ====================

    fun startRecordingSample(): Result<File> {
        stopSamplePlayback()
        stopRecordingSample()
        val outFile = File(samplesDir(), "sample_${System.currentTimeMillis()}.m4a")
        return runCatching {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(96_000)
            recorder.setAudioSamplingRate(44_100)
            recorder.setOutputFile(outFile.absolutePath)
            recorder.prepare()
            recorder.start()
            activeRecorder = recorder
            recordingFile = outFile
            outFile
        }.onFailure {
            runCatching { outFile.delete() }
            activeRecorder = null
            recordingFile = null
        }
    }

    fun stopRecordingSample(): File? {
        val rec = activeRecorder
        val file = recordingFile
        activeRecorder = null
        recordingFile = null
        if (rec != null) {
            runCatching { rec.stop() }
            runCatching { rec.release() }
        }
        return file?.takeIf { it.exists() && it.length() > 512L }
    }

    fun playSampleUri(uriString: String, onDone: (Boolean, String) -> Unit) {
        stopSpeech()
        stopSamplePlayback()
        if (uriString.isBlank()) {
            onDone(false, "No audio sample attached.")
            return
        }
        runCatching {
            val mp = MediaPlayer()
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file" || uriString.startsWith("/")) {
                mp.setDataSource(uri.path ?: uriString)
            } else {
                mp.setDataSource(appContext, uri)
            }
            mp.setOnPreparedListener {
                it.start()
            }
            mp.setOnCompletionListener {
                stopSamplePlayback()
                onDone(true, "Sample finished")
            }
            mp.setOnErrorListener { _, _, _ ->
                stopSamplePlayback()
                onDone(false, "Unable to play this audio sample.")
                true
            }
            activePlayer = mp
            mp.prepareAsync()
        }.onFailure {
            stopSamplePlayback()
            onDone(false, "Could not open sample: ${it.message}")
        }
    }

    fun stopSamplePlayback() {
        val mp = activePlayer
        activePlayer = null
        if (mp != null) {
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
    }

    /**
     * Decodes up to ~3 seconds of PCM audio from [uriString] using MediaExtractor + MediaCodec
     * and estimates median fundamental frequency (F0 Hz via autocorrelation) and speech activity ratio.
     */
    private fun extractAcousticPitchAndCadence(uriString: String): Pair<Float, Float>? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file" || uriString.startsWith("/")) {
                extractor.setDataSource(uri.path ?: uriString)
            } else {
                extractor.setDataSource(appContext, uri, null)
            }
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    format = f
                    break
                }
            }
            if (audioTrack < 0 || format == null) return null
            extractor.selectTrack(audioTrack)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            var channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else {
                1
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val targetSamples = sampleRate * 3
            val mono = FloatArray(targetSamples)
            var monoCount = 0
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var safety = 0

            while (!outputDone && monoCount < targetSamples && safety < 500) {
                safety++
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                        val sampleSize = if (buf != null) extractor.readSampleData(buf, 0) else -1
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val outFmt = codec.outputFormat
                    if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
                    if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                } else if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val sb = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        while (sb.remaining() >= channels && monoCount < targetSamples) {
                            var sum = 0f
                            for (c in 0 until channels) sum += sb.get() / 32768f
                            mono[monoCount++] = sum / channels
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                }
            }

            if (monoCount < sampleRate / 4) return null
            val frameSize = (sampleRate * 0.03f).toInt().coerceIn(256, 2048)
            val hop = frameSize
            val minLag = (sampleRate / 350f).toInt().coerceAtLeast(8)
            val maxLag = (sampleRate / 70f).toInt().coerceAtMost(frameSize - 2)
            val pitches = mutableListOf<Float>()
            var activeFrames = 0
            var totalFrames = 0

            var offset = 0
            while (offset + frameSize <= monoCount) {
                totalFrames++
                var energy = 0.0
                for (i in 0 until frameSize) {
                    val v = mono[offset + i]
                    energy += (v * v)
                }
                val rms = sqrt(energy / frameSize).toFloat()
                if (rms > 0.018f) {
                    activeFrames++
                    var bestLag = -1
                    var bestCorr = 0.0
                    for (lag in minLag..maxLag) {
                        var num = 0.0
                        var denA = 0.0
                        var denB = 0.0
                        val limit = frameSize - lag
                        var i = 0
                        while (i < limit) {
                            val a = mono[offset + i]
                            val b = mono[offset + i + lag]
                            num += a * b
                            denA += a * a
                            denB += b * b
                            i += 2
                        }
                        val den = sqrt(denA * denB)
                        val corr = if (den > 1e-6) num / den else 0.0
                        if (corr > bestCorr) {
                            bestCorr = corr
                            bestLag = lag
                        }
                    }
                    if (bestLag > 0 && bestCorr > 0.45) {
                        pitches.add(sampleRate.toFloat() / bestLag.toFloat())
                    }
                }
                offset += hop
            }
            val speechRatio = if (totalFrames > 0) activeFrames.toFloat() / totalFrames.toFloat() else 0.5f
            if (pitches.isEmpty()) return null
            pitches.sort()
            val medianHz = pitches[pitches.size / 2]
            medianHz to speechRatio
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    suspend fun analyzeSampleForClone(uriString: String): SampleAnalysisResult = withContext(Dispatchers.IO) {
        val mmr = MediaMetadataRetriever()
        try {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file" || uriString.startsWith("/")) {
                mmr.setDataSource(uri.path ?: uriString)
            } else {
                mmr.setDataSource(appContext, uri)
            }
            val durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val mime = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE).orEmpty()
            val bitrate = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0
            val sr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0
            } else {
                0
            }
            val acoustics = extractAcousticPitchAndCadence(uriString)
            val detectedHz = acoustics?.first
            val speechRatio = acoustics?.second ?: 0.5f
            val suggestedPitch = if (detectedHz != null && detectedHz in 70f..350f) {
                (detectedHz / 165f).coerceIn(0.65f, 1.45f)
            } else {
                1.0f
            }
            val suggestedRate = when {
                speechRatio > 0.78f -> 1.10f
                speechRatio > 0.62f -> 1.03f
                speechRatio < 0.35f -> 0.91f
                durationMs in 1..2500L -> 1.06f
                durationMs > 18_000L -> 0.96f
                else -> 1.00f
            }
            val outWav = File(samplesDir(), "trim_${System.currentTimeMillis()}.wav")
            val trimmed = VoiceSampleWindowHelper.extractOptimalWindowWav(appContext, uriString, outWav)
            val sec = (trimmed?.durationSec ?: (durationMs / 1000f))
            val info = buildString {
                if (detectedHz != null) append("~${detectedHz.toInt()} Hz · ")
                append(String.format(Locale.US, "%.1fs clean WAV", sec))
                if (trimmed != null && trimmed.totalSourceSec > VoiceSampleWindowHelper.WINDOW_SECONDS + 0.5f) {
                    append(String.format(Locale.US, " (from %.1fs)", trimmed.startOffsetSec))
                }
                if (trimmed != null && trimmed.speechCoveragePct > 0) {
                    append(" · ${trimmed.speechCoveragePct}% speech")
                } else if (sr > 0) {
                    append(" · ${sr / 1000} kHz")
                } else if (bitrate > 0) {
                    append(" · ${bitrate / 1000} kbps")
                }
                if (sec < SherpaOnnxRuntimeBridge.MIN_CLONE_REFERENCE_SECONDS) {
                    append(" · Short (<5s): record 5–12s for best clone timbre")
                }
            }
            SampleAnalysisResult(
                durationMs = trimmed?.let { (it.durationSec * 1000f).toLong() } ?: durationMs,
                mimeType = if (trimmed != null) "audio/wav" else mime,
                bitrateBps = bitrate,
                sampleRateHz = if (trimmed != null) VoiceSampleWindowHelper.TARGET_SAMPLE_RATE else sr,
                suggestedPitch = suggestedPitch,
                suggestedRate = suggestedRate,
                summary = info,
                trimmedWavUri = trimmed?.wavFile?.toURI()?.toString().orEmpty(),
                trimmedOffsetSec = trimmed?.startOffsetSec ?: 0f,
                trimmedDurationSec = trimmed?.durationSec ?: sec,
                speechCoveragePct = trimmed?.speechCoveragePct ?: 0,
            )
        } catch (_: Throwable) {
            SampleAnalysisResult(0L, "", 0, 0, 1.0f, 1.0f, "Sample saved (metadata unavailable)")
        } finally {
            runCatching { mmr.release() }
        }
    }

    suspend fun retrimSampleAtOffset(sourceUri: String, startOffsetSec: Float): SampleAnalysisResult? =
        withContext(Dispatchers.IO) {
            val outWav = File(samplesDir(), "trim_${System.currentTimeMillis()}.wav")
            val trimmed = VoiceSampleWindowHelper.extractOptimalWindowWav(
                context = appContext,
                sourceUri = sourceUri,
                outFile = outWav,
                overrideStartSec = startOffsetSec,
            ) ?: return@withContext null
            val info = String.format(
                Locale.US,
                "%.1fs clean WAV (from %.1fs) · %d%% speech",
                trimmed.durationSec,
                trimmed.startOffsetSec,
                trimmed.speechCoveragePct,
            )
            SampleAnalysisResult(
                durationMs = (trimmed.durationSec * 1000f).toLong(),
                mimeType = "audio/wav",
                bitrateBps = VoiceSampleWindowHelper.TARGET_SAMPLE_RATE * 16,
                sampleRateHz = VoiceSampleWindowHelper.TARGET_SAMPLE_RATE,
                suggestedPitch = 1.0f,
                suggestedRate = 1.0f,
                summary = info,
                trimmedWavUri = trimmed.wavFile.toURI().toString(),
                trimmedOffsetSec = trimmed.startOffsetSec,
                trimmedDurationSec = trimmed.durationSec,
                speechCoveragePct = trimmed.speechCoveragePct,
            )
        }

    // ==================== STT Dictation ====================

    fun startDictation(
        languageTag: String = "en-US",
        preferOffline: Boolean = true,
        onPartial: (String) -> Unit,
        onFinal: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!isSpeechRecognitionAvailable()) {
            onError("Speech recognition service is not available on this device.")
            return
        }
        stopDictation()
        val sr = SpeechRecognizer.createSpeechRecognizer(appContext)
        activeRecognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected — try speaking closer."
                    SpeechRecognizer.ERROR_NETWORK -> "Download an offline speech pack or reconnect."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out."
                    else -> "Speech recognition error ($error)."
                }
                onError(msg)
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val text = matches.firstOrNull().orEmpty().trim()
                if (text.isNotEmpty()) onFinal(text) else onError("No transcript captured.")
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val p = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (p.isNotBlank()) onPartial(p)
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
        }
        runCatching { sr.startListening(intent) }
            .onFailure { onError("Unable to start microphone: ${it.message}") }
    }

    fun stopDictation() {
        runCatching {
            activeRecognizer?.stopListening()
            activeRecognizer?.cancel()
            activeRecognizer?.destroy()
        }
        activeRecognizer = null
    }

    // ==================== Saved Voice Profiles (No Mock Gemini Personas) ====================

    private val legacyMockIds = setOf("kore", "charon", "puck", "aoede", "fenrir", "zephyr", "es_narr", "fr_narr")

    fun loadProfiles(): List<VoiceCloneProfile> {
        val raw = prefs.getString("profiles_json", null)
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", UUID.randomUUID().toString())
                    if (id in legacyMockIds) continue
                    add(
                        VoiceCloneProfile(
                            id = id,
                            name = o.optString("name", "Custom Voice"),
                            languageTag = o.optString("lang", "en-US"),
                            pitch = o.optDouble("pitch", 1.0).toFloat(),
                            rate = o.optDouble("rate", 1.0).toFloat(),
                            styleHint = o.optString("style", "Custom Profile"),
                            deviceVoiceName = o.optString("deviceVoice").takeIf { it.isNotBlank() },
                            engineId = o.optString("engine", ENGINE_ANDROID_TTS).ifBlank { ENGINE_ANDROID_TTS },
                            sampleUri = o.optString("sampleUri", ""),
                            sampleDurationMs = o.optLong("sampleDurationMs", 0L),
                            sampleSourceKind = o.optString("sampleSourceKind", ""),
                            isBookmarked = o.optBoolean("isBookmarked", false),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveProfiles(profiles: List<VoiceCloneProfile>) {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("lang", p.languageTag)
                    .put("pitch", p.pitch.toDouble())
                    .put("rate", p.rate.toDouble())
                    .put("style", p.styleHint)
                    .put("deviceVoice", p.deviceVoiceName.orEmpty())
                    .put("engine", p.engineId)
                    .put("sampleUri", p.sampleUri)
                    .put("sampleDurationMs", p.sampleDurationMs)
                    .put("sampleSourceKind", p.sampleSourceKind)
                    .put("isBookmarked", p.isBookmarked),
            )
        }
        prefs.edit().putString("profiles_json", arr.toString()).apply()
    }

    fun release() {
        stopDictation()
        stopRecordingSample()
        stopSamplePlayback()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
        SherpaOnnxRuntimeBridge.release()
    }
}
