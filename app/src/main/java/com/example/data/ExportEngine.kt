package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.ui.screens.buildClipColorMatrix
import com.example.ui.screens.interpolateClipKeyframes
import com.example.ui.screens.parseCssColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class ExportConfig(
    val heightPx: Int = 720,
    val fps: Int = 30,
    val highBitrate: Boolean = false,
)

data class ExportProgress(
    val stage: String,
    val progress: Float,
    val currentFrame: Int,
    val totalFrames: Int,
    val phaseDetail: String = "",
    val etaSeconds: Int = -1,
)

data class ExportResult(
    val ok: Boolean,
    val file: File? = null,
    val width: Int = 0,
    val height: Int = 0,
    val durationMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val audioIncluded: Boolean = false,
    val audioNote: String = "",
    val savedToMoviesUri: String? = null,
    val error: String = "",
)

/**
 * Real on-device H.264 MP4 export engine using native MediaCodec + Surface Canvas + MediaMuxer.
 * Supports:
 * - Aspect ratios 16:9, 9:16, 1:1, 4:5 at 720p or 1080p, 24 or 30 fps
 * - Video frame extraction via MediaMetadataRetriever, local image decoding, gradient cards
 * - Full color adjustment + FX/filter ColorMatrix, crop margins, mask shapes, keyframe interpolation,
 *   fade in/out, and styled text/caption overlays
 * - Optional AAC audio passthrough muxing from A1 or first unmuted video clip (honestly reported)
 * - Zero broad storage permissions: saves to Gallery via MediaStore, shares/opens via FileProvider
 */
object ExportEngine {

    private const val VIDEO_MIME = "video/avc"
    private const val TIMEOUT_US = 10_000L

    fun resolveDimensions(aspectRatio: String, targetShortSide: Int): Pair<Int, Int> {
        val shortPx = (targetShortSide.coerceIn(480, 1080) / 16) * 16
        val rawPair = when (aspectRatio) {
            "9:16" -> shortPx to (shortPx * 16 / 9)
            "1:1" -> shortPx to shortPx
            "4:5" -> shortPx to (shortPx * 5 / 4)
            "3:4" -> shortPx to (shortPx * 4 / 3)
            "4:3" -> (shortPx * 4 / 3) to shortPx
            "21:9" -> (shortPx * 21 / 9) to shortPx
            else -> (shortPx * 16 / 9) to shortPx
        }
        // H.264 encoders require even/16-aligned dimensions for broad device compatibility
        val w = ((rawPair.first + 7) / 16) * 16
        val h = ((rawPair.second + 7) / 16) * 16
        return w.coerceAtLeast(320) to h.coerceAtLeast(320)
    }

    suspend fun exportProjectToMp4(
        context: Context,
        project: VideoProject,
        config: ExportConfig,
        onProgress: (ExportProgress) -> Unit,
    ): ExportResult = withContext(Dispatchers.Default) {
        val (width, height) = resolveDimensions(project.aspectRatio, config.heightPx)
        val fps = config.fps.coerceIn(15, 60)
        val durationMs = project.clips
            .maxOfOrNull { it.startTimeMs + it.durationMs }
            ?.coerceAtLeast(1000L)
            ?: project.durationMs.coerceAtLeast(3000L)
        val totalFrames = ((durationMs / 1000.0) * fps).roundToInt().coerceAtLeast(1)

        val exportsDir = StudioDirectories.exportsDir(context)
        val safeName = project.title
            .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "video" }
        val outFile = File(exportsDir, "${safeName}_${System.currentTimeMillis()}.mp4")

        val imageCache = mutableMapOf<String, Bitmap?>()
        val retrieverCache = mutableMapOf<String, MediaMetadataRetriever?>()
        val decoderCache = mutableMapOf<String, SequentialVideoDecoder?>()
        val sourceDurCache = mutableMapOf<String, Long>()
        val frameCache = mutableMapOf<String, Bitmap?>()

        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var inputSurface: android.view.Surface? = null
        var muxerStarted = false
        var videoTrackIndex = -1
        var audioTrackIndex = -1
        var audioIncluded = false
        var audioNote = "No unmuted audio track found on timeline (video-only MP4)."
        var encodedAudioFormat: MediaFormat? = null
        var encodedAudioPackets: List<ExportAudioMixer.EncodedPacket> = emptyList()
        var exportSucceeded = false

        try {
            onProgress(
                ExportProgress(
                    stage = "Preparing H.264 encoder",
                    progress = 0.02f,
                    currentFrame = 0,
                    totalFrames = totalFrames,
                    phaseDetail = "${width}×${height} · ${fps} fps${if (config.highBitrate) " · High bitrate" else ""}",
                ),
            )

            val baseBitRate = when {
                width * height >= 1920 * 1080 -> 9_000_000
                width * height >= 1280 * 720 -> 5_500_000
                else -> 3_200_000
            }
            val bitRate = if (config.highBitrate) (baseBitRate * 1.45).roundToInt() else baseBitRate

            val format = MediaFormat.createVideoFormat(VIDEO_MIME, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            encoder = MediaCodec.createEncoderByType(VIDEO_MIME)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            // Mix ALL unmuted timeline audio tracks (WAV TTS voiceovers, MP3/OGG/M4A music, and video audio)
            // into 48 kHz stereo PCM and encode to AAC so the muxer receives exact csd-0 format before start().
            onProgress(
                ExportProgress(
                    stage = "Mixing audio tracks",
                    progress = 0.04f,
                    currentFrame = 0,
                    totalFrames = totalFrames,
                    phaseDetail = "Applying volume curves, fades, speed & soft-limiting",
                ),
            )
            val mixed = ExportAudioMixer.mixProjectAudio(context, project, durationMs)
            audioNote = mixed.note
            if (mixed.pcm != null) {
                val encoded = ExportAudioMixer.encodePcmToAacSamples(mixed.pcm)
                if (encoded != null) {
                    encodedAudioFormat = encoded.first
                    encodedAudioPackets = encoded.second
                    audioTrackIndex = muxer.addTrack(encoded.first)
                    audioIncluded = true
                } else {
                    audioNote = "Audio mix could not be encoded to AAC on this device — exported video track."
                }
            }

            // Pre-build visual clip z-order matching preview stage: V1 -> V2..Vn -> OV -> T1
            val visualClips = project.clips.filter { c ->
                val hidden = project.laneMeta[c.trackId]?.hidden == true
                !hidden && (c.trackType == TrackType.VIDEO || c.trackType == TrackType.OVERLAY || c.trackType == TrackType.TEXT)
            }.sortedWith(
                compareBy<TimelineClip>(
                    {
                        when {
                            it.trackId == "V1" -> 0
                            it.trackId.matches(Regex("^V\\d+$")) -> it.trackId.drop(1).toIntOrNull() ?: 1
                            it.trackType == TrackType.OVERLAY -> 500
                            else -> 900
                        }
                    },
                    { it.startTimeMs },
                ),
            )

            val bufferInfo = MediaCodec.BufferInfo()
            val frameStepUs = 1_000_000L / fps.toLong()
            var encodedOutFrames = 0L
            var lastWrittenPtsUs = -1L

            fun drainEncoder(endOfStream: Boolean) {
                val enc = encoder ?: return
                val mx = muxer ?: return
                if (endOfStream) {
                    runCatching { enc.signalEndOfInputStream() }
                }
                while (true) {
                    val outIdx = enc.dequeueOutputBuffer(bufferInfo, if (endOfStream) TIMEOUT_US else 1_500L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                videoTrackIndex = mx.addTrack(enc.outputFormat)
                                mx.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val encodedData = enc.getOutputBuffer(outIdx) ?: continue
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                bufferInfo.size = 0
                            }
                            if (bufferInfo.size > 0 && muxerStarted) {
                                // Enforce strictly monotonic PTS so exported MP4 plays smoothly instead of freezing on frame 0
                                val computedPtsUs = (encodedOutFrames * frameStepUs)
                                val safePtsUs = if (computedPtsUs <= lastWrittenPtsUs) {
                                    lastWrittenPtsUs + frameStepUs
                                } else {
                                    computedPtsUs
                                }
                                bufferInfo.presentationTimeUs = safePtsUs
                                lastWrittenPtsUs = safePtsUs
                                encodedOutFrames++

                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                mx.writeSampleData(videoTrackIndex, encodedData, bufferInfo)
                            }
                            enc.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            val globalFxClips = project.clips.filter { c ->
                project.laneMeta[c.trackId]?.hidden != true &&
                    (c.trackType == TrackType.EFFECT || c.trackType == TrackType.FILTER)
            }
            val bgColorInt = if (project.canvasMode == "color") {
                toArgbInt(parseCssColor(project.canvasColorHex, androidx.compose.ui.graphics.Color.Black))
            } else {
                Color.BLACK
            }
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColorInt }
            val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val renderStartMs = System.currentTimeMillis()
            val fullRect = RectF(0f, 0f, width.toFloat(), height.toFloat())

            for (frameIdx in 0 until totalFrames) {
                currentCoroutineContext().ensureActive()
                val timeMs = ((frameIdx * 1000.0) / fps).toLong().coerceAtMost(durationMs)
                val activeGlobalFx = globalFxClips.lastOrNull {
                    it.visible && timeMs >= it.startTimeMs && timeMs <= it.startTimeMs + it.durationMs
                }

                val canvas = inputSurface.lockCanvas(null)
                try {
                    canvas.drawRect(fullRect, bgPaint)

                    // Optional blurred canvas backdrop mirroring Concat canvas mode
                    if (project.canvasMode == "blur") {
                        val baseClip = visualClips.firstOrNull {
                            it.visible && it.trackType == TrackType.VIDEO &&
                                timeMs >= it.startTimeMs && timeMs <= it.startTimeMs + it.durationMs
                        }
                        if (baseClip != null) {
                            val baseBmp = resolveFrameBitmap(
                                context = context,
                                clip = baseClip,
                                relMs = (timeMs - baseClip.startTimeMs).coerceAtLeast(0L),
                                targetW = width,
                                targetH = height,
                                imageCache = imageCache,
                                retrieverCache = retrieverCache,
                                decoderCache = decoderCache,
                                sourceDurCache = sourceDurCache,
                                frameCache = frameCache,
                            )
                            if (baseBmp != null && !baseBmp.isRecycled) {
                                val blurred = CutoutProcessor.createBlurredBackdrop(baseBmp, width, height, project.canvasBlur)
                                if (blurred != null && !blurred.isRecycled) {
                                    canvas.drawBitmap(blurred, null, fullRect, imagePaint)
                                    blurred.recycle()
                                }
                            }
                        }
                    }

                    for (clip in visualClips) {
                        val endMs = clip.startTimeMs + clip.durationMs
                        if (timeMs < clip.startTimeMs || timeMs > endMs) continue

                        val pose = interpolateClipKeyframes(clip, timeMs)
                        val relMs = (timeMs - clip.startTimeMs).coerceAtLeast(0L)
                        val fadeMult = ClipEffectsEngine.computeFadeMultiplier(clip, timeMs)
                        val anim = ClipEffectsEngine.computeClipAnimation(clip, timeMs, width.toFloat(), height.toFloat())
                        val rawFx = if (clip.fx != "none") clip.fx else activeGlobalFx?.fx ?: "none"
                        val fxMotion = ClipEffectsEngine.computeFxMotion(clip.copy(fx = rawFx), timeMs, anim.blurPx)
                        val alpha = (pose.opacity * fadeMult * anim.alpha).coerceIn(0f, 1f)
                        if (alpha <= 0.005f) continue

                        if (clip.trackType == TrackType.TEXT) {
                            drawTextClip(
                                canvas = canvas,
                                clip = clip,
                                playheadMs = timeMs,
                                xPct = pose.x,
                                yPct = pose.y,
                                scalePct = pose.scale * anim.scale,
                                rotationDeg = pose.rotation + anim.rotZ,
                                shiftX = anim.transX,
                                shiftY = anim.transY,
                                alpha = alpha,
                                canvasW = width,
                                canvasH = height,
                            )
                        } else {
                            val bmp = resolveFrameBitmap(
                                context = context,
                                clip = clip,
                                relMs = relMs,
                                targetW = width,
                                targetH = height,
                                imageCache = imageCache,
                                retrieverCache = retrieverCache,
                                decoderCache = decoderCache,
                                sourceDurCache = sourceDurCache,
                                frameCache = frameCache,
                            )
                            drawMediaClip(
                                canvas = canvas,
                                clip = clip.copy(fx = rawFx),
                                bitmap = bmp,
                                playheadMs = timeMs,
                                anim = anim,
                                fxMotion = fxMotion,
                                xPct = pose.x,
                                yPct = pose.y,
                                scalePct = pose.scale,
                                rotationDeg = pose.rotation,
                                alpha = alpha,
                                canvasW = width,
                                canvasH = height,
                                paint = imagePaint,
                            )
                        }
                    }
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(endOfStream = false)

                if (frameIdx == 0 || frameIdx == totalFrames - 1 || frameIdx % 3 == 0) {
                    val p = 0.05f + 0.84f * (frameIdx + 1).toFloat() / totalFrames.toFloat()
                    val elapsedSec = ((System.currentTimeMillis() - renderStartMs).coerceAtLeast(1L)) / 1000.0
                    val rateFps = (frameIdx + 1) / elapsedSec
                    val eta = if (frameIdx >= 3 && rateFps > 0.1) {
                        ((totalFrames - (frameIdx + 1)) / rateFps).roundToInt().coerceAtLeast(0)
                    } else {
                        -1
                    }
                    onProgress(
                        ExportProgress(
                            stage = "Decoding & compositing layers",
                            progress = p.coerceIn(0f, 0.90f),
                            currentFrame = frameIdx + 1,
                            totalFrames = totalFrames,
                            phaseDetail = "Blending video, color grades, masks & overlays",
                            etaSeconds = eta,
                        ),
                    )
                }
            }

            onProgress(
                ExportProgress(
                    stage = "Finalizing MP4 container",
                    progress = 0.93f,
                    currentFrame = totalFrames,
                    totalFrames = totalFrames,
                    phaseDetail = if (audioIncluded) "Muxing audio track & closing stream" else "Writing H.264 stream index",
                ),
            )
            drainEncoder(endOfStream = true)

            // Write pre-encoded mixed AAC packets into MediaMuxer
            if (audioIncluded && muxerStarted && audioTrackIndex >= 0 && encodedAudioPackets.isNotEmpty()) {
                val mx = muxer
                val aInfo = MediaCodec.BufferInfo()
                val maxDurUs = durationMs * 1000L
                for (pkt in encodedAudioPackets) {
                    currentCoroutineContext().ensureActive()
                    if (pkt.ptsUs > maxDurUs + 50_000L) break
                    val buf = ByteBuffer.wrap(pkt.bytes)
                    aInfo.offset = 0
                    aInfo.size = pkt.bytes.size
                    aInfo.presentationTimeUs = pkt.ptsUs.coerceAtLeast(0L)
                    aInfo.flags = pkt.flags
                    runCatching { mx.writeSampleData(audioTrackIndex, buf, aInfo) }
                }
            }

            exportSucceeded = true
        } catch (e: kotlinx.coroutines.CancellationException) {
            runCatching { outFile.delete() }
            throw e
        } catch (e: Exception) {
            runCatching { outFile.delete() }
            return@withContext ExportResult(
                ok = false,
                error = e.message ?: "Failed to encode MP4 on this device.",
            )
        } finally {
            encodedAudioFormat = null
            encodedAudioPackets = emptyList()
            imageCache.values.forEach { runCatching { it?.recycle() } }
            frameCache.values.forEach { runCatching { it?.recycle() } }
            decoderCache.values.forEach { runCatching { it?.release() } }
            retrieverCache.values.forEach { runCatching { it?.release() } }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { inputSurface?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }

        if (!exportSucceeded || !outFile.exists() || outFile.length() <= 0L) {
            return@withContext ExportResult(ok = false, error = "Export did not produce a readable MP4 file.")
        }

        runCatching {
            val projExp = File(StudioDirectories.projectDir(context, project), "Exports/${outFile.name}")
            outFile.copyTo(projExp, overwrite = true)
        }
        val moviesUri = runCatching { saveToGallery(context, outFile, project.title).getOrNull()?.toString() }.getOrNull()
        onProgress(ExportProgress("Export complete", 1f, totalFrames, totalFrames))
        ExportResult(
            ok = true,
            file = outFile,
            width = width,
            height = height,
            durationMs = durationMs,
            fileSizeBytes = outFile.length(),
            audioIncluded = audioIncluded && muxerStarted,
            audioNote = if (moviesUri != null) "$audioNote\nSaved automatically to Movies/Video-Editor-AI." else audioNote,
            savedToMoviesUri = moviesUri,
        )
    }

    private fun setDataSourceSafe(context: Context, extractor: MediaExtractor, uriStr: String) {
        val uri = Uri.parse(uriStr)
        when (uri.scheme) {
            "file" -> extractor.setDataSource(uri.path.orEmpty())
            "content" -> {
                val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    ?: error("Cannot open content URI")
                pfd.use { extractor.setDataSource(it.fileDescriptor) }
            }
            else -> {
                val f = File(uriStr)
                if (f.exists()) extractor.setDataSource(f.absolutePath) else extractor.setDataSource(context, uri, null)
            }
        }
    }

    private fun setRetrieverDataSourceSafe(context: Context, retriever: MediaMetadataRetriever, uriStr: String) {
        val uri = Uri.parse(uriStr)
        when (uri.scheme) {
            "file" -> retriever.setDataSource(uri.path.orEmpty())
            "content" -> retriever.setDataSource(context, uri)
            else -> {
                val f = File(uriStr)
                if (f.exists()) retriever.setDataSource(f.absolutePath) else retriever.setDataSource(context, uri)
            }
        }
    }

    /**
     * Real sequential hardware/software video frame decoder (MediaExtractor + MediaCodec ByteBuffer
     * YUV_420_888 Image -> ARGB_8888 Bitmap). Eliminates Android MediaMetadataRetriever bugs where
     * OPTION_CLOSEST stalls and repeats frame 0 (still picture exports).
     */
    private class SequentialVideoDecoder(
        context: Context,
        uriStr: String,
        private val targetW: Int,
        private val targetH: Int,
    ) {
        private val extractor = MediaExtractor()
        private var codec: MediaCodec? = null
        private val bufInfo = MediaCodec.BufferInfo()
        private var rotationDeg = 0
        private var inputDone = false
        private var outputDone = false
        private var lastFrameBitmap: Bitmap? = null
        private var lastPtsUs = -1L
        var durationMs: Long = 0L
            private set

        init {
            setDataSourceSafe(context, extractor, uriStr)
            var trackIdx = -1
            var trackFmt: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/")) {
                    trackIdx = i
                    trackFmt = fmt
                    break
                }
            }
            require(trackIdx >= 0 && trackFmt != null) { "No video track found" }
            extractor.selectTrack(trackIdx)
            durationMs = if (trackFmt.containsKey(MediaFormat.KEY_DURATION)) {
                (trackFmt.getLong(MediaFormat.KEY_DURATION) / 1000L).coerceAtLeast(0L)
            } else {
                0L
            }
            rotationDeg = if (trackFmt.containsKey(MediaFormat.KEY_ROTATION)) {
                trackFmt.getInteger(MediaFormat.KEY_ROTATION)
            } else {
                0
            }
            val mime = trackFmt.getString(MediaFormat.KEY_MIME).orEmpty()
            trackFmt.setInteger(
                MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible,
            )
            val dec = MediaCodec.createDecoderByType(mime)
            dec.configure(trackFmt, null, null, 0)
            dec.start()
            codec = dec
        }

        fun frameAt(targetMs: Long): Bitmap? {
            val dec = codec ?: return lastFrameBitmap
            val targetUs = targetMs.coerceAtLeast(0L) * 1000L

            // If caller jumped backwards or far forward, seek cleanly
            if (lastPtsUs >= 0L && (targetUs + 50_000L < lastPtsUs || targetUs - lastPtsUs > 3_500_000L)) {
                extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                dec.flush()
                inputDone = false
                outputDone = false
                lastPtsUs = -1L
            }

            if (lastFrameBitmap != null && lastPtsUs >= targetUs - 16_000L) {
                return lastFrameBitmap
            }

            var guard = 0
            while (!outputDone && guard < 180) {
                guard++
                if (!inputDone) {
                    val inIdx = dec.dequeueInputBuffer(5_000L)
                    if (inIdx >= 0) {
                        val inBuf = dec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                dec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                dec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = dec.dequeueOutputBuffer(bufInfo, 10_000L)
                if (outIdx >= 0) {
                    val isEos = (bufInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                    val ptsUs = bufInfo.presentationTimeUs
                    val shouldConvert = bufInfo.size > 0 && (ptsUs >= targetUs - 18_000L || lastFrameBitmap == null || isEos)
                    if (shouldConvert) {
                        val img = runCatching { dec.getOutputImage(outIdx) }.getOrNull()
                        if (img != null) {
                            val converted = runCatching { yuvImageToScaledBitmap(img, targetW, targetH, rotationDeg) }.getOrNull()
                            img.close()
                            if (converted != null) {
                                val prev = lastFrameBitmap
                                lastFrameBitmap = converted
                                if (prev != null && prev !== converted && !prev.isRecycled) {
                                    prev.recycle()
                                }
                                lastPtsUs = ptsUs
                            }
                        }
                    }
                    dec.releaseOutputBuffer(outIdx, false)
                    if (isEos) {
                        outputDone = true
                        break
                    }
                    if (lastFrameBitmap != null && lastPtsUs >= targetUs - 18_000L) {
                        return lastFrameBitmap
                    }
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                    // keep draining until EOS
                    if (guard > 60) break
                }
            }
            return lastFrameBitmap
        }

        private fun yuvImageToScaledBitmap(
            image: android.media.Image,
            maxW: Int,
            maxH: Int,
            rotation: Int,
        ): Bitmap {
            val crop = image.cropRect
            val srcW = crop.width().coerceAtLeast(1)
            val srcH = crop.height().coerceAtLeast(1)
            val step = maxOf(1, minOf(srcW / maxW.coerceAtLeast(1), srcH / maxH.coerceAtLeast(1)))
            val outW = (srcW / step).coerceAtLeast(1)
            val outH = (srcH / step).coerceAtLeast(1)

            val yPlane = image.planes[0]
            val uPlane = image.planes[1]
            val vPlane = image.planes[2]
            val yBuf = yPlane.buffer
            val uBuf = uPlane.buffer
            val vBuf = vPlane.buffer
            val yRowStride = yPlane.rowStride
            val yPixStride = yPlane.pixelStride
            val uRowStride = uPlane.rowStride
            val uPixStride = uPlane.pixelStride
            val vRowStride = vPlane.rowStride
            val vPixStride = vPlane.pixelStride
            val yLimit = yBuf.limit()
            val uLimit = uBuf.limit()
            val vLimit = vBuf.limit()

            val argb = IntArray(outW * outH)
            var outIdx = 0
            for (dy in 0 until outH) {
                val sy = crop.top + dy * step
                val yRowOff = sy * yRowStride
                val uvY = sy shr 1
                val uRowOff = uvY * uRowStride
                val vRowOff = uvY * vRowStride
                for (dx in 0 until outW) {
                    val sx = crop.left + dx * step
                    val yPos = (yRowOff + sx * yPixStride).coerceIn(0, yLimit - 1)
                    val uvX = sx shr 1
                    val uPos = (uRowOff + uvX * uPixStride).coerceIn(0, uLimit - 1)
                    val vPos = (vRowOff + uvX * vPixStride).coerceIn(0, vLimit - 1)

                    val yVal = (yBuf.get(yPos).toInt() and 0xFF) - 16
                    val uVal = (uBuf.get(uPos).toInt() and 0xFF) - 128
                    val vVal = (vBuf.get(vPos).toInt() and 0xFF) - 128

                    val yMul = if (yVal > 0) 1192 * yVal else 0
                    val r = ((yMul + 1634 * vVal) shr 10).coerceIn(0, 255)
                    val g = ((yMul - 833 * vVal - 400 * uVal) shr 10).coerceIn(0, 255)
                    val b = ((yMul + 2066 * uVal) shr 10).coerceIn(0, 255)
                    argb[outIdx++] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
            val rawBmp = Bitmap.createBitmap(argb, outW, outH, Bitmap.Config.ARGB_8888)
            val normRot = ((rotation % 360) + 360) % 360
            return if (normRot == 0) {
                rawBmp
            } else {
                val m = android.graphics.Matrix().apply { postRotate(normRot.toFloat()) }
                val rotated = Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, m, true)
                if (rotated !== rawBmp) rawBmp.recycle()
                rotated
            }
        }

        fun release() {
            runCatching { lastFrameBitmap?.recycle() }
            lastFrameBitmap = null
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            codec = null
            runCatching { extractor.release() }
        }
    }

    private fun resolveFrameBitmap(
        context: Context,
        clip: TimelineClip,
        relMs: Long,
        targetW: Int,
        targetH: Int,
        imageCache: MutableMap<String, Bitmap?>,
        retrieverCache: MutableMap<String, MediaMetadataRetriever?>,
        decoderCache: MutableMap<String, SequentialVideoDecoder?>,
        sourceDurCache: MutableMap<String, Long>,
        frameCache: MutableMap<String, Bitmap?>,
    ): Bitmap? {
        val uriStr = clip.mediaUri ?: return null
        if (clip.isVideoMedia()) {
            val spd = clip.speed.coerceIn(0.1f, 100f)
            val rawMs = if (clip.frozen) 0L else (relMs * spd).toLong()

            // Primary path: real sequential MediaExtractor + MediaCodec decoder (never repeats frame 0!)
            if (!clip.reversed) {
                val decoder = decoderCache.getOrPut(clip.id) {
                    runCatching {
                        SequentialVideoDecoder(context, uriStr, targetW, targetH)
                    }.getOrNull()
                }
                if (decoder != null) {
                    val safeMs = if (decoder.durationMs > 0L) rawMs.coerceIn(0L, (decoder.durationMs - 10L).coerceAtLeast(0L)) else rawMs
                    val decoded = runCatching { decoder.frameAt(safeMs) }.getOrNull()
                    if (decoded != null && !decoded.isRecycled) return decoded
                }
            }

            // Fallback path (used for reversed clips or codecs unsupported by ByteBuffer decoder)
            val retriever = retrieverCache.getOrPut(clip.id) {
                runCatching {
                    MediaMetadataRetriever().also { setRetrieverDataSourceSafe(context, it, uriStr) }
                }.getOrNull()
            } ?: return null

            val srcDurMs = sourceDurCache.getOrPut(clip.id) {
                runCatching {
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: clip.durationMs
                }.getOrDefault(clip.durationMs).coerceAtLeast(100L)
            }
            val effectiveMs = if (clip.frozen) {
                0L
            } else if (clip.reversed) {
                (srcDurMs - rawMs).coerceIn(0L, srcDurMs)
            } else {
                rawMs.coerceIn(0L, srcDurMs)
            }
            val bucketMs = (effectiveMs / 33L) * 33L
            val cacheKey = "${clip.id}_$bucketMs"
            if (frameCache.containsKey(cacheKey)) return frameCache[cacheKey]
            val frameUs = bucketMs * 1000L
            val raw = runCatching {
                retriever.getFrameAtTime(frameUs, MediaMetadataRetriever.OPTION_CLOSEST)
                    ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        retriever.getScaledFrameAtTime(frameUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, targetW, targetH)
                    } else {
                        retriever.getFrameAtTime(frameUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    }
            }.getOrNull()
            if (frameCache.size > 10) {
                val firstKey = frameCache.keys.firstOrNull()
                if (firstKey != null) {
                    runCatching { frameCache.remove(firstKey)?.recycle() }
                }
            }
            frameCache[cacheKey] = raw
            return raw
        }

        return imageCache.getOrPut(clip.id) {
            runCatching {
                val uri = Uri.parse(uriStr)
                val bytes = when (uri.scheme) {
                    "file" -> File(uri.path.orEmpty()).readBytes()
                    "content" -> context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    else -> {
                        val f = File(uriStr)
                        if (f.exists()) f.readBytes() else null
                    }
                } ?: return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / sample > targetW * 2 || bounds.outHeight / sample > targetH * 2) {
                    sample *= 2
                }
                BitmapFactory.decodeByteArray(
                    bytes,
                    0,
                    bytes.size,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                )
            }.getOrNull()
        }
    }

    private fun drawMediaClip(
        canvas: Canvas,
        clip: TimelineClip,
        bitmap: Bitmap?,
        playheadMs: Long,
        anim: ClipEffectsEngine.ClipAnimState,
        fxMotion: ClipEffectsEngine.FxMotionState,
        xPct: Float,
        yPct: Float,
        scalePct: Float,
        rotationDeg: Float,
        alpha: Float,
        canvasW: Int,
        canvasH: Int,
        paint: Paint,
    ) {
        val cx = canvasW * (xPct / 100f) + anim.transX + fxMotion.shakeX
        val cy = canvasH * (yPct / 100f) + anim.transY + fxMotion.shakeY
        val scale = (scalePct / 100f).coerceIn(0.1f, 4f) * anim.scale * fxMotion.zoom
        val sx = if (clip.flipH) -scale else scale
        val sy = if (clip.flipV) -scale else scale

        val drawW = if (clip.trackType == TrackType.OVERLAY) canvasW * 0.56f else canvasW.toFloat()
        val drawH = if (clip.trackType == TrackType.OVERLAY) canvasH * 0.56f else canvasH.toFloat()
        val destRect = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(rotationDeg + anim.rotZ + fxMotion.rotZ)
        canvas.scale(sx, sy)

        // Wipe reveal animation parity
        if (anim.wipeMode == "left") {
            canvas.clipRect(destRect.left, destRect.top, destRect.left + destRect.width() * anim.wipeProgress, destRect.bottom)
        } else if (anim.wipeMode == "up") {
            val inv = 1f - anim.wipeProgress
            canvas.clipRect(destRect.left, destRect.top + destRect.height() * inv, destRect.right, destRect.bottom)
        }

        // Convert Compose ColorMatrix float[20] to android.graphics.ColorMatrix
        val composeCm = buildClipColorMatrix(clip, fxMotion.fxKey)
        paint.colorFilter = ColorMatrixColorFilter(ColorMatrix(composeCm.values))
        paint.alpha = (alpha * 255f).roundToInt().coerceIn(0, 255)

        val keyedBitmap = if (bitmap != null && !bitmap.isRecycled && CutoutProcessor.isCutoutActive(clip)) {
            CutoutProcessor.applyCutout(bitmap, clip)
        } else {
            bitmap
        }

        CutoutProcessor.applyFeatheredMask(canvas, clip.maskShape, destRect, clip.maskFeather) { targetCanvas ->
            if (keyedBitmap != null && !keyedBitmap.isRecycled) {
                val l = (clip.cropL / 100f).coerceIn(0f, 0.45f)
                val t = (clip.cropT / 100f).coerceIn(0f, 0.45f)
                val r = (clip.cropR / 100f).coerceIn(0f, 0.45f)
                val b = (clip.cropB / 100f).coerceIn(0f, 0.45f)
                val srcRect = Rect(
                    (keyedBitmap.width * l).roundToInt(),
                    (keyedBitmap.height * t).roundToInt(),
                    (keyedBitmap.width * (1f - r)).roundToInt().coerceAtLeast(1),
                    (keyedBitmap.height * (1f - b)).roundToInt().coerceAtLeast(1),
                )
                val srcW = (srcRect.right - srcRect.left).coerceAtLeast(1).toFloat()
                val srcH = (srcRect.bottom - srcRect.top).coerceAtLeast(1).toFloat()
                val fitScale = if (clip.fitMode == "fill") {
                    maxOf(drawW / srcW, drawH / srcH)
                } else {
                    minOf(drawW / srcW, drawH / srcH)
                }
                val fw = srcW * fitScale
                val fh = srcH * fitScale
                val dst = RectF(-fw / 2f, -fh / 2f, fw / 2f, fh / 2f)
                targetCanvas.clipRect(destRect)
                targetCanvas.drawBitmap(keyedBitmap, srcRect, dst, paint)
            } else {
                val c1 = parseCssColor(clip.colorHex, androidx.compose.ui.graphics.Color(0xFF4F46E5))
                val c2 = parseCssColor(clip.gradientEndHex ?: clip.colorHex, androidx.compose.ui.graphics.Color(0xFF1E1B4B))
                val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        destRect.left,
                        destRect.top,
                        destRect.right,
                        destRect.bottom,
                        toArgbInt(c1),
                        toArgbInt(c2),
                        Shader.TileMode.CLAMP,
                    )
                    colorFilter = paint.colorFilter
                    this.alpha = paint.alpha
                }
                targetCanvas.drawRect(destRect, gradPaint)
            }
            // Shared FX post-process overlays (vignette, leak, disco, flash, scanlines, grain, chromatic, glitch, cinematic, videocam)
            ClipEffectsEngine.drawFxPostProcess(targetCanvas, clip, destRect, playheadMs, fxMotion)
        }

        if (keyedBitmap != null && keyedBitmap !== bitmap && !keyedBitmap.isRecycled) {
            keyedBitmap.recycle()
        }
        paint.colorFilter = null
        paint.alpha = 255
        canvas.restore()
    }

    private fun drawTextClip(
        canvas: Canvas,
        clip: TimelineClip,
        playheadMs: Long,
        xPct: Float,
        yPct: Float,
        scalePct: Float,
        rotationDeg: Float,
        shiftX: Float,
        shiftY: Float,
        alpha: Float,
        canvasW: Int,
        canvasH: Int,
    ) {
        val text = ClipEffectsEngine.resolveAnimatedText(clip, playheadMs)
        val textColor = toArgbInt(parseCssColor(clip.textColor, androidx.compose.ui.graphics.Color.White))
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = (clip.fontSize * (canvasH / 720f)).coerceIn(18f, 160f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            this.alpha = (alpha * 255f).roundToInt().coerceIn(0, 255)
            val shadowColor = if (clip.animation.lowercase() == "karaoke") {
                Color.argb((230 * alpha).roundToInt(), 129, 140, 248)
            } else {
                Color.argb((180 * alpha).roundToInt(), 0, 0, 0)
            }
            setShadowLayer(if (clip.animation.lowercase() == "karaoke") 16f else 6f, 0f, 3f, shadowColor)
        }
        val alignment = when (clip.textAlign) {
            "left" -> Layout.Alignment.ALIGN_NORMAL
            "right" -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_CENTER
        }
        val maxW = (canvasW * 0.86f).roundToInt().coerceAtLeast(120)
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, textPaint, maxW)
            .setAlignment(alignment)
            .setIncludePad(false)
            .build()

        val maxLineW = (0 until layout.lineCount).maxOfOrNull { layout.getLineWidth(it) } ?: 60f
        val boxW = maxLineW + 44f
        val boxH = layout.height + 24f

        canvas.save()
        canvas.translate(canvasW * (xPct / 100f) + shiftX, canvasH * (yPct / 100f) + shiftY)
        canvas.rotate(rotationDeg)
        val s = (scalePct / 100f).coerceIn(0.2f, 4f)
        canvas.scale(if (clip.flipH) -s else s, if (clip.flipV) -s else s)

        if (clip.textBg.isNotBlank()) {
            val bgColor = toArgbInt(parseCssColor(clip.textBg, androidx.compose.ui.graphics.Color.Transparent))
            if (Color.alpha(bgColor) > 0) {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = bgColor
                    this.alpha = ((Color.alpha(bgColor) / 255f) * alpha * 255f).roundToInt().coerceIn(0, 255)
                }
                canvas.drawRoundRect(
                    RectF(-boxW / 2f, -boxH / 2f, boxW / 2f, boxH / 2f),
                    16f,
                    16f,
                    bgPaint,
                )
            }
        }
        canvas.translate(-maxW / 2f, -layout.height / 2f)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun buildMaskPath(shape: String, rect: RectF): Path? {
        if (shape.isBlank() || shape == "none") return null
        val path = Path()
        val cx = rect.centerX()
        val cy = rect.centerY()
        val r = minOf(rect.width(), rect.height()) / 2f
        when (shape) {
            "circle" -> path.addCircle(cx, cy, r * 0.94f, Path.Direction.CW)
            "rounded" -> path.addRoundRect(rect, r * 0.25f, r * 0.25f, Path.Direction.CW)
            "split_h" -> path.addRect(rect.left, rect.top + rect.height() * 0.16f, rect.right, rect.bottom - rect.height() * 0.16f, Path.Direction.CW)
            "split_v" -> path.addRect(rect.left + rect.width() * 0.18f, rect.top, rect.right - rect.width() * 0.18f, rect.bottom, Path.Direction.CW)
            "filmstrip" -> path.addRect(rect.left, rect.top + rect.height() * 0.14f, rect.right, rect.bottom - rect.height() * 0.14f, Path.Direction.CW)
            "diagonal" -> {
                path.moveTo(rect.left, rect.top + rect.height() * 0.14f)
                path.lineTo(rect.right, rect.top)
                path.lineTo(rect.right, rect.bottom - rect.height() * 0.14f)
                path.lineTo(rect.left, rect.bottom)
                path.close()
            }
            "diamond" -> {
                path.moveTo(cx, rect.top)
                path.lineTo(rect.right, cy)
                path.lineTo(cx, rect.bottom)
                path.lineTo(rect.left, cy)
                path.close()
            }
            "star" -> {
                val outer = r * 0.95f
                val inner = r * 0.42f
                for (i in 0 until 10) {
                    val rad = if (i % 2 == 0) outer else inner
                    val angle = -PI / 2.0 + i * PI / 5.0
                    val x = (cx + cos(angle) * rad).toFloat()
                    val y = (cy + sin(angle) * rad).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
            "heart" -> {
                val w = r * 1.85f
                val h = r * 1.7f
                path.moveTo(cx, cy + h * 0.48f)
                path.cubicTo(cx - w * 0.6f, cy + h * 0.1f, cx - w * 0.5f, cy - h * 0.5f, cx, cy - h * 0.15f)
                path.cubicTo(cx + w * 0.5f, cy - h * 0.5f, cx + w * 0.6f, cy + h * 0.1f, cx, cy + h * 0.48f)
                path.close()
            }
            else -> return null
        }
        return path
    }

    private fun toArgbInt(c: androidx.compose.ui.graphics.Color): Int = Color.argb(
        (c.alpha * 255f).roundToInt().coerceIn(0, 255),
        (c.red * 255f).roundToInt().coerceIn(0, 255),
        (c.green * 255f).roundToInt().coerceIn(0, 255),
        (c.blue * 255f).roundToInt().coerceIn(0, 255),
    )

    suspend fun saveToGallery(context: Context, file: File, title: String): Result<Uri> =
        withContext(Dispatchers.IO) {
            runCatching {
                val displayName = "${title.replace(Regex("[^a-zA-Z0-9._ -]+"), "_").take(50)}.mp4"
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Video-Editor-AI")
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore entry")
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(file).use { input -> input.copyTo(out) }
                } ?: error("Could not open MediaStore output stream")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                uri
            }
        }

    fun shareVideo(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share video").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openVideo(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Play video").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
