package com.example.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Clean 24 kHz mono voice-sample extractor & Concat-style densest speech-window finder.
 *
 * Scans 20ms RMS frames, takes the 95th percentile frame energy as the speaker's "loud" level
 * (immune to isolated clicks or coughs), classifies speech frames at >=10% of that bar, and
 * uses running prefix sums to select the optimal 12-second speech window (skipping silence,
 * intros, and trailing pauses automatically).
 */
object VoiceSampleWindowHelper {

    const val TARGET_SAMPLE_RATE = 24_000
    const val WINDOW_SECONDS = 12f
    private const val FRAME_MS = 20

    data class TrimmedSampleResult(
        val wavFile: File,
        val startOffsetSec: Float,
        val durationSec: Float,
        val totalSourceSec: Float,
        val speechCoveragePct: Int,
    )

    suspend fun extractOptimalWindowWav(
        context: Context,
        sourceUri: String,
        outFile: File,
        overrideStartSec: Float? = null,
    ): TrimmedSampleResult? = withContext(Dispatchers.IO) {
        val mono24k = decodeToMono24k(context.applicationContext, sourceUri) ?: return@withContext null
        if (mono24k.size < TARGET_SAMPLE_RATE / 2) return@withContext null

        val totalSec = mono24k.size.toFloat() / TARGET_SAMPLE_RATE.toFloat()
        val windowSamples = (WINDOW_SECONDS * TARGET_SAMPLE_RATE).roundToInt()

        val (startSample, coverage) = if (mono24k.size <= windowSamples) {
            0 to computeSpeechCoverage(mono24k, 0, mono24k.size)
        } else if (overrideStartSec != null) {
            val clamped = (overrideStartSec * TARGET_SAMPLE_RATE)
                .roundToInt()
                .coerceIn(0, mono24k.size - windowSamples)
            clamped to computeSpeechCoverage(mono24k, clamped, windowSamples)
        } else {
            findDensestWindow(mono24k, windowSamples)
        }

        val endSample = min(mono24k.size, startSample + windowSamples)
        val trimmedLen = (endSample - startSample).coerceAtLeast(1)

        // Apply gentle 25ms fade in/out to avoid click artifacts at window edges
        val fadeSamples = min(TARGET_SAMPLE_RATE / 40, trimmedLen / 8)
        val pcm16 = ShortArray(trimmedLen)
        var maxPeak = 0.001f
        for (i in 0 until trimmedLen) {
            val av = abs(mono24k[startSample + i])
            if (av > maxPeak) maxPeak = av
        }
        // Normalize quietly recorded voices gently toward -1 dBFS without over-boosting noise floor
        val normGain = if (maxPeak in 0.04f..0.75f) (0.85f / maxPeak).coerceAtMost(3.5f) else 1f
        for (i in 0 until trimmedLen) {
            var s = mono24k[startSample + i] * normGain
            if (fadeSamples > 0 && i < fadeSamples) {
                s *= i.toFloat() / fadeSamples.toFloat()
            } else if (fadeSamples > 0 && i >= trimmedLen - fadeSamples) {
                s *= (trimmedLen - 1 - i).toFloat() / fadeSamples.toFloat()
            }
            pcm16[i] = (s.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
        }

        outFile.parentFile?.mkdirs()
        writeMonoWav16(outFile, pcm16, TARGET_SAMPLE_RATE)
        TrimmedSampleResult(
            wavFile = outFile,
            startOffsetSec = startSample.toFloat() / TARGET_SAMPLE_RATE.toFloat(),
            durationSec = trimmedLen.toFloat() / TARGET_SAMPLE_RATE.toFloat(),
            totalSourceSec = totalSec,
            speechCoveragePct = (coverage * 100f).roundToInt().coerceIn(0, 100),
        )
    }

    /**
     * Concat voices.rs `densest()` algorithm:
     * 1) 20ms RMS frames
     * 2) 95th-percentile loud bar (rejects loud clicks/bangs)
     * 3) Active speech frame >= 10% of that bar
     * 4) Prefix sums find the window with the highest active-speech count
     */
    private fun findDensestWindow(samples: FloatArray, windowSamples: Int): Pair<Int, Float> {
        val frameSize = (TARGET_SAMPLE_RATE * FRAME_MS) / 1000 // 480 samples
        val frameCount = samples.size / frameSize
        if (frameCount <= 0) return 0 to 0.5f

        val rms = FloatArray(frameCount)
        for (f in 0 until frameCount) {
            val base = f * frameSize
            var sum = 0.0
            for (i in 0 until frameSize) {
                val v = samples[base + i]
                sum += v * v
            }
            rms[f] = sqrt(sum / frameSize).toFloat()
        }

        val sorted = rms.copyOf().apply { sort() }
        val p95 = sorted[((sorted.size - 1) * 0.95f).roundToInt().coerceIn(0, sorted.lastIndex)]
        val speechFloor = (p95 * 0.10f).coerceAtLeast(0.004f)

        val prefix = IntArray(frameCount + 1)
        for (f in 0 until frameCount) {
            prefix[f + 1] = prefix[f] + if (rms[f] >= speechFloor) 1 else 0
        }

        val windowFrames = (windowSamples / frameSize).coerceIn(1, frameCount)
        var bestStartFrame = 0
        var bestActive = -1
        val maxStart = frameCount - windowFrames
        for (s in 0..maxStart) {
            val active = prefix[s + windowFrames] - prefix[s]
            if (active > bestActive) {
                bestActive = active
                bestStartFrame = s
            }
        }
        val coverage = bestActive.coerceAtLeast(0).toFloat() / windowFrames.toFloat()
        return (bestStartFrame * frameSize) to coverage
    }

    private fun computeSpeechCoverage(samples: FloatArray, start: Int, len: Int): Float {
        val frameSize = (TARGET_SAMPLE_RATE * FRAME_MS) / 1000
        val frames = len / frameSize
        if (frames <= 0) return 0.5f
        val rms = FloatArray(frames)
        for (f in 0 until frames) {
            val base = start + f * frameSize
            var sum = 0.0
            for (i in 0 until frameSize) {
                val v = samples[base + i]
                sum += v * v
            }
            rms[f] = sqrt(sum / frameSize).toFloat()
        }
        val sorted = rms.copyOf().apply { sort() }
        val p95 = sorted[((sorted.size - 1) * 0.95f).roundToInt().coerceIn(0, sorted.lastIndex)]
        val floor = (p95 * 0.10f).coerceAtLeast(0.004f)
        val active = rms.count { it >= floor }
        return active.toFloat() / frames.toFloat()
    }

    private fun decodeToMono24k(context: Context, uriStr: String): FloatArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            val uri = Uri.parse(uriStr)
            when (uri.scheme) {
                "file" -> extractor.setDataSource(uri.path.orEmpty())
                "content" -> extractor.setDataSource(context, uri, null)
                else -> {
                    val f = File(uriStr)
                    if (f.exists()) extractor.setDataSource(f.absolutePath) else return null
                }
            }
            var trackIdx = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                if (f.getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")) {
                    trackIdx = i
                    format = f
                    break
                }
            }
            if (trackIdx < 0 || format == null) return null
            extractor.selectTrack(trackIdx)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var srcRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            var srcCh = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else {
                1
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            // Scan up to 120 seconds of source audio to find the densest 12-second speech window
            val maxSrcSamples = srcRate * 120
            val chunks = ArrayList<ShortArray>()
            var srcFrames = 0
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var safety = 0

            while (!outputDone && srcFrames < maxSrcSamples && safety < 14_000) {
                safety++
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                        val sz = if (buf != null) extractor.readSampleData(buf, 0) else -1
                        if (sz < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sz, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val of = codec.outputFormat
                    if (of.containsKey(MediaFormat.KEY_SAMPLE_RATE)) srcRate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
                    if (of.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) srcCh = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                } else if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val sb = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        val arr = ShortArray(sb.remaining())
                        sb.get(arr)
                        chunks.add(arr)
                        srcFrames += arr.size / srcCh
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                }
            }

            if (srcFrames <= 0) return null
            val monoSrc = FloatArray(srcFrames)
            var cursor = 0
            for (chunk in chunks) {
                var i = 0
                while (i + srcCh <= chunk.size && cursor < srcFrames) {
                    var sum = 0f
                    for (c in 0 until srcCh) sum += chunk[i + c] / 32768f
                    monoSrc[cursor++] = sum / srcCh
                    i += srcCh
                }
            }
            if (srcRate == TARGET_SAMPLE_RATE) return monoSrc

            val ratio = srcRate.toDouble() / TARGET_SAMPLE_RATE.toDouble()
            val outLen = (cursor / ratio).roundToInt().coerceAtLeast(1)
            val resampled = FloatArray(outLen)
            for (o in 0 until outLen) {
                val pos = o * ratio
                val i0 = pos.toInt().coerceIn(0, cursor - 1)
                val i1 = (i0 + 1).coerceAtMost(cursor - 1)
                val frac = (pos - i0).toFloat()
                resampled[o] = monoSrc[i0] + (monoSrc[i1] - monoSrc[i0]) * frac
            }
            resampled
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun writeMonoWav16(outFile: File, pcm: ShortArray, sampleRate: Int) {
        val dataBytes = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // byte rate
            putShort(2) // block align
            putShort(16) // bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }
        val body = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        body.asShortBuffer().put(pcm)
        FileOutputStream(outFile).use { fos ->
            fos.write(header.array())
            fos.write(body.array())
        }
    }
}
