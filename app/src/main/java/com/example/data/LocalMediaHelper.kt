package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class LocalMediaInfo(
    val kind: String, // "image" | "video" | "audio"
    val durationMs: Long,
    val displayName: String,
    val thumbUri: String? = null,
)

private val VIDEO_EXTS = setOf("mp4", "webm", "mov", "m4v", "mkv", "3gp", "avi")
private val AUDIO_EXTS = setOf("mp3", "wav", "m4a", "ogg", "aac", "flac", "opus", "amr")
private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")

fun isVideoExtension(uriOrName: String?): Boolean {
    if (uriOrName.isNullOrBlank()) return false
    val clean = uriOrName.substringBefore('?').substringBefore('#').lowercase(Locale.US)
    val ext = clean.substringAfterLast('.', "")
    return ext in VIDEO_EXTS
}

fun isAudioExtension(uriOrName: String?): Boolean {
    if (uriOrName.isNullOrBlank()) return false
    val clean = uriOrName.substringBefore('?').substringBefore('#').lowercase(Locale.US)
    val ext = clean.substringAfterLast('.', "")
    return ext in AUDIO_EXTS
}

fun TimelineClip.isVideoMedia(): Boolean =
    mediaKind.equals("video", ignoreCase = true) || isVideoExtension(mediaUri)

fun TimelineClip.isAudioMedia(): Boolean =
    trackType == TrackType.AUDIO || mediaKind.equals("audio", ignoreCase = true) || isAudioExtension(mediaUri)

/** Returns a still image URI that Coil AsyncImage can safely decode (never returns a raw video file). */
fun TimelineClip.displayThumbUri(): String? = when {
    !thumbUri.isNullOrBlank() -> thumbUri
    isAudioMedia() -> null
    isVideoMedia() -> null
    else -> mediaUri
}

object LocalMediaHelper {
    fun resolveDisplayName(context: Context, uriString: String, fallback: String): String {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return fallback
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val name = cursor.getString(idx)?.trim().orEmpty()
                            if (name.isNotEmpty()) return name
                        }
                    }
                }
            }
        }
        val last = uri.lastPathSegment?.substringAfterLast('/')?.trim().orEmpty()
        return last.ifEmpty { fallback }
    }

    fun resolveExtension(context: Context, uri: Uri, displayName: String? = null): String {
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().lowercase(Locale.US)
        when {
            mime == "video/webm" -> return "webm"
            mime == "video/quicktime" -> return "mov"
            mime == "video/x-matroska" -> return "mkv"
            mime == "video/3gpp" -> return "3gp"
            mime.startsWith("video/") -> return "mp4"
            mime == "audio/mpeg" || mime == "audio/mp3" -> return "mp3"
            mime == "audio/wav" || mime == "audio/x-wav" -> return "wav"
            mime == "audio/ogg" -> return "ogg"
            mime == "audio/flac" -> return "flac"
            mime == "audio/aac" -> return "aac"
            mime.startsWith("audio/") -> return "m4a"
            mime == "image/png" -> return "png"
            mime == "image/webp" -> return "webp"
            mime == "image/gif" -> return "gif"
            mime == "image/heic" -> return "heic"
            mime == "image/jpeg" || mime == "image/jpg" -> return "jpg"
        }
        val nameExt = displayName?.substringAfterLast('.', "")?.lowercase(Locale.US).orEmpty()
        if (nameExt in VIDEO_EXTS || nameExt in AUDIO_EXTS || nameExt in IMAGE_EXTS) return nameExt
        val pathExt = uri.path?.substringAfterLast('.', "")?.lowercase(Locale.US).orEmpty()
        if (pathExt in VIDEO_EXTS || pathExt in AUDIO_EXTS || pathExt in IMAGE_EXTS) return pathExt
        return "jpg"
    }

    private fun inferKindFromExt(ext: String, fallbackKind: String): String = when {
        ext in VIDEO_EXTS -> "video"
        ext in AUDIO_EXTS -> "audio"
        ext in IMAGE_EXTS -> "image"
        else -> fallbackKind
    }

    /**
     * Probes local/cached media URI for real kind (image/video/audio), real duration, display name,
     * and extracts a scaled JPEG thumbnail for videos so Coil can render crisp frames everywhere.
     */
    suspend fun inspectAndThumbnail(
        context: Context,
        uriString: String,
        fallbackName: String,
        fallbackKind: String = "image",
        fallbackDurationMs: Long = 5000L,
    ): LocalMediaInfo = withContext(Dispatchers.IO) {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull()
            ?: return@withContext LocalMediaInfo(fallbackKind, fallbackDurationMs, fallbackName, null)

        val displayName = resolveDisplayName(context, uriString, fallbackName)
        val ext = resolveExtension(context, uri, displayName)
        var detectedKind = inferKindFromExt(ext, fallbackKind)
        var durationMs = fallbackDurationMs
        var thumbUri: String? = null

        val shouldProbe = detectedKind == "video" || detectedKind == "audio" ||
            ext !in IMAGE_EXTS
        if (shouldProbe) {
            val retriever = MediaMetadataRetriever()
            try {
                if (uri.scheme == "file" && uri.path != null) {
                    retriever.setDataSource(uri.path)
                } else {
                    retriever.setDataSource(context, uri)
                }
                val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
                val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
                val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                val parsedDur = durStr?.toLongOrNull() ?: 0L
                if (parsedDur > 0L) durationMs = parsedDur.coerceIn(500L, 600_000L)

                if (hasVideo.equals("yes", ignoreCase = true)) {
                    detectedKind = "video"
                    thumbUri = extractAndSaveThumbnail(context, retriever, parsedDur)
                } else if (hasAudio.equals("yes", ignoreCase = true) && detectedKind != "image") {
                    detectedKind = "audio"
                }
            } catch (_: Throwable) {
                // Keep extension/MIME-inferred values
            } finally {
                runCatching { retriever.release() }
            }
        }

        val cleanName = displayName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .trim()
            .take(28)
            .ifBlank { fallbackName }

        LocalMediaInfo(
            kind = detectedKind,
            durationMs = durationMs.coerceAtLeast(500L),
            displayName = cleanName,
            thumbUri = if (detectedKind == "image") uriString else thumbUri,
        )
    }

    private fun extractAndSaveThumbnail(
        context: Context,
        retriever: MediaMetadataRetriever,
        durationMs: Long,
    ): String? = runCatching {
        val sampleUs = if (durationMs > 800L) (durationMs * 250L).coerceAtMost(1_500_000L) else 0L
        val raw = retriever.getFrameAtTime(sampleUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.getFrameAtTime(0L)
            ?: return@runCatching null

        val maxW = 480
        val scaled = if (raw.width > maxW) {
            val h = (raw.height.toFloat() * maxW / raw.width).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(raw, maxW, h, true).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }

        val dir = File(context.filesDir, "offline_media").apply { mkdirs() }
        val file = File(dir, "thumb_${System.currentTimeMillis()}_${(Math.random() * 9999).toInt()}.jpg")
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        }
        scaled.recycle()
        if (file.exists() && file.length() > 0L) Uri.fromFile(file).toString() else null
    }.getOrNull()
}
