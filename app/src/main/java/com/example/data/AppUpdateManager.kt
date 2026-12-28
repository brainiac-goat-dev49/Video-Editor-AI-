package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.MainActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class AppReleaseInfo(
    val versionTag: String,
    val title: String,
    val changelog: String,
    val publishedAt: String,
    val htmlUrl: String,
    val apkName: String? = null,
    val apkDownloadUrl: String? = null,
    val apkSizeBytes: Long = 0L,
    val versionCode: Int? = null,
    val certSha256: String? = null,
)

data class DownloadedApkInfo(
    val packageName: String,
    val versionName: String,
    val versionCode: Int,
    val certSha256: String,
    val sizeBytes: Long,
)

sealed class AppInstallEvent {
    data class PendingUserAction(val statusMessage: String) : AppInstallEvent()
    data class Success(val statusMessage: String) : AppInstallEvent()
    data class Failure(val statusCode: Int, val message: String, val isSignatureConflict: Boolean = false) : AppInstallEvent()
}

enum class AppUpdateInstallPhase {
    IDLE,
    DOWNLOADING,
    VERIFYING,
    NEEDS_UNKNOWN_SOURCES_PERMISSION,
    READY_TO_INSTALL,
    INSTALLING,
    INSTALLED,
    FAILED,
}

data class AppUpdateState(
    val installedVersion: String = BuildConfig.VERSION_NAME,
    val installedVersionCode: Int = BuildConfig.VERSION_CODE,
    val installedCertSha256: String = "",
    val isChecking: Boolean = false,
    val hasChecked: Boolean = false,
    val hasUpdate: Boolean = false,
    val signatureMismatch: Boolean = false,
    val bannerDismissed: Boolean = false,
    val latestRelease: AppReleaseInfo? = null,
    val lastCheckedAt: Long = 0L,
    val errorMessage: String? = null,
    val autoCheckEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val showInstallModal: Boolean = false,
    val installPhase: AppUpdateInstallPhase = AppUpdateInstallPhase.IDLE,
    val downloadProgress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadedApkPath: String? = null,
    val downloadedCertSha256: String = "",
    val downloadedVersionName: String = "",
    val downloadedVersionCode: Int = 0,
    val installStatusMessage: String = "",
    val installError: String? = null,
    val autoPromptedUnknownSources: Boolean = false,
)

/**
 * Checks GitHub Releases for Video-Editor-AI, manages update preferences,
 * downloads APKs strictly in-app with real signature verification, and installs
 * them via Android's PackageInstaller Session API.
 */
object AppUpdateManager {
    private const val REPO_OWNER = "brainiac-goat-dev49"
    private const val REPO_NAME = "Video-Editor-AI-"
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val RELEASES_LIST_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=1"
    const val REPO_RELEASES_PAGE =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases"

    private const val PREFS_NAME = "aiveditor.updates.prefs"
    private const val KEY_AUTO_CHECK = "auto_check"
    private const val KEY_NOTIFY = "notify_enabled"
    private const val KEY_LAST_CHECK = "last_checked_at"
    private const val KEY_NOTIFIED_TAG = "last_notified_tag"
    private const val KEY_DISMISSED_TAG = "dismissed_tag"
    private const val KEY_CACHED_JSON = "cached_release_json"

    private const val CHANNEL_ID = "app_updates"
    private const val NOTIFICATION_ID = 4109
    const val EXTRA_OPEN_UPDATES = "open_updates"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun loadInitialState(context: Context): AppUpdateState {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cachedRaw = prefs.getString(KEY_CACHED_JSON, null)
        val cached = cachedRaw?.let { runCatching { parseReleaseJson(JSONObject(it)) }.getOrNull() }
        val installed = BuildConfig.VERSION_NAME
        val installedCode = BuildConfig.VERSION_CODE
        val installedCert = getInstalledSigningCertSha256(context)
        val newer = cached != null && isReleaseNewer(cached, installed, installedCode)
        val sigMismatch = isSignatureMismatch(installedCert, cached?.certSha256)
        val dismissedTag = prefs.getString(KEY_DISMISSED_TAG, "").orEmpty()
        return AppUpdateState(
            installedVersion = installed,
            installedVersionCode = installedCode,
            installedCertSha256 = installedCert,
            hasChecked = cached != null,
            hasUpdate = newer,
            signatureMismatch = sigMismatch,
            bannerDismissed = newer && cached?.versionTag == dismissedTag,
            latestRelease = cached,
            lastCheckedAt = prefs.getLong(KEY_LAST_CHECK, 0L),
            autoCheckEnabled = prefs.getBoolean(KEY_AUTO_CHECK, true),
            notificationsEnabled = prefs.getBoolean(KEY_NOTIFY, true),
        )
    }

    fun getInstalledSigningCertSha256(context: Context): String = runCatching {
        val pm = context.applicationContext.packageManager
        val pkg = context.applicationContext.packageName
        val sigBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo
            val sigs = if (signingInfo?.hasMultipleSigners() == true) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo?.signingCertificateHistory
            }
            sigs?.firstOrNull()?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()?.toByteArray()
        } ?: return@runCatching ""
        val digest = MessageDigest.getInstance("SHA-256").digest(sigBytes)
        digest.joinToString("") { "%02X".format(it) }
    }.getOrDefault("")

    fun isSignatureMismatch(installedSha256: String, remoteSha256: String?): Boolean {
        val inst = installedSha256.replace(":", "").trim().uppercase()
        val rem = remoteSha256?.replace(":", "")?.trim()?.uppercase().orEmpty()
        return inst.length >= 16 && rem.length >= 16 && inst != rem
    }

    fun shortFingerprint(sha256: String?): String {
        val clean = sha256?.replace(":", "")?.trim()?.uppercase().orEmpty()
        if (clean.length < 8) return "unknown"
        return clean.take(8)
    }

    fun setAutoCheck(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_AUTO_CHECK, enabled).apply()
    }

    fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_NOTIFY, enabled).apply()
    }

    fun dismissBannerForVersion(context: Context, tag: String) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_DISMISSED_TAG, tag).apply()
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    suspend fun checkLatestRelease(
        context: Context,
        notifyIfNew: Boolean,
        forceNotification: Boolean = false,
    ): Result<AppReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val releaseObj = fetchReleaseObject(LATEST_RELEASE_URL)
                ?: fetchFirstReleaseFromList(RELEASES_LIST_URL)

            val now = System.currentTimeMillis()
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (releaseObj == null) {
                prefs.edit().putLong(KEY_LAST_CHECK, now).apply()
                return@runCatching null
            }

            val parsed = parseReleaseJson(releaseObj)
            prefs.edit()
                .putLong(KEY_LAST_CHECK, now)
                .putString(KEY_CACHED_JSON, releaseObj.toString())
                .apply()

            val installed = BuildConfig.VERSION_NAME
            val isNewer = isReleaseNewer(parsed, installed, BuildConfig.VERSION_CODE)
            val prevNotified = prefs.getString(KEY_NOTIFIED_TAG, "").orEmpty()
            val notificationsAllowed = prefs.getBoolean(KEY_NOTIFY, true)

            if (isNewer && notifyIfNew && notificationsAllowed && (forceNotification || prevNotified != parsed.versionTag)) {
                if (postUpdateNotification(context, parsed)) {
                    prefs.edit().putString(KEY_NOTIFIED_TAG, parsed.versionTag).apply()
                }
            }
            parsed
        }
    }

    private fun fetchReleaseObject(url: String): JSONObject? {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Video-Editor-AI-Android/${BuildConfig.VERSION_NAME}")
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (resp.code == 404) return null
            if (!resp.isSuccessful) {
                val msg = runCatching { JSONObject(body).optString("message") }.getOrNull()
                    ?.ifBlank { null }
                    ?: "GitHub returned HTTP ${resp.code}"
                throw IllegalStateException(msg)
            }
            return JSONObject(body)
        }
    }

    private fun fetchFirstReleaseFromList(url: String): JSONObject? {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Video-Editor-AI-Android/${BuildConfig.VERSION_NAME}")
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) return null
            val arr = JSONArray(body)
            return if (arr.length() > 0) arr.optJSONObject(0) else null
        }
    }

    private val metaRegex = Regex("<!--\\s*VIDEO_EDITOR_AI_META:([\\s\\S]*?)-->")
    private val anyHtmlCommentRegex = Regex("(?:<!|<)--[\\s\\S]*?-->")
    private val escapedHtmlCommentRegex = Regex("&lt;!--[\\s\\S]*?--&gt;", RegexOption.IGNORE_CASE)
    private val danglingCommentLineRegex = Regex("(?m)^\\s*(?:<!|<)--[^\\n]*$")
    private val titleVersionRegex = Regex("v?(\\d+\\.\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)

    private fun stripReleaseMetaComments(rawBody: String): String =
        rawBody
            .replace(metaRegex, "")
            .replace(anyHtmlCommentRegex, "")
            .replace(escapedHtmlCommentRegex, "")
            .replace(danglingCommentLineRegex, "")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()

    private fun parseReleaseJson(obj: JSONObject): AppReleaseInfo {
        val rawTag = obj.optString("tag_name").trim()
        val title = obj.optString("name").trim().ifBlank { "Release $rawTag" }
        val rawBody = obj.optString("body").trim()
        val metaMap = mutableMapOf<String, String>()
        val metaMatch = metaRegex.find(rawBody)
        if (metaMatch != null) {
            metaMatch.groupValues[1].split(';').forEach { entry ->
                val idx = entry.indexOf('=')
                if (idx > 0) {
                    metaMap[entry.substring(0, idx).trim()] = entry.substring(idx + 1).trim()
                }
            }
        }
        val cleanChangelog = stripReleaseMetaComments(rawBody)
        val metaVersion = metaMap["version"]?.takeIf { it.isNotBlank() }
        val metaVersionCode = metaMap["versionCode"]?.toIntOrNull()
        val metaSig = metaMap["sig"]?.replace(":", "")?.trim()?.uppercase()?.takeIf { it.length >= 16 }

        // Resolve real version string even if GitHub tag_name is literally "latest"
        val resolvedTag = when {
            metaVersion != null -> if (metaVersion.startsWith("v", true)) metaVersion else "v$metaVersion"
            normalizeVersionParts(rawTag).isNotEmpty() -> rawTag
            else -> titleVersionRegex.find(title)?.groupValues?.get(1)?.let { "v$it" } ?: rawTag.ifBlank { title }
        }

        val publishedAt = obj.optString("published_at").trim()
        val htmlUrl = obj.optString("html_url").trim().ifBlank { REPO_RELEASES_PAGE }
        val assets = obj.optJSONArray("assets")
        var apkName: String? = null
        var apkUrl: String? = null
        var apkSize = 0L
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkName = name
                    apkUrl = asset.optString("browser_download_url").ifBlank { null }
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
        }
        return AppReleaseInfo(
            versionTag = resolvedTag,
            title = title,
            changelog = cleanChangelog,
            publishedAt = publishedAt,
            htmlUrl = htmlUrl,
            apkName = apkName,
            apkDownloadUrl = apkUrl,
            apkSizeBytes = apkSize,
            versionCode = metaVersionCode,
            certSha256 = metaSig,
        )
    }

    fun isReleaseNewer(
        release: AppReleaseInfo,
        installedVersion: String,
        installedVersionCode: Int = BuildConfig.VERSION_CODE,
    ): Boolean {
        val rc = release.versionCode
        if (rc != null && rc > installedVersionCode) return true
        return isVersionNewer(release.versionTag, installedVersion)
    }

    fun isVersionNewer(remoteTag: String, installedVersion: String): Boolean {
        val rParts = normalizeVersionParts(remoteTag)
        val iParts = normalizeVersionParts(installedVersion)
        if (rParts.isEmpty()) return false
        val len = maxOf(rParts.size, iParts.size)
        for (i in 0 until len) {
            val r = rParts.getOrElse(i) { 0 }
            val l = iParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    private fun normalizeVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split('.').mapNotNull { seg ->
            seg.takeWhile { it.isDigit() }.toIntOrNull()
        }
    }

    fun postUpdateNotification(context: Context, release: AppReleaseInfo): Boolean {
        if (!hasNotificationPermission(context)) return false
        val appCtx = context.applicationContext
        ensureNotificationChannel(appCtx)
        val tapIntent = Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATES, true)
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val pendingIntent = PendingIntent.getActivity(appCtx, NOTIFICATION_ID, tapIntent, pendingFlags)

        val summary = release.changelog.lineSequence()
            .firstOrNull { it.trim().isNotEmpty() }
            ?.trim()
            ?.take(90)
            ?: "Tap to view release notes and install ${release.versionTag}."

        val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Update available: ${release.versionTag}")
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText("${release.title}\n$summary"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(appCtx).notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    private fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "App Updates",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Alerts when a new release of Video-Editor-AI is published."
                }
                mgr.createNotificationChannel(ch)
            }
        }
    }

    fun openReleaseInBrowser(context: Context, release: AppReleaseInfo?): Boolean {
        val url = release?.htmlUrl?.takeIf { it.isNotBlank() } ?: REPO_RELEASES_PAGE
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /**
     * Zero-permission compliant update handoff: opens the direct HTTPS APK asset URL
     * (when present) or release page via Android's standard ACTION_VIEW intent.
     */
    fun openDirectApkOrRelease(context: Context, release: AppReleaseInfo?): Boolean {
        val url = release?.apkDownloadUrl?.takeIf { it.isNotBlank() }
            ?: release?.htmlUrl?.takeIf { it.isNotBlank() }
            ?: REPO_RELEASES_PAGE
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.applicationContext.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun createUnknownSourcesSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.applicationContext.packageName}"),
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    fun clearCachedApks(context: Context) {
        val dir = File(context.applicationContext.cacheDir, "apk_updates")
        if (dir.exists()) {
            runCatching { dir.listFiles()?.forEach { it.delete() } }
        }
    }

    suspend fun downloadApkInApp(
        context: Context,
        apkUrl: String,
        versionTag: String,
        expectedSizeBytes: Long = 0L,
        onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(apkUrl.startsWith("https://", ignoreCase = true)) {
                "Only HTTPS release APK URLs are allowed."
            }
            val updatesDir = File(context.applicationContext.cacheDir, "apk_updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

            val safeTag = versionTag.replace(Regex("[^a-zA-Z0-9._-]+"), "_").ifBlank { "latest" }
            val partFile = File(updatesDir, "Video-Editor-AI-$safeTag.apk.part")
            val finalFile = File(updatesDir, "Video-Editor-AI-$safeTag.apk")

            val dlClient = client.newBuilder()
                .readTimeout(120, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
            val req = Request.Builder()
                .url(apkUrl)
                .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                .header("User-Agent", "Video-Editor-AI-Android/${BuildConfig.VERSION_NAME}")
                .build()

            dlClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("Download failed (HTTP ${resp.code})")
                }
                val body = resp.body ?: error("Empty download body")
                val headerTotal = body.contentLength()
                val total = when {
                    headerTotal > 0L -> headerTotal
                    expectedSizeBytes > 0L -> expectedSizeBytes
                    else -> -1L
                }
                var downloaded = 0L
                var lastEmitTime = 0L
                var lastEmitPct = -1

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buf)
                            if (read < 0) break
                            if (read == 0) continue
                            output.write(buf, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            val pct = if (total > 0L) {
                                ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                            } else {
                                -1
                            }
                            if (now - lastEmitTime >= 90L || (pct >= 0 && pct != lastEmitPct)) {
                                lastEmitTime = now
                                lastEmitPct = pct
                                val frac = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                onProgress(frac, downloaded, if (total > 0L) total else downloaded)
                            }
                        }
                    }
                }

                if (!partFile.exists() || partFile.length() < 64_000L) {
                    runCatching { partFile.delete() }
                    error("Downloaded APK file appears incomplete.")
                }
                if (finalFile.exists()) finalFile.delete()
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }
                val finalSize = finalFile.length()
                onProgress(1f, finalSize, finalSize)
                finalFile
            }
        }.onFailure { err ->
            if (err is CancellationException) throw err
        }
    }

    private const val ACTION_INSTALL_RESULT = "com.videoeditorai.pap.ACTION_INSTALL_RESULT"
    private val _installEvents = MutableSharedFlow<AppInstallEvent>(extraBufferCapacity = 8)
    val installEvents: SharedFlow<AppInstallEvent> = _installEvents.asSharedFlow()

    internal fun emitInstallEvent(event: AppInstallEvent) {
        _installEvents.tryEmit(event)
    }

    fun createAppInfoIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.applicationContext.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun inspectDownloadedApk(context: Context, apkFile: File): DownloadedApkInfo? = runCatching {
        if (!apkFile.exists() || apkFile.length() < 64_000L) return@runCatching null
        val pm = context.applicationContext.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
        } ?: return@runCatching null

        val sigBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            val sigs = if (signingInfo?.hasMultipleSigners() == true) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo?.signingCertificateHistory
            }
            sigs?.firstOrNull()?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()?.toByteArray()
        }
        val certSha = sigBytes?.let { bytes ->
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02X".format(it) }
        }.orEmpty()
        val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            info.versionCode
        }
        DownloadedApkInfo(
            packageName = info.packageName.orEmpty(),
            versionName = info.versionName.orEmpty(),
            versionCode = vCode,
            certSha256 = certSha,
            sizeBytes = apkFile.length(),
        )
    }.getOrNull()

    suspend fun installApkWithSession(
        context: Context,
        apkFile: File,
        onWriteProgress: (Float) -> Unit = {},
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(apkFile.exists() && apkFile.length() > 64_000L) { "Update APK file is missing or incomplete." }
            val appCtx = context.applicationContext
            val installer = appCtx.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(appCtx.packageName)
                setSize(apkFile.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
            }
            val sessionId = installer.createSession(params)
            val session = installer.openSession(sessionId)
            try {
                val total = apkFile.length().coerceAtLeast(1L)
                var copied = 0L
                session.openWrite("base.apk", 0, total).use { out ->
                    FileInputStream(apkFile).use { input ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            copied += n
                            onWriteProgress((copied.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    session.fsync(out)
                }
                val callbackIntent = Intent(appCtx, AppUpdateInstallReceiver::class.java).apply {
                    action = ACTION_INSTALL_RESULT
                }
                val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val statusIntent = PendingIntent.getBroadcast(appCtx, sessionId, callbackIntent, piFlags)
                session.commit(statusIntent.intentSender)
            } catch (t: Throwable) {
                runCatching { session.abandon() }
                throw t
            } finally {
                runCatching { session.close() }
            }
        }
    }

    fun launchPackageInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
        require(apkFile.exists() && apkFile.length() > 0L) { "Update APK file is missing." }
        val appCtx = context.applicationContext
        val uri = FileProvider.getUriForFile(appCtx, "${appCtx.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        appCtx.startActivity(intent)
    }

    fun formatByteSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}

class AppUpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(confirmIntent) }
                }
                AppUpdateManager.emitInstallEvent(
                    AppInstallEvent.PendingUserAction("Tap Update in the Android prompt to finish installing."),
                )
            }
            PackageInstaller.STATUS_SUCCESS -> {
                AppUpdateManager.clearCachedApks(context)
                AppUpdateManager.emitInstallEvent(
                    AppInstallEvent.Success("Update installed successfully!"),
                )
            }
            else -> {
                val isConflict = status == PackageInstaller.STATUS_FAILURE_CONFLICT ||
                    message.contains("INCOMPATIBLE", true) ||
                    message.contains("SIGNATURE", true) ||
                    message.contains("CONFLICT", true)
                val friendly = when (status) {
                    PackageInstaller.STATUS_FAILURE_CONFLICT ->
                        "Signature conflict: installed copy was signed with a different key. Uninstall the old copy once, then install this build — future updates will install smoothly in-place."
                    PackageInstaller.STATUS_FAILURE_ABORTED ->
                        "Installation cancelled."
                    PackageInstaller.STATUS_FAILURE_INVALID ->
                        "Update APK package appears invalid or corrupted — tap Retry."
                    PackageInstaller.STATUS_FAILURE_STORAGE ->
                        "Not enough storage space to install update."
                    PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ->
                        "Update APK is incompatible with this Android version or device."
                    else ->
                        message.ifBlank { "Package installer failed (code $status)." }
                }
                AppUpdateManager.emitInstallEvent(
                    AppInstallEvent.Failure(statusCode = status, message = friendly, isSignatureConflict = isConflict),
                )
            }
        }
    }
}
