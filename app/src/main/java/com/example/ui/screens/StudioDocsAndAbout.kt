package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppPage
import com.example.data.AppPermissionsHelper
import com.example.data.AppUpdateState
import com.example.ui.components.PermissionsConsentModal
import com.example.ui.components.StudioGhostButton
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.theme.AccentGradient
import com.example.ui.theme.LocalStudioPalette

private data class DocCardSpec(
    val title: String,
    val paragraph: String? = null,
    val bullets: List<String> = emptyList(),
)

private data class DocSectionSpec(
    val key: String,
    val title: String,
    val badge: String,
    val icon: ImageVector,
    val cards: List<DocCardSpec>,
    val isModelsAndShortcuts: Boolean = false,
)

private val DOC_TABS = listOf(
    "all" to "All Topics",
    "director" to "AI Director & Polls",
    "clipper" to "AI Clipper",
    "timeline" to "Timeline Editor",
    "studios" to "Poster & Captions",
    "media" to "Social Downloader & Folders",
    "models" to "Models & Shortcuts",
    "account" to "Storage & BYOK",
)

private fun buildDocSections(): List<DocSectionSpec> = listOf(
    DocSectionSpec(
        key = "director",
        title = "Autonomous AI Director, Streaming & Interactive Polls",
        badge = "Multi-Step Agent",
        icon = StudioIcons.Spark,
        cards = listOf(
            DocCardSpec(
                title = "Progressive Live Narration",
                paragraph = "Unlike silent batch bots, the AI Director narrates what it sees and plans right as it starts, gives concise status updates between steps, and finishes with a clear summary of every change made.",
            ),
            DocCardSpec(
                title = "Interactive Polls & Custom Inputs (ask_user_input)",
                bullets = listOf(
                    "During planning or ambiguous creative briefs, the AI can ask 1 to 10 structured questions in one poll with single-choice, multi-select, or custom text inputs.",
                    "Chat replies render rich card-safe Markdown (headings, code blocks with copy, tables, lists, links, blockquotes) without overflowing message cards.",
                    "All messages, scripts, and drafts remain persisted locally on your device.",
                ),
            ),
            DocCardSpec(
                title = "Full Tool Autonomy & Manual Confirmation",
                bullets = listOf(
                    "The Director works incrementally: plan briefly, apply timeline edits or research, review results, and narrate progress.",
                    "Supports timeline planning, web search grounding, YouTube metadata inspection, website scraping, scripts/notes, and direct public media offline imports.",
                    "Toggle Auto edit vs Confirm edits in the workspace chat bar to review every AI timeline batch.",
                ),
            ),
        ),
    ),
    DocSectionSpec(
        key = "clipper",
        title = "AI Clipper Studio & Dedicated Clipper Editor",
        badge = "Full Page",
        icon = StudioIcons.Split,
        cards = listOf(
            DocCardSpec(
                title = "1. Choose Edit Style & Media Import",
                bullets = listOf(
                    "Import local videos & photos, attach an optional music/audio track, or pull public links from YouTube / Web URLs.",
                    "Select from 5 presets: Customize, Vlog, Montage, Talking head, or Tutorial.",
                    "Configure Duration (Auto, 0–30s, 30s–1min, 1min+, 3min+, 5min+), Edit style (Auto, Chronological, Story-driven, Speech-based), Aspect / Crop, Auto arrange clips, creative feature toggles (Masks, Transitions, Effects, Speed Ramps, Beat-Sync), and a custom Prompt.",
                ),
            ),
            DocCardSpec(
                title = "2. Analysis & Highlight Selection",
                bullets = listOf(
                    "Sends clip metadata, durations, style preset, enabled features, and your prompt directly to Gemini via your BYOK API key.",
                    "AI selects highlight in/out ranges, orders clips, and assigns per-clip Masks, Transitions, Effects, Speed Ramps, and Crop/Zoom.",
                    "When offline or without an API key, AI Clipper seamlessly generates a smart preset sequence locally so editing always works.",
                ),
            ),
            DocCardSpec(
                title = "3. Dedicated Clipper Editor & Timeline Handoff",
                bullets = listOf(
                    "Live preview with real-time masks (Circle, Split, Cinema 2.35:1, Diagonal, Diamond, Vignette), transitions (Fade, White Flash, Whip Zoom, Slide Push, Glitch, Blur), color effects, speed ramps, and crop zoom.",
                    "Expand the Edit drawer to tap numbered clip thumbnails, drag the yellow left/right visual filmstrip trim handles, adjust Mask/Transition/Effect/Speed/Crop per clip, Undo/Redo, Move Left/Right, Duplicate, Split, or Delete.",
                    "Tap Save to timeline to transfer every clip, mask, effect, speed, scale, and music track into a new Workspace Editor project.",
                ),
            ),
        ),
    ),
    DocSectionSpec(
        key = "timeline",
        title = "Multi-Track Video Timeline Editor",
        badge = "CapCut-Style",
        icon = StudioIcons.Sliders,
        cards = listOf(
            DocCardSpec(
                title = "Tracks, Layers & Stage Rendering",
                bullets = listOf(
                    "Supports stacked video layers (V1, V2, V3+), Overlay (OV), Text/Captions (T1), Audio/Voiceover (A1), Effects (FX), and Filters (ADJ).",
                    "Left track rail expands on tap for quick actions (Rename, Lock, Hide/Mute, Duplicate, Delete) plus floating quick bar and inline + button.",
                    "Live stage preview renders transforms, filters, effects, masks, text overlays, and safe area guides.",
                ),
            ),
            DocCardSpec(
                title = "Precision Scrubbing, Zoom & Offline Caching",
                bullets = listOf(
                    "Fixed playhead pinned between the layer rail and clip lanes — scroll or drag lanes to scrub with cyan snap guides and Split at playhead.",
                    "Zoom smoothly from 50% to 300% using toolbar controls, with full Undo/Redo history.",
                    "Picked photos, videos, audio, and downloaded web media are cached locally inside app-private storage for reliable offline editing.",
                ),
            ),
        ),
    ),
    DocSectionSpec(
        key = "studios",
        title = "AI Poster Studio, Video Generator & Auto Captions",
        badge = "Creative Suite",
        icon = StudioIcons.Image,
        cards = listOf(
            DocCardSpec(
                title = "Video Generator Modal → Workspace",
                paragraph = "Open from Home or Docs quick launch to provide a creative brief, aspect ratio, and target duration. Submitting creates a local project and opens the Workspace Editor immediately.",
            ),
            DocCardSpec(
                title = "AI Poster Studio",
                bullets = listOf(
                    "Text to Image, Image to Image, and Image to Prompt creative studio entry points.",
                    "Craft posters, thumbnails, and cover frames directly inside your local workspace projects.",
                ),
            ),
            DocCardSpec(
                title = "Auto Captions & Audio Transcription",
                bullets = listOf(
                    "Style presets including Hormozi Bold, Cinematic Minimal, Neon Karaoke, and News Lower-Third.",
                    "Organize scripts, captions, and voiceover notes directly inside each project's Scripts & AI Notes library.",
                ),
            ),
        ),
    ),
    DocSectionSpec(
        key = "media",
        title = "Social Downloader, Web Grounding & Organized Folders",
        badge = "yt-dlp + Storage",
        icon = StudioIcons.Globe,
        cards = listOf(
            DocCardSpec(
                title = "Social Video, Audio & Subtitle Downloader (1,000+ Platforms)",
                bullets = listOf(
                    "Powered by yt-dlp + FFmpeg (Seal-style engine) supporting YouTube, TikTok, Instagram, X/Twitter, Facebook, Reddit, Twitch, Vimeo, SoundCloud, Bilibili, and 1,000+ extractors.",
                    "Automatically checks for the latest yt-dlp update every time you open the app (Stable or Nightly channel in Social Downloader Settings).",
                    "Download Video (360p to 4K MP4), extract Audio (M4A, MP3, OPUS) either directly or from completed videos, and fetch available .SRT subtitles across platforms.",
                ),
            ),
            DocCardSpec(
                title = "Organized Project, Social Download & Export Folders",
                bullets = listOf(
                    "App Workspace Tree: Android/data/com.videoeditorai.pap/files/{Projects, Media, SocialDownloads, Exports, Captions, Models, Cache} keeps per-project JSON, scripts, media, and renders organized.",
                    "Public Social Downloads: Downloaded social videos, extracted audio, and subtitles are saved to Download/V-E-AI Social Downloads/{Videos, Audio, Subtitles}.",
                    "Exported Projects: Rendered MP4 videos from Timeline Editor and AI Clipper are automatically saved to Movies/Video-Editor-AI.",
                ),
            ),
            DocCardSpec(
                title = "Web Search, Scraping & Respecting Creators",
                bullets = listOf(
                    "Toggle Web on in chat for live DuckDuckGo / Wikipedia grounding or paste public links to extract readable notes into Scripts.",
                    "Only download, remix, or republish media that you own, created, or have explicit license or permission to use, and credit original creators clearly.",
                ),
            ),
            DocCardSpec(
                title = "Scripts & Rich Project Notes",
                bullets = listOf(
                    "Save markdown scripts, caption drafts (.srt/.vtt), voiceover cues, and scraped web notes inside each project's Scripts folder.",
                    "Everything persists offline on your device without requiring any cloud backend.",
                ),
            ),
        ),
    ),
    DocSectionSpec(
        key = "models",
        title = "Active Gemini Models & Keyboard Shortcuts",
        badge = "Reference",
        icon = StudioIcons.Sliders,
        cards = emptyList(),
        isModelsAndShortcuts = true,
    ),
    DocSectionSpec(
        key = "account",
        title = "Local-First Storage, Open-Source BYOK & Privacy",
        badge = "On-Device",
        icon = StudioIcons.User,
        cards = listOf(
            DocCardSpec(
                title = "Open-Source BYOK (No Backend Required)",
                bullets = listOf(
                    "Paste your own Gemini API key in AI Settings (or override per project inside the workspace chat settings popover).",
                    "Requests connect directly from your device to your selected Gemini AI models — zero Firebase, zero tracking, zero middleman server.",
                    "Works cleanly for GitHub contributors building APKs via GitHub Actions.",
                ),
            ),
            DocCardSpec(
                title = "Local Workspace & Stats",
                bullets = listOf(
                    "Tap the profile icon on Home to inspect active project, folder, media, and trash counts.",
                    "Every project, script, chat history, theme toggle, and cached media asset lives strictly on this device.",
                ),
            ),
            DocCardSpec(
                title = "Trash & Offline Reliability",
                bullets = listOf(
                    "Deleted projects move safely to Trash first so you can restore or delete forever anytime.",
                    "Live connectivity detection switches smoothly into Offline mode without losing local editing access.",
                ),
            ),
        ),
    ),
)

@Composable
private fun DocsAndAboutContainer(
    isWideScreen: Boolean,
    content: @Composable (PaddingValues) -> Unit,
) {
    val palette = LocalStudioPalette.current
    val bgMod = if (palette.isLight) {
        Modifier.background(
            Brush.verticalGradient(
                0f to palette.hmGradTop,
                0.35f to palette.hmGradMid,
                1f to palette.hmBg,
            ),
        )
    } else {
        Modifier.background(palette.bg)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(bgMod)
            .statusBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
                .align(Alignment.TopCenter),
        ) {
            content(
                PaddingValues(
                    start = if (isWideScreen) 24.dp else 16.dp,
                    end = if (isWideScreen) 24.dp else 16.dp,
                    top = 16.dp,
                    bottom = if (isWideScreen) 44.dp else 110.dp,
                ),
            )
        }
    }
}

// =================================== DOCS PAGE (#docsPage) ===================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocsPage(
    isWideScreen: Boolean,
    onBack: () -> Unit,
    onOpenPage: (AppPage) -> Unit,
    onOpenVideoGenerator: () -> Unit = {},
) {
    BackHandler { onBack() }
    val palette = LocalStudioPalette.current
    var search by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf("all") }
    val allSections = remember { buildDocSections() }

    val filteredSections = remember(allSections, search, activeTab) {
        val q = search.trim().lowercase()
        allSections.filter { sec ->
            val tabMatch = activeTab == "all" || sec.key == activeTab
            val queryMatch = if (q.isEmpty()) {
                true
            } else {
                sec.title.lowercase().contains(q) ||
                    sec.badge.lowercase().contains(q) ||
                    sec.cards.any { c ->
                        c.title.lowercase().contains(q) ||
                            c.paragraph.orEmpty().lowercase().contains(q) ||
                            c.bullets.any { it.lowercase().contains(q) }
                    } ||
                    (sec.isModelsAndShortcuts && listOf("gemini", "flash", "pro", "shortcut", "ctrl", "split", "undo", "redo", "model").any { it.contains(q) || q.contains(it) })
            }
            tabMatch && queryMatch
        }
    }

    DocsAndAboutContainer(isWideScreen) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Exact .stTopBar
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.weight(1f, fill = true).widthIn(min = 240.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        IconButton(onClick = onBack) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.card)
                                    .border(1.dp, palette.line, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(StudioIcons.Back, contentDescription = "Back to Home", tint = palette.txt, modifier = Modifier.size(18.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Studio Documentation & Architecture Guide",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.txt,
                                letterSpacing = (-0.3).sp,
                                lineHeight = 22.sp,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "Deep technical and creative reference covering every workflow, AI capability, timeline operation, and shortcut in v3.5.",
                                fontSize = 12.sp,
                                color = palette.mut,
                                lineHeight = 16.sp,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioGhostButton(
                            label = "About",
                            icon = StudioIcons.Info,
                            compact = true,
                            onClick = { onOpenPage(AppPage.ABOUT) },
                        )
                        StudioPrimaryButton(
                            label = "AI Models",
                            icon = StudioIcons.Sliders,
                            onClick = { onOpenPage(AppPage.AI) },
                        )
                    }
                }
            }

            // Exact .docSearchWrap
            item {
                val inputBg = if (palette.isLight) Color.White else palette.card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(inputBg)
                        .border(1.dp, palette.line, RoundedCornerShape(11.dp))
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(StudioIcons.Search, contentDescription = null, tint = palette.mut, modifier = Modifier.size(16.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (search.isEmpty()) {
                            Text(
                                "Search documentation (e.g. AI Clipper, polls, YouTube, masks, shortcuts, export, models...)",
                                color = palette.mut,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = search,
                            onValueChange = { search = it },
                            singleLine = true,
                            textStyle = TextStyle(color = palette.txt, fontSize = 13.sp),
                            cursorBrush = SolidColor(palette.acc),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (search.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { search = "" }
                                .padding(4.dp),
                        ) {
                            Icon(StudioIcons.X, contentDescription = "Clear search", tint = palette.mut, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            // Exact .docTabs
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DOC_TABS.forEach { (key, label) ->
                        val active = activeTab == key
                        val bg = when {
                            active && palette.isLight -> Color(0x1F4F46E5)
                            active -> Color(0x2E6366F1)
                            palette.isLight -> Color.White
                            else -> palette.card
                        }
                        val border = when {
                            active && palette.isLight -> Color(0xFF6366F1)
                            active -> Color(0xFF818CF8)
                            else -> palette.line
                        }
                        val txtColor = when {
                            active && palette.isLight -> Color(0xFF4338CA)
                            active -> Color(0xFFC7D2FE)
                            palette.isLight -> Color(0xFF475569)
                            else -> palette.mut
                        }
                        Surface(
                            onClick = { activeTab = key },
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            border = BorderStroke(1.dp, border),
                            modifier = Modifier.heightIn(min = 38.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = txtColor)
                            }
                        }
                    }
                }
            }

            // Exact .docCallout (cyan box with architecture summary & 4 quick launch buttons)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x1400D5E8))
                        .border(1.dp, Color(0x4700D5E8), RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(StudioIcons.Spark, contentDescription = null, tint = Color(0xFF00D5E8), modifier = Modifier.size(18.dp).padding(top = 2.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = palette.txt)) {
                                    append("Open-Source BYOK Mobile Architecture (Local-First Android): ")
                                }
                                append("Every screen — Timeline Editor, AI Clipper Studio, AI Poster, Auto Captions, Web Search, and Offline Media Cache — runs natively on your device. Paste your own Gemini API key in AI Settings to use ")
                                withStyle(SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, color = Color(0xFF00D5E8))) {
                                    append("your available Gemini models")
                                }
                                append(" with zero backend or Firebase required.")
                            },
                            fontSize = 12.5.sp,
                            color = palette.txt.copy(alpha = 0.9f),
                            lineHeight = 19.sp,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StudioPrimaryButton(
                                label = "Open AI Clipper",
                                icon = StudioIcons.Split,
                                onClick = { onOpenPage(AppPage.CLIPPER) },
                            )
                            StudioGhostButton(
                                label = "Video Generator",
                                icon = StudioIcons.Film,
                                compact = true,
                                onClick = onOpenVideoGenerator,
                            )
                            StudioGhostButton(
                                label = "AI Poster",
                                icon = StudioIcons.Image,
                                compact = true,
                                onClick = { onOpenPage(AppPage.POSTER) },
                            )
                            StudioGhostButton(
                                label = "Auto Captions",
                                icon = StudioIcons.Type,
                                compact = true,
                                onClick = { onOpenPage(AppPage.CAPTIONS) },
                            )
                        }
                    }
                }
            }

            // Documentation Sections
            if (filteredSections.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.card)
                            .border(1.dp, palette.line, RoundedCornerShape(14.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("No documentation matched \"$search\".", fontSize = 13.sp, color = palette.mut)
                    }
                }
            } else {
                filteredSections.forEach { sec ->
                    item(key = sec.key) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Exact .docSecTitle + .docBadge
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp),
                            ) {
                                Icon(sec.icon, contentDescription = null, tint = palette.acc, modifier = Modifier.size(18.dp))
                                Text(
                                    sec.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.txt,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.acc.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, palette.acc.copy(alpha = 0.3f)),
                                ) {
                                    Text(
                                        sec.badge,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (palette.isLight) Color(0xFF4338CA) else Color(0xFFC7D2FE),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }

                            if (sec.isModelsAndShortcuts) {
                                DocTableCard(
                                    headers = listOf("Model ID", "Tier / Family", "Capabilities & Quality"),
                                    rows = listOf(
                                        listOf("gemini-nano-banana-3", "Nano Banana 3", "Latest flagship generation model. High visual quality, studio-grade detail, and ultra-fast inference speed."),
                                        listOf("gemini-nano-banana-2.1", "Nano Banana 2.1", "Enhanced mid-tier generation & editing model. Balanced quality and latency for multi-layer clips."),
                                        listOf("gemini-3.1-flash-image", "Nano Banana 2", "Fast, cost-effective generation. Supports 4K resolution output and live Search grounding."),
                                        listOf("gemini-3.1-flash-lite-image", "Nano Banana 2 Lite", "Lowest latency & lowest API cost model for rapid background draft generations."),
                                        listOf("gemini-3-pro-image", "Nano Banana Pro", "Studio-grade reasoning, complex composition, and up to 4K resolution rendering."),
                                        listOf("gemini-2.5-flash", "Default Chat & Director", "Fast multi-turn autonomous reasoning, tool dispatch, and streaming chat."),
                                    ),
                                )
                                DocTableCard(
                                    headers = listOf("Shortcut / Gesture", "Context", "Action"),
                                    rows = listOf(
                                        listOf("Ctrl + Enter", "AI Chat Input", "Send message to Autonomous AI Director"),
                                        listOf("S / Split", "Timeline Editor", "Split selected video/audio/caption clip at playhead"),
                                        listOf("Ctrl + Z / Y", "Timeline & Clipper", "Undo / Redo project edit history"),
                                        listOf("Delete", "Timeline Editor", "Delete selected timeline clip"),
                                        listOf("Drag Handles", "AI Clipper", "Trim clip In / Out on filmstrip"),
                                    ),
                                )
                            } else {
                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    val cols = if (maxWidth >= 680.dp && sec.cards.size > 1) 2 else 1
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        sec.cards.chunked(cols).forEach { rowCards ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                rowCards.forEach { card ->
                                                    DocCardItem(card = card, modifier = Modifier.weight(1f))
                                                }
                                                if (rowCards.size < cols) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocCardItem(card: DocCardSpec, modifier: Modifier = Modifier) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.card)
            .border(1.dp, palette.line, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(card.title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.txt)
        if (!card.paragraph.isNullOrBlank()) {
            Text(card.paragraph, fontSize = 12.5.sp, color = palette.mut, lineHeight = 18.5.sp)
        }
        card.bullets.forEach { bullet ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.Top) {
                Text("•", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.acc)
                Text(bullet, fontSize = 12.5.sp, color = palette.mut, lineHeight = 18.sp, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DocTableCard(headers: List<String>, rows: List<List<String>>) {
    val palette = LocalStudioPalette.current
    val tableBg = if (palette.isLight) Color.White else palette.card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tableBg)
            .border(1.dp, palette.line, RoundedCornerShape(12.dp))
            .horizontalScroll(rememberScrollState()),
    ) {
        // Header row
        Row(
            modifier = Modifier
                .background(if (palette.isLight) Color(0x0A0F172A) else Color(0x0AFFFFFF))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            headers.forEachIndexed { idx, h ->
                val colW = if (idx == 0) 170.dp else if (idx == 1) 175.dp else 280.dp
                Text(
                    h.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = palette.mut,
                    modifier = Modifier.width(colW),
                )
            }
        }
        rows.forEachIndexed { rIdx, row ->
            HorizontalDivider(thickness = 1.dp, color = palette.line)
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                row.forEachIndexed { cIdx, cell ->
                    val colW = if (cIdx == 0) 170.dp else if (cIdx == 1) 175.dp else 280.dp
                    if (cIdx == 1 && (cell.startsWith("gemini-") || cell.contains("Ctrl") || cell.contains("Drag"))) {
                        Box(modifier = Modifier.width(colW)) {
                            Text(
                                cell,
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.txt,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0x2894A3B8))
                                    .border(1.dp, Color(0x4794A3B8), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    } else {
                        Text(
                            cell,
                            fontSize = 12.sp,
                            fontWeight = if (cIdx == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (cIdx == 0) palette.txt else palette.mut,
                            lineHeight = 17.sp,
                            modifier = Modifier.width(colW),
                        )
                    }
                }
            }
        }
    }
}

// =================================== ABOUT PAGE (#aboutPage) ===================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutPage(
    isWideScreen: Boolean,
    updateState: AppUpdateState,
    onCheckUpdates: () -> Unit,
    onOpenUpdatesPage: () -> Unit,
    onInstallUpdate: () -> Unit,
    onBack: () -> Unit,
    onOpenDocs: () -> Unit,
) {
    BackHandler { onBack() }
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var permTick by remember { mutableIntStateOf(0) }
    val permStatus = remember(permTick) { AppPermissionsHelper.getStatus(context) }
    var showPermsModal by remember { mutableStateOf(false) }

    DocsAndAboutContainer(isWideScreen) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Exact #aboutPage .pageHead
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(AccentGradient)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(StudioIcons.Info, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("About", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt, letterSpacing = (-0.4).sp)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("What this studio is, what's new in v3.5, and who built it.", fontSize = 12.sp, color = palette.mut, lineHeight = 16.sp)
                    }
                    StudioPrimaryButton(label = "Open Full Docs", icon = StudioIcons.File, onClick = onOpenDocs)
                }
            }

            // Panel 1: AI Video & Creative Studio · v3.5
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.card)
                        .border(1.dp, palette.line, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(StudioIcons.Spark, contentDescription = null, tint = palette.acc, modifier = Modifier.size(16.dp))
                        Text("Video-Editor-AI · Creative Studio v3.5", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                    }
                    Text(
                        text = buildAnnotatedString {
                            append("An open-source mobile creative suite combining a CapCut-style multi-track video editor, an interactive BYOK AI Director (progressive responses, live web search grounding, and manual edit confirmation), a full-page ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = palette.txt)) { append("AI Clipper Studio") }
                            append(" (style presets, visual filmstrip trimming, real-time masks, transitions, effects, speed ramps, music sync & Save to Timeline), ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = palette.txt)) { append("AI Poster Studio") }
                            append(", ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = palette.txt)) { append("Auto Captions Studio") }
                            append(", public YouTube metadata inspection & website scraping, and offline-first local device storage.")
                        },
                        fontSize = 13.sp,
                        color = palette.mut,
                        lineHeight = 20.sp,
                    )
                }
            }

            // Panel 2: Quick Overview (exact numbered 1-6 list from index.html)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.card)
                        .border(1.dp, palette.line, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(StudioIcons.File, contentDescription = null, tint = palette.acc, modifier = Modifier.size(16.dp))
                        Text("Quick Overview", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                    }
                    val steps = listOf(
                        "Home & Tools" to "launch Video Generator, AI Poster Studio, Auto Captions Studio, or More → AI Clipper, and organize projects with folders and search.",
                        "Interactive AI Director" to "chat using your own Gemini API key, enable live web search citations, inspect YouTube links, scrape webpages, and save scripts.",
                        "AI Clipper Studio" to "import media, audio, or YouTube/web links, configure duration/edit style/masks/transitions/effects/speed ramps, preview & trim in the dedicated Clipper Editor, or save to the full Timeline.",
                        "Timeline Editor" to "stacked video layers, masks & transitions, fixed playhead with scroll-to-scrub, zoom controls, undo/redo, and safe area preview.",
                        "Deep Docs & AI Defaults" to "search the full built-in documentation hub (also in the bottom tabs) or configure default Gemini models anytime.",
                        "Local Privacy & Trash" to "all projects, chats, scripts, API keys, and cached media stay on your device — soft delete, restore, and permanently remove in Trash.",
                    )
                    steps.forEachIndexed { idx, (head, desc) ->
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = palette.txt)) {
                                    append("${idx + 1}. $head")
                                }
                                append(" — $desc")
                            },
                            fontSize = 13.sp,
                            color = palette.mut,
                            lineHeight = 20.sp,
                        )
                    }
                }
            }

            // Panel 3: Maker (exact ABOUT-MAKER card from index.html)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.card)
                        .border(1.dp, palette.line, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(StudioIcons.Chat, contentDescription = null, tint = palette.acc, modifier = Modifier.size(16.dp))
                        Text("Maker & Branding", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                    }
                    Text("Brainiac-Goat-Dev", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                    Text(
                        "Independent builder creating fast, AI-powered creative tools. Open-source Video-Editor-AI brings the Video Generator, AI Clipper Studio, AI Poster Studio, Auto Captions Studio, interactive AI Director chat, and multi-track timeline editor to native Android with local-first BYOK architecture.",
                        fontSize = 13.sp,
                        color = palette.mut,
                        lineHeight = 20.sp,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                runCatching { uriHandler.openUri("https://brainiac-goat-dev.vercel.app") }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(StudioIcons.Link, contentDescription = null, tint = palette.acc, modifier = Modifier.size(14.dp))
                        Text("https://brainiac-goat-dev.vercel.app", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.acc)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.optionBg,
                        border = BorderStroke(1.dp, palette.line),
                    ) {
                        Text(
                            text = "A Product of Plug-and-Play.org",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.txt,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Panel 4: Check for Updates
            item {
                val rel = updateState.latestRelease
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.card)
                        .border(1.dp, if (updateState.hasUpdate) Color(0x6610B981) else palette.line, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(StudioIcons.Download, contentDescription = null, tint = if (updateState.hasUpdate) Color(0xFF10B981) else palette.acc, modifier = Modifier.size(16.dp))
                            Text("Check for Updates", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (updateState.hasUpdate) Color(0x2210B981) else palette.optionBg,
                            border = BorderStroke(1.dp, if (updateState.hasUpdate) Color(0x6610B981) else palette.line),
                        ) {
                            Text(
                                text = when {
                                    updateState.isChecking -> "Checking..."
                                    updateState.hasUpdate && rel != null -> "New ${rel.versionTag}"
                                    else -> "v${updateState.installedVersion}"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (updateState.hasUpdate) Color(0xFF10B981) else palette.mut,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }

                    if (updateState.hasUpdate && rel != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color(0x1810B981))
                                .border(1.dp, Color(0x5510B981), RoundedCornerShape(13.dp))
                                .clickable(onClick = onOpenUpdatesPage)
                                .padding(12.dp)
                                .testTag("about_update_notification_card"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(StudioIcons.Bell, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Update available: ${rel.versionTag}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                                Text("Tap to view release notes & install.", fontSize = 11.5.sp, color = palette.mut)
                            }
                            Text("Open →", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                        }
                    } else {
                        Text(
                            text = when {
                                updateState.errorMessage != null -> updateState.errorMessage.orEmpty()
                                rel != null -> "You are running v${updateState.installedVersion} (latest published: ${rel.versionTag})."
                                else -> "Installed version v${updateState.installedVersion}. Tap below to check GitHub Releases for new versions."
                            },
                            fontSize = 13.sp,
                            color = palette.mut,
                            lineHeight = 19.sp,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onCheckUpdates,
                            enabled = !updateState.isChecking,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.acc, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("about_check_updates_btn"),
                        ) {
                            if (updateState.isChecking) {
                                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                            } else {
                                Icon(StudioIcons.Regen, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(if (updateState.isChecking) "Checking..." else "Check Now", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = if (updateState.hasUpdate) onInstallUpdate else onOpenUpdatesPage,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.line),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("about_open_updates_btn"),
                        ) {
                            Text(
                                if (updateState.hasUpdate) "Install Update" else "Update Details",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.txt,
                            )
                        }
                    }
                }
            }

            // Panel 5: Permissions & Data Access
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.card)
                        .border(1.dp, palette.line, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(StudioIcons.Lock, contentDescription = null, tint = palette.acc, modifier = Modifier.size(16.dp))
                            Text("Permissions & Data Access", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (permStatus.allRuntimeGranted) Color(0x2210B981) else Color(0x22F59E0B),
                            border = BorderStroke(1.dp, if (permStatus.allRuntimeGranted) Color(0x6610B981) else Color(0x66F59E0B)),
                        ) {
                            Text(
                                text = if (permStatus.allRuntimeGranted) "All Granted" else "${permStatus.pendingRuntimeCount} Pending",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (permStatus.allRuntimeGranted) Color(0xFF10B981) else Color(0xFFF59E0B),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text(
                        text = "Microphone: ${if (permStatus.micGranted) "Granted" else "Not granted"} · Notifications: ${if (permStatus.notificationsGranted) "Granted" else "Not granted"} · Media & Files: Scoped Photo Picker & Document Picker (zero broad gallery access).",
                        fontSize = 12.5.sp,
                        color = palette.mut,
                        lineHeight = 18.sp,
                    )
                    StudioPrimaryButton(
                        label = "Review & Grant Permissions",
                        icon = StudioIcons.Check,
                        onClick = { showPermsModal = true },
                        modifier = Modifier.testTag("about_manage_permissions_btn"),
                    )
                }
            }
        }
    }

    if (showPermsModal) {
        PermissionsConsentModal(
            onStatusUpdated = { permTick++ },
            onDismiss = {
                permTick++
                showPermsModal = false
            },
        )
    }
}
