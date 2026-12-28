package com.example.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.util.Locale

/**
 * Centralized directory manager for Video-Editor-AI:
 * - App-scoped external directory: Android/data/com.videoeditorai.pap/files/
 *   containing Projects/<project>/, Media/{Videos,Audio,Images,Thumbnails}/,
 *   SocialDownloads/{Videos,Audio,Subtitles,Thumbnails}/, Exports/, Captions/, Models/, Cache/
 * - Public MediaStore directories (zero broad storage permissions):
 *   * Download/V-E-AI Social Downloads/{Videos,Audio,Subtitles}
 *   * Movies/Video-Editor-AI
 *   * Music/Video-Editor-AI
 */
object StudioDirectories {

    const val SOCIAL_DOWNLOADS_FOLDER = "V-E-AI Social Downloads"
    const val MOVIES_EXPORT_FOLDER = "Video-Editor-AI"

    fun appExtRoot(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return base.apply { if (!exists()) mkdirs() }
    }

    fun projectsRoot(context: Context): File =
        File(appExtRoot(context), "Projects").apply { if (!exists()) mkdirs() }

    fun mediaRoot(context: Context): File =
        File(appExtRoot(context), "Media").apply { if (!exists()) mkdirs() }

    fun mediaVideosDir(context: Context): File =
        File(mediaRoot(context), "Videos").apply { if (!exists()) mkdirs() }

    fun mediaAudioDir(context: Context): File =
        File(mediaRoot(context), "Audio").apply { if (!exists()) mkdirs() }

    fun mediaImagesDir(context: Context): File =
        File(mediaRoot(context), "Images").apply { if (!exists()) mkdirs() }

    fun mediaThumbsDir(context: Context): File =
        File(mediaRoot(context), "Thumbnails").apply { if (!exists()) mkdirs() }

    fun socialDownloadsDir(context: Context): File =
        File(appExtRoot(context), "SocialDownloads/Videos").apply { if (!exists()) mkdirs() }

    fun socialAudioDir(context: Context): File =
        File(appExtRoot(context), "SocialDownloads/Audio").apply { if (!exists()) mkdirs() }

    fun socialSubtitlesDir(context: Context): File =
        File(appExtRoot(context), "SocialDownloads/Subtitles").apply { if (!exists()) mkdirs() }

    fun socialThumbsDir(context: Context): File =
        File(appExtRoot(context), "SocialDownloads/Thumbnails").apply { if (!exists()) mkdirs() }

    fun exportsDir(context: Context): File =
        File(appExtRoot(context), "Exports").apply { if (!exists()) mkdirs() }

    fun captionsDir(context: Context): File =
        File(appExtRoot(context), "Captions").apply { if (!exists()) mkdirs() }

    fun modelsDir(context: Context): File =
        File(appExtRoot(context), "Models").apply { if (!exists()) mkdirs() }

    fun cacheDir(context: Context): File =
        File(appExtRoot(context), "Cache").apply { if (!exists()) mkdirs() }

    /**
     * Ensures the entire folder tree under Android/data/com.videoeditorai.pap/files/ exists.
     */
    fun ensureAllDirectories(context: Context) {
        val ctx = context.applicationContext
        runCatching {
            appExtRoot(ctx)
            projectsRoot(ctx)
            mediaVideosDir(ctx)
            mediaAudioDir(ctx)
            mediaImagesDir(ctx)
            mediaThumbsDir(ctx)
            socialDownloadsDir(ctx)
            socialAudioDir(ctx)
            socialSubtitlesDir(ctx)
            socialThumbsDir(ctx)
            exportsDir(ctx)
            captionsDir(ctx)
            modelsDir(ctx)
            cacheDir(ctx)
        }
    }

    fun sanitizeName(raw: String, maxLen: Int = 44, fallback: String = "item"): String =
        raw.replace(Regex("[^a-zA-Z0-9._ -]+"), "_")
            .trim(' ', '_', '.')
            .take(maxLen)
            .ifBlank { fallback }

    fun projectDir(context: Context, project: VideoProject): File {
        val slug = sanitizeName(project.title, maxLen = 32, fallback = "project")
        val shortId = project.id.takeLast(8).ifBlank { "id" }
        val dir = File(projectsRoot(context), "${slug}_$shortId").apply { if (!exists()) mkdirs() }
        File(dir, "Media").apply { if (!exists()) mkdirs() }
        File(dir, "Scripts").apply { if (!exists()) mkdirs() }
        File(dir, "Captions").apply { if (!exists()) mkdirs() }
        File(dir, "Exports").apply { if (!exists()) mkdirs() }
        return dir
    }

    /**
     * Mirrors each project's metadata, clips, scripts, and captions into
     * Android/data/com.videoeditorai.pap/files/Projects/<Title_id>/ so users can inspect or back up
     * structured project folders directly.
     */
    fun syncProjectsToExternalFolders(context: Context, projects: List<VideoProject>) {
        val ctx = context.applicationContext
        runCatching {
            ensureAllDirectories(ctx)
            val root = projectsRoot(ctx)
            val activeFolderNames = mutableSetOf<String>()

            val indexArr = JSONArray()
            projects.forEach { proj ->
                val pDir = projectDir(ctx, proj)
                activeFolderNames.add(pDir.name)

                val pJson = JSONObject().apply {
                    put("id", proj.id)
                    put("title", proj.title)
                    put("folder", proj.folder)
                    put("aspectRatio", proj.aspectRatio)
                    put("durationMs", proj.durationMs)
                    put("trashed", proj.trashed)
                    put("clipCount", proj.clips.size)
                    put("scriptCount", proj.scripts.size)
                    put("updatedAt", proj.updatedAt)
                    put(
                        "clips",
                        JSONArray().apply {
                            proj.clips.forEach { c ->
                                put(
                                    JSONObject()
                                        .put("id", c.id)
                                        .put("lane", c.trackId)
                                        .put("type", c.trackType.name)
                                        .put("name", c.name)
                                        .put("startMs", c.startTimeMs)
                                        .put("durationMs", c.durationMs)
                                        .put("mediaUri", c.mediaUri.orEmpty())
                                        .put("text", c.textContent.orEmpty()),
                                )
                            }
                        },
                    )
                }
                File(pDir, "project.json").writeText(pJson.toString(2))

                // Export project scripts as readable markdown/txt files inside Scripts/
                val scriptsFolder = File(pDir, "Scripts").apply { mkdirs() }
                proj.scripts.take(25).forEach { sc ->
                    val fname = sanitizeName(sc.title, 36, sc.id) + ".md"
                    val f = File(scriptsFolder, fname)
                    val body = "# ${sc.title}\n\n${sc.body}"
                    if (!f.exists() || f.length() != body.length.toLong()) {
                        f.writeText(body)
                    }
                }

                indexArr.put(
                    JSONObject()
                        .put("id", proj.id)
                        .put("title", proj.title)
                        .put("dir", pDir.name)
                        .put("updatedAt", proj.updatedAt)
                        .put("trashed", proj.trashed),
                )
            }
            File(root, "projects_index.json").writeText(indexArr.toString(2))
        }
    }

    /**
     * Saves a downloaded social video, audio file, or subtitle file into the public
     * Download/V-E-AI Social Downloads/{Videos,Audio,Subtitles} folder via MediaStore
     * (zero broad storage permissions).
     */
    suspend fun saveFileToPublicSocialDownloads(
        context: Context,
        sourceFile: File,
        title: String,
        subFolder: String, // "Videos" | "Audio" | "Subtitles"
        mimeType: String,
        extOverride: String? = null,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            require(sourceFile.exists() && sourceFile.length() > 0L) { "Source file missing." }
            val ext = (extOverride ?: sourceFile.extension).lowercase(Locale.US).ifBlank { "mp4" }
            val cleanBase = sanitizeName(title, maxLen = 58, fallback = "social_media")
            val displayName = "$cleanBase.$ext"
            val relativeSub = "${Environment.DIRECTORY_DOWNLOADS}/$SOCIAL_DOWNLOADS_FOLDER/$subFolder"
            val resolver = context.contentResolver

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, relativeSub)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create Downloads/$SOCIAL_DOWNLOADS_FOLDER entry")
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { inp -> inp.copyTo(out) }
                } ?: error("Could not write to public Downloads folder")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } else {
                // Pre-API 29 fallback inside app-external SocialDownloads so no broad permission is needed
                val destDir = when (subFolder) {
                    "Audio" -> socialAudioDir(context)
                    "Subtitles" -> socialSubtitlesDir(context)
                    else -> socialDownloadsDir(context)
                }
                val dest = File(destDir, displayName)
                sourceFile.copyTo(dest, overwrite = true)
                Uri.fromFile(dest)
            }
        }
    }

    /**
     * Saves a subtitle string (.srt / .vtt) into Android/data/com.videoeditorai.pap/files/Captions/
     * and optionally mirrors to Download/V-E-AI Social Downloads/Subtitles/.
     */
    suspend fun saveCaptionFile(
        context: Context,
        title: String,
        ext: String,
        content: String,
        alsoSaveToDownloads: Boolean = true,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanExt = ext.lowercase(Locale.US).trimStart('.').ifBlank { "srt" }
            val safe = sanitizeName(title, 44, "captions")
            val outFile = File(captionsDir(context), "${safe}_${System.currentTimeMillis()}.$cleanExt")
            outFile.writeText(content)
            if (alsoSaveToDownloads) {
                val mime = if (cleanExt == "vtt") "text/vtt" else "application/x-subrip"
                saveFileToPublicSocialDownloads(
                    context = context,
                    sourceFile = outFile,
                    title = "${safe}_${System.currentTimeMillis() % 10000}",
                    subFolder = "Subtitles",
                    mimeType = mime,
                    extOverride = cleanExt,
                )
            }
            outFile
        }
    }
}
