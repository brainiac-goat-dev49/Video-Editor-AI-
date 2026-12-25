package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Decodes and caches real distinct frame-by-frame thumbnails along a video clip's duration
 * so timeline filmstrips show true media cuts instead of repeating the single cover frame.
 */
object FilmstripThumbnailCache {
    private const val MAX_CACHE_BYTES = 12 * 1024 * 1024 // 12 MB
    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val decodeSemaphore = Semaphore(2)

    suspend fun getFrame(
        context: Context,
        uriString: String,
        timeMs: Long,
        targetW: Int = 112,
        targetH: Int = 84,
    ): Bitmap? {
        val bucketMs = (timeMs.coerceAtLeast(0L) / 250L) * 250L
        val key = "$uriString#$bucketMs"
        cache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        return withContext(Dispatchers.IO) {
            decodeSemaphore.withPermit {
                cache.get(key)?.let { cached ->
                    if (!cached.isRecycled) return@withPermit cached
                }
                val retriever = MediaMetadataRetriever()
                try {
                    val uri = Uri.parse(uriString)
                    when (uri.scheme) {
                        "file" -> retriever.setDataSource(uri.path.orEmpty())
                        "content" -> retriever.setDataSource(context.applicationContext, uri)
                        else -> {
                            val f = File(uriString)
                            if (f.exists()) retriever.setDataSource(f.absolutePath)
                            else retriever.setDataSource(context.applicationContext, uri)
                        }
                    }
                    val frameUs = bucketMs * 1000L
                    val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        retriever.getScaledFrameAtTime(
                            frameUs,
                            MediaMetadataRetriever.OPTION_CLOSEST,
                            targetW,
                            targetH,
                        ) ?: retriever.getScaledFrameAtTime(
                            frameUs,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                            targetW,
                            targetH,
                        )
                    } else {
                        retriever.getFrameAtTime(frameUs, MediaMetadataRetriever.OPTION_CLOSEST)
                            ?: retriever.getFrameAtTime(frameUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    }
                    val scaled = if (raw != null && (raw.width > targetW * 2 || raw.height > targetH * 2)) {
                        val s = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
                        if (s !== raw) raw.recycle()
                        s
                    } else {
                        raw
                    }
                    if (scaled != null) {
                        cache.put(key, scaled)
                    }
                    scaled
                } catch (_: Throwable) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
            }
        }
    }
}
