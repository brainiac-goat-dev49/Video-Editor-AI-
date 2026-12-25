package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ScrapedMediaItem
import com.example.data.ScrapedPageResult
import com.example.data.WebAndMediaTools
import com.example.data.WebSearchResult
import com.example.ui.theme.LocalStudioPalette
import kotlinx.coroutines.launch
import java.net.URI

/**
 * Redesigned YouTube & Web Import Modal matching the Studio palette:
 * - Segmented pill switcher (URL / YouTube vs Web Search)
 * - Auto-detect YouTube / Direct Media / Web badge as user pastes a URL
 * - Sleek 16:9 YouTube preview card with offline thumbnail badge & Play-compliant guidance
 * - 2-column scraped media grid with download progress & completion checkmark
 * - Clean Web Search result cards with domain badge, snippet, Scrape & Attach actions
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UrlImportModal(
    isOnline: Boolean,
    onAttachTextToChat: (title: String, url: String, content: String) -> Unit,
    onAddMediaToTimeline: (name: String, kind: String, localUri: String, durationMs: Long) -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf("url") }
    var urlInput by remember { mutableStateOf("") }
    var searchInput by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var downloadingUrl by remember { mutableStateOf<String?>(null) }
    val downloadedUrls = remember { mutableStateMapOf<String, Boolean>() }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var scraped by remember { mutableStateOf<ScrapedPageResult?>(null) }
    var searchResults by remember { mutableStateOf<List<WebSearchResult>>(emptyList()) }

    val detectedKind = remember(urlInput) {
        val low = urlInput.trim().lowercase()
        when {
            low.isBlank() -> null
            low.contains("youtube.com/") || low.contains("youtu.be/") -> "YouTube" to Color(0xFFEF4444)
            Regex("\\.(mp4|mov|webm|mkv)(\\?|$)").containsMatchIn(low) -> "Direct Video" to Color(0xFF38BDF8)
            Regex("\\.(mp3|wav|m4a|ogg)(\\?|$)").containsMatchIn(low) -> "Direct Audio" to Color(0xFF14B8A6)
            Regex("\\.(png|jpe?g|webp|gif)(\\?|$)").containsMatchIn(low) -> "Direct Image" to Color(0xFFA855F7)
            low.startsWith("http://") || low.startsWith("https://") -> "Webpage" to Color(0xFF6366F1)
            else -> null
        }
    }

    fun runScrape(raw: String) {
        if (!isOnline) {
            errorMsg = "You're offline. Connect to the internet to fetch URLs or search the web."
            return
        }
        val clean = raw.trim()
        if (clean.isEmpty()) {
            errorMsg = "Paste a YouTube link, webpage URL, or direct media link."
            return
        }
        isBusy = true
        errorMsg = null
        scraped = null
        scope.launch {
            val res = WebAndMediaTools.scrapeWebUrl(context, clean)
            isBusy = false
            res.onSuccess {
                scraped = it
                activeTab = "url"
                urlInput = it.url
            }.onFailure {
                errorMsg = it.message ?: "Failed to fetch URL."
            }
        }
    }

    fun runSearch() {
        if (!isOnline) {
            errorMsg = "You're offline. Connect to the internet to search the web."
            return
        }
        val clean = searchInput.trim()
        if (clean.isEmpty()) return
        isBusy = true
        errorMsg = null
        scope.launch {
            val list = WebAndMediaTools.searchWeb(clean, maxResults = 6)
            isBusy = false
            searchResults = list
            if (list.isEmpty()) errorMsg = "No web results found for \"$clean\"."
        }
    }

    fun downloadAndAddMedia(item: ScrapedMediaItem) {
        if (!isOnline) {
            onShowToast("Connect to internet to download media")
            return
        }
        downloadingUrl = item.url
        scope.launch {
            val res = WebAndMediaTools.downloadRemoteMedia(
                context = context,
                rawUrl = item.url,
                kindHint = item.kind,
                nameHint = item.alt.ifBlank { "web_${item.kind}" },
            )
            downloadingUrl = null
            if (res.ok) {
                downloadedUrls[item.url] = true
                val dur = when (res.kind) {
                    "video" -> 6000L
                    "audio" -> 8000L
                    else -> 4000L
                }
                onAddMediaToTimeline(res.fileName, res.kind, res.localUri, dur)
                onShowToast("Saved offline & added to timeline")
            } else {
                onShowToast(res.error.ifBlank { "Download failed" })
            }
        }
    }

    StudioModalShell(title = "Import from YouTube & Web", onDismiss = onDismiss) {
        if (!isOnline) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x26F59E0B))
                    .border(1.dp, Color(0x66F59E0B), RoundedCornerShape(12.dp))
                    .padding(horizontal = 11.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFF59E0B)))
                Text(
                    "Offline mode — cached thumbnails & imported media stay ready on-device.",
                    fontSize = 11.5.sp,
                    color = palette.txt,
                    lineHeight = 16.sp,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Segmented Pill Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(palette.inputBg)
                .border(1.dp, palette.line, RoundedCornerShape(13.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                Triple("url", "YouTube & URL", StudioIcons.Link),
                Triple("search", "Web Search", StudioIcons.Search),
            ).forEach { (key, label, icon) ->
                val sel = activeTab == key
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) palette.acc else Color.Transparent)
                        .clickable { activeTab = key; errorMsg = null }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = if (sel) Color.White else palette.mut, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (sel) Color.White else palette.mut,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (activeTab == "url") {
            StudioInputField(
                value = urlInput,
                onValueChange = { urlInput = it; errorMsg = null },
                placeholder = "YouTube link (AI analysis) or direct MP4/WebM/MP3/PNG URL...",
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x14F59E0B))
                    .border(1.dp, Color(0x44F59E0B), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    StudioIcons.Info,
                    contentDescription = "Respect creators notice",
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.padding(top = 1.dp).size(15.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Respect Creators",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.txt,
                    )
                    Text(
                        "YouTube links load metadata, chapters, transcript & cover for AI analysis (video stream ripping is unsupported for YouTube & Google Play policy). Direct public MP4/WebM/MP3/WAV/image URLs save offline — only import media you own or have permission to use.",
                        fontSize = 10.sp,
                        color = palette.mut,
                        lineHeight = 14.sp,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (detectedKind != null) {
                    val (badgeTxt, badgeCol) = detectedKind
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(badgeCol.copy(alpha = 0.16f))
                            .border(1.dp, badgeCol.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(badgeCol))
                        Text(badgeTxt, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.acc)
                }
                StudioPrimaryButton(
                    label = if (isBusy) "Fetching..." else "Fetch & Preview",
                    icon = StudioIcons.Globe,
                    enabled = !isBusy,
                    onClick = { runScrape(urlInput) },
                )
            }
        } else {
            StudioInputField(
                value = searchInput,
                onValueChange = { searchInput = it; errorMsg = null },
                placeholder = "Search facts, scripts, articles, or stock references...",
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.acc)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                StudioPrimaryButton(
                    label = if (isBusy) "Searching..." else "Search Web",
                    icon = StudioIcons.Search,
                    enabled = !isBusy,
                    onClick = { runSearch() },
                )
            }
        }

        if (!errorMsg.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.dangerBg)
                    .border(1.dp, palette.dangerBorder, RoundedCornerShape(10.dp))
                    .padding(10.dp),
            ) {
                Text(errorMsg.orEmpty(), fontSize = 11.5.sp, color = palette.dangerText, lineHeight = 16.sp)
            }
        }

        // Rich YouTube / Webpage Preview Card
        if (activeTab == "url" && scraped != null) {
            val page = scraped!!
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.card)
                    .border(1.dp, palette.line2, RoundedCornerShape(14.dp)),
            ) {
                val previewImg = page.localThumbUri ?: page.media.firstOrNull { it.kind == "image" }?.url
                if (!previewImg.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(Color.Black),
                    ) {
                        AsyncImage(
                            model = previewImg,
                            contentDescription = page.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.65f to Color.Transparent,
                                        1f to Color(0xCC060913),
                                    ),
                                ),
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (page.isYouTube) Color(0xE6DC2626) else Color(0xCC4F46E5))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    if (page.isYouTube) "YouTube" else page.hostname,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                )
                            }
                            if (page.localThumbUri != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0xCC0F766E))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text("Cached Offline", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                        if (page.isYouTube) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xCCEF4444))
                                    .clickable { runCatching { uriHandler.openUri(page.finalUrl) } },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(StudioIcons.Play, contentDescription = "Open on YouTube", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = page.title,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.txt,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 18.sp,
                            )
                            Text(
                                text = if (page.isYouTube) page.youtubeChannel ?: "YouTube Creator" else page.hostname,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.acc,
                            )
                        }

                        if (page.isYouTube && (page.durationSec > 0 || page.viewCountText.isNotBlank() || page.chapters.isNotEmpty() || page.transcript.isNotBlank())) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (page.durationSec > 0) {
                                    Text(
                                        text = String.format(java.util.Locale.US, "%d:%02d", page.durationSec / 60, page.durationSec % 60),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.txt,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(palette.inputBg)
                                            .border(1.dp, palette.line, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                if (page.viewCountText.isNotBlank()) {
                                    Text(
                                        text = page.viewCountText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.mut,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(palette.inputBg)
                                            .border(1.dp, palette.line, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                if (page.chapters.isNotEmpty()) {
                                    Text(
                                        text = "${page.chapters.size} chapters",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF38BDF8),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0x1E38BDF8))
                                            .border(1.dp, Color(0x5538BDF8), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                if (page.transcript.isNotBlank()) {
                                    Text(
                                        text = "Transcript ready",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF10B981),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0x1E10B981))
                                            .border(1.dp, Color(0x5510B981), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        if (page.description.isNotBlank()) {
                            Text(
                                text = page.description,
                                fontSize = 11.5.sp,
                                color = palette.mut,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 16.sp,
                            )
                        }

                        if (page.isYouTube) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0x186366F1))
                                    .border(1.dp, Color(0x386366F1), RoundedCornerShape(9.dp))
                                    .padding(horizontal = 9.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    "YouTube Analyzer bundle ready: metadata, chapters, transcript & HD cover cached offline for AI analysis. Please respect the creator — credit original work and open on YouTube to watch or support them. Only direct public MP4/WebM/MP3/WAV/image links download offline.",
                                    fontSize = 10.sp,
                                    color = palette.mut,
                                    lineHeight = 14.5.sp,
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (page.isYouTube) {
                                StudioPrimaryButton(
                                    label = "Analyze with AI",
                                    icon = StudioIcons.Spark,
                                    onClick = {
                                        onAttachTextToChat(page.title, page.finalUrl, page.textContent)
                                        onShowToast("Sent YouTube bundle to AI for analysis")
                                        onDismiss()
                                    },
                                )
                            }
                            if (page.isYouTube && page.localThumbUri != null) {
                                StudioGhostButton(
                                    label = "Add Cover",
                                    icon = StudioIcons.Plus,
                                    compact = true,
                                    onClick = {
                                        onAddMediaToTimeline(page.title.take(28), "image", page.localThumbUri, 5000L)
                                        onShowToast("Cover added offline to timeline")
                                        onDismiss()
                                    },
                                )
                            }
                            if (!page.isYouTube) {
                                StudioGhostButton(
                                    label = "Attach to AI Chat",
                                    icon = StudioIcons.Chat,
                                    compact = true,
                                    onClick = {
                                        onAttachTextToChat(page.title, page.finalUrl, page.textContent)
                                        onDismiss()
                                    },
                                )
                            }
                            StudioGhostButton(
                                label = if (page.isYouTube) "Open YouTube" else "Open Link",
                                icon = StudioIcons.Globe,
                                compact = true,
                                onClick = { runCatching { uriHandler.openUri(page.finalUrl) } },
                            )
                        }

                    // 2-Column Scraped Media Grid
                    if (page.media.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Scraped Media (${page.media.size}) · Tap to cache offline",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.txt,
                        )
                        page.media.take(8).chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { item ->
                                    val isDl = downloadingUrl == item.url
                                    val done = downloadedUrls[item.url] == true
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(palette.optionBg)
                                            .border(1.dp, if (done) Color(0xFF14B8A6) else palette.line, RoundedCornerShape(10.dp))
                                            .clickable { if (!isDl && downloadingUrl == null) downloadAndAddMedia(item) },
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(68.dp)
                                                .background(Color(0xFF0A0E1A)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (item.kind == "image") {
                                                AsyncImage(
                                                    model = item.url,
                                                    contentDescription = item.alt,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Icon(
                                                    if (item.kind == "video") StudioIcons.Film else StudioIcons.Music,
                                                    contentDescription = item.kind,
                                                    tint = palette.acc,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(5.dp)
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(if (done) Color(0xFF14B8A6) else Color(0xB3000000)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                when {
                                                    isDl -> CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.8.dp, color = Color.White)
                                                    done -> Icon(StudioIcons.Check, contentDescription = "Saved", tint = Color.White, modifier = Modifier.size(12.dp))
                                                    else -> Icon(StudioIcons.Download, contentDescription = "Download", tint = Color.White, modifier = Modifier.size(12.dp))
                                                }
                                            }
                                        }
                                        Text(
                                            text = item.alt.ifBlank { item.kind.uppercase() },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.txt,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Web Search Results
        if (activeTab == "search" && searchResults.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                searchResults.forEach { res ->
                    val domain = remember(res.url) {
                        runCatching { URI(res.url).host?.removePrefix("www.").orEmpty() }.getOrDefault("")
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = palette.card,
                        border = BorderStroke(1.dp, palette.line),
                    ) {
                        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (domain.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.acc))
                                    Text(domain, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.acc, maxLines = 1)
                                }
                            }
                            Text(
                                text = res.title,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.txt,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (res.snippet.isNotBlank()) {
                                Text(
                                    text = res.snippet,
                                    fontSize = 11.sp,
                                    color = palette.mut,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 15.5.sp,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StudioGhostButton(
                                    label = "Scrape",
                                    icon = StudioIcons.Globe,
                                    compact = true,
                                    onClick = { runScrape(res.url) },
                                )
                                StudioGhostButton(
                                    label = "Attach",
                                    icon = StudioIcons.Chat,
                                    compact = true,
                                    onClick = {
                                        onAttachTextToChat(res.title, res.url, "${res.title}\n${res.url}\n\n${res.snippet}")
                                        onDismiss()
                                    },
                                )
                                StudioGhostButton(
                                    label = "Open",
                                    compact = true,
                                    onClick = { runCatching { uriHandler.openUri(res.url) } },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
