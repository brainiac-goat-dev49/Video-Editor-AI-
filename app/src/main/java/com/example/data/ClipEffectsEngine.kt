package com.example.data

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Single shared math & post-process engine for clip animations, FX motion, and visual overlays.
 * Used by Preview Stage, MP4 ExportEngine, and FrameSnapshotHelper for 100% WYSIWYG parity.
 */
object ClipEffectsEngine {

    data class ClipAnimState(
        val scale: Float = 1f,
        val transX: Float = 0f,
        val transY: Float = 0f,
        val rotZ: Float = 0f,
        val rotX: Float = 0f,
        val rotY: Float = 0f,
        val alpha: Float = 1f,
        val blurPx: Float = 0f,
        val wipeProgress: Float = 1f,
        val wipeMode: String = "",
    )

    data class FxMotionState(
        val fxKey: String = "none",
        val fxStrength: Float = 1f,
        val fxSpeed: Float = 1f,
        val phase: Float = 0f,
        val zoom: Float = 1f,
        val shakeX: Float = 0f,
        val shakeY: Float = 0f,
        val rotZ: Float = 0f,
        val blurPx: Float = 0f,
    )

    fun normalizeFxKey(raw: String): String = when (raw.lowercase()) {
        "bw" -> "noir"
        "" -> "none"
        else -> raw.lowercase()
    }

    fun computeClipAnimation(
        clip: TimelineClip,
        playheadMs: Long,
        stageWPx: Float,
        stageHPx: Float,
    ): ClipAnimState {
        val elapsedSec = ((playheadMs - clip.startTimeMs).coerceAtLeast(0L)) / 1000f
        val remSec = ((clip.startTimeMs + clip.durationMs - playheadMs).coerceAtLeast(0L)) / 1000f
        val animKey = clip.animation.lowercase()
        val animMode = clip.animMode.lowercase()
        val animDur = clip.animDuration.coerceIn(0.15f, 3.0f)

        val inT = (elapsedSec / animDur).coerceIn(0f, 1f)
        val outT = (remSec / animDur).coerceIn(0f, 1f)
        val animProg = when (animMode) {
            "out" -> outT
            "combo" -> minOf(inT, outT)
            else -> inT
        }
        val inv = 1f - animProg

        val scale = when (animKey) {
            "zoom_in", "zoomin" -> 0.72f + 0.28f * animProg
            "zoom_out" -> 1.28f - 0.28f * animProg
            "pop" -> if (animProg < 0.7f) 0.5f + 0.62f * (animProg / 0.7f) else 1.12f - 0.12f * ((animProg - 0.7f) / 0.3f)
            "pulse" -> 1f + 0.06f * abs(sin(elapsedSec * 5f))
            else -> 1f
        }
        val transY = when (animKey) {
            "slide_up", "slideup" -> inv * (stageHPx * 0.22f)
            "slide_down" -> -inv * (stageHPx * 0.22f)
            "drop" -> -inv * inv * (stageHPx * 0.35f)
            "bounce" -> -abs(sin(elapsedSec * 7.5f)) * inv * (stageHPx * 0.11f)
            else -> 0f
        }
        val transX = when (animKey) {
            "slide_left", "slideleft" -> inv * (stageWPx * 0.24f)
            "slide_right" -> -inv * (stageWPx * 0.24f)
            "shake" -> sin(elapsedSec * 38f) * inv * (stageWPx * 0.028f)
            "glitch_in" -> if (inv > 0.02f && sin(elapsedSec * 60f) > 0.2f) sin(elapsedSec * 90f) * inv * (stageWPx * 0.04f) else 0f
            else -> 0f
        }
        val rotZ = when (animKey) {
            "spin" -> inv * 180f
            "rotate_zoom" -> inv * -45f
            "swing" -> sin(elapsedSec * 8f) * inv * 14f
            else -> 0f
        }
        val rotY = if (animKey == "flip_x") inv * 90f else 0f
        val rotX = if (animKey == "flip_y") inv * 90f else 0f
        val alpha = when (animKey) {
            "fade_in", "fade", "blur_in" -> animProg
            "flash" -> if (inv > 0.4f) 1f else (0.35f + 0.65f * (1f - inv / 0.4f))
            "glitch_in" -> if (inv > 0.1f && sin(elapsedSec * 55f) < -0.55f) 0.35f else 1f
            else -> 1f
        }
        val blurPx = if (animKey == "blur_in") inv * 16f else 0f
        val wipeMode = when {
            animKey == "wipe_left" && inv > 0.01f -> "left"
            animKey == "wipe_up" && inv > 0.01f -> "up"
            else -> ""
        }
        return ClipAnimState(
            scale = scale,
            transX = transX,
            transY = transY,
            rotZ = rotZ,
            rotX = rotX,
            rotY = rotY,
            alpha = alpha,
            blurPx = blurPx,
            wipeProgress = animProg,
            wipeMode = wipeMode,
        )
    }

    fun computeFxMotion(
        clip: TimelineClip,
        playheadMs: Long,
        baseBlurPx: Float = 0f,
    ): FxMotionState {
        val fxKey = normalizeFxKey(clip.fx)
        val fxStrength = (clip.fxRange / 100f).coerceIn(0f, 1f)
        val fxSpeed = clip.fxSpeed.coerceIn(0.05f, 3f)
        val elapsedSec = ((playheadMs - clip.startTimeMs).coerceAtLeast(0L)) / 1000f
        val phase = elapsedSec * fxSpeed * 4f

        val zoom = when (fxKey) {
            "minizoom" -> 1f + 0.06f * fxStrength * (0.5f + 0.5f * sin(phase))
            "beatzoom" -> 1f + 0.12f * fxStrength * abs(sin(phase * 1.6f))
            "slamzoom" -> 1f + 0.18f * fxStrength * (1f - ((elapsedSec * fxSpeed) % 1f))
            "tunnelzoom", "slowzooms" -> 1f + 0.16f * fxStrength * ((elapsedSec * 0.25f * fxSpeed) % 1f)
            "zoomlens" -> 1f + 0.1f * fxStrength * abs(sin(phase * 0.8f))
            else -> 1f
        }
        val shakeX = when (fxKey) {
            "shake", "camerashake", "flashshake", "kinetic" -> sin(phase * 5.2f) * 8f * fxStrength
            "glitch", "chromatic" -> if (sin(phase * 7.5f) > 0.78f) 6f * fxStrength else 0f
            else -> 0f
        }
        val shakeY = when (fxKey) {
            "camerashake", "flashshake" -> sin(phase * 4.3f) * 5f * fxStrength
            else -> 0f
        }
        val rotZ = when (fxKey) {
            "wobblyflash" -> sin(phase * 2.5f) * 2.5f * fxStrength
            else -> 0f
        }
        val blurPx = baseBlurPx + when (fxKey) {
            "blur" -> 8f * fxStrength
            "camfocus" -> 3.5f * fxStrength * abs(sin(phase * 0.4f))
            else -> 0f
        }
        return FxMotionState(
            fxKey = fxKey,
            fxStrength = fxStrength,
            fxSpeed = fxSpeed,
            phase = phase,
            zoom = zoom,
            shakeX = shakeX,
            shakeY = shakeY,
            rotZ = rotZ,
            blurPx = blurPx,
        )
    }

    /**
     * Resolves visible text characters for animated text/captions (typewriter reveal).
     */
    fun resolveAnimatedText(clip: TimelineClip, playheadMs: Long): String {
        val raw = clip.textContent?.ifBlank { clip.name } ?: clip.name
        if (clip.animation.lowercase() == "typewriter") {
            val localSec = ((playheadMs - clip.startTimeMs).coerceAtLeast(0L)) / 1000f
            val durSec = (clip.durationMs / 1000f).coerceAtLeast(0.2f)
            val frac = (localSec / minOf(durSec * 0.75f, 1.8f)).coerceIn(0f, 1f)
            return raw.take(ceil(raw.length * frac).toInt().coerceAtLeast(1))
        }
        return raw
    }

    /**
     * Computes exact fade-in & fade-out ramp multiplier for both video opacity and audio gain.
     */
    fun computeFadeMultiplier(clip: TimelineClip, playheadMs: Long): Float {
        val relMs = (playheadMs - clip.startTimeMs).coerceAtLeast(0L)
        val remMs = ((clip.startTimeMs + clip.durationMs) - playheadMs).coerceAtLeast(0L)
        val fadeIn = if (clip.fadeIn > 0.01f) (relMs / (clip.fadeIn * 1000f)).coerceIn(0f, 1f) else 1f
        val fadeOut = if (clip.fadeOut > 0.01f) (remMs / (clip.fadeOut * 1000f)).coerceIn(0f, 1f) else 1f
        return (fadeIn * fadeOut).coerceIn(0f, 1f)
    }

    /**
     * Draws FX post-process overlays onto an Android Canvas (shared by ExportEngine & FrameSnapshotHelper)
     * so exported MP4s and PNG snapshots match the live Jetpack Compose preview stage.
     */
    fun drawFxPostProcess(
        canvas: Canvas,
        clip: TimelineClip,
        rect: RectF,
        playheadMs: Long,
        fx: FxMotionState,
    ) {
        val w = rect.width()
        val h = rect.height()
        if (w <= 1f || h <= 1f) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val fxKey = fx.fxKey
        val strength = fx.fxStrength

        // Vignette
        val vigAmount = (clip.vignette / 100f).coerceIn(0f, 1f) +
            if (clip.maskShape == "vignette" || fxKey == "noir" || fxKey == "grim") 0.45f else 0f
        if (vigAmount > 0.04f) {
            paint.shader = RadialGradient(
                rect.centerX(),
                rect.centerY(),
                maxOf(w, h) * 0.65f,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb((vigAmount * 0.78f * 255f).roundToInt().coerceIn(0, 220), 0, 0, 0),
                ),
                floatArrayOf(0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(rect, paint)
            paint.shader = null
        }

        // Light leak
        if (fxKey == "leak") {
            paint.shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    Color.argb((110 * strength).roundToInt().coerceIn(0, 180), 251, 146, 60),
                    Color.TRANSPARENT,
                    Color.argb((85 * strength).roundToInt().coerceIn(0, 160), 244, 63, 94),
                ),
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(rect, paint)
            paint.shader = null
        }

        // Disco neon wash
        if (fxKey == "disco") {
            val a = (74 * strength).roundToInt().coerceIn(0, 130)
            paint.color = if (sin(fx.phase * 1.4f) > 0f) Color.argb(a, 168, 85, 247) else Color.argb(a, 34, 211, 238)
            canvas.drawRect(rect, paint)
        }

        // Strobe flashes
        if (fxKey == "partyflash" || fxKey == "wobblyflash" || fxKey == "flashshake" || fxKey == "onoff") {
            val pulse = (abs(sin(fx.phase * 2.2f)) - 0.58f).coerceAtLeast(0f) * 1.4f * strength
            if (pulse > 0.02f) {
                paint.color = Color.argb((pulse.coerceIn(0f, 0.5f) * 255f).roundToInt(), 255, 255, 255)
                canvas.drawRect(rect, paint)
            }
        }

        // Chromatic RGB side edges
        if (fxKey == "chromatic") {
            val edgeW = (w * 0.025f).coerceAtLeast(6f)
            paint.color = Color.argb((85 * strength).roundToInt().coerceIn(0, 120), 34, 211, 238)
            canvas.drawRect(rect.left, rect.top, rect.left + edgeW, rect.bottom, paint)
            paint.color = Color.argb((85 * strength).roundToInt().coerceIn(0, 120), 232, 121, 249)
            canvas.drawRect(rect.right - edgeW, rect.top, rect.right, rect.bottom, paint)
        }

        // Glitch horizontal bars
        if (fxKey == "glitch" && sin(fx.phase * 6.5f) > 0.55f) {
            paint.color = Color.argb((95 * strength).roundToInt().coerceIn(0, 140), 34, 211, 238)
            canvas.drawRect(rect.left, rect.top + h * 0.22f, rect.left + w * 0.78f, rect.top + h * 0.26f, paint)
            paint.color = Color.argb((95 * strength).roundToInt().coerceIn(0, 140), 232, 121, 249)
            canvas.drawRect(rect.left + w * 0.24f, rect.top + h * 0.58f, rect.right, rect.top + h * 0.62f, paint)
        }

        // Cinematic letterbox bars
        if (fxKey == "cinematic") {
            val barH = h * 0.09f
            paint.color = Color.argb((220 * strength).roundToInt().coerceIn(0, 245), 0, 0, 0)
            canvas.drawRect(rect.left, rect.top, rect.right, rect.top + barH, paint)
            canvas.drawRect(rect.left, rect.bottom - barH, rect.right, rect.bottom, paint)
        }

        // Old TV / rolling film scanlines
        if (fxKey == "oldtv" || fxKey == "rollfilm") {
            paint.color = Color.argb((46 * strength).roundToInt().coerceIn(0, 100), 0, 0, 0)
            paint.strokeWidth = 2f
            val step = (h / 95f).coerceAtLeast(5f)
            var y = rect.top
            while (y < rect.bottom) {
                canvas.drawLine(rect.left, y, rect.right, y, paint)
                y += step
            }
        }

        // Camcorder viewfinder brackets + REC dot
        if (fxKey == "videocam") {
            val pad = minOf(w, h) * 0.06f
            val arm = minOf(w, h) * 0.09f
            paint.color = Color.argb(220, 255, 255, 255)
            paint.strokeWidth = (minOf(w, h) * 0.005f).coerceAtLeast(2f)
            canvas.drawLine(rect.left + pad, rect.top + pad, rect.left + pad + arm, rect.top + pad, paint)
            canvas.drawLine(rect.left + pad, rect.top + pad, rect.left + pad, rect.top + pad + arm, paint)
            canvas.drawLine(rect.right - pad, rect.top + pad, rect.right - pad - arm, rect.top + pad, paint)
            canvas.drawLine(rect.right - pad, rect.top + pad, rect.right - pad, rect.top + pad + arm, paint)
            canvas.drawLine(rect.left + pad, rect.bottom - pad, rect.left + pad + arm, rect.bottom - pad, paint)
            canvas.drawLine(rect.left + pad, rect.bottom - pad, rect.left + pad, rect.bottom - pad - arm, paint)
            canvas.drawLine(rect.right - pad, rect.bottom - pad, rect.right - pad - arm, rect.bottom - pad, paint)
            canvas.drawLine(rect.right - pad, rect.bottom - pad, rect.right - pad, rect.bottom - pad - arm, paint)
            if (sin(fx.phase * 1.2f) > -0.2f) {
                paint.color = Color.rgb(239, 68, 68)
                canvas.drawCircle(rect.left + pad + arm * 0.45f, rect.top + pad + arm * 0.45f, arm * 0.16f, paint)
            }
        }

        // Film grain
        val grainAmt = (clip.grainAdj / 100f).coerceIn(0f, 1f) + if (fxKey == "grain") 0.55f * strength else 0f
        if (grainAmt > 0.08f) {
            val count = (grainAmt * 220).toInt()
            val seedBase = (playheadMs / 90L).toInt()
            val rad = (maxOf(w, h) / 720f).coerceIn(1f, 2.5f)
            for (i in 0 until count) {
                val px = rect.left + (((i * 73 + seedBase * 31) % 997) / 997f) * w
                val py = rect.top + (((i * 151 + seedBase * 47) % 991) / 991f) * h
                paint.color = if ((i + seedBase) % 2 == 0) {
                    Color.argb((42 * grainAmt).roundToInt().coerceIn(0, 120), 255, 255, 255)
                } else {
                    Color.argb((54 * grainAmt).roundToInt().coerceIn(0, 140), 0, 0, 0)
                }
                canvas.drawCircle(px, py, rad, paint)
            }
        }
    }
}
