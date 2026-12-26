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

/**
 * Real offline neural TTS & zero-shot voice cloning bridge powered by the open-source
 * `k2-fsa/sherpa-onnx` Android AAR bundled at build time in `app/libs/sherpa-onnx.aar`
 * (automatically fetched by GitHub Actions — zero HuggingFace tokens or paid APIs required).
 *
 * Uses exact `com.k2fsa.sherpa.onnx` Kotlin API constructors/setters via reflection so
 * lightweight builds without the native AAR still compile and report availability honestly.
 */
object SherpaOnnxRuntimeBridge {
    private const val PKG = "com.k2fsa.sherpa.onnx"
    private val engineMutex = Mutex()

    @Volatile
    private var activeModelKey: String? = null

    @Volatile
    private var activeTtsInstance: Any? = null

    fun isRuntimeBundled(): Boolean = runCatching {
        Class.forName("$PKG.OfflineTts")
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
            onStatus("Extracting neural voice files…")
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
     * (Pocket TTS) directly on-device into [outWavFile].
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
                error = "Model files aren't downloaded yet. Open Voice → Offline Models and tap Download.",
            )

        engineMutex.withLock {
            try {
                val tts = getOrCreateTtsLocked(modelId, resolvedDir)
                val isPocket = modelId.contains("pocket", ignoreCase = true)
                val audioObj = if (isPocket && !referenceSampleUri.isNullOrBlank()) {
                    val decoded = decodeAudioToMonoFloat(context, referenceSampleUri, maxSeconds = 12)
                        ?: return@withContext SherpaSynthOutput(
                            ok = false,
                            error = "Could not decode reference voice sample for offline cloning.",
                        )
                    val genCfg = buildGenerationConfig(
                        speed = speed.coerceIn(0.6f, 1.8f),
                        sid = speakerId.coerceAtLeast(0),
                        refSamples = decoded.samples,
                        refSampleRate = decoded.sampleRate,
                        refText = referenceText,
                        numSteps = 5,
                    )
                    val method = tts.javaClass.methods.firstOrNull {
                        it.name == "generateWithConfig" && it.parameterTypes.size == 2
                    } ?: tts.javaClass.methods.firstOrNull {
                        it.name == "generateWithConfig"
                    } ?: error("Installed sherpa-onnx AAR does not expose generateWithConfig.")
                    if (method.parameterTypes.size == 2) {
                        method.invoke(tts, text, genCfg)
                    } else {
                        method.invoke(tts, text, genCfg, null)
                    }
                } else {
                    val genMethod = tts.javaClass.methods.firstOrNull {
                        it.name == "generate" && it.parameterTypes.size == 3
                    } ?: error("Installed sherpa-onnx AAR does not expose generate(text, sid, speed).")
                    genMethod.invoke(tts, text, speakerId.coerceAtLeast(0), speed.coerceIn(0.5f, 2.0f))
                } ?: error("Offline TTS engine returned null audio.")

                val samples = readProperty(audioObj, "samples") as? FloatArray
                    ?: error("Offline TTS returned invalid PCM samples.")
                val sampleRate = (readProperty(audioObj, "sampleRate") as? Int)?.takeIf { it > 4000 } ?: 24_000
                if (samples.isEmpty()) error("Offline TTS generated empty audio.")

                val saved = runCatching {
                    val saveMethod = audioObj.javaClass.methods.firstOrNull { it.name == "save" && it.parameterTypes.size == 1 }
                    (saveMethod?.invoke(audioObj, outWavFile.absolutePath) as? Boolean) == true &&
                        outWavFile.exists() && outWavFile.length() > 44L
                }.getOrDefault(false)
                if (!saved) {
                    writePcm16Wav(outWavFile, samples, sampleRate)
                }

                val durationMs = ((samples.size.toLong() * 1000L) / sampleRate.toLong()).coerceAtLeast(300L)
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

    fun release() {
        val inst = activeTtsInstance
        activeTtsInstance = null
        activeModelKey = null
        if (inst != null) {
            runCatching {
                inst.javaClass.methods.firstOrNull { it.name == "release" && it.parameterTypes.isEmpty() }?.invoke(inst)
            }
        }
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
