package com.example.data

import androidx.compose.ui.graphics.Color
import java.util.Locale

data class SocialPlatformInfo(
    val id: String,
    val name: String,
    val badgeColor: Color,
    val domains: List<String>,
    val supports: String,
    val exampleUrl: String,
)

/**
 * Curated directory of popular platforms powered by yt-dlp (1,000+ total extractors).
 * Matches Seal's yt-dlp engine capabilities without restricting URLs to this list alone.
 */
val SUPPORTED_SOCIAL_PLATFORMS: List<SocialPlatformInfo> = listOf(
    SocialPlatformInfo("youtube", "YouTube", Color(0xFFEF4444), listOf("youtube.com", "youtu.be", "music.youtube.com"), "Videos · Shorts · Music · Playlists · Subs", "https://youtube.com/watch?v=..."),
    SocialPlatformInfo("tiktok", "TikTok", Color(0xFFEC4899), listOf("tiktok.com", "vm.tiktok.com", "vt.tiktok.com"), "Videos · Audio · No-watermark feeds", "https://tiktok.com/@user/video/..."),
    SocialPlatformInfo("instagram", "Instagram", Color(0xFFE1306C), listOf("instagram.com", "instagr.am"), "Reels · Posts · Audio · Stories", "https://instagram.com/reel/..."),
    SocialPlatformInfo("twitter", "X / Twitter", Color(0xFF38BDF8), listOf("x.com", "twitter.com", "t.co"), "Videos · GIFs · Spaces audio", "https://x.com/user/status/..."),
    SocialPlatformInfo("facebook", "Facebook", Color(0xFF3B82F6), listOf("facebook.com", "fb.watch", "fb.com"), "Reels · Watch · Public videos", "https://facebook.com/watch/?v=..."),
    SocialPlatformInfo("reddit", "Reddit", Color(0xFFF97316), listOf("reddit.com", "redd.it", "v.redd.it"), "Videos with merged audio · GIFs", "https://reddit.com/r/.../comments/..."),
    SocialPlatformInfo("twitch", "Twitch", Color(0xFF9333EA), listOf("twitch.tv", "clips.twitch.tv"), "VODs · Clips · Audio", "https://twitch.tv/videos/..."),
    SocialPlatformInfo("vimeo", "Vimeo", Color(0xFF06B6D4), listOf("vimeo.com"), "HD/4K Videos · Audio · Subs", "https://vimeo.com/..."),
    SocialPlatformInfo("soundcloud", "SoundCloud", Color(0xFFFB923C), listOf("soundcloud.com", "on.soundcloud.com"), "Tracks · Sets · Cover art", "https://soundcloud.com/artist/track"),
    SocialPlatformInfo("bilibili", "Bilibili", Color(0xFF0EA5E9), listOf("bilibili.com", "b23.tv"), "Videos · Audio · Danmaku/Subs", "https://bilibili.com/video/BV..."),
    SocialPlatformInfo("threads", "Threads", Color(0xFF94A3B8), listOf("threads.net", "threads.com"), "Public videos · Clips", "https://threads.net/@user/post/..."),
    SocialPlatformInfo("bluesky", "Bluesky", Color(0xFF0284C7), listOf("bsky.app"), "Videos · GIFs", "https://bsky.app/profile/.../post/..."),
    SocialPlatformInfo("pinterest", "Pinterest", Color(0xFFE11D48), listOf("pinterest.com", "pin.it"), "Video pins · Clips", "https://pinterest.com/pin/..."),
    SocialPlatformInfo("dailymotion", "Dailymotion", Color(0xFF2563EB), listOf("dailymotion.com", "dai.ly"), "Videos · Audio", "https://dailymotion.com/video/..."),
    SocialPlatformInfo("bandcamp", "Bandcamp", Color(0xFF14B8A6), listOf("bandcamp.com"), "Tracks · Albums · Artwork", "https://artist.bandcamp.com/track/..."),
    SocialPlatformInfo("mixcloud", "Mixcloud", Color(0xFF6366F1), listOf("mixcloud.com"), "DJ Mixes · Podcasts · Audio", "https://mixcloud.com/user/show/"),
    SocialPlatformInfo("rumble", "Rumble", Color(0xFF84CC16), listOf("rumble.com"), "Videos · Audio", "https://rumble.com/..."),
    SocialPlatformInfo("odysee", "Odysee", Color(0xFFEC4899), listOf("odysee.com"), "Videos · Audio", "https://odysee.com/@channel/..."),
    SocialPlatformInfo("kick", "Kick", Color(0xFF22C55E), listOf("kick.com"), "Clips · VODs", "https://kick.com/..."),
    SocialPlatformInfo("tumblr", "Tumblr", Color(0xFF64748B), listOf("tumblr.com"), "Videos · Audio", "https://tumblr.com/..."),
    SocialPlatformInfo("linkedin", "LinkedIn", Color(0xFF0A66C2), listOf("linkedin.com"), "Public videos", "https://linkedin.com/posts/..."),
    SocialPlatformInfo("vk", "VK", Color(0xFF0077FF), listOf("vk.com", "vkvideo.ru"), "Videos · Clips", "https://vk.com/video..."),
)

fun detectSocialPlatform(rawUrl: String): SocialPlatformInfo? {
    val clean = rawUrl.trim().lowercase(Locale.US)
    if (clean.isBlank()) return null
    return SUPPORTED_SOCIAL_PLATFORMS.firstOrNull { info ->
        info.domains.any { domain ->
            clean.contains("://$domain") ||
                clean.contains(".$domain") ||
                clean.startsWith(domain) ||
                clean.contains("/$domain")
        }
    }
}

fun isDirectMediaUrl(rawUrl: String): Boolean {
    val low = rawUrl.trim().lowercase(Locale.US)
    return Regex("\\.(mp4|mov|webm|mkv|m4v|mp3|wav|m4a|ogg|aac|flac|opus)(\\?|#|$)").containsMatchIn(low)
}

enum class DownloadMediaMode(val key: String, val label: String) {
    VIDEO("video", "Video"),
    AUDIO("audio", "Audio"),
}

enum class VideoQualityOption(val key: String, val label: String, val maxHeight: Int?) {
    BEST("best", "Best", null),
    Q2160("2160", "4K", 2160),
    Q1440("1440", "1440p", 1440),
    Q1080("1080", "1080p", 1080),
    Q720("720", "720p", 720),
    Q480("480", "480p", 480),
    Q360("360", "360p", 360),
}

enum class AudioFormatOption(val key: String, val label: String, val ext: String) {
    M4A("m4a", "M4A", "m4a"),
    MP3("mp3", "MP3", "mp3"),
    OPUS("opus", "OPUS", "opus"),
}

enum class YtDlpChannel(val key: String, val label: String) {
    STABLE("stable", "Stable"),
    NIGHTLY("nightly", "Nightly"),
}

enum class YtDlpUpdatePhase {
    IDLE,
    INITIALIZING,
    CHECKING,
    UPDATING,
    UP_TO_DATE,
    UPDATED,
    ERROR,
}

data class YtDlpStatus(
    val initialized: Boolean = false,
    val available: Boolean = false,
    val version: String = "",
    val channel: YtDlpChannel = YtDlpChannel.STABLE,
    val updatePhase: YtDlpUpdatePhase = YtDlpUpdatePhase.IDLE,
    val message: String = "Checking yt-dlp…",
    val lastCheckedMs: Long = 0L,
)

data class DownloaderPreferences(
    val autoUpdateOnOpen: Boolean = true,
    val channel: YtDlpChannel = YtDlpChannel.STABLE,
    val defaultMode: DownloadMediaMode = DownloadMediaMode.VIDEO,
    val defaultVideoQuality: VideoQualityOption = VideoQualityOption.Q1080,
    val defaultAudioFormat: AudioFormatOption = AudioFormatOption.M4A,
    val embedThumbnail: Boolean = true,
    val embedMetadata: Boolean = true,
    val downloadSubtitles: Boolean = false,
    val concurrentFragments: Int = 4,
)

data class SocialFormatOption(
    val formatId: String,
    val label: String,
    val ext: String,
    val height: Int = 0,
    val fps: Int = 0,
    val bitrateKbps: Int = 0,
    val fileSizeBytes: Long = 0L,
    val hasVideo: Boolean = false,
    val hasAudio: Boolean = false,
    val vcodec: String = "",
    val acodec: String = "",
) {
    val isAudioOnly: Boolean get() = !hasVideo && hasAudio
    val isMuxed: Boolean get() = hasVideo && hasAudio
}

data class SocialVideoInfo(
    val url: String,
    val title: String,
    val uploader: String,
    val extractorKey: String,
    val platformName: String,
    val durationSec: Int = 0,
    val viewCount: Long = 0L,
    val thumbnailUrl: String? = null,
    val description: String = "",
    val isPlaylist: Boolean = false,
    val playlistCount: Int = 0,
    val hasSubtitles: Boolean = false,
    val subtitleLanguages: List<String> = emptyList(),
    val formats: List<SocialFormatOption> = emptyList(),
)

enum class SocialDownloadTaskStatus(val key: String, val label: String) {
    FETCHING("fetching", "Preparing"),
    DOWNLOADING("downloading", "Downloading"),
    PROCESSING("processing", "Processing"),
    COMPLETED("completed", "Completed"),
    FAILED("failed", "Failed"),
    CANCELED("canceled", "Canceled"),
}

data class SocialDownloadTask(
    val id: String,
    val url: String,
    val title: String,
    val uploader: String = "",
    val platformName: String = "Web",
    val thumbnailUrl: String? = null,
    val localThumbPath: String? = null,
    val durationSec: Int = 0,
    val mode: DownloadMediaMode = DownloadMediaMode.VIDEO,
    val qualityLabel: String = "1080p",
    val formatId: String = "",
    val ext: String = "mp4",
    val outputPath: String = "",
    val subtitlePath: String = "",
    val subtitleLang: String = "en",
    val publicDownloadsUri: String = "",
    val fileSizeBytes: Long = 0L,
    val progress: Float = 0f,
    val speedText: String = "",
    val etaText: String = "",
    val status: SocialDownloadTaskStatus = SocialDownloadTaskStatus.FETCHING,
    val statusLine: String = "Queued…",
    val errorMessage: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val embedSubtitles: Boolean = false,
    val embedThumbnail: Boolean = true,
    val embedMetadata: Boolean = true,
) {
    val isActive: Boolean
        get() = status == SocialDownloadTaskStatus.FETCHING ||
            status == SocialDownloadTaskStatus.DOWNLOADING ||
            status == SocialDownloadTaskStatus.PROCESSING
}

fun formatMediaBytes(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}

fun formatMediaDuration(sec: Int): String {
    if (sec <= 0) return ""
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%d:%02d", m, s)
    }
}
