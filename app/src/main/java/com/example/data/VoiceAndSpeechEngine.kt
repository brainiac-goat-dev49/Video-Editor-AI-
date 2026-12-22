package com.example.data

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class VoiceCloneProfile(
    val id: String,
    val name: String,
    val languageTag: String = "en-US",
    val pitch: Float = 1.0f,
    val rate: Float = 1.0f,
    val styleHint: String = "Balanced",
    val deviceVoiceName: String? = null,
    val engineId: String = "android_tts", // "android_tts" | "kokoro_endpoint" | "hf_inference"
)

data class OpenVoiceModelEntry(
    val id: String,
    val name: String,
    val provider: String,
    val task: String, // "TTS" | "STT" | "Voice Clone"
    val languages: String,
    val sizeLabel: String,
    val notes: String,
)

data class OpenVoiceEndpointConfig(
    val kokoroBaseUrl: String = "",
    val hfApiToken: String = "",
    val hfModelId: String = "hexgrad/Kokoro-82M",
)

val OPEN_VOICE_MODEL_CATALOG: List<OpenVoiceModelEntry> = listOf(
    OpenVoiceModelEntry(
        id = "android-offline-tts",
        name = "Android On-Device Neural TTS",
        provider = "Local Device",
        task = "TTS",
        languages = "All installed system languages",
        sizeLabel = "Built-in (0 MB)",
        notes = "Works 100% offline with zero network calls and exports real WAV clips onto A1.",
    ),
    OpenVoiceModelEntry(
        id = "android-offline-stt",
        name = "Android On-Device Speech-to-Text",
        provider = "Local Device",
        task = "STT",
        languages = "Multi-language (device packs)",
        sizeLabel = "Built-in (0 MB)",
        notes = "Prefers offline speech packs via EXTRA_PREFER_OFFLINE for private caption dictation.",
    ),
    OpenVoiceModelEntry(
        id = "hexgrad/Kokoro-82M",
        name = "Kokoro-82M",
        provider = "HuggingFace / Self-Hosted",
        task = "TTS",
        languages = "EN, ES, FR, HI, IT, JA, PT, ZH",
        sizeLabel = "~310 MB external",
        notes = "Connect your own Kokoro-FastAPI server or HuggingFace token; falls back cleanly to Android TTS.",
    ),
    OpenVoiceModelEntry(
        id = "openai/whisper-large-v3-turbo",
        name = "Whisper Large V3 Turbo",
        provider = "HuggingFace Inference",
        task = "STT",
        languages = "99+ languages",
        sizeLabel = "Remote HF API",
        notes = "High-accuracy multilingual transcription via your personal HuggingFace token.",
    ),
    OpenVoiceModelEntry(
        id = "SWivid/F5-TTS",
        name = "F5-TTS Zero-Shot Voice Clone",
        provider = "HuggingFace / Self-Hosted",
        task = "Voice Clone",
        languages = "EN, ZH, multi-lang community",
        sizeLabel = "~1.2 GB external",
        notes = "Pair with local speaker profiles (pitch, rate, language, reference note) or your own server.",
    ),
    OpenVoiceModelEntry(
        id = "coqui/XTTS-v2",
        name = "XTTS-v2 Multilingual Clone",
        provider = "HuggingFace / Self-Hosted",
        task = "Voice Clone",
        languages = "17 languages",
        sizeLabel = "~1.8 GB external",
        notes = "Optional self-hosted voice cloning endpoint; never bloats your APK size.",
    ),
)

data class TtsSynthResult(
    val ok: Boolean,
    val localUri: String = "",
    val fileName: String = "",
    val estimatedDurationMs: Long = 3500L,
    val engineUsed: String = "Android On-Device TTS",
    val error: String = "",
)

/**
 * Manages real on-device offline TextToSpeech (WAV export + preview + multi-language voices),
 * saved Voice Clone Profiles, real SpeechRecognizer dictation, and optional user-configured
 * Kokoro / HuggingFace Open Model endpoints (no bundled 300MB–1GB weights, no fake audio).
 */
class VoiceAndSpeechEngine(private val context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("veai_voice_profiles_v1", Context.MODE_PRIVATE)
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val initCallbacks = mutableListOf<(Boolean) -> Unit>()

    private var activeRecognizer: SpeechRecognizer? = null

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
        endpointConfig: OpenVoiceEndpointConfig,
    ): TtsSynthResult = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            return@withContext TtsSynthResult(ok = false, error = "Enter voiceover text first.")
        }
        val mediaDir = File(appContext.filesDir, "offline_media").apply { mkdirs() }
        val wordCount = clean.split(Regex("\\s+")).count { it.isNotBlank() }.coerceAtLeast(1)
        val estMs = ((wordCount / (2.4 * profile.rate.coerceIn(0.5f, 2.0f))) * 1000.0).toLong().coerceIn(1500L, 60_000L)

        // 1) Optional self-hosted Kokoro-FastAPI endpoint if user explicitly configured one
        val kokoroUrl = endpointConfig.kokoroBaseUrl.trim().trimEnd('/')
        if (profile.engineId == "kokoro_endpoint" && kokoroUrl.startsWith("http")) {
            val remote = tryKokoroSynthesis(kokoroUrl, clean, profile, mediaDir, estMs)
            if (remote.ok) return@withContext remote
        }

        // 2) Optional HuggingFace Inference endpoint if user configured token & model
        if (profile.engineId == "hf_inference" && endpointConfig.hfApiToken.isNotBlank()) {
            val hfRes = tryHfTtsSynthesis(endpointConfig.hfApiToken.trim(), endpointConfig.hfModelId.trim(), clean, mediaDir, estMs)
            if (hfRes.ok) return@withContext hfRes
        }

        // 3) Primary zero-bloat offline Android TextToSpeech WAV synthesis
        val ready = suspendCancellableCoroutine { cont ->
            ensureTtsReady { ok ->
                if (cont.isActive) cont.resume(ok)
            }
        }
        val engine = tts
        if (!ready || engine == null) {
            return@withContext TtsSynthResult(
                ok = false,
                error = "On-device TTS engine not ready. Check Android Settings > Accessibility > Text-to-speech.",
            )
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
                engineUsed = "Android Offline TTS (${profile.languageTag})",
            )
        } else {
            runCatching { outFile.delete() }
            TtsSynthResult(
                ok = false,
                error = "Offline WAV synthesis failed. Confirm the language pack (${profile.languageTag}) is installed.",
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

    private fun tryKokoroSynthesis(
        baseUrl: String,
        text: String,
        profile: VoiceCloneProfile,
        mediaDir: File,
        estMs: Long,
    ): TtsSynthResult = runCatching {
        val payload = JSONObject()
            .put("model", "kokoro")
            .put("input", text)
            .put("voice", if (profile.styleHint.lowercase().contains("deep")) "am_adam" else "af_heart")
            .put("speed", profile.rate.coerceIn(0.5f, 2.0f).toDouble())
            .put("response_format", "wav")
        val req = Request.Builder()
            .url("$baseUrl/v1/audio/speech")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Kokoro HTTP ${resp.code}")
            val bytes = resp.body?.bytes() ?: error("Empty Kokoro audio")
            val fileName = "kokoro_${System.currentTimeMillis() % 100_000}.wav"
            val out = File(mediaDir, fileName)
            out.writeBytes(bytes)
            TtsSynthResult(
                ok = true,
                localUri = out.toURI().toString(),
                fileName = fileName,
                estimatedDurationMs = estMs,
                engineUsed = "Kokoro Endpoint",
            )
        }
    }.getOrElse {
        TtsSynthResult(ok = false, error = it.message ?: "Kokoro endpoint unreachable")
    }

    private fun tryHfTtsSynthesis(
        token: String,
        modelId: String,
        text: String,
        mediaDir: File,
        estMs: Long,
    ): TtsSynthResult = runCatching {
        val cleanModel = modelId.ifBlank { "hexgrad/Kokoro-82M" }
        val payload = JSONObject().put("inputs", text)
        val req = Request.Builder()
            .url("https://router.huggingface.co/hf-inference/models/$cleanModel")
            .addHeader("Authorization", "Bearer $token")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HuggingFace HTTP ${resp.code}")
            val bytes = resp.body?.bytes() ?: error("Empty HuggingFace audio")
            val ext = if ((resp.header("Content-Type") ?: "").contains("mpeg")) "mp3" else "wav"
            val fileName = "hf_tts_${System.currentTimeMillis() % 100_000}.$ext"
            val out = File(mediaDir, fileName)
            out.writeBytes(bytes)
            TtsSynthResult(
                ok = true,
                localUri = out.toURI().toString(),
                fileName = fileName,
                estimatedDurationMs = estMs,
                engineUsed = "HuggingFace ($cleanModel)",
            )
        }
    }.getOrElse {
        TtsSynthResult(ok = false, error = it.message ?: "HuggingFace endpoint unreachable")
    }

    suspend fun testOpenEndpoint(config: OpenVoiceEndpointConfig): String = withContext(Dispatchers.IO) {
        val kokoro = config.kokoroBaseUrl.trim().trimEnd('/')
        if (kokoro.startsWith("http")) {
            return@withContext runCatching {
                val req = Request.Builder().url("$kokoro/v1/models").get().build()
                http.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) "Kokoro endpoint reachable (HTTP ${resp.code})"
                    else "Kokoro returned HTTP ${resp.code}"
                }
            }.getOrElse { "Kokoro unreachable: ${it.message ?: "check URL"}" }
        }
        val token = config.hfApiToken.trim()
        if (token.isNotEmpty()) {
            return@withContext runCatching {
                val req = Request.Builder()
                    .url("https://huggingface.co/api/whoami-v2")
                    .addHeader("Authorization", "Bearer $token")
                    .get()
                    .build()
                http.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) "HuggingFace token verified"
                    else "HuggingFace returned HTTP ${resp.code}"
                }
            }.getOrElse { "HuggingFace error: ${it.message ?: "network error"}" }
        }
        "Using built-in offline Android TTS & STT (zero external endpoint needed)."
    }

    fun startDictation(
        languageTag: String = "en-US",
        preferOffline: Boolean = true,
        onPartial: (String) -> Unit,
        onFinal: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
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
                    SpeechRecognizer.ERROR_NETWORK -> "Network unavailable for online speech pack."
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
                            engineId = o.optString("engine", "android_tts"),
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
                    .put("engine", p.engineId),
            )
        }
        prefs.edit().putString("profiles_json", arr.toString()).apply()
    }

    fun loadEndpointConfig(): OpenVoiceEndpointConfig = OpenVoiceEndpointConfig(
        kokoroBaseUrl = prefs.getString("kokoro_url", "").orEmpty(),
        hfApiToken = prefs.getString("hf_token", "").orEmpty(),
        hfModelId = prefs.getString("hf_model", "hexgrad/Kokoro-82M").orEmpty(),
    )

    fun saveEndpointConfig(cfg: OpenVoiceEndpointConfig) {
        prefs.edit()
            .putString("kokoro_url", cfg.kokoroBaseUrl.trim())
            .putString("hf_token", cfg.hfApiToken.trim())
            .putString("hf_model", cfg.hfModelId.trim().ifBlank { "hexgrad/Kokoro-82M" })
            .apply()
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
