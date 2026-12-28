package com.example.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class SherpaSynthOutput(
    val ok: Boolean,
    val outputFile: File? = null,
    val sampleRate: Int = 24_000,
    val durationMs: Long = 0L,
    val error: String = "",
)

data class DecodedMonoAudio(
    val samples: FloatArray,
    val sampleRate: Int,
)

data class TranscribedSegment(
    val startSec: Float,
    val endSec: Float,
    val text: String,
)

data class WhisperTranscribeOutput(
    val ok: Boolean,
    val segments: List<TranscribedSegment> = emptyList(),
    val fullText: String = "",
    val speechSeconds: Float = 0f,
    val error: String = "",
)

private data class SpeechSpan(val startSample: Int, val endSample: Int) {
    val length: Int get() = (endSample - startSample).coerceAtLeast(0)
}

/**
 * Real offline neural TTS, zero-shot voice cloning, and Whisper STT bridge powered by the
 * open-source `k2-fsa/sherpa-onnx` Android AAR bundled at build time in `app/libs/sherpa-onnx.aar`
 * (automatically fetched by GitHub Actions — zero HuggingFace tokens or paid APIs required).
 *
 * Uses exact `com.k2fsa.sherpa.onnx` Kotlin API constructors/setters via reflection so
 * lightweight builds without the native AAR still compile and report availability honestly.
 */
object SherpaOnnxRuntimeBridge {
    private const val PKG = "com.k2fsa.sherpa.onnx"
    private const val TARGET_CLONE_LUFS = -27.0f
    private const val CHUNK_MAX_CHARS = 250
    private const val CHUNK_GAP_SECONDS = 0.25f
    const val MIN_CLONE_REFERENCE_SECONDS = 5.0f
    private const val WHISPER_SAMPLE_RATE = 16_000

    private val engineMutex = Mutex()
    private val asrMutex = Mutex()

    @Volatile
    private var activeModelKey: String? = null

    @Volatile
    private var activeTtsInstance: Any? = null

    @Volatile
    private var activeAsrKey: String? = null

    @Volatile
    private var activeAsrInstance: Any? = null

    fun isRuntimeBundled(): Boolean = runCatching {
        Class.forName("$PKG.OfflineTts")
        true
    }.getOrDefault(false)

    fun isAsrRuntimeBundled(): Boolean = runCatching {
        Class.forName("$PKG.OfflineRecognizer")
        true
    }.getOrDefault(false)

    /**
     * Resolves the extracted model root folder (handles `.tar.bz2` archives that wrap files
     * inside a single top-level directory).
     */
    fun resolveExtractedModelDir(baseDir: File): File? {
        if (!baseDir.exists() || !baseDir.isDirectory) return null
        if (hasModelWeights(baseDir)) return baseDir
        val children = baseDir.listFiles()?.filter { it.isDirectory }.orEmpty()
        return children.firstOrNull { hasModelWeights(it) }
    }

    fun hasModelWeights(dir: File): Boolean {
        if (!dir.exists() || !dir.isDirectory) return false
        val files = dir.listFiles() ?: return false
        return files.any { it.isFile && it.name.endsWith(".onnx", ignoreCase = true) && it.length() > 10_000L }
    }

    fun directorySizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    /**
     * Concat-style punctuation normalizer (`chatterbox.rs::punc_norm`):
     * capitalizes start, collapses spaces, swaps smart quotes/dashes/ellipses/colons to plain
     * punctuation, and guarantees a terminal mark so neural TTS stops cleanly without babbling.
     */
    fun normalizeSpeechText(raw: String): String {
        var text = raw.trim().replace(Regex("\\s+"), " ")
        if (text.isEmpty()) return ""
        if (text[0].isLowerCase()) {
            text = text[0].uppercaseChar() + text.substring(1)
        }
        val replacements = listOf(
            "…" to ", ",
            ":" to ",",
            "—" to "-",
            "–" to "-",
            " ," to ",",
            "“" to "\"",
            "”" to "\"",
            "‘" to "'",
            "’" to "'",
        )
        for ((from, to) in replacements) {
            text = text.replace(from, to)
        }
        text = text.replace(Regex("\\s+"), " ").trim()
        val endsCleanly = text.isNotEmpty() && text.last() in charArrayOf('.', '!', '?', '-', ',')
        return if (endsCleanly) text else "$text."
    }

    /**
     * Concat-style sentence chunker (`chatterbox.rs::chunks`): groups sentences up to [maxChars]
     * without breaking inside numbers (e.g. "2.5") or words.
     */
    fun splitIntoSpeechChunks(raw: String, maxChars: Int = CHUNK_MAX_CHARS): List<String> {
        val text = raw.trim()
        if (text.isEmpty()) return emptyList()
        val sentences = mutableListOf<String>()
        val cur = StringBuilder()
        for (i in text.indices) {
            val c = text[i]
            cur.append(c)
            val next = if (i + 1 < text.length) text[i + 1] else null
            val ends = c == '\n' ||
                (c in charArrayOf('.', '!', '?', '。', '！', '？') && (next == null || next.isWhitespace()))
            if (ends) {
                val s = cur.toString().replace(Regex("\\s+"), " ").trim()
                if (s.isNotEmpty()) sentences.add(s)
                cur.clear()
            }
        }
        val rem = cur.toString().replace(Regex("\\s+"), " ").trim()
        if (rem.isNotEmpty()) sentences.add(rem)

        val chunks = mutableListOf<String>()
        for (sentence in sentences) {
            if (sentence.length > maxChars) {
                // Hard-wrap oversized single sentences on spaces
                var rest = sentence
                while (rest.length > maxChars) {
                    val cut = rest.lastIndexOf(' ', maxChars).takeIf { it > 16 } ?: maxChars
                    chunks.add(rest.substring(0, cut).trim())
                    rest = rest.substring(cut).trim()
                }
                if (rest.isNotEmpty()) chunks.add(rest)
            } else {
                val lastIdx = chunks.lastIndex
                if (lastIdx >= 0 && chunks[lastIdx].length + 1 + sentence.length <= maxChars) {
                    chunks[lastIdx] = "${chunks[lastIdx]} $sentence"
                } else {
                    chunks.add(sentence)
                }
            }
        }
        return chunks
    }

    /**
     * Brings a reference voice sample to ~-27 dB RMS (matching Concat `chatterbox.rs::norm_loudness`)
     * without amplifying pure silence into hiss.
     */
    fun normalizeLoudness(samples: FloatArray, targetDb: Float = TARGET_CLONE_LUFS): FloatArray {
        if (samples.isEmpty()) return samples
        var sumSq = 0.0
        for (s in samples) sumSq += (s * s)
        val rms = kotlin.math.sqrt(sumSq / samples.size).toFloat()
        if (rms <= 1e-5f) return samples
        val loudnessDb = 20f * kotlin.math.log10(rms)
        val gainDb = (targetDb - loudnessDb).coerceIn(-24f, 24f)
        val gain = Math.pow(10.0, (gainDb / 20.0)).toFloat()
        if (!gain.isFinite() || gain <= 0f) return samples
        return FloatArray(samples.size) { i -> (samples[i] * gain).coerceIn(-1f, 1f) }
    }

    /**
     * Safely extracts a `.tar.bz2` model bundle directly on-device with zip-slip protection.
     */
    suspend fun extractTarBz2(
        archiveFile: File,
        targetDir: File,
        onStatus: (String) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (!targetDir.exists()) targetDir.mkdirs()
            val canonicalTarget = targetDir.canonicalPath + File.separator
            onStatus("Extracting neural model files…")
            var extractedCount = 0
            FileInputStream(archiveFile).use { fis ->
                BufferedInputStream(fis, 64 * 1024).use { bis ->
                    BZip2CompressorInputStream(bis, true).use { bz2 ->
                        TarArchiveInputStream(bz2).use { tar ->
                            while (true) {
                                val entry: TarArchiveEntry = tar.nextEntry ?: break
                                val outFile = File(targetDir, entry.name)
                                val canonicalOut = outFile.canonicalPath
                                if (!canonicalOut.startsWith(canonicalTarget) && canonicalOut != targetDir.canonicalPath) {
                                    throw SecurityException("Blocked unsafe archive path: ${entry.name}")
                                }
                                if (entry.isDirectory) {
                                    outFile.mkdirs()
                                } else {
                                    outFile.parentFile?.mkdirs()
                                    FileOutputStream(outFile).use { fos ->
                                        val buf = ByteArray(32 * 1024)
                                        while (true) {
                                            val n = tar.read(buf)
                                            if (n <= 0) break
                                            fos.write(buf, 0, n)
                                        }
                                    }
                                    extractedCount++
                                    if (extractedCount % 25 == 0) {
                                        onStatus("Extracting model files ($extractedCount)…")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            resolveExtractedModelDir(targetDir)
                ?: error("Archive extracted, but no ONNX model weights were found.")
        }
    }

    /**
     * Generates real offline neural speech (Kokoro-82M, Piper/VITS) or zero-shot cloned speech
     * (Pocket TTS) directly on-device into [outWavFile], with Concat-style text normalization,
     * sentence chunking, 0.25s inter-chunk pause gaps, and reference loudness normalization.
     */
    suspend fun synthesizeOffline(
        context: Context,
        modelId: String,
        modelDir: File,
        text: String,
        speakerId: Int,
        speed: Float,
        referenceSampleUri: String? = null,
        referenceText: String? = null,
        outWavFile: File,
        onChunkProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): SherpaSynthOutput = withContext(Dispatchers.IO) {
        if (!isRuntimeBundled()) {
            return@withContext SherpaSynthOutput(
                ok = false,
                error = "Native offline runtime (sherpa-onnx) isn't bundled in this preview APK. Install the GitHub Actions APK build for 100% free offline neural voices & voice cloning, or switch to Google/Android TTS.",
            )
        }
        val resolvedDir = resolveExtractedModelDir(modelDir)
            ?: return@withContext SherpaSynthOutput(
                ok = false,
                error = "Model files aren't downloaded yet. Open Voice → Models and tap Download.",
            )

        val normalized = normalizeSpeechText(text)
        val chunks = splitIntoSpeechChunks(normalized, CHUNK_MAX_CHARS)
        if (chunks.isEmpty()) {
            return@withContext SherpaSynthOutput(ok = false, error = "Enter voiceover text first.")
        }

        engineMutex.withLock {
            try {
                val tts = getOrCreateTtsLocked(modelId, resolvedDir)
                val isPocket = modelId.contains("pocket", ignoreCase = true)

                val genCfg = if (isPocket && !referenceSampleUri.isNullOrBlank()) {
                    val decoded = decodeAudioToMonoFloat(context, referenceSampleUri, maxSeconds = 12)
                        ?: return@withContext SherpaSynthOutput(
                            ok = false,
                            error = "Could not decode reference voice sample for offline cloning.",
                        )
                    val refSec = decoded.samples.size.toFloat() / decoded.sampleRate.coerceAtLeast(1)
                    if (refSec < 2.0f) {
                        return@withContext SherpaSynthOutput(
                            ok = false,
                            error = String.format(java.util.Locale.US, "Voice sample is too short (%.1fs). Record or pick at least 5 seconds of clear speech.", refSec),
                        )
                    }
                    var peak = 0f
                    for (s in decoded.samples) {
                        val a = kotlin.math.abs(s)
                        if (a > peak) peak = a
                    }
                    if (peak < 0.01f) {
                        return@withContext SherpaSynthOutput(
                            ok = false,
                            error = "Voice sample is nearly silent — pick or record clearer speech.",
                        )
                    }
                    val normedRef = normalizeLoudness(decoded.samples, TARGET_CLONE_LUFS)
                    buildGenerationConfig(
                        speed = speed.coerceIn(0.6f, 1.8f),
                        sid = speakerId.coerceAtLeast(0),
                        refSamples = normedRef,
                        refSampleRate = decoded.sampleRate,
                        refText = referenceText,
                        numSteps = 5,
                    )
                } else {
                    null
                }

                val combined = mutableListOf<Float>()
                var sampleRate = 24_000
                chunks.forEachIndexed { idx, chunk ->
                    onChunkProgress(idx, chunks.size)
                    val audioObj = if (genCfg != null) {
                        val method = tts.javaClass.methods.firstOrNull {
                            it.name == "generateWithConfig" && it.parameterTypes.size == 2
                        } ?: tts.javaClass.methods.firstOrNull {
                            it.name == "generateWithConfig"
                        } ?: error("Installed sherpa-onnx AAR does not expose generateWithConfig.")
                        if (method.parameterTypes.size == 2) {
                            method.invoke(tts, chunk, genCfg)
                        } else {
                            method.invoke(tts, chunk, genCfg, null)
                        }
                    } else {
                        val genMethod = tts.javaClass.methods.firstOrNull {
                            it.name == "generate" && it.parameterTypes.size == 3
                        } ?: error("Installed sherpa-onnx AAR does not expose generate(text, sid, speed).")
                        genMethod.invoke(tts, chunk, speakerId.coerceAtLeast(0), speed.coerceIn(0.5f, 2.0f))
                    } ?: error("Offline TTS engine returned null audio.")

                    val chunkSamples = readProperty(audioObj, "samples") as? FloatArray
                        ?: error("Offline TTS returned invalid PCM samples.")
                    sampleRate = (readProperty(audioObj, "sampleRate") as? Int)?.takeIf { it > 4000 } ?: sampleRate
                    if (chunkSamples.isNotEmpty()) {
                        if (combined.isNotEmpty()) {
                            val gapSamples = (sampleRate * CHUNK_GAP_SECONDS).toInt()
                            repeat(gapSamples) { combined.add(0f) }
                        }
                        for (s in chunkSamples) combined.add(s)
                    }
                    onChunkProgress(idx + 1, chunks.size)
                }

                if (combined.isEmpty()) error("Offline TTS generated empty audio.")
                val finalSamples = combined.toFloatArray()
                // Trim gentle clicks at start/end
                val fadeN = (sampleRate * 0.01f).toInt().coerceAtMost(finalSamples.size / 4)
                for (i in 0 until fadeN) {
                    val g = i.toFloat() / fadeN.coerceAtLeast(1)
                    finalSamples[i] *= g
                    finalSamples[finalSamples.size - 1 - i] *= g
                }
                writePcm16Wav(outWavFile, finalSamples, sampleRate)

                val durationMs = ((finalSamples.size.toLong() * 1000L) / sampleRate.toLong()).coerceAtLeast(300L)
                SherpaSynthOutput(
                    ok = true,
                    outputFile = outWavFile,
                    sampleRate = sampleRate,
                    durationMs = durationMs,
                )
            } catch (t: Throwable) {
                val root = t.cause ?: t
                SherpaSynthOutput(
                    ok = false,
                    error = "Offline neural TTS failed: ${root.message ?: root.javaClass.simpleName}",
                )
            }
        }
    }

    /**
     * Real offline Whisper transcription via `sherpa-onnx` `OfflineRecognizer`, with energy-based
     * VAD speech-reel extraction and Concat-style hallucination/loop pruning.
     */
    suspend fun transcribeOfflineWhisper(
        context: Context,
        modelDir: File,
        mediaUri: String,
        languageCode: String = "en",
        onStatus: (String) -> Unit = {},
    ): WhisperTranscribeOutput = withContext(Dispatchers.IO) {
        if (!isAsrRuntimeBundled()) {
            return@withContext WhisperTranscribeOutput(
                ok = false,
                error = "Native offline Whisper runtime (sherpa-onnx) isn't bundled in this preview APK. Install the GitHub Actions APK for offline file transcription, or use live Mic Dictate.",
            )
        }
        val resolvedDir = resolveExtractedModelDir(modelDir)
            ?: return@withContext WhisperTranscribeOutput(
                ok = false,
                error = "Whisper model isn't downloaded yet. Open Voice → Models and download Whisper Tiny or Base.",
            )

        onStatus("Decoding audio to 16 kHz mono…")
        val decoded = decodeAudioToMonoFloat(context, mediaUri, maxSeconds = 600)
            ?: return@withContext WhisperTranscribeOutput(
                ok = false,
                error = "Could not read audio track from this file.",
            )
        val mono16k = resampleToRate(decoded.samples, decoded.sampleRate, WHISPER_SAMPLE_RATE)
        val spans = detectSpeechSpans(mono16k, WHISPER_SAMPLE_RATE)
        if (spans.isEmpty()) {
            return@withContext WhisperTranscribeOutput(
                ok = true,
                segments = emptyList(),
                fullText = "",
                speechSeconds = 0f,
            )
        }

        val totalSpeechSamples = spans.sumOf { it.length }
        val speechSec = totalSpeechSamples.toFloat() / WHISPER_SAMPLE_RATE.toFloat()
        onStatus(String.format(java.util.Locale.US, "Transcribing %.1fs of speech across %d segments…", speechSec, spans.size))

        asrMutex.withLock {
            try {
                val lang = languageCode.substringBefore('-').lowercase(java.util.Locale.US).ifBlank { "en" }
                val recognizer = getOrCreateWhisperLocked(resolvedDir, lang)
                val segments = mutableListOf<TranscribedSegment>()

                val createStream = recognizer.javaClass.methods.firstOrNull {
                    it.name == "createStream" && it.parameterTypes.isEmpty()
                } ?: error("sherpa-onnx OfflineRecognizer.createStream() missing.")
                val decodeMethod = recognizer.javaClass.methods.firstOrNull {
                    it.name == "decode" && it.parameterTypes.size == 1
                } ?: error("sherpa-onnx OfflineRecognizer.decode(stream) missing.")
                val getResultMethod = recognizer.javaClass.methods.firstOrNull {
                    it.name == "getResult" && it.parameterTypes.size == 1
                } ?: error("sherpa-onnx OfflineRecognizer.getResult(stream) missing.")

                for ((idx, span) in spans.withIndex()) {
                    val startSample = span.startSample
                    val endSample = span.endSample
                    // Break long speech runs into ≤ 25s windows so Whisper stays accurate
                    val maxWin = WHISPER_SAMPLE_RATE * 25
                    var cursor = startSample
                    while (cursor < endSample) {
                        val winEnd = (cursor + maxWin).coerceAtMost(endSample)
                        val chunk = mono16k.copyOfRange(cursor, winEnd)
                        val stream = createStream.invoke(recognizer)
                        val accept = stream.javaClass.methods.firstOrNull {
                            it.name == "acceptWaveform" && it.parameterTypes.size == 2
                        } ?: error("OfflineStream.acceptWaveform missing.")
                        accept.invoke(stream, chunk, WHISPER_SAMPLE_RATE)
                        decodeMethod.invoke(recognizer, stream)
                        val res = getResultMethod.invoke(recognizer, stream)
                        val rawTxt = (readProperty(res, "text") as? String).orEmpty().trim()
                        runCatching {
                            stream.javaClass.methods.firstOrNull { it.name == "release" && it.parameterTypes.isEmpty() }?.invoke(stream)
                        }
                        val cleaned = unloopTranscript(rawTxt)
                        if (isValidCaptionSegment(cleaned)) {
                            val sSec = cursor.toFloat() / WHISPER_SAMPLE_RATE
                            val eSec = (winEnd.toFloat() / WHISPER_SAMPLE_RATE).coerceAtLeast(sSec + 0.6f)
                            segments.add(TranscribedSegment(sSec, eSec, cleaned))
                        }
                        cursor = winEnd
                    }
                    if (spans.size > 2) {
                        onStatus("Transcribed ${idx + 1}/${spans.size} speech segments…")
                    }
                }

                val deduped = dropRepeatedSegments(segments)
                val fullText = deduped.joinToString("\n") { it.text }
                WhisperTranscribeOutput(
                    ok = true,
                    segments = deduped,
                    fullText = fullText,
                    speechSeconds = speechSec,
                )
            } catch (t: Throwable) {
                val root = t.cause ?: t
                WhisperTranscribeOutput(
                    ok = false,
                    error = "Offline Whisper failed: ${root.message ?: root.javaClass.simpleName}",
                )
            }
        }
    }

    private fun getOrCreateWhisperLocked(modelDir: File, language: String): Any {
        val key = "${modelDir.absolutePath}::$language"
        val existing = activeAsrInstance
        if (existing != null && activeAsrKey == key) return existing
        releaseAsr()

        val files = modelDir.listFiles().orEmpty()
        val encoder = files.firstOrNull { it.name.contains("encoder", true) && it.name.endsWith(".onnx", true) }?.absolutePath
            ?: error("Whisper encoder .onnx not found in ${modelDir.name}")
        val decoder = files.firstOrNull { it.name.contains("decoder", true) && it.name.endsWith(".onnx", true) }?.absolutePath
            ?: error("Whisper decoder .onnx not found in ${modelDir.name}")
        val tokens = files.firstOrNull { it.name.contains("tokens", true) && it.name.endsWith(".txt", true) }?.absolutePath
            ?: error("Whisper tokens.txt not found in ${modelDir.name}")

        val clsWhisper = Class.forName("$PKG.OfflineWhisperModelConfig")
        val whisperCfg = clsWhisper.getDeclaredConstructor().newInstance()
        setField(whisperCfg, "encoder", encoder)
        setField(whisperCfg, "decoder", decoder)
        setField(whisperCfg, "language", language)
        setField(whisperCfg, "task", "transcribe")

        val clsModel = Class.forName("$PKG.OfflineModelConfig")
        val modelCfg = clsModel.getDeclaredConstructor().newInstance()
        setField(modelCfg, "whisper", whisperCfg)
        setField(modelCfg, "tokens", tokens)
        setField(modelCfg, "numThreads", Runtime.getRuntime().availableProcessors().coerceIn(2, 4))
        setField(modelCfg, "provider", "cpu")
        setField(modelCfg, "debug", false)

        val clsRecCfg = Class.forName("$PKG.OfflineRecognizerConfig")
        val recCfg = clsRecCfg.getDeclaredConstructor().newInstance()
        setField(recCfg, "modelConfig", modelCfg)

        val clsRec = Class.forName("$PKG.OfflineRecognizer")
        val ctor = clsRec.constructors.firstOrNull { it.parameterTypes.size == 2 }
            ?: error("Unsupported OfflineRecognizer constructor signature.")
        val instance = ctor.newInstance(null, recCfg)
        activeAsrInstance = instance
        activeAsrKey = key
        return instance
    }

    /** Concat-style `keep_segment`: drops `[Music]`, `(applause)`, `♪`, and empty/symbol-only lines. */
    private fun isValidCaptionSegment(text: String): Boolean {
        val t = text.trim()
        if (t.isEmpty()) return false
        val isStageDir = (t.startsWith('[') && t.endsWith(']')) || (t.startsWith('(') && t.endsWith(')'))
        if (isStageDir) return false
        return t.any { it.isLetterOrDigit() }
    }

    /** Removes obvious Whisper phrase repetition loops (e.g., "thank you thank you thank you"). */
    private fun unloopTranscript(text: String): String {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.size < 6) return text.trim()
        val out = mutableListOf<String>()
        var i = 0
        while (i < words.size) {
            var matchedLoop = false
            for (n in 1..4) {
                if (i + n * 3 <= words.size) {
                    val unit = words.subList(i, i + n).joinToString(" ").lowercase(java.util.Locale.US)
                    var repeats = 1
                    while (i + (repeats + 1) * n <= words.size &&
                        words.subList(i + repeats * n, i + (repeats + 1) * n).joinToString(" ").lowercase(java.util.Locale.US) == unit
                    ) {
                        repeats++
                    }
                    if (repeats >= 3) {
                        out.addAll(words.subList(i, i + n))
                        i += repeats * n
                        matchedLoop = true
                        break
                    }
                }
            }
            if (!matchedLoop) {
                out.add(words[i])
                i++
            }
        }
        return out.joinToString(" ").trim()
    }

    private fun dropRepeatedSegments(segments: List<TranscribedSegment>): List<TranscribedSegment> {
        val out = mutableListOf<TranscribedSegment>()
        for (seg in segments) {
            val prev = out.lastOrNull()
            if (prev != null && prev.text.equals(seg.text, ignoreCase = true)) continue
            out.add(seg)
        }
        return out
    }

    /**
     * Energy-based Voice Activity Detection (matches Concat's `SpeechReel::cut` behavior):
     * isolates voiced spans with 200ms padding and merges brief pauses < 450ms so Whisper
     * skips silence/music beds where it otherwise hallucinates "Thanks for watching".
     */
    private fun detectSpeechSpans(mono: FloatArray, sampleRate: Int): List<SpeechSpan> {
        val frameSize = (sampleRate * 0.03f).toInt().coerceAtLeast(160) // 30ms frames
        val nFrames = mono.size / frameSize
        if (nFrames == 0) return emptyList()
        val rmsList = FloatArray(nFrames)
        for (f in 0 until nFrames) {
            var sumSq = 0.0
            val base = f * frameSize
            for (j in 0 until frameSize) {
                val s = mono[base + j]
                sumSq += s * s
            }
            rmsList[f] = kotlin.math.sqrt(sumSq / frameSize).toFloat()
        }
        val sorted = rmsList.sortedArray()
        val loudBar = sorted[(sorted.size * 0.92f).toInt().coerceIn(0, sorted.lastIndex)]
        val floor = maxOf(0.008f, loudBar * 0.11f)

        val padFrames = (0.20f / 0.03f).toInt()
        val mergeGapFrames = (0.45f / 0.03f).toInt()
        val minSpeechFrames = (0.24f / 0.03f).toInt()

        val raw = mutableListOf<IntRange>()
        var inSpeech = false
        var startF = 0
        for (f in 0 until nFrames) {
            val active = rmsList[f] >= floor
            if (active && !inSpeech) {
                inSpeech = true
                startF = (f - padFrames).coerceAtLeast(0)
            } else if (!active && inSpeech) {
                inSpeech = false
                val endF = (f + padFrames).coerceAtMost(nFrames)
                if (endF - startF >= minSpeechFrames) raw.add(startF until endF)
            }
        }
        if (inSpeech) {
            val endF = nFrames
            if (endF - startF >= minSpeechFrames) raw.add(startF until endF)
        }
        if (raw.isEmpty()) return emptyList()

        val merged = mutableListOf<SpeechSpan>()
        var curStart = raw[0].first
        var curEnd = raw[0].last + 1
        for (i in 1 until raw.size) {
            val r = raw[i]
            if (r.first - curEnd <= mergeGapFrames) {
                curEnd = maxOf(curEnd, r.last + 1)
            } else {
                merged.add(SpeechSpan(curStart * frameSize, (curEnd * frameSize).coerceAtMost(mono.size)))
                curStart = r.first
                curEnd = r.last + 1
            }
        }
        merged.add(SpeechSpan(curStart * frameSize, (curEnd * frameSize).coerceAtMost(mono.size)))
        return merged
    }

    private fun resampleToRate(samples: FloatArray, srcRate: Int, dstRate: Int): FloatArray {
        if (srcRate == dstRate || samples.isEmpty()) return samples
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = (samples.size / ratio).toInt().coerceAtLeast(1)
        return FloatArray(outLen) { i ->
            val srcPos = i * ratio
            val idx0 = srcPos.toInt().coerceIn(0, samples.lastIndex)
            val idx1 = (idx0 + 1).coerceIn(0, samples.lastIndex)
            val frac = (srcPos - idx0).toFloat()
            samples[idx0] * (1f - frac) + samples[idx1] * frac
        }
    }

    fun releaseAsr() {
        val inst = activeAsrInstance
        activeAsrInstance = null
        activeAsrKey = null
        if (inst != null) {
            runCatching {
                inst.javaClass.methods.firstOrNull { it.name == "release" && it.parameterTypes.isEmpty() }?.invoke(inst)
            }
        }
    }

    fun release() {
        val inst = activeTtsInstance
        activeTtsInstance = null
        activeModelKey = null
        if (inst != null) {
            runCatching {
                inst.javaClass.methods.firstOrNull { it.name == "release" && it.parameterTypes.isEmpty() }?.invoke(inst)
            }
        }
        releaseAsr()
    }

    private fun getOrCreateTtsLocked(modelId: String, modelDir: File): Any {
        val key = "$modelId::${modelDir.absolutePath}"
        val existing = activeTtsInstance
        if (existing != null && activeModelKey == key) return existing
        release()

        val clsModelCfg = Class.forName("$PKG.OfflineTtsModelConfig")
        val modelCfg = clsModelCfg.getDeclaredConstructor().newInstance()

        when {
            modelId.contains("pocket", ignoreCase = true) -> {
                val clsPocket = Class.forName("$PKG.OfflineTtsPocketModelConfig")
                val pocket = clsPocket.getDeclaredConstructor().newInstance()
                setField(pocket, "lmFlow", findFile(modelDir, "lm_flow.int8.onnx", "lm_flow.onnx"))
                setField(pocket, "lmMain", findFile(modelDir, "lm_main.int8.onnx", "lm_main.onnx"))
                setField(pocket, "encoder", findFile(modelDir, "encoder.onnx", "encoder.int8.onnx"))
                setField(pocket, "decoder", findFile(modelDir, "decoder.int8.onnx", "decoder.onnx"))
                setField(pocket, "textConditioner", findFile(modelDir, "text_conditioner.onnx"))
                setField(pocket, "vocabJson", findFile(modelDir, "vocab.json"))
                setField(pocket, "tokenScoresJson", findFile(modelDir, "token_scores.json"))
                setField(modelCfg, "pocket", pocket)
            }
            modelId.contains("kokoro", ignoreCase = true) -> {
                val clsKokoro = Class.forName("$PKG.OfflineTtsKokoroModelConfig")
                val kokoro = clsKokoro.getDeclaredConstructor().newInstance()
                setField(kokoro, "model", findFile(modelDir, "model.int8.onnx", "model.onnx"))
                setField(kokoro, "voices", findFile(modelDir, "voices.bin"))
                setField(kokoro, "tokens", findFile(modelDir, "tokens.txt"))
                setField(kokoro, "dataDir", findDir(modelDir, "espeak-ng-data"))
                val lex = findOptionalFile(modelDir, "lexicon-us-en.txt", "lexicon.txt")
                if (lex.isNotBlank()) setField(kokoro, "lexicon", lex)
                setField(modelCfg, "kokoro", kokoro)
            }
            else -> {
                val clsVits = Class.forName("$PKG.OfflineTtsVitsModelConfig")
                val vits = clsVits.getDeclaredConstructor().newInstance()
                val onnx = modelDir.listFiles()?.firstOrNull {
                    it.isFile && it.name.endsWith(".onnx", ignoreCase = true)
                }?.absolutePath.orEmpty()
                setField(vits, "model", onnx)
                setField(vits, "tokens", findFile(modelDir, "tokens.txt"))
                setField(vits, "dataDir", findDir(modelDir, "espeak-ng-data"))
                val lex = findOptionalFile(modelDir, "lexicon.txt")
                if (lex.isNotBlank()) setField(vits, "lexicon", lex)
                setField(modelCfg, "vits", vits)
            }
        }

        val cores = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        setField(modelCfg, "numThreads", cores)
        setField(modelCfg, "provider", "cpu")
        setField(modelCfg, "debug", false)

        val clsTtsCfg = Class.forName("$PKG.OfflineTtsConfig")
        val ttsCfg = clsTtsCfg.getDeclaredConstructor().newInstance()
        setField(ttsCfg, "model", modelCfg)

        val clsTts = Class.forName("$PKG.OfflineTts")
        val ctor = clsTts.constructors.firstOrNull { it.parameterTypes.size == 2 }
            ?: error("Unsupported OfflineTts constructor signature.")
        val instance = ctor.newInstance(null, ttsCfg)
        activeTtsInstance = instance
        activeModelKey = key
        return instance
    }

    private fun buildGenerationConfig(
        speed: Float,
        sid: Int,
        refSamples: FloatArray,
        refSampleRate: Int,
        refText: String?,
        numSteps: Int,
    ): Any {
        val cls = Class.forName("$PKG.GenerationConfig")
        val cfg = cls.getDeclaredConstructor().newInstance()
        setField(cfg, "speed", speed)
        setField(cfg, "sid", sid)
        setField(cfg, "referenceAudio", refSamples)
        setField(cfg, "referenceSampleRate", refSampleRate)
        if (!refText.isNullOrBlank()) setField(cfg, "referenceText", refText)
        setField(cfg, "numSteps", numSteps)
        return cfg
    }

    private fun setField(target: Any, name: String, value: Any?) {
        val cap = name.replaceFirstChar { it.uppercaseChar() }
        val setter = target.javaClass.methods.firstOrNull {
            it.name == "set$cap" && it.parameterTypes.size == 1
        }
        if (setter != null) {
            setter.invoke(target, value)
            return
        }
        val field = runCatching { target.javaClass.getDeclaredField(name) }.getOrNull() ?: return
        field.isAccessible = true
        field.set(target, value)
    }

    private fun readProperty(target: Any, name: String): Any? {
        val cap = name.replaceFirstChar { it.uppercaseChar() }
        val getter = target.javaClass.methods.firstOrNull {
            it.name == "get$cap" && it.parameterTypes.isEmpty()
        }
        if (getter != null) return getter.invoke(target)
        val field = runCatching { target.javaClass.getDeclaredField(name) }.getOrNull() ?: return null
        field.isAccessible = true
        return field.get(target)
    }

    private fun findFile(dir: File, vararg candidates: String): String {
        for (c in candidates) {
            val f = File(dir, c)
            if (f.exists() && f.isFile) return f.absolutePath
        }
        return File(dir, candidates.first()).absolutePath
    }

    private fun findOptionalFile(dir: File, vararg candidates: String): String {
        for (c in candidates) {
            val f = File(dir, c)
            if (f.exists() && f.isFile) return f.absolutePath
        }
        return ""
    }

    private fun findDir(dir: File, name: String): String {
        val d = File(dir, name)
        return if (d.exists() && d.isDirectory) d.absolutePath else ""
    }

    /**
     * Decodes a local/content audio URI into mono normalized PCM float samples (-1f..1f)
     * for offline zero-shot voice cloning (Pocket TTS).
     */
    fun decodeAudioToMonoFloat(context: Context, uriString: String, maxSeconds: Int = 12): DecodedMonoAudio? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file" || uriString.startsWith("/")) {
                extractor.setDataSource(uri.path ?: uriString)
            } else {
                extractor.setDataSource(context.applicationContext, uri, null)
            }
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                if (f.getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")) {
                    audioTrack = i
                    format = f
                    break
                }
            }
            if (audioTrack < 0 || format == null) return null
            extractor.selectTrack(audioTrack)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var sr = format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            var ch = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else {
                1
            }
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val maxSamples = sr * maxSeconds.coerceIn(3, 20)
            val out = FloatArray(maxSamples)
            var count = 0
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var loops = 0
            while (!outputDone && count < maxSamples && loops < 1200) {
                loops++
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                        val n = if (buf != null) extractor.readSampleData(buf, 0) else -1
                        if (n < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, n, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val of = codec.outputFormat
                    if (of.containsKey(MediaFormat.KEY_SAMPLE_RATE)) sr = of.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
                    if (of.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) ch = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                } else if (outIdx >= 0) {
                    val ob = codec.getOutputBuffer(outIdx)
                    if (ob != null && info.size > 0) {
                        ob.position(info.offset)
                        ob.limit(info.offset + info.size)
                        val sb = ob.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        while (sb.remaining() >= ch && count < maxSamples) {
                            var s = 0f
                            for (c in 0 until ch) s += sb.get() / 32768f
                            out[count++] = (s / ch).coerceIn(-1f, 1f)
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                }
            }
            if (count < sr / 3) return null
            DecodedMonoAudio(samples = out.copyOf(count), sampleRate = sr)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun writePcm16Wav(outFile: File, samples: FloatArray, sampleRate: Int) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + dataSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(1) // PCM
        header.putShort(1) // Mono
        header.putInt(sampleRate)
        header.putInt(sampleRate * 2)
        header.putShort(2)
        header.putShort(16)
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize)
        FileOutputStream(outFile).use { fos ->
            fos.write(header.array())
            val buf = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (s in samples) {
                val pcm = (s.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                buf.putShort(pcm)
            }
            fos.write(buf.array())
        }
        // Sanity check length
        RandomAccessFile(outFile, "r").use { raf ->
            if (raf.length() <= 44L) error("Failed to write WAV output.")
        }
    }
}
