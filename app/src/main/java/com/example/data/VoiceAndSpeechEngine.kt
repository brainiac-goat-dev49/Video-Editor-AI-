package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume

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
        id = "kokoro-82m-onnx",
        name = "Kokoro-82M Neural TTS",
        task = "TTS",
        languages = "EN-US, EN-GB, ES, FR, HI, IT, JA, PT-BR, ZH",
        sizeLabel = "~88 MB (q8 ONNX)",
        fileName = "kokoro-82m-q8.onnx",
        downloadUrl = "https://huggingface.co/onnx-community/Kokoro-82M-v1.0-ONNX/resolve/main/onnx/model_quantized.onnx",
        notes = "Open-weight multilingual TTS catalog (20 voices across 8 languages). Weights save offline; audio currently renders via on-device Google/Android TTS tuned to each voice's locale/pitch/pace until an ONNX runtime is bundled.",
    ),
    OfflineVoiceModelSpec(
        id = "whisper-tiny-encoder",
        name = "Whisper Tiny Multilingual STT",
        task = "STT",
        languages = "99+ languages",
        sizeLabel = "~10 MB (encoder q8)",
        fileName = "whisper-tiny-encoder-q8.onnx",
        downloadUrl = "https://huggingface.co/onnx-community/whisper-tiny/resolve/main/onnx/encoder_model_quantized.onnx",
        notes = "Lightweight open-weight speech encoder weights saved offline. Dictation currently runs via Android offline speech recognition until an ONNX runtime is bundled.",
    ),
    OfflineVoiceModelSpec(
        id = "piper-en-us-lessac",
        name = "Piper EN-US Studio Voices",
        task = "TTS",
        languages = "English (US)",
        sizeLabel = "~63 MB (ONNX)",
        fileName = "en_US-lessac-medium.onnx",
        downloadUrl = "https://huggingface.co/rhasspy/piper-voices/resolve/main/en/en_US/lessac/medium/en_US-lessac-medium.onnx",
        notes = "Open-weight English narrator pack (6 EN-US speaker profiles). Weights save offline; audio currently renders via matching EN-US on-device TTS voices until an ONNX runtime is bundled.",
    ),
    OfflineVoiceModelSpec(
        id = "piper-es-sharvard",
        name = "Piper ES Multilingual Voices",
        task = "TTS",
        languages = "Spanish (ES)",
        sizeLabel = "~77 MB (ONNX)",
        fileName = "es_ES-sharvard-medium.onnx",
        downloadUrl = "https://huggingface.co/rhasspy/piper-voices/resolve/main/es/es_ES/sharvard/medium/es_ES-sharvard-medium.onnx",
        notes = "Open-weight Spanish narration pack (4 ES speaker profiles). Weights save offline; audio currently renders via matching Spanish on-device TTS voices until an ONNX runtime is bundled.",
    ),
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

    private fun modelFile(spec: OfflineVoiceModelSpec): File =
        File(File(modelsDir(), spec.id), spec.fileName)

    fun modelStatus(spec: OfflineVoiceModelSpec): OfflineModelStatus {
        val f = modelFile(spec)
        return if (f.exists() && f.length() > 1024L) {
            OfflineModelStatus(installed = true, bytesOnDisk = f.length(), filePath = f.absolutePath)
        } else {
            OfflineModelStatus(installed = false)
        }
    }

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
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val targetDir = File(modelsDir(), spec.id).apply { mkdirs() }
        val finalFile = File(targetDir, spec.fileName)
        val tmpFile = File(targetDir, "${spec.fileName}.part")
        try {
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
                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            downloaded += n
                            val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 99) else -1
                            if (pct != lastPct || downloaded == total) {
                                lastPct = pct
                                onProgress(pct, downloaded, total)
                            }
                        }
                    }
                }
                if (!tmpFile.exists() || tmpFile.length() < 1024L) {
                    runCatching { tmpFile.delete() }
                    return@withContext Result.failure(IllegalStateException("Downloaded file was incomplete"))
                }
                if (finalFile.exists()) finalFile.delete()
                if (!tmpFile.renameTo(finalFile)) {
                    tmpFile.copyTo(finalFile, overwrite = true)
                    tmpFile.delete()
                }
                onProgress(100, finalFile.length(), finalFile.length())
                Result.success(finalFile)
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

    suspend fun synthesizeToTimelineWav(
        text: String,
        profile: VoiceCloneProfile,
        selectedTtsModelId: String = getSelectedTtsModelId(),
    ): TtsSynthResult = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            return@withContext TtsSynthResult(ok = false, error = "Enter voiceover text first.")
        }
        val mediaDir = File(appContext.filesDir, "offline_media").apply { mkdirs() }
        val wordCount = clean.split(Regex("\\s+")).count { it.isNotBlank() }.coerceAtLeast(1)
        val estMs = ((wordCount / (2.4 * profile.rate.coerceIn(0.5f, 2.0f))) * 1000.0).toLong().coerceIn(1500L, 60_000L)

        val ready = suspendCancellableCoroutine { cont ->
            ensureTtsReady { ok ->
                if (cont.isActive) cont.resume(ok)
            }
        }
        val engine = tts
        if (!ready || engine == null) {
            return@withContext TtsSynthResult(
                ok = false,
                error = "On-device TTS engine not ready. Open Offline Models to download voice packs.",
            )
        }

        val selectedSpec = OFFLINE_MODEL_LIBRARY.firstOrNull { it.id == selectedTtsModelId && it.task == "TTS" }
        val selectedInstalled = selectedSpec != null && modelStatus(selectedSpec).installed
        val engineLabel = when {
            selectedSpec != null && selectedInstalled ->
                "$installedEngineName (${profile.languageTag}) · ${selectedSpec.name} weights saved"
            selectedSpec != null ->
                "$installedEngineName (${profile.languageTag}) · mapped for ${selectedSpec.name}"
            else ->
                "$installedEngineName (${profile.languageTag})"
        }

        val fileName = "vo_${profile.name.replace(Regex("[^a-zA-Z0-9]+"), "_").take(14)}_${System.currentTimeMillis() % 100_000}.wav"
        val outFile = File(mediaDir, fileName)
        applyProfileToTts(engine, profile)
        val utteranceId = "syn_${UUID.randomUUID()}"

        val synthOk = suspendCancellableCoroutine<Boolean> { cont ->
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
            val code = engine.synthesizeToFile(clean, Bundle(), outFile, utteranceId)
            if (code != TextToSpeech.SUCCESS && cont.isActive) {
                cont.resume(false)
            }
        }

        if (synthOk && outFile.exists() && outFile.length() > 44L) {
            TtsSynthResult(
                ok = true,
                localUri = outFile.toURI().toString(),
                fileName = fileName,
                estimatedDurationMs = estMs,
                engineUsed = engineLabel,
            )
        } else {
            runCatching { outFile.delete() }
            TtsSynthResult(
                ok = false,
                error = "Offline WAV synthesis failed. Open Offline Models → Download Voice Packs for ${profile.languageTag}.",
            )
        }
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
            val sec = (durationMs / 1000f)
            val suggestedRate = when {
                durationMs in 1..2500L -> 1.06f
                durationMs > 18_000L -> 0.96f
                else -> 1.00f
            }
            val suggestedPitch = 1.0f
            val info = buildString {
                append(String.format(Locale.US, "%.1fs sample", sec))
                if (sr > 0) append(" · ${sr / 1000} kHz")
                else if (bitrate > 0) append(" · ${bitrate / 1000} kbps")
                if (mime.isNotBlank()) append(" · ${mime.substringAfter("/")}")
            }
            SampleAnalysisResult(
                durationMs = durationMs,
                mimeType = mime,
                bitrateBps = bitrate,
                sampleRateHz = sr,
                suggestedPitch = suggestedPitch,
                suggestedRate = suggestedRate,
                summary = info,
            )
        } catch (_: Throwable) {
            SampleAnalysisResult(0L, "", 0, 0, 1.0f, 1.0f, "Sample saved (metadata unavailable)")
        } finally {
            runCatching { mmr.release() }
        }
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
    }
}
