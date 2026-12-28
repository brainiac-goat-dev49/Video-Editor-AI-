package com.example.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * Multi-track PCM software mixer and AAC encoder for MP4 export.
 * Decodes all unmuted timeline audio clips (WAV TTS voiceovers, MP3/OGG/M4A music, and unmuted
 * video soundtracks) to 48 kHz stereo PCM, applies clip volume, keyframe volume curves,
 * fade-in/fade-out ramps, speed resampling, and reverse playback, soft-limits the summed mix,
 * and encodes a single standards-compliant AAC track into MediaMuxer.
 */
object ExportAudioMixer {

    const val TARGET_SAMPLE_RATE = 48_000
    const val TARGET_CHANNELS = 2
    const val TARGET_BITRATE = 192_000
    private const val TIMEOUT_US = 10_000L

    data class MixedAudioResult(
        val format: MediaFormat?,
        val pcm: ShortArray?,
        val mixedClipCount: Int,
        val note: String,
    )

    fun createAacFormat(): MediaFormat {
        return MediaFormat.createAudioFormat(
            MediaFormat.MIMETYPE_AUDIO_AAC,
            TARGET_SAMPLE_RATE,
            TARGET_CHANNELS,
        ).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, TARGET_BITRATE)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16 * 1024)
        }
    }

    /**
     * Decodes and mixes all unmuted audio-bearing timeline clips into a 48 kHz stereo interleaved
     * 16-bit PCM buffer matching [durationMs].
     */
    suspend fun mixProjectAudio(
        context: Context,
        project: VideoProject,
        durationMs: Long,
    ): MixedAudioResult {
        val candidates = project.clips.filter { c ->
            val laneMuted = project.laneMeta[c.trackId]?.muted == true
            val laneHiddenVideo = c.isVideoMedia() && project.laneMeta[c.trackId]?.hidden == true
            !laneMuted && !laneHiddenVideo && c.visible &&
                !c.mediaUri.isNullOrBlank() &&
                (c.trackType == TrackType.AUDIO || c.isVideoMedia()) &&
                (c.volume > 0.01f || c.keyframes.any { it.volume > 0.01f })
        }
        if (candidates.isEmpty()) {
            return MixedAudioResult(
                format = null,
                pcm = null,
                mixedClipCount = 0,
                note = "No unmuted audio clips on timeline (video-only MP4).",
            )
        }

        // Cap total stereo sample count safely (~90 seconds @ 48kHz stereo float ~= 34 MB)
        val totalFrames = ((durationMs.coerceIn(500L, 180_000L) / 1000.0) * TARGET_SAMPLE_RATE).roundToInt()
        val mixBuffer = FloatArray(totalFrames * TARGET_CHANNELS)
        var mixedCount = 0
        val mixedNames = mutableListOf<String>()

        for (clip in candidates) {
            currentCoroutineContext().ensureActive()
            val uriStr = clip.mediaUri ?: continue
            val decoded = decodeClipToStereo48k(context, uriStr) ?: continue
            if (decoded.isEmpty()) continue

            val srcFrames = decoded.size / TARGET_CHANNELS
            val startFrame = ((clip.startTimeMs.coerceAtLeast(0L) / 1000.0) * TARGET_SAMPLE_RATE)
                .roundToInt()
                .coerceIn(0, totalFrames)
            val endFrame = (((clip.startTimeMs + clip.durationMs).coerceAtLeast(0L) / 1000.0) * TARGET_SAMPLE_RATE)
                .roundToInt()
                .coerceIn(startFrame, totalFrames)
            if (endFrame <= startFrame) continue

            val speed = clip.speed.coerceIn(0.25f, 4.0f)
            val fadeInFrames = (clip.fadeIn.coerceAtLeast(0f) * TARGET_SAMPLE_RATE).roundToInt()
            val fadeOutFrames = (clip.fadeOut.coerceAtLeast(0f) * TARGET_SAMPLE_RATE).roundToInt()
            val clipFramesLen = (endFrame - startFrame).coerceAtLeast(1)

            // Cache volume envelope at 10ms resolution so inner loop stays blazing fast
            val envStep = TARGET_SAMPLE_RATE / 100
            val envSize = (clipFramesLen / envStep) + 2
            val volEnv = FloatArray(envSize) { idx ->
                val relMs = (idx * 10L).coerceAtMost(clip.durationMs)
                val absMs = clip.startTimeMs + relMs
                val kfVol = com.example.ui.screens.interpolateClipKeyframes(clip, absMs).volume.coerceIn(0f, 1.5f)
                kfVol
            }

            var wroteAny = false
            for (i in 0 until clipFramesLen) {
                val dstFrame = startFrame + i
                val rawSrcPos = i.toDouble() * speed.toDouble()
                val srcPos = if (clip.reversed) (srcFrames - 1) - rawSrcPos else rawSrcPos
                val s0 = srcPos.toInt()
                if (s0 < 0 || s0 >= srcFrames) {
                    if (clip.reversed && s0 < 0) break
                    if (!clip.reversed && s0 >= srcFrames) break
                    continue
                }
                val s1 = (s0 + 1).coerceAtMost(srcFrames - 1)
                val frac = (srcPos - s0).toFloat().coerceIn(0f, 1f)

                val l0 = decoded[s0 * 2]
                val r0 = decoded[s0 * 2 + 1]
                val l1 = decoded[s1 * 2]
                val r1 = decoded[s1 * 2 + 1]
                val sL = l0 + (l1 - l0) * frac
                val sR = r0 + (r1 - r0) * frac

                var gain = volEnv[(i / envStep).coerceIn(0, volEnv.lastIndex)]
                if (fadeInFrames > 0 && i < fadeInFrames) {
                    gain *= i.toFloat() / fadeInFrames.toFloat()
                }
                val rem = clipFramesLen - 1 - i
                if (fadeOutFrames > 0 && rem < fadeOutFrames) {
                    gain *= rem.toFloat() / fadeOutFrames.toFloat()
                }
                if (gain > 0.0005f) {
                    val dstIdx = dstFrame * 2
                    mixBuffer[dstIdx] += sL * gain
                    mixBuffer[dstIdx + 1] += sR * gain
                    wroteAny = true
                }
            }
            if (wroteAny) {
                mixedCount++
                if (mixedNames.size < 3) mixedNames.add(clip.name)
            }
        }

        if (mixedCount == 0) {
            return MixedAudioResult(
                format = null,
                pcm = null,
                mixedClipCount = 0,
                note = "Timeline audio clips had no readable audio stream (exported video-only MP4).",
            )
        }

        // Convert to ShortArray with gentle soft-limiter so summed multi-track peaks never harsh-clip
        val pcmOut = ShortArray(mixBuffer.size)
        var peak = 0f
        for (v in mixBuffer) {
            val av = abs(v)
            if (av > peak) peak = av
        }
        val useLimiter = peak > 0.98f
        for (i in mixBuffer.indices) {
            val s = if (useLimiter) tanh(mixBuffer[i].toDouble()).toFloat() else mixBuffer[i]
            pcmOut[i] = (s.coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
        }

        val label = if (mixedCount == 1) {
            "Mixed AAC audio from \"${mixedNames.first()}\"."
        } else {
            "Mixed $mixedCount audio tracks to 48 kHz stereo AAC."
        }
        return MixedAudioResult(
            format = createAacFormat(),
            pcm = pcmOut,
            mixedClipCount = mixedCount,
            note = label,
        )
    }

    /**
     * Encodes interleaved 48 kHz stereo [pcm] to AAC and writes it to [muxer] on [audioTrackIndex].
     */
    suspend fun encodeAndMuxPcm(
        muxer: MediaMuxer,
        audioTrackIndex: Int,
        pcm: ShortArray,
    ): Boolean {
        var codec: MediaCodec? = null
        return try {
            val format = createAacFormat()
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            val info = MediaCodec.BufferInfo()
            val totalShorts = pcm.size
            var shortOffset = 0
            var inputDone = false
            var outputDone = false
            var lastPtsUs = -1L

            while (!outputDone) {
                currentCoroutineContext().ensureActive()
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val maxShorts = inBuf.remaining() / 2
                            val count = (totalShorts - shortOffset).coerceAtMost(maxShorts)
                            if (count <= 0) {
                                val eosPtsUs = ((shortOffset / TARGET_CHANNELS) * 1_000_000L) / TARGET_SAMPLE_RATE
                                codec.queueInputBuffer(inIdx, 0, 0, eosPtsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val sb = inBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                                sb.put(pcm, shortOffset, count)
                                val ptsUs = ((shortOffset / TARGET_CHANNELS) * 1_000_000L) / TARGET_SAMPLE_RATE
                                shortOffset += count
                                codec.queueInputBuffer(inIdx, 0, count * 2, ptsUs, 0)
                            }
                        }
                    }
                }

                while (true) {
                    val outIdx = codec.dequeueOutputBuffer(info, if (inputDone) TIMEOUT_US else 1_500L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> Unit
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                info.size = 0
                            }
                            if (outBuf != null && info.size > 0) {
                                if (info.presentationTimeUs <= lastPtsUs) {
                                    info.presentationTimeUs = lastPtsUs + 1_000L
                                }
                                lastPtsUs = info.presentationTimeUs
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                runCatching { muxer.writeSampleData(audioTrackIndex, outBuf, info) }
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                                break
                            }
                        }
                    }
                }
            }
            true
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
        }
    }

    /**
     * Encodes AAC first so we obtain the exact encoder outputFormat (`csd-0`) before starting MediaMuxer.
     */
    suspend fun encodePcmToAacSamples(pcm: ShortArray): Pair<MediaFormat, List<EncodedPacket>>? {
        var codec: MediaCodec? = null
        return try {
            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            codec.configure(createAacFormat(), null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            val packets = ArrayList<EncodedPacket>(pcm.size / 1024 + 16)
            var outFormat: MediaFormat? = null
            val info = MediaCodec.BufferInfo()
            var shortOffset = 0
            var inputDone = false
            var outputDone = false
            var lastPtsUs = -1L

            while (!outputDone) {
                currentCoroutineContext().ensureActive()
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val maxShorts = inBuf.remaining() / 2
                            val count = (pcm.size - shortOffset).coerceAtMost(maxShorts)
                            if (count <= 0) {
                                val eosPtsUs = ((shortOffset / TARGET_CHANNELS) * 1_000_000L) / TARGET_SAMPLE_RATE
                                codec.queueInputBuffer(inIdx, 0, 0, eosPtsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                inBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(pcm, shortOffset, count)
                                val ptsUs = ((shortOffset / TARGET_CHANNELS) * 1_000_000L) / TARGET_SAMPLE_RATE
                                shortOffset += count
                                codec.queueInputBuffer(inIdx, 0, count * 2, ptsUs, 0)
                            }
                        }
                    }
                }
                while (true) {
                    val outIdx = codec.dequeueOutputBuffer(info, if (inputDone) TIMEOUT_US else 1_500L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            outFormat = codec.outputFormat
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                info.size = 0
                            }
                            if (outBuf != null && info.size > 0) {
                                val safePts = if (info.presentationTimeUs <= lastPtsUs) {
                                    lastPtsUs + 1_000L
                                } else {
                                    info.presentationTimeUs
                                }
                                lastPtsUs = safePts
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                val copy = ByteArray(info.size)
                                outBuf.get(copy)
                                packets.add(EncodedPacket(copy, safePts, info.flags))
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                                break
                            }
                        }
                    }
                }
            }
            val fmt = outFormat ?: return null
            if (packets.isEmpty()) return null
            fmt to packets
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
        }
    }

    data class EncodedPacket(
        val bytes: ByteArray,
        val ptsUs: Long,
        val flags: Int,
    )

    private fun decodeClipToStereo48k(context: Context, uriStr: String): FloatArray? {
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

            val chunks = ArrayList<ShortArray>()
            var totalSrcFrames = 0
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var safety = 0
            val maxSrcFrames = TARGET_SAMPLE_RATE * 180

            while (!outputDone && totalSrcFrames < maxSrcFrames && safety < 20_000) {
                safety++
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(TIMEOUT_US)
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
                val outIdx = codec.dequeueOutputBuffer(info, TIMEOUT_US)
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
                        totalSrcFrames += arr.size / srcCh
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                }
            }

            if (totalSrcFrames <= 0) return null
            // Flatten source stereo float buffer
            val srcStereo = FloatArray(totalSrcFrames * 2)
            var frameCursor = 0
            for (chunk in chunks) {
                var i = 0
                while (i + srcCh <= chunk.size && frameCursor < totalSrcFrames) {
                    val l = chunk[i] / 32768f
                    val r = if (srcCh >= 2) chunk[i + 1] / 32768f else l
                    srcStereo[frameCursor * 2] = l
                    srcStereo[frameCursor * 2 + 1] = r
                    frameCursor++
                    i += srcCh
                }
            }
            if (srcRate == TARGET_SAMPLE_RATE) return srcStereo

            // Linear resample to 48 kHz
            val ratio = srcRate.toDouble() / TARGET_SAMPLE_RATE.toDouble()
            val outFrames = ((frameCursor / ratio)).roundToInt().coerceAtLeast(1)
            val resampled = FloatArray(outFrames * 2)
            for (o in 0 until outFrames) {
                val pos = o * ratio
                val i0 = pos.toInt().coerceIn(0, frameCursor - 1)
                val i1 = (i0 + 1).coerceAtMost(frameCursor - 1)
                val f = (pos - i0).toFloat()
                resampled[o * 2] = srcStereo[i0 * 2] + (srcStereo[i1 * 2] - srcStereo[i0 * 2]) * f
                resampled[o * 2 + 1] = srcStereo[i0 * 2 + 1] + (srcStereo[i1 * 2 + 1] - srcStereo[i0 * 2 + 1]) * f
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
}
