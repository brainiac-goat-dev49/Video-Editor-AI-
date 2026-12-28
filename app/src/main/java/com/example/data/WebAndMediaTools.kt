package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.View
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.InetAddress
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.roundToInt

data class ScrapedMediaItem(
    val kind: String, // image | video | audio | social_video
    val url: String,
    val alt: String = "",
    val source: String = "",
)

data class ScrapedLinkItem(
    val url: String,
    val label: String = "",
    val kind: String = "webpage", // webpage | social_video | video | audio | image
)

data class ScrapedPageResult(
    val url: String,
    val finalUrl: String,
    val hostname: String,
    val title: String,
    val description: String,
    val siteName: String,
    val textContent: String,
    val media: List<ScrapedMediaItem>,
    val links: List<ScrapedLinkItem> = emptyList(),
    val isYouTube: Boolean = false,
    val youtubeId: String? = null,
    val youtubeChannel: String? = null,
    val localThumbUri: String? = null,
    val durationSec: Int = 0,
    val viewCountText: String = "",
    val chapters: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val transcript: String = "",
    val offlineBundleUri: String? = null,
)

data class WebSearchResult(
    val title: String,
    val url: String,
    val snippet: String,
)

data class CachedMediaResult(
    val ok: Boolean,
    val localUri: String = "",
    val fileName: String = "",
    val kind: String = "image",
    val error: String = "",
)

/**
 * Pure on-device web search, HTML/meta scraping, YouTube metadata inspection + offline thumbnail
 * caching, and direct media downloading into app-private offline storage (filesDir/offline_media/).
 *
 * Note: For YouTube links, we use public oEmbed/page metadata and cache thumbnails locally rather
 * than extracting restricted video/audio streams, keeping the app compliant with Google Play and
 * YouTube policies. Direct public media URLs (MP4/WebM/MP3/WAV/PNG/JPG) download directly offline.
 */
object WebAndMediaTools {
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private const val MAX_DOWNLOAD_BYTES = 60L * 1024L * 1024L // 60 MB safety cap

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun extractYouTubeId(rawUrl: String): String? {
        val s = rawUrl.trim()
        if (Regex("^[A-Za-z0-9_-]{11}$").matches(s)) return s
        val regex = Regex(
            "(?:youtube\\.com/(?:watch\\?(?:[^#\\s]*&)?v=|shorts/|embed/|live/|v/)|youtu\\.be/)([A-Za-z0-9_-]{11})",
            RegexOption.IGNORE_CASE,
        )
        return regex.find(s)?.groupValues?.getOrNull(1)
    }

    private fun isPrivateHost(host: String): Boolean {
        val clean = host.trim().removePrefix("[").removeSuffix("]").lowercase(Locale.US)
        if (
            clean.isEmpty() ||
            clean == "localhost" ||
            clean == "0.0.0.0" ||
            clean == "::1" ||
            clean.endsWith(".local") ||
            clean.endsWith(".internal")
        ) {
            return true
        }
        return runCatching {
            val addr = InetAddress.getByName(clean)
            addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress || addr.isAnyLocalAddress
        }.getOrDefault(false)
    }

    fun normalizePublicHttpUrl(rawUrl: String): Result<URL> = runCatching {
        val trimmed = rawUrl.trim()
        require(trimmed.isNotEmpty()) { "Enter a valid URL." }
        val withProto = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val parsed = URL(withProto)
        require(parsed.protocol == "http" || parsed.protocol == "https") {
            "Only http:// and https:// URLs are supported."
        }
        require(!isPrivateHost(parsed.host)) {
            "Private or local network addresses cannot be fetched."
        }
        parsed
    }

    private fun offlineDir(context: Context): File = StudioDirectories.mediaVideosDir(context)

    /** Copies any Android Photo Picker / content:// URI into app-private offline storage. */
    suspend fun copyUriToOfflineCache(
        context: Context,
        uriString: String,
        nameHint: String = "media",
    ): String = withContext(Dispatchers.IO) {
        if (uriString.startsWith("file://") && uriString.contains("offline_media")) {
            val f = runCatching { Uri.parse(uriString).path?.let(::File) }.getOrNull()
            if (f != null && f.exists() && f.length() > 0L) return@withContext uriString
        }
        val localCapBytes = 120L * 1024L * 1024L // 120 MB cap for imported local videos
        runCatching {
            val uri = Uri.parse(uriString)
            val resolvedName = LocalMediaHelper.resolveDisplayName(context, uriString, nameHint)
            val ext = LocalMediaHelper.resolveExtension(context, uri, resolvedName)
            val safeName = resolvedName
                .substringBeforeLast('.')
                .replace(Regex("[^a-zA-Z0-9_-]+"), "_")
                .take(24)
                .ifBlank { "media" }
            val dest = File(offlineDir(context), "${safeName}_${System.currentTimeMillis()}.$ext")
            val inputStream = if (uri.scheme == "file" && uri.path != null) {
                File(uri.path!!).takeIf { it.exists() }?.inputStream()
            } else {
                context.contentResolver.openInputStream(uri)
            }
            var copied = 0L
            inputStream?.use { input ->
                FileOutputStream(dest).use { output ->
                    val buf = ByteArray(32 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        copied += read
                        if (copied > localCapBytes) break
                        output.write(buf, 0, read)
                    }
                }
            }
            if (dest.exists() && copied > 0L && copied <= localCapBytes) {
                Uri.fromFile(dest).toString()
            } else {
                runCatching { dest.delete() }
                uriString
            }
        }.getOrDefault(uriString)
    }

    /** Downloads a direct public image/video/audio URL into offline storage. */
    suspend fun downloadRemoteMedia(
        context: Context,
        rawUrl: String,
        kindHint: String? = null,
        nameHint: String = "web_media",
    ): CachedMediaResult = withContext(Dispatchers.IO) {
        val parsed = normalizePublicHttpUrl(rawUrl).getOrElse {
            return@withContext CachedMediaResult(ok = false, error = it.message ?: "Invalid URL")
        }
        val req = Request.Builder()
            .url(parsed.toString())
            .header("User-Agent", USER_AGENT)
            .header("Referer", "${parsed.protocol}://${parsed.host}/")
            .get()
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext CachedMediaResult(ok = false, error = "Download failed (HTTP ${resp.code})")
                }
                val body = resp.body ?: return@withContext CachedMediaResult(ok = false, error = "Empty response")
                val ct = resp.header("Content-Type").orEmpty().substringBefore(';').trim().lowercase(Locale.US)
                val urlPath = parsed.path.substringAfterLast('/').ifBlank { nameHint }
                val urlExt = urlPath.substringAfterLast('.', "").lowercase(Locale.US)

                val kind = when {
                    ct.startsWith("video/") || urlExt in listOf("mp4", "webm", "mov", "m4v", "mkv") || kindHint == "video" -> "video"
                    ct.startsWith("audio/") || urlExt in listOf("mp3", "wav", "m4a", "ogg", "aac", "flac") || kindHint == "audio" -> "audio"
                    else -> "image"
                }
                val ext = when (ct) {
                    "image/png" -> "png"
                    "image/webp" -> "webp"
                    "image/gif" -> "gif"
                    "image/jpeg", "image/jpg" -> "jpg"
                    "video/webm" -> "webm"
                    "video/quicktime" -> "mov"
                    "video/mp4" -> "mp4"
                    "audio/mpeg" -> "mp3"
                    "audio/wav", "audio/x-wav" -> "wav"
                    "audio/mp4" -> "m4a"
                    "audio/ogg" -> "ogg"
                    else -> urlExt.takeIf { it.length in 2..5 } ?: when (kind) {
                        "video" -> "mp4"
                        "audio" -> "mp3"
                        else -> "jpg"
                    }
                }
                val safeBase = urlPath.substringBeforeLast('.').replace(Regex("[^a-zA-Z0-9_-]+"), "_").take(28).ifBlank { kind }
                val dest = File(offlineDir(context), "dl_${safeBase}_${System.currentTimeMillis()}.$ext")
                var total = 0L
                body.byteStream().use { input ->
                    FileOutputStream(dest).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            total += read
                            if (total > MAX_DOWNLOAD_BYTES) {
                                dest.delete()
                                return@withContext CachedMediaResult(ok = false, error = "File exceeds 60 MB offline limit")
                            }
                            output.write(buf, 0, read)
                        }
                    }
                }
                if (!dest.exists() || dest.length() == 0L) {
                    return@withContext CachedMediaResult(ok = false, error = "Downloaded file was empty")
                }
                CachedMediaResult(
                    ok = true,
                    localUri = Uri.fromFile(dest).toString(),
                    fileName = "$safeBase.$ext",
                    kind = kind,
                )
            }
        }.getOrElse {
            CachedMediaResult(ok = false, error = it.message ?: "Network error downloading media")
        }
    }

    /** Live on-device web search (DuckDuckGo HTML, falling back to Wikipedia OpenSearch). */
    suspend fun searchWeb(query: String, maxResults: Int = 6): List<WebSearchResult> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext emptyList()
        val results = mutableListOf<WebSearchResult>()

        // 1. Primary: DuckDuckGo HTML search (no API key needed)
        runCatching {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val req = Request.Builder()
                .url("https://html.duckduckgo.com/html/?q=$encoded")
                .header("User-Agent", USER_AGENT)
                .header("Accept-Language", "en-US,en;q=0.9")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val html = resp.body?.string().orEmpty()
                    val linkRe = Regex(
                        "<a[^>]*class=\"[^\"]*result__a[^\"]*\"[^>]*href=\"([^\"]+)\"[^>]*>([\\s\\S]*?)</a>",
                        RegexOption.IGNORE_CASE,
                    )
                    val snipRe = Regex(
                        "<a[^>]*class=\"[^\"]*result__snippet[^\"]*\"[^>]*>([\\s\\S]*?)</a>|<div[^>]*class=\"[^\"]*result__snippet[^\"]*\"[^>]*>([\\s\\S]*?)</div>",
                        RegexOption.IGNORE_CASE,
                    )
                    val links = linkRe.findAll(html).toList()
                    val snips = snipRe.findAll(html).toList()
                    links.forEachIndexed { idx, m ->
                        if (results.size >= maxResults) return@forEachIndexed
                        val rawHref = decodeHtmlEntities(m.groupValues[1])
                        val finalHref = unwrapDuckDuckGoUrl(rawHref)
                        if (!finalHref.startsWith("http://") && !finalHref.startsWith("https://")) return@forEachIndexed
                        val title = stripTags(m.groupValues[2]).trim()
                        val snippet = snips.getOrNull(idx)?.let { sm ->
                            stripTags(sm.groupValues[1].ifBlank { sm.groupValues[2] }).trim()
                        }.orEmpty()
                        if (title.isNotEmpty() && results.none { it.url == finalHref }) {
                            results.add(WebSearchResult(title = title, url = finalHref, snippet = snippet))
                        }
                    }
                }
            }
        }

        // 2. Fallback: Wikipedia OpenSearch API
        if (results.isEmpty()) {
            runCatching {
                val encoded = URLEncoder.encode(clean, "UTF-8")
                val req = Request.Builder()
                    .url("https://en.wikipedia.org/w/api.php?action=opensearch&search=$encoded&limit=$maxResults&namespace=0&format=json")
                    .header("User-Agent", USER_AGENT)
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val arr = JSONArray(resp.body?.string().orEmpty())
                        val titles = arr.optJSONArray(1)
                        val descs = arr.optJSONArray(2)
                        val urls = arr.optJSONArray(3)
                        if (titles != null && urls != null) {
                            for (i in 0 until minOf(titles.length(), urls.length(), maxResults)) {
                                val t = titles.optString(i)
                                val u = urls.optString(i)
                                val d = descs?.optString(i).orEmpty()
                                if (t.isNotBlank() && u.startsWith("http")) {
                                    results.add(WebSearchResult(title = t, url = u, snippet = d))
                                }
                            }
                        }
                    }
                }
            }
        }

        results
    }

    /**
     * Levyra-inspired YouTube metadata & transcript analyzer using public oEmbed + InnerTube player
     * metadata + public caption track XML (when exposed). Packages cover art, chapters, tags, and
     * timestamped transcript offline for AI analysis.
     *
     * Note: Does NOT rip/bypass protected audio/video streams, keeping the app compliant with
     * Google Play & YouTube policies.
     */
    suspend fun inspectYouTubeUrl(context: Context, rawUrl: String): Result<ScrapedPageResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val ytId = extractYouTubeId(rawUrl) ?: error("Not a valid YouTube link.")
                val canonicalUrl = "https://www.youtube.com/watch?v=$ytId"
                var title = "YouTube Video ($ytId)"
                var channel = "YouTube Creator"
                var thumbUrl = "https://i.ytimg.com/vi/$ytId/hqdefault.jpg"
                var description = ""
                var durationSec = 0
                var viewCountText = ""
                val tags = mutableListOf<String>()
                var captionBaseUrl: String? = null

                // 1. Public oEmbed endpoint
                runCatching {
                    val oeUrl = "https://www.youtube.com/oembed?url=${URLEncoder.encode(canonicalUrl, "UTF-8")}&format=json"
                    val req = Request.Builder().url(oeUrl).header("User-Agent", USER_AGENT).get().build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val obj = JSONObject(resp.body?.string().orEmpty())
                            obj.optString("title").takeIf { it.isNotBlank() }?.let { title = it }
                            obj.optString("author_name").takeIf { it.isNotBlank() }?.let { channel = it }
                            obj.optString("thumbnail_url").takeIf { it.isNotBlank() }?.let { thumbUrl = it }
                        }
                    }
                }

                // 2. Public InnerTube player metadata query (inspired by Levyra's InnerTube metadata client)
                runCatching {
                    val bodyJson = JSONObject()
                        .put("videoId", ytId)
                        .put(
                            "context",
                            JSONObject().put(
                                "client",
                                JSONObject()
                                    .put("clientName", "WEB")
                                    .put("clientVersion", "2.20250101.00.00")
                                    .put("hl", "en")
                                    .put("gl", "US"),
                            ),
                        )
                    val mediaType = "application/json; charset=utf-8".toMediaType()
                    val req = Request.Builder()
                        .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
                        .header("User-Agent", USER_AGENT)
                        .header("Accept-Language", "en-US,en;q=0.9")
                        .post(bodyJson.toString().toRequestBody(mediaType))
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val root = JSONObject(resp.body?.string().orEmpty())
                            val details = root.optJSONObject("videoDetails")
                            if (details != null) {
                                details.optString("title").takeIf { it.isNotBlank() }?.let { title = it }
                                details.optString("author").takeIf { it.isNotBlank() }?.let { channel = it }
                                details.optString("shortDescription").takeIf { it.isNotBlank() }?.let { description = it }
                                durationSec = details.optString("lengthSeconds").toIntOrNull() ?: 0
                                val rawViews = details.optString("viewCount").toLongOrNull()
                                if (rawViews != null && rawViews > 0L) {
                                    viewCountText = formatCompactViews(rawViews)
                                }
                                val kw = details.optJSONArray("keywords")
                                if (kw != null) {
                                    for (i in 0 until minOf(kw.length(), 14)) {
                                        val t = kw.optString(i).trim()
                                        if (t.isNotBlank()) tags.add(t)
                                    }
                                }
                                val thumbs = details.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                                if (thumbs != null && thumbs.length() > 0) {
                                    val best = thumbs.optJSONObject(thumbs.length() - 1)?.optString("url")
                                    if (!best.isNullOrBlank()) thumbUrl = best
                                }
                            }
                            val tracks = root.optJSONObject("captions")
                                ?.optJSONObject("playerCaptionsTracklistRenderer")
                                ?.optJSONArray("captionTracks")
                            if (tracks != null && tracks.length() > 0) {
                                var pickedUrl: String? = null
                                for (i in 0 until tracks.length()) {
                                    val tr = tracks.optJSONObject(i) ?: continue
                                    val lang = tr.optString("languageCode")
                                    val u = tr.optString("baseUrl")
                                    if (u.isNotBlank() && lang.startsWith("en", true)) {
                                        pickedUrl = u
                                        break
                                    }
                                    if (pickedUrl == null && u.isNotBlank()) pickedUrl = u
                                }
                                captionBaseUrl = pickedUrl
                            }
                        }
                    }
                }

                // 3. Fallback OpenGraph description if InnerTube omitted it
                if (description.isBlank()) {
                    runCatching {
                        val req = Request.Builder().url(canonicalUrl).header("User-Agent", USER_AGENT).get().build()
                        client.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) {
                                val html = resp.body?.string().orEmpty().take(300_000)
                                val metaTags = Regex("<meta\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(html)
                                for (tm in metaTags) {
                                    val tag = tm.value
                                    val prop = (extractAttr(tag, "property").ifBlank { extractAttr(tag, "name") }).lowercase(Locale.US)
                                    if (prop == "og:description" || prop == "description") {
                                        val c = extractAttr(tag, "content")
                                        if (c.isNotBlank()) {
                                            description = c
                                            break
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Parse timestamped chapters from description (e.g., "01:23 Hook")
                val chapters = Regex("(?m)^\\s*(?:\\d{1,2}:)?\\d{1,2}:\\d{2}\\s+[-–—]?\\s*.+$")
                    .findAll(description)
                    .map { it.value.trim().take(90) }
                    .take(20)
                    .toList()

                // 5. Fetch public caption XML transcript if available
                val transcript = if (!captionBaseUrl.isNullOrBlank()) {
                    runCatching {
                        val req = Request.Builder()
                            .url(captionBaseUrl!!)
                            .header("User-Agent", USER_AGENT)
                            .get()
                            .build()
                        client.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) ""
                            else parseCaptionXmlToTranscript(resp.body?.string().orEmpty())
                        }
                    }.getOrDefault("")
                } else {
                    ""
                }

                // 6. Cache HD thumbnail locally (Levyra-style offline cover art)
                val cachedThumb = downloadRemoteMedia(context, thumbUrl, kindHint = "image", nameHint = "yt_$ytId")
                val localThumb = if (cachedThumb.ok) cachedThumb.localUri else null

                val fullContext = buildString {
                    appendLine("YouTube Video: $title")
                    appendLine("Channel: $channel")
                    appendLine("URL: $canonicalUrl")
                    if (durationSec > 0) appendLine("Duration: ${durationSec / 60}m ${durationSec % 60}s")
                    if (viewCountText.isNotBlank()) appendLine("Views: $viewCountText")
                    if (tags.isNotEmpty()) appendLine("Tags: ${tags.joinToString(", ")}")
                    if (chapters.isNotEmpty()) {
                        appendLine()
                        appendLine("Chapters:")
                        chapters.forEach { appendLine("- $it") }
                    }
                    if (description.isNotBlank()) {
                        appendLine()
                        appendLine("Description:")
                        appendLine(description.take(3000))
                    }
                    if (transcript.isNotBlank()) {
                        appendLine()
                        appendLine("Transcript:")
                        append(transcript.take(6500))
                    }
                }.trim()

                // Save offline metadata + transcript analysis bundle
                val bundleUri = runCatching {
                    val f = File(offlineDir(context), "yt_${ytId}_analysis.txt")
                    f.writeText(fullContext)
                    Uri.fromFile(f).toString()
                }.getOrNull()

                ScrapedPageResult(
                    url = rawUrl.trim(),
                    finalUrl = canonicalUrl,
                    hostname = "youtube.com",
                    title = title,
                    description = description.ifBlank { "Channel: $channel" }.take(600),
                    siteName = "YouTube",
                    textContent = fullContext,
                    media = listOf(
                        ScrapedMediaItem(
                            kind = "image",
                            url = thumbUrl,
                            alt = title,
                            source = "youtube-thumbnail",
                        ),
                    ),
                    isYouTube = true,
                    youtubeId = ytId,
                    youtubeChannel = channel,
                    localThumbUri = localThumb,
                    durationSec = durationSec,
                    viewCountText = viewCountText,
                    chapters = chapters,
                    tags = tags,
                    transcript = transcript,
                    offlineBundleUri = bundleUri,
                )
            }
        }

    private fun parseCaptionXmlToTranscript(xml: String): String {
        val re = Regex("<text\\b[^>]*start=\"([0-9.]+)\"[^>]*>([\\s\\S]*?)</text>", RegexOption.IGNORE_CASE)
        val out = StringBuilder()
        var count = 0
        for (m in re.findAll(xml)) {
            if (count >= 260) break
            val sec = m.groupValues[1].toFloatOrNull()?.toInt() ?: 0
            val txt = decodeHtmlEntities(m.groupValues[2].replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim())
            if (txt.isNotBlank()) {
                out.append(String.format(Locale.US, "[%02d:%02d] %s\n", sec / 60, sec % 60, txt))
                count++
            }
        }
        return out.toString().trim()
    }

    private fun formatCompactViews(views: Long): String = when {
        views >= 1_000_000_000L -> String.format(Locale.US, "%.1fB views", views / 1_000_000_000.0)
        views >= 1_000_000L -> String.format(Locale.US, "%.1fM views", views / 1_000_000.0)
        views >= 1_000L -> String.format(Locale.US, "%.1fK views", views / 1_000.0)
        else -> "$views views"
    }

    /** Scrapes any public webpage, JSON/text resource, direct media URL, or YouTube metadata URL. */
    suspend fun scrapeWebUrl(context: Context, rawUrl: String): Result<ScrapedPageResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val parsed = normalizePublicHttpUrl(rawUrl).getOrThrow()
                if (extractYouTubeId(parsed.toString()) != null) {
                    return@runCatching inspectYouTubeUrl(context, parsed.toString()).getOrThrow()
                }

                val req = Request.Builder()
                    .url(parsed.toString())
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/*,video/*,audio/*,*/*;q=0.8")
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .get()
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Failed to fetch URL (HTTP ${resp.code}).")
                    val finalUrl = resp.request.url.toString()
                    val finalParsed = URL(finalUrl)
                    val contentType = resp.header("Content-Type").orEmpty().lowercase(Locale.US)

                    // Direct media shortcut
                    if (
                        contentType.startsWith("image/") ||
                        contentType.startsWith("video/") ||
                        contentType.startsWith("audio/")
                    ) {
                        val kind = when {
                            contentType.startsWith("video/") -> "video"
                            contentType.startsWith("audio/") -> "audio"
                            else -> "image"
                        }
                        val name = finalParsed.path.substringAfterLast('/').ifBlank { "media.$kind" }
                        return@runCatching ScrapedPageResult(
                            url = parsed.toString(),
                            finalUrl = finalUrl,
                            hostname = finalParsed.host,
                            title = name,
                            description = "Direct $kind file ($contentType)",
                            siteName = finalParsed.host,
                            textContent = "Direct $kind asset at $finalUrl ($contentType)",
                            media = listOf(ScrapedMediaItem(kind = kind, url = finalUrl, alt = name, source = "direct")),
                        )
                    }

                    val rawBody = resp.body?.string().orEmpty().take(900_000)

                    // Plain text / JSON / Markdown endpoint
                    if (
                        contentType.contains("application/json") ||
                        contentType.startsWith("text/plain") ||
                        contentType.contains("text/markdown")
                    ) {
                        return@runCatching ScrapedPageResult(
                            url = parsed.toString(),
                            finalUrl = finalUrl,
                            hostname = finalParsed.host,
                            title = finalParsed.path.substringAfterLast('/').ifBlank { finalParsed.host },
                            description = rawBody.take(240).replace(Regex("\\s+"), " ").trim(),
                            siteName = finalParsed.host,
                            textContent = rawBody.take(18_000),
                            media = emptyList(),
                        )
                    }

                    // HTML extraction
                    val titleMatch = Regex("<title[^>]*>([\\s\\S]*?)</title>", RegexOption.IGNORE_CASE).find(rawBody)
                    var title = decodeHtmlEntities(titleMatch?.groupValues?.getOrNull(1).orEmpty().replace(Regex("\\s+"), " ").trim())
                    var description = ""
                    var siteName = finalParsed.host

                    val media = mutableListOf<ScrapedMediaItem>()
                    val seenMedia = mutableSetOf<String>()
                    fun pushMedia(kind: String, rawSrc: String, alt: String = "", source: String = "") {
                        if (media.size >= 36) return
                        val abs = resolveAbsoluteUrl(rawSrc, finalUrl) ?: return
                        if (kind == "image" && Regex("1x1|pixel|spacer|tracking|blank\\.gif|\\.svg(\\?|$)", RegexOption.IGNORE_CASE).containsMatchIn(abs)) {
                            return
                        }
                        if (seenMedia.add(abs)) {
                            media.add(ScrapedMediaItem(kind = kind, url = abs, alt = alt.take(100), source = source))
                        }
                    }

                    val links = mutableListOf<ScrapedLinkItem>()
                    val seenLinks = mutableSetOf<String>()
                    fun pushLink(rawHref: String, label: String, kind: String) {
                        if (links.size >= 40) return
                        val abs = resolveAbsoluteUrl(rawHref, finalUrl) ?: return
                        if (abs == finalUrl || abs.startsWith("$finalUrl#")) return
                        if (seenLinks.add(abs)) {
                            links.add(
                                ScrapedLinkItem(
                                    url = abs,
                                    label = label.replace(Regex("\\s+"), " ").trim().take(90),
                                    kind = kind,
                                ),
                            )
                        }
                    }

                    Regex("<meta\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(rawBody).forEach { tm ->
                        val tag = tm.value
                        val prop = (extractAttr(tag, "property").ifBlank { extractAttr(tag, "name") }).lowercase(Locale.US)
                        val content = extractAttr(tag, "content")
                        if (prop.isEmpty() || content.isEmpty()) return@forEach
                        if ((prop == "og:title" || prop == "twitter:title") && (title.isEmpty() || prop == "og:title")) {
                            title = content
                        }
                        if ((prop == "og:description" || prop == "description" || prop == "twitter:description") && description.isEmpty()) {
                            description = content
                        }
                        if (prop == "og:site_name") siteName = content
                        if (prop == "og:image" || prop == "og:image:secure_url" || prop == "twitter:image") {
                            pushMedia("image", content, title.ifBlank { "Cover image" }, prop)
                        }
                        if (prop == "og:video" || prop == "og:video:url" || prop == "og:video:secure_url") {
                            if (Regex("\\.(mp4|webm|mov|m4v)(\\?|$)", RegexOption.IGNORE_CASE).containsMatchIn(content)) {
                                pushMedia("video", content, title.ifBlank { "Video" }, prop)
                            }
                        }
                        if (prop == "og:audio" || prop == "og:audio:url") {
                            pushMedia("audio", content, title.ifBlank { "Audio" }, prop)
                        }
                    }

                    Regex("<video\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(rawBody).forEach { vm ->
                        val tag = vm.value
                        extractAttr(tag, "src").ifBlank { extractAttr(tag, "data-src") }.takeIf { it.isNotBlank() }?.let {
                            pushMedia("video", it, "Video", "video")
                        }
                        extractAttr(tag, "poster").takeIf { it.isNotBlank() }?.let {
                            pushMedia("image", it, "Poster", "poster")
                        }
                    }

                    Regex("<audio\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(rawBody).forEach { am ->
                        val src = extractAttr(am.value, "src").ifBlank { extractAttr(am.value, "data-src") }
                        if (src.isNotBlank()) pushMedia("audio", src, "Audio", "audio")
                    }

                    Regex("<source\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(rawBody).forEach { sm ->
                        val tag = sm.value
                        val src = extractAttr(tag, "src").ifBlank {
                            extractAttr(tag, "srcset").substringBefore(',').trim().substringBefore(' ')
                        }
                        val type = extractAttr(tag, "type").lowercase(Locale.US)
                        if (src.isBlank()) return@forEach
                        when {
                            type.startsWith("video/") || Regex("\\.(mp4|webm|mov|m4v)(\\?|$)", RegexOption.IGNORE_CASE).containsMatchIn(src) ->
                                pushMedia("video", src, "Video source", "source")
                            type.startsWith("audio/") || Regex("\\.(mp3|wav|m4a|ogg|aac)(\\?|$)", RegexOption.IGNORE_CASE).containsMatchIn(src) ->
                                pushMedia("audio", src, "Audio source", "source")
                            type.startsWith("image/") ->
                                pushMedia("image", src, "Image source", "source")
                        }
                    }

                    Regex("<a\\b([^>]*)>([\\s\\S]*?)</a>", RegexOption.IGNORE_CASE).findAll(rawBody).forEach { am ->
                        val tag = am.groupValues[1]
                        val href = extractAttr("<a $tag>", "href")
                        val anchorText = stripTags(am.groupValues[2]).trim()
                        when {
                            Regex("\\.(mp4|webm|mov|m4v)(\\?|$)", RegexOption.IGNORE_CASE).containsMatchIn(href) -> {
                                pushMedia("video", href, anchorText.ifBlank { "Linked video" }, "link")
                                pushLink(href, anchorText.ifBlank { "Video" }, "video")
                            }
                            Regex("\\.(mp3|wav|m4a|ogg|flac)(\\?|$)", RegexOption.IGNORE_CASE).containsMatchIn(href) -> {
                                pushMedia("audio", href, anchorText.ifBlank { "Linked audio" }, "link")
                                pushLink(href, anchorText.ifBlank { "Audio" }, "audio")
                            }
                            Regex("\\.(png|jpe?g|webp|gif)(\\?|$)", RegexOption.IGNORE_CASE).containsMatchIn(href) -> {
                                pushMedia("image", href, anchorText.ifBlank { "Linked image" }, "link")
                                pushLink(href, anchorText.ifBlank { "Image" }, "image")
                            }
                            detectSocialPlatform(href) != null -> {
                                pushMedia("social_video", href, anchorText.ifBlank { "Social video link" }, "link")
                                pushLink(href, anchorText.ifBlank { "Social video" }, "social_video")
                            }
                            href.isNotBlank() && !href.startsWith("#") -> {
                                pushLink(href, anchorText, "webpage")
                            }
                        }
                    }

                    Regex("<iframe\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(rawBody).forEach { fm ->
                        val src = extractAttr(fm.value, "src").ifBlank { extractAttr(fm.value, "data-src") }
                        if (src.isNotBlank() && (detectSocialPlatform(src) != null || Regex("\\.(mp4|webm)(\\?|$)", RegexOption.IGNORE_CASE).containsMatchIn(src))) {
                            pushMedia("social_video", src, "Embedded video", "iframe")
                            pushLink(src, "Embedded video", "social_video")
                        }
                    }

                    Regex("<img\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(rawBody).forEach { im ->
                        if (media.size >= 36) return@forEach
                        val tag = im.value
                        val srcset = extractAttr(tag, "srcset").ifBlank { extractAttr(tag, "data-srcset") }
                        var chosen = extractAttr(tag, "data-src")
                            .ifBlank { extractAttr(tag, "data-original") }
                            .ifBlank { extractAttr(tag, "src") }
                        if (srcset.isNotBlank()) {
                            val last = srcset.split(',').map { it.trim().substringBefore(' ') }.lastOrNull { it.isNotBlank() }
                            if (!last.isNullOrBlank()) chosen = last
                        }
                        if (chosen.isNotBlank()) {
                            val alt = extractAttr(tag, "alt").ifBlank { extractAttr(tag, "title") }
                            pushMedia("image", chosen, alt, "img")
                        }
                    }

                    val cleaned = rawBody
                        .replace(Regex("<script\\b[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
                        .replace(Regex("<style\\b[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
                        .replace(Regex("<noscript\\b[\\s\\S]*?</noscript>", RegexOption.IGNORE_CASE), " ")
                        .replace(Regex("<svg\\b[\\s\\S]*?</svg>", RegexOption.IGNORE_CASE), " ")
                        .replace(Regex("<!--[\\s\\S]*?-->"), " ")
                        .replace(Regex("</(p|div|h[1-6]|li|tr|blockquote|section|article|br)>", RegexOption.IGNORE_CASE), "\n")
                        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
                        .replace(Regex("<[^>]+>"), " ")

                    val textContent = decodeHtmlEntities(cleaned)
                        .replace(Regex("[ \\t\\r]+"), " ")
                        .replace(Regex("\\n\\s*\\n\\s*\\n+"), "\n\n")
                        .trim()
                        .take(24_000)

                    ScrapedPageResult(
                        url = parsed.toString(),
                        finalUrl = finalUrl,
                        hostname = finalParsed.host,
                        title = title.ifBlank { finalParsed.host },
                        description = description.ifBlank { textContent.take(240).replace(Regex("\\s+"), " ") },
                        siteName = siteName,
                        textContent = textContent,
                        media = media,
                        links = links,
                    )
                }
            }
        }

    private fun resolveAbsoluteUrl(candidate: String, baseUrl: String): String? {
        val c = candidate.trim()
        if (c.isEmpty() || c.startsWith("data:", true) || c.startsWith("javascript:", true) || c.startsWith("blob:", true)) {
            return null
        }
        return runCatching {
            val u = URL(URL(baseUrl), c)
            if ((u.protocol == "http" || u.protocol == "https") && !isPrivateHost(u.host)) u.toString() else null
        }.getOrNull()
    }

    private fun extractAttr(tag: String, attrName: String): String {
        val re = Regex("\\b${Regex.escape(attrName)}\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'=<>`]+))", RegexOption.IGNORE_CASE)
        val m = re.find(tag) ?: return ""
        val raw = m.groupValues[1].ifEmpty { m.groupValues[2] }.ifEmpty { m.groupValues[3] }
        return decodeHtmlEntities(raw.trim())
    }

    private fun stripTags(html: String): String =
        decodeHtmlEntities(html.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " "))

    private fun decodeHtmlEntities(input: String): String = input
        .replace("&nbsp;", " ", ignoreCase = true)
        .replace("&amp;", "&", ignoreCase = true)
        .replace("&lt;", "<", ignoreCase = true)
        .replace("&gt;", ">", ignoreCase = true)
        .replace("&quot;", "\"", ignoreCase = true)
        .replace("&#39;", "'", ignoreCase = true)
        .replace("&apos;", "'", ignoreCase = true)
        .replace(Regex("&#(\\d+);")) { m ->
            m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: ""
        }
        .replace(Regex("&#x([0-9a-f]+);", RegexOption.IGNORE_CASE)) { m ->
            m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: ""
        }

    /**
     * Renders a live webpage screenshot into a PNG inside offline_media using an offscreen WebView.
     * Supports optional scrollPercent (0..100) to capture below-the-fold sections for documentary B-roll.
     */
    suspend fun captureWebpageScreenshot(
        context: Context,
        rawUrl: String,
        widthPx: Int = 1080,
        heightPx: Int = 1920,
        scrollPercent: Int = 0,
    ): CachedMediaResult {
        val parsed = normalizePublicHttpUrl(rawUrl).getOrElse {
            return CachedMediaResult(ok = false, error = it.message ?: "Invalid URL")
        }
        val safeW = widthPx.coerceIn(480, 1440)
        val safeH = heightPx.coerceIn(480, 2200)
        val safeScroll = scrollPercent.coerceIn(0, 95)

        val bitmap: Bitmap? = withTimeoutOrNull(24_000L) {
            withContext(Dispatchers.Main.immediate) {
                suspendCancellableCoroutine { cont ->
                    var finished = false
                    val mainHandler = Handler(Looper.getMainLooper())
                    var webView: WebView? = null

                    fun cleanup() {
                        webView?.let { wv ->
                            runCatching {
                                wv.stopLoading()
                                wv.destroy()
                            }
                        }
                        webView = null
                    }

                    fun finishWith(bmp: Bitmap?) {
                        if (finished) return
                        finished = true
                        cleanup()
                        if (cont.isActive) cont.resume(bmp)
                    }

                    cont.invokeOnCancellation {
                        mainHandler.post { cleanup() }
                    }

                    try {
                        val wv = WebView(context.applicationContext)
                        webView = wv
                        wv.settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            loadsImagesAutomatically = true
                            blockNetworkImage = false
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            cacheMode = WebSettings.LOAD_DEFAULT
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            userAgentString = USER_AGENT
                        }
                        wv.measure(
                            View.MeasureSpec.makeMeasureSpec(safeW, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(safeH, View.MeasureSpec.EXACTLY),
                        )
                        wv.layout(0, 0, safeW, safeH)
                        wv.webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                // Allow fonts/images a short moment to paint, then optionally scroll & snapshot
                                mainHandler.postDelayed({
                                    if (finished) return@postDelayed
                                    runCatching {
                                        val contentH = (wv.contentHeight * wv.scale).roundToInt()
                                        if (safeScroll > 0 && contentH > safeH) {
                                            val maxScroll = (contentH - safeH).coerceAtLeast(0)
                                            val y = ((maxScroll * safeScroll) / 100f).roundToInt()
                                            wv.scrollTo(0, y)
                                        }
                                    }
                                    mainHandler.postDelayed({
                                        if (finished) return@postDelayed
                                        val captured = runCatching {
                                            val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
                                            val canvas = Canvas(bmp)
                                            wv.draw(canvas)
                                            bmp
                                        }.getOrNull()
                                        finishWith(captured)
                                    }, 650L)
                                }, 1200L)
                            }
                        }
                        wv.loadUrl(parsed.toString())
                    } catch (_: Throwable) {
                        finishWith(null)
                    }
                }
            }
        }

        if (bitmap == null) {
            return CachedMediaResult(ok = false, error = "Timed out or failed rendering webpage screenshot.")
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                val safeHost = parsed.host.replace(Regex("[^a-zA-Z0-9_-]+"), "_").take(24).ifBlank { "page" }
                val fileName = "shot_${safeHost}_${System.currentTimeMillis() % 1_000_000}.png"
                val dest = File(offlineDir(context), fileName)
                FileOutputStream(dest).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
                }
                bitmap.recycle()
                if (!dest.exists() || dest.length() == 0L) {
                    return@withContext CachedMediaResult(ok = false, error = "Saved screenshot file was empty.")
                }
                CachedMediaResult(
                    ok = true,
                    localUri = Uri.fromFile(dest).toString(),
                    fileName = fileName,
                    kind = "image",
                )
            }.getOrElse {
                runCatching { bitmap.recycle() }
                CachedMediaResult(ok = false, error = it.message ?: "Failed saving screenshot")
            }
        }
    }

    /**
     * Decodes a local/content image URI, downscales safely to [maxSidePx], and returns
     * Triple(base64Jpeg, origWidth, origHeight) for Gemini multimodal vision analysis.
     */
    suspend fun encodeLocalImageForVision(
        context: Context,
        uriString: String,
        maxSidePx: Int = 1024,
    ): Triple<String, Int, Int>? = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            fun openStream() = if (uri.scheme == "file" || uriString.startsWith("/")) {
                val path = uri.path ?: uriString
                File(path).takeIf { it.exists() }?.inputStream()
            } else {
                context.contentResolver.openInputStream(uri)
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStream()?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return@runCatching null
            val origW = bounds.outWidth
            val origH = bounds.outHeight
            if (origW <= 0 || origH <= 0) return@runCatching null

            var sample = 1
            while (max(origW / sample, origH / sample) > maxSidePx * 2) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = openStream()?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return@runCatching null

            val longest = max(decoded.width, decoded.height)
            val scaled = if (longest > maxSidePx) {
                val ratio = maxSidePx.toFloat() / longest.toFloat()
                val nw = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
                val nh = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
                val s = Bitmap.createScaledBitmap(decoded, nw, nh, true)
                if (s !== decoded) decoded.recycle()
                s
            } else {
                decoded
            }

            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
            scaled.recycle()
            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            Triple(b64, origW, origH)
        }.getOrNull()
    }

    private fun unwrapDuckDuckGoUrl(href: String): String {
        if (href.startsWith("//")) return unwrapDuckDuckGoUrl("https:$href")
        if (href.contains("uddg=")) {
            val encoded = href.substringAfter("uddg=").substringBefore("&")
            return runCatching { URLDecoder.decode(encoded, "UTF-8") }.getOrDefault(href)
        }
        return href
    }
}
