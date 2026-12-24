package com.example.data

import android.content.Context
import android.content.Intent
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
    val styleHint: String = "Balanced",
    val deviceVoiceName: String? = null,
    val engineId: String = "android_tts",
)

data class OfflineVoiceModelSpec(
    val id: String,
    val name: String,
    val task: String, // "TTS" | "STT" | "Voice Clone"
    val languages: String,
    val sizeLabel: String,
    val fileName: String,
    val downloadUrl: String, // Direct public HTTPS download (zero URL or token entry required)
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

val OFFLINE_MODEL_LIBRARY: List<OfflineVoiceModelSpec> = listOf(
    OfflineVoiceModelSpec(
        id = "kokoro-82m-onnx",
        name = "Kokoro-82M Neural TTS",
        task = "TTS",
        languages = "EN, ES, FR, HI, IT, JA, PT, ZH",
        sizeLabel = "~88 MB (q8 ONNX)",
        fileName = "kokoro-82m-q8.onnx",
        downloadUrl = "https://huggingface.co/onnx-community/Kokoro-82M-v1.0-ONNX/resolve/main/onnx/model_quantized.onnx",
        notes = "Compact open-weight multilingual TTS weights saved in private app storage. Note: synthesis currently renders via Android offline TTS until an ONNX runtime is bundled.",
    ),
    OfflineVoiceModelSpec(
        id = "whisper-tiny-encoder",
        name = "Whisper Tiny Multilingual STT",
        task = "STT",
        languages = "99+ languages",
        sizeLabel = "~10 MB (encoder q8)",
        fileName = "whisper-tiny-encoder-q8.onnx",
        downloadUrl = "https://huggingface.co/onnx-community/whisper-tiny/resolve/main/onnx/encoder_model_quantized.onnx",
        notes = "Lightweight open-weight speech encoder weights saved offline. Note: dictation currently runs via Android offline speech recognition until an ONNX runtime is bundled.",
    ),
    OfflineVoiceModelSpec(
        id = "piper-en-us-lessac",
        name = "Piper EN-US Studio Voice",
        task = "TTS",
        languages = "English (US)",
        sizeLabel = "~63 MB (ONNX)",
        fileName = "en_US-lessac-medium.onnx",
        downloadUrl = "https://huggingface.co/rhasspy/piper-voices/resolve/main/en/en_US/lessac/medium/en_US-lessac-medium.onnx",
        notes = "Open-weight English studio narrator pack stored completely offline inside private app storage.",
    ),
    OfflineVoiceModelSpec(
        id = "piper-es-sharvard",
        name = "Piper ES Multilingual Voice",
        task = "TTS",
        languages = "Spanish (ES)",
        sizeLabel = "~77 MB (ONNX)",
        fileName = "es_ES-sharvard-medium.onnx",
        downloadUrl = "https://huggingface.co/rhasspy/piper-voices/resolve/main/es/es_ES/sharvard/medium/es_ES-sharvard-medium.onnx",
        notes = "Open-weight Spanish narration model weights downloaded locally for offline storage.",
    ),
)

data class TtsSynthResult(
    val ok: Boolean,
    val localUri: String = "",
    val fileName: String = "",
    val estimatedDurationMs: Long = 3500L,
    val engineUsed: String = "Android Offline TTS",
    val error: String = "",
)

/**
 * Manages real on-device offline TextToSpeech (WAV export + preview + multi-language voices),
 * saved Voice Clone Profiles, real SpeechRecognizer dictation, Android offline voice/speech pack
 * installers, and one-tap downloadable open-weight offline model files in filesDir/offline_models/.
 *
 * Users never need to enter any server endpoint URL or API token.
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
    private val initCallbacks = mutableListOf<(Boolean) -> Unit>()
    private var activeRecognizer: SpeechRecognizer? = null

    private fun modelsDir(): File = File(appContext.filesDir, "offline_models").apply { mkdirs() }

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

    fun getSelectedTtsModelId(): String =
        prefs.getString("selected_tts_model_id", ENGINE_ANDROID_TTS) ?: ENGINE_ANDROID_TTS

    fun setSelectedTtsModelId(modelId: String) {
        prefs.edit().putString("selected_tts_model_id", modelId).apply()
    }

    fun getSelectedSttModelId(): String =
        prefs.getString("selected_stt_model_id", ENGINE_ANDROID_STT) ?: ENGINE_ANDROID_STT

    fun setSelectedSttModelId(modelId: String) {
        prefs.edit().putString("selected_stt_model_id", modelId).apply()
    }

    fun ttsModelOptions(): List<VoiceEngineOption> = buildList {
        add(
            VoiceEngineOption(
                id = ENGINE_ANDROID_TTS,
                name = "Android Built-in TTS",
                task = "TTS",
                languages = "System offline voice packs",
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

    fun ensureTtsReady(onReady: (Boolean) -> Unit) {
        if (ttsReady && tts != null) {
            onReady(true)
            return
        }
        initCallbacks.add(onReady)
        if (tts != null) return
        tts = TextToSpeech(appContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            val pending = initCallbacks.toList()
            initCallbacks.clear()
            pending.forEach { it(ttsReady) }
        }
    }

    fun availableVoices(): List<Voice> {
        val engine = tts ?: return emptyList()
        return runCatching {
            engine.voices
                ?.sortedWith(compareBy({ it.locale.displayLanguage }, { it.name }))
                .orEmpty()
        }.getOrDefault(emptyList())
    }

    fun installedOfflineVoiceCount(): Int =
        availableVoices().count { !it.isNetworkConnectionRequired }

    fun availableLanguages(): List<Locale> {
        val voices = availableVoices()
        val fromVoices = voices.map { it.locale }.distinctBy { it.toLanguageTag() }
        return if (fromVoices.isNotEmpty()) {
            fromVoices.sortedBy { it.displayName }
        } else {
            listOf(
                Locale.US,
                Locale.UK,
                Locale("es", "ES"),
                Locale.FRANCE,
                Locale.GERMANY,
                Locale.JAPAN,
                Locale("hi", "IN"),
                Locale("pt", "BR"),
            )
        }
    }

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
                onDone(false, "Android Text-to-Speech engine is unavailable on this device.")
                return@ensureTtsReady
            }
            val engine = tts ?: return@ensureTtsReady
            applyProfileToTts(engine, profile)
            val id = "prev_${UUID.randomUUID()}"
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    if (utteranceId == id) onDone(true, "Preview finished")
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId == id) onDone(false, "Speech playback failed")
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
                "Android offline TTS (${profile.languageTag}) · ${selectedSpec.name} weights saved (ONNX runtime not bundled)"
            selectedSpec != null ->
                "Android offline TTS (${profile.languageTag}) · ${selectedSpec.name} not downloaded yet"
            else ->
                "Android offline TTS (${profile.languageTag})"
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
                error = "Offline WAV synthesis failed. Tap Download Voice Packs in Offline Models to install ${profile.languageTag}.",
            )
        }
    }

    private fun applyProfileToTts(engine: TextToSpeech, profile: VoiceCloneProfile) {
        val locale = Locale.forLanguageTag(profile.languageTag)
        runCatching { engine.language = locale }
        val customVoice = profile.deviceVoiceName?.let { name ->
            runCatching { engine.voices?.firstOrNull { it.name == name } }.getOrNull()
        }
        if (customVoice != null) {
            runCatching { engine.voice = customVoice }
        }
        engine.setPitch(profile.pitch.coerceIn(0.5f, 2.0f))
        engine.setSpeechRate(profile.rate.coerceIn(0.5f, 2.2f))
    }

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

    fun loadProfiles(): List<VoiceCloneProfile> {
        val raw = prefs.getString("profiles_json", null)
        if (raw.isNullOrBlank()) return defaultVoiceProfiles()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        VoiceCloneProfile(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            name = o.optString("name", "Voice"),
                            languageTag = o.optString("lang", "en-US"),
                            pitch = o.optDouble("pitch", 1.0).toFloat(),
                            rate = o.optDouble("rate", 1.0).toFloat(),
                            styleHint = o.optString("style", "Balanced"),
                            deviceVoiceName = o.optString("deviceVoice").takeIf { it.isNotBlank() },
                            engineId = "android_tts",
                        ),
                    )
                }
            }.ifEmpty { defaultVoiceProfiles() }
        }.getOrDefault(defaultVoiceProfiles())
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
                    .put("engine", "android_tts"),
            )
        }
        prefs.edit().putString("profiles_json", arr.toString()).apply()
    }

    fun release() {
        stopDictation()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
    }

    private fun defaultVoiceProfiles(): List<VoiceCloneProfile> = listOf(
        VoiceCloneProfile("kore", "Kore · Balanced", "en-US", pitch = 1.0f, rate = 1.0f, styleHint = "Warm & Balanced"),
        VoiceCloneProfile("charon", "Charon · Deep Narrator", "en-US", pitch = 0.78f, rate = 0.94f, styleHint = "Deep & Authoritative"),
        VoiceCloneProfile("puck", "Puck · Fast Creator", "en-US", pitch = 1.14f, rate = 1.15f, styleHint = "Bright & Energetic"),
        VoiceCloneProfile("aoede", "Aoede · Documentary", "en-GB", pitch = 0.96f, rate = 0.96f, styleHint = "Smooth & Expressive"),
        VoiceCloneProfile("es_narr", "Spanish Narrator", "es-ES", pitch = 1.0f, rate = 1.0f, styleHint = "Natural"),
        VoiceCloneProfile("fr_narr", "French Studio", "fr-FR", pitch = 1.02f, rate = 0.98f, styleHint = "Editorial"),
    )
}
