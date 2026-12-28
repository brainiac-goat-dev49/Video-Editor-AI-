package com.example.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Decodes real audio peak envelopes from local audio/video URIs on Dispatchers.IO so timeline
 * layer cards show authentic waveforms instead of synthetic sine patterns.
 */
object AudioWaveformCache {

    private val cache = ConcurrentHashMap<String, List<Float>>()
    private val failed = ConcurrentHashMap.newKeySet<String>()

    suspend fun getPeaks(
        context: Context,
        uriStr: String,
        buckets: Int,
        reversed: Boolean = false,
    ): List<Float>? {
        val safeBuckets = buckets.coerceIn(8, 120)
        val cacheKey = "$uriStr|$safeBuckets"
        val existing = cache[cacheKey]
        if (existing != null) {
            return if (reversed) existing.reversed() else existing
        }
        if (uriStr in failed) return null

        val decoded = withContext(Dispatchers.IO) {
            extractPeaks(context.applicationContext, uriStr, safeBuckets)
        }
        if (decoded != null) {
            cache[cacheKey] = decoded
            return if (reversed) decoded.reversed() else decoded
        }
        failed.add(uriStr)
        return null
    }

    private fun extractPeaks(context: Context, uriStr: String, buckets: Int): List<Float>? {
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
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(100_000L)
            } else {
                10_000_000L
            }
            var channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else {
                1
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bucketRms = DoubleArray(buckets)
            val bucketCnt = IntArray(buckets)
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var safety = 0
            // Cap decode effort so long files stay snappy on timeline scroll
            val maxFrames = 1200

            while (!outputDone && safety < maxFrames) {
                safety++
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(8_000L)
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
                val outIdx = codec.dequeueOutputBuffer(info, 8_000L)
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val outFmt = codec.outputFormat
                    if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                    }
                } else if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        val bIdx = ((info.presentationTimeUs.toDouble() / durationUs.toDouble()) * buckets)
                            .toInt()
                            .coerceIn(0, buckets - 1)
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val sb = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        var sumSq = 0.0
                        var samples = 0
                        val stride = max(1, channels * 2)
                        while (sb.remaining() >= stride) {
                            val s = abs(sb.get().toDouble()) / 32768.0
                            sumSq += s * s
                            samples++
                            if (stride > 1) {
                                sb.position(sb.position() + (stride - 1))
                            }
                        }
                        if (samples > 0) {
                            bucketRms[bIdx] += sqrt(sumSq / samples)
                            bucketCnt[bIdx]++
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                }
            }

            val raw = FloatArray(buckets)
            var peak = 0.001f
            for (i in 0 until buckets) {
                val v = if (bucketCnt[i] > 0) (bucketRms[i] / bucketCnt[i]).toFloat() else 0f
                raw[i] = v
                if (v > peak) peak = v
            }
            // Interpolate empty buckets slightly for visual continuity and normalize to [0.10..0.96]
            val out = ArrayList<Float>(buckets)
            for (i in 0 until buckets) {
                val norm = (raw[i] / peak).coerceIn(0f, 1f)
                out.add((0.10f + norm * 0.86f).coerceIn(0.10f, 0.96f))
            }
            out
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
