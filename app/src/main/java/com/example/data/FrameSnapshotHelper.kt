package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.ui.screens.buildClipColorMatrix
import com.example.ui.screens.interpolateClipKeyframes
import com.example.ui.screens.parseCssColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * Renders the exact current playhead frame to a PNG bitmap and saves it to the device Gallery
 * via MediaStore (zero broad storage permissions required).
 */
object FrameSnapshotHelper {

    data class SnapshotResult(
        val ok: Boolean,
        val message: String,
    )

    suspend fun saveFrameSnapshotToGallery(
        context: Context,
        project: VideoProject,
        playheadMs: Long,
    ): SnapshotResult = withContext(Dispatchers.IO) {
        try {
            val (width, height) = ExportEngine.resolveDimensions(project.aspectRatio, 1080)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val bgColor = when (project.canvasMode) {
                "checker" -> Color.TRANSPARENT
                "color" -> composeToArgb(parseCssColor(project.canvasColorHex, androidx.compose.ui.graphics.Color.Black))
                else -> Color.BLACK
            }
            if (bgColor != Color.TRANSPARENT) {
                canvas.drawColor(bgColor)
            }

            val activeLayers = project.clips
                .filter {
                    it.visible && project.laneMeta[it.trackId]?.hidden != true &&
                        (it.trackType == TrackType.VIDEO || it.trackType == TrackType.OVERLAY || it.trackType == TrackType.TEXT) &&
                        playheadMs >= it.startTimeMs && playheadMs < it.startTimeMs + it.durationMs
                }
                .sortedBy { layerZ(it) }

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            val globalFxClip = project.clips.lastOrNull {
                it.visible && project.laneMeta[it.trackId]?.hidden != true &&
                    (it.trackType == TrackType.EFFECT || it.trackType == TrackType.FILTER) &&
                    playheadMs >= it.startTimeMs && playheadMs <= it.startTimeMs + it.durationMs
            }

            if (project.canvasMode == "blur") {
                val baseClip = activeLayers.firstOrNull { it.trackType == TrackType.VIDEO }
                if (baseClip != null) {
                    val baseBmp = decodeClipFrame(context, baseClip, (playheadMs - baseClip.startTimeMs).coerceAtLeast(0L), width, height)
                    if (baseBmp != null && !baseBmp.isRecycled) {
                        val blurred = CutoutProcessor.createBlurredBackdrop(baseBmp, width, height, project.canvasBlur)
                        if (blurred != null && !blurred.isRecycled) {
                            canvas.drawBitmap(blurred, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), paint)
                            blurred.recycle()
                        }
                        baseBmp.recycle()
                    }
                }
            }

            for (clip in activeLayers) {
                val pose = interpolateClipKeyframes(clip, playheadMs)
                val relMs = (playheadMs - clip.startTimeMs).coerceAtLeast(0L)
                val fadeMult = ClipEffectsEngine.computeFadeMultiplier(clip, playheadMs)
                val anim = ClipEffectsEngine.computeClipAnimation(clip, playheadMs, width.toFloat(), height.toFloat())
                val rawFx = if (clip.fx != "none") clip.fx else globalFxClip?.fx ?: "none"
                val fxMotion = ClipEffectsEngine.computeFxMotion(clip.copy(fx = rawFx), playheadMs, anim.blurPx)
                val alpha = (pose.opacity * fadeMult * anim.alpha).coerceIn(0f, 1f)
                if (alpha <= 0.005f) continue

                if (clip.trackType == TrackType.TEXT) {
                    drawTextLayer(canvas, clip, playheadMs, pose.x, pose.y, pose.scale * anim.scale, pose.rotation + anim.rotZ, anim.transX, anim.transY, alpha, width, height)
                } else {
                    val mediaBmp = decodeClipFrame(context, clip, relMs, width, height)
                    drawMediaLayer(canvas, clip.copy(fx = rawFx), mediaBmp, playheadMs, fxMotion, pose.x, pose.y, pose.scale * anim.scale, pose.rotation + anim.rotZ, anim.transX + fxMotion.shakeX, anim.transY + fxMotion.shakeY, alpha, width, height, paint)
                    if (mediaBmp != null && !mediaBmp.isRecycled) {
                        mediaBmp.recycle()
                    }
                }
            }

            val safeTitle = project.title
                .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
                .trim('_')
                .take(30)
                .ifBlank { "frame" }
            val secLabel = (playheadMs / 100L) / 10.0
            val fileName = "${safeTitle}_${secLabel}s_${System.currentTimeMillis()}.png"

            val saved = savePngToMediaStore(context, bitmap, fileName)
            bitmap.recycle()
            if (saved) {
                SnapshotResult(true, "Saved frame PNG to Gallery")
            } else {
                SnapshotResult(false, "Could not save frame PNG")
            }
        } catch (t: Throwable) {
            SnapshotResult(false, "Snapshot failed: ${t.message ?: "unknown error"}")
        }
    }

    private fun layerZ(clip: TimelineClip): Int = when {
        clip.trackId == "V1" -> 10
        clip.trackType == TrackType.VIDEO -> 10 + (clip.trackId.removePrefix("V").toIntOrNull() ?: 2).coerceIn(1, 30)
        clip.trackType == TrackType.OVERLAY || clip.trackId == "OV" -> 50
        clip.trackType == TrackType.TEXT || clip.trackId == "T1" -> 70
        else -> 0
    }

    private fun composeToArgb(c: androidx.compose.ui.graphics.Color): Int {
        return Color.argb(
            (c.alpha * 255f).roundToInt().coerceIn(0, 255),
            (c.red * 255f).roundToInt().coerceIn(0, 255),
            (c.green * 255f).roundToInt().coerceIn(0, 255),
            (c.blue * 255f).roundToInt().coerceIn(0, 255),
        )
    }

    private fun decodeClipFrame(
        context: Context,
        clip: TimelineClip,
        relMs: Long,
        targetW: Int,
        targetH: Int,
    ): Bitmap? {
        val uriStr = clip.mediaUri ?: clip.displayThumbUri() ?: return null
        if (clip.isVideoMedia() && !clip.mediaUri.isNullOrBlank()) {
            val retriever = MediaMetadataRetriever()
            return try {
                val uri = Uri.parse(uriStr)
                when (uri.scheme) {
                    "file" -> retriever.setDataSource(uri.path.orEmpty())
                    "content" -> retriever.setDataSource(context, uri)
                    else -> {
                        val f = File(uriStr)
                        if (f.exists()) retriever.setDataSource(f.absolutePath) else retriever.setDataSource(context, uri)
                    }
                }
                val srcDurMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.coerceAtLeast(100L) ?: clip.durationMs.coerceAtLeast(100L)
                val spd = clip.speed.coerceIn(0.1f, 100f)
                val rawMs = if (clip.frozen) 0L else (relMs * spd).toLong()
                val effMs = if (clip.reversed) (srcDurMs - rawMs).coerceIn(0L, srcDurMs) else rawMs.coerceIn(0L, srcDurMs)
                retriever.getFrameAtTime(effMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
                    ?: retriever.getFrameAtTime(effMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }

        return runCatching {
            val uri = Uri.parse(uriStr)
            val bytes = when (uri.scheme) {
                "file" -> File(uri.path.orEmpty()).readBytes()
                "content" -> context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                else -> File(uriStr).takeIf { it.exists() }?.readBytes()
            } ?: return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > targetW * 2 || bounds.outHeight / sample > targetH * 2) {
                sample *= 2
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }

    private fun drawMediaLayer(
        canvas: Canvas,
        clip: TimelineClip,
        bitmap: Bitmap?,
        playheadMs: Long,
        fxMotion: ClipEffectsEngine.FxMotionState,
        xPct: Float,
        yPct: Float,
        scalePct: Float,
        rotationDeg: Float,
        shiftX: Float,
        shiftY: Float,
        alpha: Float,
        canvasW: Int,
        canvasH: Int,
        paint: Paint,
    ) {
        val cx = canvasW * (xPct / 100f) + shiftX
        val cy = canvasH * (yPct / 100f) + shiftY
        val scale = (scalePct / 100f).coerceIn(0.1f, 4f) * fxMotion.zoom
        val sx = if (clip.flipH) -scale else scale
        val sy = if (clip.flipV) -scale else scale

        val drawW = if (clip.trackType == TrackType.OVERLAY) canvasW * 0.56f else canvasW.toFloat()
        val drawH = if (clip.trackType == TrackType.OVERLAY) canvasH * 0.56f else canvasH.toFloat()
        val destRect = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(rotationDeg + fxMotion.rotZ)
        canvas.scale(sx, sy)

        val cm = buildClipColorMatrix(clip, fxMotion.fxKey)
        paint.colorFilter = ColorMatrixColorFilter(ColorMatrix(cm.values))
        paint.alpha = (alpha * 255f).roundToInt().coerceIn(0, 255)

        val keyed = if (bitmap != null && !bitmap.isRecycled && CutoutProcessor.isCutoutActive(clip)) {
            CutoutProcessor.applyCutout(bitmap, clip)
        } else {
            bitmap
        }

        CutoutProcessor.applyFeatheredMask(canvas, clip.maskShape, destRect, clip.maskFeather) { targetCanvas ->
            if (keyed != null && !keyed.isRecycled) {
                val l = (clip.cropL / 100f).coerceIn(0f, 0.45f)
                val t = (clip.cropT / 100f).coerceIn(0f, 0.45f)
                val r = (clip.cropR / 100f).coerceIn(0f, 0.45f)
                val b = (clip.cropB / 100f).coerceIn(0f, 0.45f)
                val srcRect = Rect(
                    (keyed.width * l).roundToInt(),
                    (keyed.height * t).roundToInt(),
                    (keyed.width * (1f - r)).roundToInt().coerceAtLeast(1),
                    (keyed.height * (1f - b)).roundToInt().coerceAtLeast(1),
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
                targetCanvas.clipRect(destRect)
                targetCanvas.drawBitmap(keyed, srcRect, RectF(-fw / 2f, -fh / 2f, fw / 2f, fh / 2f), paint)
            } else {
                val c1 = composeToArgb(parseCssColor(clip.colorHex, androidx.compose.ui.graphics.Color(0xFF4F46E5)))
                val c2 = composeToArgb(parseCssColor(clip.gradientEndHex ?: clip.colorHex, androidx.compose.ui.graphics.Color(0xFF1E1B4B)))
                val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(destRect.left, destRect.top, destRect.right, destRect.bottom, c1, c2, Shader.TileMode.CLAMP)
                    colorFilter = paint.colorFilter
                    this.alpha = paint.alpha
                }
                targetCanvas.drawRect(destRect, gradPaint)
            }
            ClipEffectsEngine.drawFxPostProcess(targetCanvas, clip, destRect, playheadMs, fxMotion)
        }
        if (keyed != null && keyed !== bitmap && !keyed.isRecycled) keyed.recycle()
        paint.colorFilter = null
        paint.alpha = 255
        canvas.restore()
    }

    private fun drawTextLayer(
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
        val maxW = (canvasW * 0.86f).roundToInt().coerceAtLeast(64)
        val textSizePx = (clip.fontSize * (canvasW / 380f)).coerceIn(22f, 180f)
        val txtColor = composeToArgb(parseCssColor(clip.textColor, androidx.compose.ui.graphics.Color.White))
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = txtColor
            this.alpha = (Color.alpha(txtColor) * alpha).roundToInt().coerceIn(0, 255)
            textSize = textSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(12f, 0f, 3f, Color.argb((210 * alpha).roundToInt(), 0, 0, 0))
        }
        val alignment = when (clip.textAlign) {
            "left" -> Layout.Alignment.ALIGN_NORMAL
            "right" -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_CENTER
        }
        @Suppress("DEPRECATION")
        val layout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            StaticLayout.Builder.obtain(text, 0, text.length, textPaint, maxW).setAlignment(alignment).build()
        } else {
            StaticLayout(text, textPaint, maxW, alignment, 1.1f, 0f, false)
        }

        val cx = canvasW * (xPct / 100f) + shiftX
        val cy = canvasH * (yPct / 100f) + shiftY
        val s = (scalePct / 100f).coerceIn(0.2f, 4f)
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(rotationDeg)
        canvas.scale(if (clip.flipH) -s else s, if (clip.flipV) -s else s)
        val halfH = layout.height / 2f
        val bgCol = parseCssColor(clip.textBg, androidx.compose.ui.graphics.Color.Transparent)
        if (bgCol.alpha > 0.01f) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = composeToArgb(bgCol)
                this.alpha = (bgCol.alpha * alpha * 255f).roundToInt().coerceIn(0, 255)
            }
            val padH = 26f
            val padV = 14f
            canvas.drawRoundRect(
                RectF(-maxW / 2f - padH, -halfH - padV, maxW / 2f + padH, halfH + padV),
                20f,
                20f,
                bgPaint,
            )
        }
        canvas.translate(-maxW / 2f, -halfH)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun savePngToMediaStore(context: Context, bitmap: Bitmap, displayName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VideoEditorAI")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: return false
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                true
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "VideoEditorAI").apply { mkdirs() }
                val outFile = File(dir, displayName)
                FileOutputStream(outFile).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
                true
            }
        } catch (_: Throwable) {
            false
        }
    }
}
