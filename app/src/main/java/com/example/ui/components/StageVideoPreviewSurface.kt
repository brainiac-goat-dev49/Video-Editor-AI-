package com.example.ui.components

import android.graphics.Matrix
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.view.Surface as AndroidSurface
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.abs

/**
 * Shared aspect-preserving TextureView video surface for AI Clipper & Auto Captions Studio,
 * matching the main Workspace Editor preview renderer with smooth seek/play, speed, volume,
 * and live API 31+ GPU color grading / blur RenderEffect.
 */
@Composable
fun StageVideoPreviewSurface(
    uriString: String,
    positionMs: Long,
    isPlaying: Boolean,
    speed: Float = 1f,
    volume: Float = 1f,
    fitMode: String = "fill",
    colorMatrixValues: FloatArray? = null,
    blurRadiusPx: Float = 0f,
    onFirstFrameReady: () -> Unit = {},
    onDurationKnown: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val player = remember { MediaPlayer() }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var prepared by remember { mutableStateOf(false) }
    var loadedUri by remember { mutableStateOf<String?>(null) }
    var surfaceReady by remember { mutableStateOf(false) }
    var videoW by remember { mutableIntStateOf(0) }
    var videoH by remember { mutableIntStateOf(0) }
    var firstFrameSent by remember(uriString) { mutableStateOf(false) }

    val latestOnFirstFrame by rememberUpdatedState(onFirstFrameReady)
    val latestOnDuration by rememberUpdatedState(onDurationKnown)
    val latestPositionMs by rememberUpdatedState(positionMs)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val latestSpeed by rememberUpdatedState(speed)
    val latestVolume by rememberUpdatedState(volume)

    var lastAppliedSpeed by remember(uriString) { mutableFloatStateOf(-1f) }
    var lastAppliedVolume by remember(uriString) { mutableFloatStateOf(-1f) }

    fun notifyFirstFrame() {
        if (!firstFrameSent) {
            firstFrameSent = true
            latestOnFirstFrame()
        }
    }

    fun applyTransform(view: TextureView, vw: Int, vh: Int) {
        val viewW = view.width
        val viewH = view.height
        if (viewW <= 0 || viewH <= 0 || vw <= 0 || vh <= 0) {
            view.setTransform(Matrix())
            return
        }
        val viewRatio = viewW.toFloat() / viewH.toFloat()
        val videoRatio = vw.toFloat() / vh.toFloat()
        val scaleX: Float
        val scaleY: Float
        if (fitMode == "fill") {
            if (videoRatio > viewRatio) {
                scaleX = videoRatio / viewRatio
                scaleY = 1f
            } else {
                scaleX = 1f
                scaleY = viewRatio / videoRatio
            }
        } else {
            if (videoRatio > viewRatio) {
                scaleX = 1f
                scaleY = viewRatio / videoRatio
            } else {
                scaleX = videoRatio / viewRatio
                scaleY = 1f
            }
        }
        view.setTransform(Matrix().apply { setScale(scaleX, scaleY, viewW / 2f, viewH / 2f) })
    }

    fun applyPlaybackState(mp: MediaPlayer, targetPosMs: Long, play: Boolean, spd: Float, vol: Float) {
        try {
            val safeVol = vol.coerceIn(0f, 1f)
            if (abs(lastAppliedVolume - safeVol) > 0.02f) {
                lastAppliedVolume = safeVol
                mp.setVolume(safeVol, safeVol)
            }
            val dur = mp.duration.coerceAtLeast(0)
            val clamped = targetPosMs.coerceAtLeast(0L).toInt().let { if (dur > 0) it.coerceAtMost(dur) else it }
            val drift = abs(mp.currentPosition - clamped)
            val threshold = if (play) 2500 else 18
            if (drift > threshold) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    mp.seekTo(clamped.toLong(), if (play) MediaPlayer.SEEK_CLOSEST_SYNC else MediaPlayer.SEEK_CLOSEST)
                } else {
                    mp.seekTo(clamped)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && play) {
                val safeSpd = spd.coerceIn(0.25f, 4.0f)
                if (abs(lastAppliedSpeed - safeSpd) > 0.05f) {
                    lastAppliedSpeed = safeSpd
                    val params = mp.playbackParams ?: PlaybackParams()
                    params.speed = safeSpd
                    mp.playbackParams = params
                }
            }
            if (play && !mp.isPlaying) {
                mp.start()
            } else if (!play && mp.isPlaying) {
                mp.pause()
            }
        } catch (_: Throwable) {
        }
    }

    LaunchedEffect(videoW, videoH, fitMode, textureViewRef) {
        textureViewRef?.let { tv -> tv.post { applyTransform(tv, videoW, videoH) } }
    }

    LaunchedEffect(colorMatrixValues, blurRadiusPx, textureViewRef) {
        val tv = textureViewRef ?: return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val cm = colorMatrixValues?.let {
                RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(AndroidColorMatrix(it)))
            }
            val bl = if (blurRadiusPx > 0.5f) {
                RenderEffect.createBlurEffect(blurRadiusPx, blurRadiusPx, Shader.TileMode.CLAMP)
            } else null
            tv.setRenderEffect(
                when {
                    cm != null && bl != null -> RenderEffect.createChainEffect(bl, cm)
                    cm != null -> cm
                    bl != null -> bl
                    else -> null
                },
            )
        }
    }

    LaunchedEffect(uriString, surfaceReady) {
        if (!surfaceReady || uriString.isBlank()) return@LaunchedEffect
        if (loadedUri != uriString) {
            loadedUri = uriString
            prepared = false
            firstFrameSent = false
            lastAppliedSpeed = -1f
            lastAppliedVolume = -1f
            runCatching {
                player.reset()
                val uri = Uri.parse(uriString)
                if (uri.scheme == "file" && uri.path != null) {
                    player.setDataSource(uri.path)
                } else {
                    player.setDataSource(context, uri)
                }
                player.setOnVideoSizeChangedListener { _, w, h ->
                    if (w > 0 && h > 0) {
                        videoW = w
                        videoH = h
                        textureViewRef?.let { tv -> tv.post { applyTransform(tv, w, h) } }
                    }
                }
                player.setOnInfoListener { _, what, _ ->
                    if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) notifyFirstFrame()
                    false
                }
                player.setOnPreparedListener { mp ->
                    prepared = true
                    if (mp.duration > 200) latestOnDuration(mp.duration.toLong())
                    if (mp.videoWidth > 0 && mp.videoHeight > 0) {
                        videoW = mp.videoWidth
                        videoH = mp.videoHeight
                        textureViewRef?.let { tv -> tv.post { applyTransform(tv, mp.videoWidth, mp.videoHeight) } }
                    }
                    applyPlaybackState(mp, latestPositionMs, latestIsPlaying, latestSpeed, latestVolume)
                }
                player.setOnErrorListener { _, _, _ ->
                    prepared = false
                    true
                }
                player.prepareAsync()
            }
        }
    }

    val seekBucket = if (isPlaying) positionMs / 500L else positionMs / 24L
    LaunchedEffect(prepared, seekBucket, isPlaying, speed, volume) {
        if (prepared) {
            applyPlaybackState(player, latestPositionMs, latestIsPlaying, latestSpeed, latestVolume)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                player.stop()
                player.release()
            }
        }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                textureViewRef = this
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        runCatching { player.setSurface(AndroidSurface(surface)) }
                        applyTransform(this@apply, videoW, videoH)
                        surfaceReady = true
                    }
                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                        applyTransform(this@apply, videoW, videoH)
                    }
                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        surfaceReady = false
                        runCatching { player.setSurface(null) }
                        return true
                    }
                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
                        if (prepared && videoW > 0 && videoH > 0) notifyFirstFrame()
                    }
                }
            }
        },
        update = { tv ->
            textureViewRef = tv
            if (videoW > 0 && videoH > 0) applyTransform(tv, videoW, videoH)
        },
        modifier = modifier,
    )
}
