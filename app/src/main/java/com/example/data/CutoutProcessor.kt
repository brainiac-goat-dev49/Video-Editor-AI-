package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.BlurMaskFilter
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import com.example.ui.screens.parseCssColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Offline, tokenless pixel cutout & keying engine inspired by Concat's chroma-key, luma-key,
 * remove-black, and feathered mask pipeline. Runs identically on preview frames, PNG snapshots,
 * and MP4 export frames with zero cloud calls or API keys.
 */
object CutoutProcessor {

    private const val BLANK_BELOW = 10

    fun isCutoutActive(clip: TimelineClip): Boolean {
        val m = clip.cutoutMode.lowercase()
        return m == "chroma" || m == "luma" || m == "remove_black"
    }

    /**
     * Returns a new ARGB_8888 bitmap with alpha keyed according to [clip]'s cutout settings.
     * Returns [source] unchanged if cutout is disabled or the bitmap is invalid.
     */
    fun applyCutout(source: Bitmap, clip: TimelineClip): Bitmap {
        val mode = clip.cutoutMode.lowercase()
        if (mode != "chroma" && mode != "luma" && mode != "remove_black") return source
        if (source.isRecycled || source.width <= 0 || source.height <= 0) return source

        val w = source.width
        val h = source.height
        val total = w * h
        val pixels = IntArray(total)
        val working = if (source.config == Bitmap.Config.ARGB_8888) {
            source
        } else {
            source.copy(Bitmap.Config.ARGB_8888, false) ?: return source
        }
        working.getPixels(pixels, 0, w, 0, 0, w, h)

        val thresh = clip.cutoutThreshold.coerceIn(0.02f, 0.95f)
        val soft = clip.cutoutSoftness.coerceIn(0.01f, 0.6f)
        val invert = clip.cutoutInvert

        when (mode) {
            "chroma" -> {
                val targetCol = parseCssColor(clip.cutoutColorHex, androidx.compose.ui.graphics.Color.Green)
                val tr = targetCol.red
                val tg = targetCol.green
                val tb = targetCol.blue
                val isGreenKey = tg > tr * 1.15f && tg > tb * 1.15f
                val isBlueKey = tb > tr * 1.15f && tb > tg * 1.15f

                // Convert target chroma into CbCr space for lighting-invariant distance matching
                val tCb = -0.168736f * tr - 0.331264f * tg + 0.5f * tb
                val tCr = 0.5f * tr - 0.418688f * tg - 0.081312f * tb

                val inner = thresh * 0.55f
                val outer = (thresh + soft * 0.55f).coerceAtLeast(inner + 0.01f)
                val span = (outer - inner).coerceAtLeast(0.001f)

                for (i in 0 until total) {
                    val px = pixels[i]
                    val origA = (px ushr 24) and 0xFF
                    if (origA == 0) continue
                    var r = ((px ushr 16) and 0xFF) / 255f
                    var g = ((px ushr 8) and 0xFF) / 255f
                    var b = (px and 0xFF) / 255f

                    val cb = -0.168736f * r - 0.331264f * g + 0.5f * b
                    val cr = 0.5f * r - 0.418688f * g - 0.081312f * b
                    val dist = sqrt((cb - tCb) * (cb - tCb) + (cr - tCr) * (cr - tCr))

                    var alphaFactor = ((dist - inner) / span).coerceIn(0f, 1f)
                    // Smoothstep curve for cleaner anti-aliased edges
                    alphaFactor = alphaFactor * alphaFactor * (3f - 2f * alphaFactor)
                    if (invert) alphaFactor = 1f - alphaFactor

                    // Despill edge pixels so green/blue fringe doesn't bleed onto hair/shoulders
                    if (!invert && alphaFactor > 0.02f && alphaFactor < 0.98f) {
                        if (isGreenKey) {
                            val maxRb = max(r, b)
                            if (g > maxRb) g = maxRb + (g - maxRb) * (1f - (1f - alphaFactor) * 0.85f)
                        } else if (isBlueKey) {
                            val maxRg = max(r, g)
                            if (b > maxRg) b = maxRg + (b - maxRg) * (1f - (1f - alphaFactor) * 0.85f)
                        }
                    }

                    var outA = (origA * alphaFactor).roundToInt().coerceIn(0, 255)
                    if (outA < BLANK_BELOW) outA = 0
                    val or = (r * 255f).roundToInt().coerceIn(0, 255)
                    val og = (g * 255f).roundToInt().coerceIn(0, 255)
                    val ob = (b * 255f).roundToInt().coerceIn(0, 255)
                    pixels[i] = (outA shl 24) or (or shl 16) or (og shl 8) or ob
                }
            }
            "luma" -> {
                val outer = (thresh + soft).coerceAtLeast(thresh + 0.01f)
                val span = (outer - thresh).coerceAtLeast(0.001f)
                for (i in 0 until total) {
                    val px = pixels[i]
                    val origA = (px ushr 24) and 0xFF
                    if (origA == 0) continue
                    val r = ((px ushr 16) and 0xFF) / 255f
                    val g = ((px ushr 8) and 0xFF) / 255f
                    val b = (px and 0xFF) / 255f
                    val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
                    var alphaFactor = ((luma - thresh) / span).coerceIn(0f, 1f)
                    alphaFactor = alphaFactor * alphaFactor * (3f - 2f * alphaFactor)
                    if (invert) alphaFactor = 1f - alphaFactor
                    var outA = (origA * alphaFactor).roundToInt().coerceIn(0, 255)
                    if (outA < BLANK_BELOW) outA = 0
                    pixels[i] = (outA shl 24) or (px and 0x00FFFFFF)
                }
            }
            "remove_black" -> {
                // Concat remove-black: un-premultiply RGB over black using peak channel intensity
                val floor = (thresh * 0.45f).coerceIn(0.01f, 0.45f)
                val ceil = (floor + soft * 0.9f).coerceAtLeast(floor + 0.08f)
                val span = (ceil - floor).coerceAtLeast(0.001f)
                for (i in 0 until total) {
                    val px = pixels[i]
                    val origA = (px ushr 24) and 0xFF
                    if (origA == 0) continue
                    val r = ((px ushr 16) and 0xFF) / 255f
                    val g = ((px ushr 8) and 0xFF) / 255f
                    val b = (px and 0xFF) / 255f
                    val peak = max(r, max(g, b))
                    var alphaFactor = ((peak - floor) / span).coerceIn(0f, 1f)
                    if (invert) alphaFactor = 1f - alphaFactor
                    val outA = if ((origA * alphaFactor).roundToInt() < BLANK_BELOW) 0 else (origA * alphaFactor).roundToInt().coerceIn(0, 255)
                    if (!invert && alphaFactor > 0.02f) {
                        val inv = 1f / alphaFactor.coerceAtLeast(0.15f)
                        val or = (r * inv * 255f).roundToInt().coerceIn(0, 255)
                        val og = (g * inv * 255f).roundToInt().coerceIn(0, 255)
                        val ob = (b * inv * 255f).roundToInt().coerceIn(0, 255)
                        pixels[i] = (outA shl 24) or (or shl 16) or (og shl 8) or ob
                    } else {
                        pixels[i] = (outA shl 24) or (px and 0x00FFFFFF)
                    }
                }
            }
        }

        if (working !== source && !working.isRecycled) {
            working.recycle()
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Builds a feathered mask bitmap or Canvas Path matching preview & export shapes.
     */
    fun buildMaskPath(shape: String, rect: RectF): Path? {
        if (shape.isBlank() || shape == "none" || shape == "vignette") return null
        val path = Path()
        val cx = rect.centerX()
        val cy = rect.centerY()
        val r = min(rect.width(), rect.height()) / 2f
        when (shape.lowercase()) {
            "circle" -> path.addCircle(cx, cy, r * 0.94f, Path.Direction.CW)
            "rounded" -> path.addRoundRect(rect, r * 0.25f, r * 0.25f, Path.Direction.CW)
            "split_h" -> path.addRect(
                rect.left,
                rect.top + rect.height() * 0.14f,
                rect.right,
                rect.bottom - rect.height() * 0.14f,
                Path.Direction.CW,
            )
            "split_v" -> path.addRect(
                rect.left + rect.width() * 0.16f,
                rect.top,
                rect.right - rect.width() * 0.16f,
                rect.bottom,
                Path.Direction.CW,
            )
            "mirror" -> path.addRect(
                rect.left + rect.width() * 0.08f,
                rect.top + rect.height() * 0.08f,
                rect.right - rect.width() * 0.08f,
                rect.bottom - rect.height() * 0.08f,
                Path.Direction.CW,
            )
            "filmstrip" -> path.addRect(
                rect.left,
                rect.top + rect.height() * 0.12f,
                rect.right,
                rect.bottom - rect.height() * 0.12f,
                Path.Direction.CW,
            )
            "diagonal" -> {
                path.moveTo(rect.left, rect.top + rect.height() * 0.12f)
                path.lineTo(rect.right, rect.top)
                path.lineTo(rect.right, rect.bottom - rect.height() * 0.12f)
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

    /**
     * Applies a feathered shape mask onto [canvas] around [destRect] using an offscreen alpha layer.
     */
    fun applyFeatheredMask(
        canvas: Canvas,
        shape: String,
        destRect: RectF,
        feather: Float,
        drawContent: (Canvas) -> Unit,
    ) {
        val path = buildMaskPath(shape, destRect)
        if (path == null) {
            drawContent(canvas)
            return
        }
        if (feather <= 0.01f) {
            canvas.save()
            canvas.clipPath(path)
            drawContent(canvas)
            canvas.restore()
            return
        }
        val blurPx = (min(destRect.width(), destRect.height()) * 0.12f * feather.coerceIn(0f, 1f)).coerceAtLeast(1f)
        val saveCount = canvas.saveLayer(destRect, null)
        drawContent(canvas)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            color = Color.WHITE
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawPath(path, maskPaint)
        canvas.restoreToCount(saveCount)
    }

    /**
     * Creates a downscaled blurred backdrop bitmap matching Concat's "blur" canvas mode.
     */
    fun createBlurredBackdrop(source: Bitmap, targetW: Int, targetH: Int, blurAmount: Float): Bitmap? {
        if (source.isRecycled || targetW <= 0 || targetH <= 0) return null
        return runCatching {
            val factor = (1f - blurAmount.coerceIn(0f, 1f) * 0.78f).coerceIn(0.18f, 0.7f)
            val sw = (targetW * factor * 0.18f).roundToInt().coerceIn(24, 160)
            val sh = (targetH * factor * 0.18f).roundToInt().coerceIn(24, 160)
            val small = Bitmap.createScaledBitmap(source, sw, sh, true)
            // Fast 2-pass box blur at tiny resolution for smooth creamy bokeh backdrop
            val blurred = boxBlurFast(small, radius = (3 + (blurAmount * 6).roundToInt()).coerceIn(2, 10))
            val out = Bitmap.createScaledBitmap(blurred, targetW, targetH, true)
            if (small !== blurred && !small.isRecycled) small.recycle()
            if (blurred !== out && !blurred.isRecycled) blurred.recycle()
            // Subtle dark scrim so foreground content pops crisply
            val c = Canvas(out)
            c.drawColor(Color.argb(65, 0, 0, 0))
            out
        }.getOrNull()
    }

    private fun boxBlurFast(src: Bitmap, radius: Int): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        val tmp = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val r = radius.coerceIn(1, min(w, h) / 2)
        // Horizontal pass
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                var sr = 0; var sg = 0; var sb = 0; var cnt = 0
                val x0 = (x - r).coerceAtLeast(0)
                val x1 = (x + r).coerceAtMost(w - 1)
                for (ix in x0..x1) {
                    val p = pixels[row + ix]
                    sr += (p ushr 16) and 0xFF
                    sg += (p ushr 8) and 0xFF
                    sb += p and 0xFF
                    cnt++
                }
                tmp[row + x] = (0xFF shl 24) or ((sr / cnt) shl 16) or ((sg / cnt) shl 8) or (sb / cnt)
            }
        }
        // Vertical pass
        for (x in 0 until w) {
            for (y in 0 until h) {
                var sr = 0; var sg = 0; var sb = 0; var cnt = 0
                val y0 = (y - r).coerceAtLeast(0)
                val y1 = (y + r).coerceAtMost(h - 1)
                for (iy in y0..y1) {
                    val p = tmp[iy * w + x]
                    sr += (p ushr 16) and 0xFF
                    sg += (p ushr 8) and 0xFF
                    sb += p and 0xFF
                    cnt++
                }
                pixels[y * w + x] = (0xFF shl 24) or ((sr / cnt) shl 16) or ((sg / cnt) shl 8) or (sb / cnt)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }
}
