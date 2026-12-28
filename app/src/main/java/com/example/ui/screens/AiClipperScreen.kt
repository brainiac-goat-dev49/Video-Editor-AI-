package com.example.ui.screens

import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.CLIPPER_ASPECT_OPTIONS
import com.example.data.CLIPPER_DURATION_OPTIONS
import com.example.data.CLIPPER_EDIT_STYLE_OPTIONS
import com.example.data.CLIPPER_STYLE_PRESETS
import com.example.data.ClipperClip
import com.example.data.ClipperFeatures
import com.example.data.ClipperMusicTrack
import com.example.data.ClipperSnapshot
import com.example.data.ClipperSource
import com.example.data.ClipperStage
import com.example.data.DownloadMediaMode
import com.example.data.ExportConfig
import com.example.data.ExportEngine
import com.example.data.ExportProgress
import com.example.data.ExportResult
import com.example.data.GeminiByokClient
import com.example.data.LocalMediaHelper
import com.example.data.SocialDownloadTask
import com.example.data.SocialDownloadTaskStatus
import com.example.data.SocialDownloaderEngine
import com.example.data.VideoProject
import com.example.data.WebAndMediaTools
import com.example.data.buildLocalClipperSequence
import com.example.data.formatClipperMmSs
import com.example.data.formatMediaDuration
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioModalShell
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.UrlImportModal
import com.example.ui.theme.AccentGradient
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

private val ClDarkBg = Color(0xFF07080B)
private val ClCardBg = Color(0xFF14161C)
private val ClCyan = Color(0xFF00D5E8)
private val ClCyanBright = Color(0xFF12E4F4)
private val ClCyanText = Color(0xFF041317)
private val ClCyanSoft = Color(0xFF7EF6FF)

private data class ClipperSheetSpec(
    val title: String,
    val options: List<String>,
    val current: String,
    val onSelect: (String) -> Unit,
)

/**
 * Full-bleed standalone AI Clipper Studio mirroring #clipperPage from index.html:
 * - Stage 1: Choose edit style (presets, media/audio/YouTube import, prefs, feature chips, prompt, Get clips)
 * - Stage 2: Creating clips... XX.XX% (pulsing spark, progress bar, 12-cell shimmer strip)
 * - Stage 3: Dedicated AI Clipper Editor (AiClipperEditorView)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiClipperScreen(
    viewModel: EditorViewModel,
    onBackToHome: () -> Unit,
    onSavedToWorkspace: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val aiConfig by viewModel.globalAiConfig.collectAsStateWithLifecycle()

    var stage by remember { mutableStateOf(ClipperStage.SETUP) }
    var stylePreset by remember { mutableStateOf("customize") }
    var durationPref by remember { mutableStateOf("1min+") }
    var editStyle by remember { mutableStateOf("Chronological") }
    var aspectPref by remember { mutableStateOf("Auto") }
    var autoArrange by remember { mutableStateOf(true) }
    var features by remember { mutableStateOf(ClipperFeatures()) }
    var prompt by remember { mutableStateOf("") }

    val sources = remember { mutableStateListOf<ClipperSource>() }
    var music by remember { mutableStateOf<ClipperMusicTrack?>(null) }

    val clips = remember { mutableStateListOf<ClipperClip>() }
    var selIdx by remember { mutableIntStateOf(0) }
    var resolvedAspect by remember { mutableStateOf("16:9") }
    var directorNote by remember { mutableStateOf("") }
    var drawerOpen by remember { mutableStateOf(true) }
    var dirty by remember { mutableStateOf(false) }

    var playing by remember { mutableStateOf(false) }
    var playTimeSec by remember { mutableFloatStateOf(0f) }

    val history = remember { mutableStateListOf<ClipperSnapshot>() }
    var histIdx by remember { mutableIntStateOf(-1) }

    var analyzePct by remember { mutableFloatStateOf(8f) }
    var analyzeSub by remember { mutableStateOf("Hang tight while we analyze your footage to find the highlights.") }
    var analyzeJob by remember { mutableStateOf<Job?>(null) }

    var activeSheet by remember { mutableStateOf<ClipperSheetSpec?>(null) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var showUrlModal by remember { mutableStateOf(false) }
    var showSocialPicker by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    val socialTasks by SocialDownloaderEngine.tasks.collectAsStateWithLifecycle()

    val totalDurSec = clips.sumOf { it.effectiveDurationSec.toDouble() }.toFloat()

    LaunchedEffect(totalDurSec) {
        if (totalDurSec > 0f && playTimeSec > totalDurSec) {
            playTimeSec = 0f
        }
    }

    fun pushHistory() {
        while (history.size > histIdx + 1) history.removeAt(history.lastIndex)
        history.add(ClipperSnapshot(clips.toList(), selIdx, resolvedAspect))
        if (history.size > 40) history.removeAt(0)
        histIdx = history.lastIndex
        dirty = true
    }

    fun applyUndo() {
        if (histIdx <= 0) return
        playing = false
        histIdx--
        val snap = history[histIdx]
        clips.clear(); clips.addAll(snap.clips)
        selIdx = snap.selIdx.coerceIn(0, (clips.size - 1).coerceAtLeast(0))
        resolvedAspect = snap.resolvedAspect
    }

    fun applyRedo() {
        if (histIdx >= history.lastIndex) return
        playing = false
        histIdx++
        val snap = history[histIdx]
        clips.clear(); clips.addAll(snap.clips)
        selIdx = snap.selIdx.coerceIn(0, (clips.size - 1).coerceAtLeast(0))
        resolvedAspect = snap.resolvedAspect
    }

    // Playback loop
    LaunchedEffect(playing, totalDurSec) {
        if (playing && totalDurSec > 0f) {
            var lastTick = System.currentTimeMillis()
            while (playing) {
                delay(50L)
                val now = System.currentTimeMillis()
                val dt = ((now - lastTick) / 1000f).coerceAtMost(0.15f)
                lastTick = now
                val next = playTimeSec + dt
                if (next >= totalDurSec) {
                    playTimeSec = 0f
                    playing = false
                } else {
                    playTimeSec = next
                }
            }
        }
    }

    // Media pickers (zero-permission Android Photo Picker)
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            uris.forEachIndexed { _, uri ->
                val cached = WebAndMediaTools.copyUriToOfflineCache(context, uri.toString(), "clip_${sources.size + 1}")
                val info = LocalMediaHelper.inspectAndThumbnail(
                    context = context,
                    uriString = cached,
                    fallbackName = "Media ${sources.size + 1}",
                    fallbackKind = if (context.contentResolver.getType(uri).orEmpty().startsWith("video/")) "video" else "image",
                    fallbackDurationMs = 8000L,
                )
                sources.add(
                    ClipperSource(
                        name = info.displayName,
                        kind = info.kind,
                        durationSec = (info.durationMs / 1000f).coerceAtLeast(1f),
                        uri = cached,
                        thumbUri = info.thumbUri ?: "",
                    ),
                )
            }
            viewModel.showToast("Added ${uris.size} file${if (uris.size > 1) "s" else ""}")
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val name = "Music_${System.currentTimeMillis() % 10000}.mp3"
            val cached = WebAndMediaTools.copyUriToOfflineCache(context, uri.toString(), name)
            val dur = withContext(Dispatchers.IO) { probeMediaDurationSec(context, uri, fallback = 30f) }
            music = ClipperMusicTrack(name = name, durationSec = dur, uri = cached)
            viewModel.showToast("Music track attached")
        }
    }

    fun startAnalysis() {
        if (sources.isEmpty()) {
            viewModel.showToast("Add at least one video, photo, or link first")
            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            return
        }
        stage = ClipperStage.ANALYZING
        analyzePct = 10f
        analyzeSub = "Inspecting ${sources.size} source asset(s)..."
        analyzeJob?.cancel()
        analyzeJob = scope.launch {
            val ticker = launch {
                while (analyzePct < 91f) {
                    delay(200L)
                    analyzePct = (analyzePct + (92f - analyzePct) * 0.09f).coerceAtMost(91.5f)
                }
            }
            val result = if (isOnline && aiConfig.apiKey.isNotBlank()) {
                analyzeSub = "Asking Gemini to select highlights, masks, transitions & speed ramps..."
                GeminiByokClient.generateClipperSequence(
                    apiKey = aiConfig.apiKey,
                    selectedModelId = aiConfig.model,
                    sources = sources.toList(),
                    stylePreset = stylePreset,
                    durationPref = durationPref,
                    editStyle = editStyle,
                    aspect = aspectPref,
                    autoArrange = autoArrange,
                    features = features,
                    prompt = prompt,
                    musicName = music?.name,
                    musicDurationSec = music?.durationSec,
                )
            } else {
                delay(700L)
                analyzeSub = "Building smart local sequence with $stylePreset pacing..."
                buildLocalClipperSequence(
                    sources = sources.toList(),
                    stylePreset = stylePreset,
                    durationPref = durationPref,
                    aspect = aspectPref,
                    autoArrange = autoArrange,
                    features = features,
                    reasonNote = if (!isOnline) {
                        "Offline mode — created smart $stylePreset cut locally."
                    } else {
                        "Smart local cut created (paste a Gemini API key in AI Settings for AI-directed highlights)."
                    },
                )
            }
            ticker.cancel()
            analyzePct = 100f
            delay(180L)
            clips.clear(); clips.addAll(result.clips)
            directorNote = result.directorNote
            resolvedAspect = result.recommendedAspect
            selIdx = 0
            playTimeSec = 0f
            drawerOpen = true
            history.clear(); histIdx = -1
            pushHistory()
            stage = ClipperStage.EDITOR
            viewModel.showToast("AI Clipper created ${clips.size} clips!")
        }
    }

    fun handleSaveToTimeline() {
        if (clips.isEmpty()) return
        playing = false
        viewModel.saveClipperSequenceToTimeline(
            prompt = prompt,
            stylePreset = stylePreset,
            aspectRatio = resolvedAspect,
            directorNote = directorNote,
            sources = sources.toList(),
            clips = clips.toList(),
            music = music,
            includeCaptions = features.autoCaptions,
        )
        dirty = false
        onSavedToWorkspace()
    }

    BackHandler {
        when (stage) {
            ClipperStage.SETUP -> onBackToHome()
            ClipperStage.ANALYZING -> {
                analyzeJob?.cancel()
                stage = ClipperStage.SETUP
            }
            ClipperStage.EDITOR -> {
                playing = false
                if (dirty) showLeaveDialog = true else stage = ClipperStage.SETUP
            }
        }
    }

    when (stage) {
        ClipperStage.SETUP -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ClDarkBg)
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            ) {
                // Top Bar (.clTopBar)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0x14FFFFFF))
                            .clickable(onClick = onBackToHome)
                            .testTag("clipper_setup_back_btn"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(StudioIcons.X, "Back to Home", tint = Color(0xFFF8FAFC), modifier = Modifier.size(16.dp))
                    }
                    Text(
                        "Choose edit style",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFF8FAFC),
                    )
                    Text(
                        "${sources.size} media",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF5EEAD4),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0x2400D5E8))
                            .border(1.dp, Color(0x4D00D5E8), RoundedCornerShape(999.dp))
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                    )
                }
                HorizontalDivider(color = Color(0x0FFFFFFF))

                // Setup Body (.clSetupBody)
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 740.dp)
                            .align(Alignment.TopCenter)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // 5 Style presets (.clStyleRow)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                        ) {
                            CLIPPER_STYLE_PRESETS.forEach { (key, label) ->
                                val active = stylePreset == key
                                val icon: ImageVector = when (key) {
                                    "vlog" -> StudioIcons.Film
                                    "montage" -> StudioIcons.Layers
                                    "talking_head" -> StudioIcons.Mic
                                    "tutorial" -> StudioIcons.File
                                    else -> StudioIcons.Spark
                                }
                                Column(
                                    modifier = Modifier.clickable { stylePreset = key },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (active) Brush.radialGradient(listOf(Color(0x4200D5E8), Color(0xFF0F141B)))
                                                else Brush.linearGradient(listOf(ClCardBg, ClCardBg)),
                                            )
                                            .border(
                                                width = 2.dp,
                                                color = if (active) ClCyan else Color(0x14FFFFFF),
                                                shape = CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(icon, label, tint = if (active) Color(0xFF00E5F7) else Color(0xFFCBD5E1), modifier = Modifier.size(22.dp))
                                    }
                                    Text(
                                        label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else Color(0xFF94A3B8),
                                    )
                                }
                            }
                        }

                        // Hero Banner (.clHeroBanner)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFF11141D), Color(0xFF0B151E), Color(0xFF131220))),
                                )
                                .border(1.dp, Color(0x12FFFFFF), RoundedCornerShape(16.dp))
                                .padding(15.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp),
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Icon(StudioIcons.Film, null, tint = ClCyan, modifier = Modifier.size(16.dp))
                                    Text("Footage, Music & Links", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE2E8F0))
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    ClHeroButton(
                                        label = "Add Videos / Photos",
                                        icon = StudioIcons.Upload,
                                        isCyan = true,
                                        onClick = { mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                                    )
                                    ClHeroButton(
                                        label = "Audio / Music",
                                        icon = StudioIcons.Music,
                                        onClick = { audioPicker.launch("audio/*") },
                                    )
                                    ClHeroButton(
                                        label = "Social / URL",
                                        icon = StudioIcons.Link,
                                        onClick = { showUrlModal = true },
                                    )
                                    ClHeroButton(
                                        label = "Social Downloads",
                                        icon = StudioIcons.Download,
                                        onClick = { showSocialPicker = true },
                                    )
                                }
                            }

                            if (sources.isEmpty()) {
                                Text(
                                    "Import videos, photos, audio, or a YouTube/web link to get started.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(vertical = 4.dp),
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    sources.forEachIndexed { idx, src ->
                                        Box(
                                            modifier = Modifier
                                                .width(102.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(Color(0xFF090B0F))
                                                .border(1.dp, Color(0x1CFFFFFF), RoundedCornerShape(11.dp)),
                                        ) {
                                            Column {
                                                Box(modifier = Modifier.fillMaxWidth().height(64.dp).background(Color(0xFF161923))) {
                                                    val uri = src.thumbUri ?: src.uri
                                                    AsyncImage(
                                                        model = uri,
                                                        contentDescription = src.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                    Text(
                                                        if (src.kind == "image") "IMG" else formatClipperMmSs(src.durationSec),
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color.White,
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .padding(4.dp)
                                                            .clip(RoundedCornerShape(5.dp))
                                                            .background(Color(0xC7000000))
                                                            .padding(horizontal = 5.dp, vertical = 1.dp),
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .minimumInteractiveComponentSize()
                                                            .padding(4.dp)
                                                            .size(22.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(0xC8000000))
                                                            .clickable { sources.removeAt(idx) },
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Text("×", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                                    }
                                                }
                                                Text(
                                                    src.name,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFCBD5E1),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            music?.let { m ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0x1F00D5E8))
                                        .border(1.dp, Color(0x4D00D5E8), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Icon(StudioIcons.Music, null, tint = ClCyanSoft, modifier = Modifier.size(13.dp))
                                    Text("${m.name} · ${formatClipperMmSs(m.durationSec)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ClCyanSoft, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .clickable { music = null },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("×", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color(0xFFF87171))
                                    }
                                }
                            }
                        }

                        Text(
                            "Customize your editing preferences",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // Preferences Card (.clPrefsCard)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ClCardBg)
                                .border(1.dp, Color(0x0FFFFFFF), RoundedCornerShape(14.dp)),
                        ) {
                            ClPrefRow("Duration", durationPref) {
                                activeSheet = ClipperSheetSpec("Duration", CLIPPER_DURATION_OPTIONS, durationPref) { durationPref = it }
                            }
                            HorizontalDivider(color = Color(0x0FFFFFFF))
                            ClPrefRow("Edit style", editStyle) {
                                activeSheet = ClipperSheetSpec("Edit style", CLIPPER_EDIT_STYLE_OPTIONS, editStyle) { editStyle = it }
                            }
                            HorizontalDivider(color = Color(0x0FFFFFFF))
                            ClPrefRow("Aspect / Crop", aspectPref) {
                                activeSheet = ClipperSheetSpec("Aspect / Crop", CLIPPER_ASPECT_OPTIONS, aspectPref) { aspectPref = it }
                            }
                            HorizontalDivider(color = Color(0x0FFFFFFF))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { autoArrange = !autoArrange }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Auto arrange clips", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF1F5F9))
                                Box(
                                    modifier = Modifier
                                        .size(width = 44.dp, height = 24.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (autoArrange) ClCyan else Color(0xFF334155))
                                        .padding(2.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .align(if (autoArrange) Alignment.CenterEnd else Alignment.CenterStart)
                                            .clip(CircleShape)
                                            .background(Color.White),
                                    )
                                }
                            }
                            HorizontalDivider(color = Color(0x0FFFFFFF))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                ClFeatureChip("Masks", features.masks) { features = features.copy(masks = !features.masks) }
                                ClFeatureChip("Transitions", features.transitions) { features = features.copy(transitions = !features.transitions) }
                                ClFeatureChip("Effects", features.effects) { features = features.copy(effects = !features.effects) }
                                ClFeatureChip("Speed Ramps", features.speeds) { features = features.copy(speeds = !features.speeds) }
                                ClFeatureChip("Beat-Sync", features.beatSync) { features = features.copy(beatSync = !features.beatSync) }
                                ClFeatureChip("Captions", features.autoCaptions) { features = features.copy(autoCaptions = !features.autoCaptions) }
                            }
                        }

                        // Prompt Card (.clPromptCard)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ClCardBg)
                                .border(1.dp, Color(0x0FFFFFFF), RoundedCornerShape(14.dp))
                                .padding(15.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Prompt", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFCBD5E1))
                            Box(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                                if (prompt.isEmpty()) {
                                    Text(
                                        "e.g. create a clipper perfect for this music video with masking, punchy cuts, speed ramps, and beat-synced transitions...",
                                        color = Color(0xFF64748B),
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp,
                                    )
                                }
                                BasicTextField(
                                    value = prompt,
                                    onValueChange = { prompt = it },
                                    textStyle = TextStyle(color = Color(0xFFF8FAFC), fontSize = 13.5.sp, lineHeight = 20.sp),
                                    cursorBrush = SolidColor(ClCyan),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // Sticky Footer CTA (.clStickyFoot -> .clGetClipsBtn)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, ClDarkBg)))
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 704.dp)
                            .height(50.dp)
                            .shadow(12.dp, RoundedCornerShape(14.dp), ambientColor = ClCyan, spotColor = ClCyan)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.horizontalGradient(listOf(ClCyanBright, Color(0xFF00C7DC))))
                            .clickable(onClick = ::startAnalysis),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(StudioIcons.Spark, null, tint = ClCyanText, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Get clips", fontSize = 15.sp, fontWeight = FontWeight.Black, color = ClCyanText)
                    }
                }
            }
        }

        ClipperStage.ANALYZING -> {
            val inf = rememberInfiniteTransition(label = "cl_analyze")
            val shimmerAlpha by inf.animateFloat(
                initialValue = 0.35f,
                targetValue = 0.9f,
                animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Reverse),
                label = "shimmer",
            )
            val spin by inf.animateFloat(
                initialValue = 0f,
                targetValue = 22f,
                animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
                label = "sparkSpin",
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ClDarkBg)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0x14FFFFFF))
                            .clickable {
                                analyzeJob?.cancel()
                                stage = ClipperStage.SETUP
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(StudioIcons.ChevLeft, "Cancel", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Save to timeline", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0x66F1F5F9), modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF1A1D26)).padding(horizontal = 14.dp, vertical = 9.dp))
                        Text("Export", fontSize = 12.sp, fontWeight = FontWeight.Black, color = ClCyanText.copy(alpha = 0.5f), modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(ClCyan.copy(alpha = 0.45f)).padding(horizontal = 16.dp, vertical = 9.dp))
                    }
                }
                HorizontalDivider(color = Color(0x0FFFFFFF))
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(22.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            Icon(StudioIcons.Spark, null, tint = Color(0xFF22E4F4), modifier = Modifier.size(20.dp).rotate(spin))
                            Text(
                                String.format(Locale.US, "Creating clips... %.2f%%", analyzePct),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFF8FAFC),
                            )
                        }
                        Text(analyzeSub, fontSize = 13.sp, color = Color(0xFF94A3B8), modifier = Modifier.padding(start = 29.dp))
                        Box(
                            modifier = Modifier
                                .padding(start = 29.dp, top = 8.dp)
                                .fillMaxWidth()
                                .widthIn(max = 460.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x1AFFFFFF)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((analyzePct / 100f).coerceIn(0.05f, 1f))
                                    .height(4.dp)
                                    .background(Brush.horizontalGradient(listOf(ClCyan, Color(0xFF38BDF8)))),
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(StudioIcons.Spark, null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                            Text("Analyzing keyframes, rhythm, masks, transitions & speed ramps...", fontSize = 11.5.sp, color = Color(0xFF64748B))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(12) { idx ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .alpha((shimmerAlpha + (idx % 3) * 0.08f).coerceAtMost(1f))
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color(0xFF1F2432)),
                                )
                            }
                        }
                    }
                }
            }
        }

        ClipperStage.EDITOR -> {
            AiClipperEditorView(
                sources = sources.toList(),
                clips = clips.toList(),
                selIdx = selIdx,
                music = music,
                resolvedAspect = resolvedAspect,
                directorNote = directorNote,
                playTimeSec = playTimeSec,
                totalDurSec = totalDurSec,
                playing = playing,
                drawerOpen = drawerOpen,
                canUndo = histIdx > 0,
                canRedo = histIdx < history.lastIndex,
                onBack = {
                    playing = false
                    if (dirty) showLeaveDialog = true else stage = ClipperStage.SETUP
                },
                onSaveToTimeline = ::handleSaveToTimeline,
                onExport = {
                    playing = false
                    showExportDialog = true
                },
                onTogglePlay = {
                    if (clips.isNotEmpty()) {
                        if (!playing && playTimeSec >= totalDurSec - 0.05f) playTimeSec = 0f
                        playing = !playing
                    }
                },
                onToggleDrawer = { drawerOpen = !drawerOpen },
                onSeekSec = { playTimeSec = it.coerceIn(0f, totalDurSec.coerceAtLeast(0.1f)) },
                onSelectClip = { idx ->
                    selIdx = idx.coerceIn(0, (clips.size - 1).coerceAtLeast(0))
                    var acc = 0f
                    for (i in 0 until selIdx) acc += clips[i].effectiveDurationSec
                    playTimeSec = acc
                },
                onPickMusic = { audioPicker.launch("audio/*") },
                onUndo = ::applyUndo,
                onRedo = ::applyRedo,
                onUpdateClip = { idx, commit, transform ->
                    if (idx in clips.indices) {
                        clips[idx] = transform(clips[idx])
                        if (commit) pushHistory()
                    }
                },
                onMoveLeft = {
                    if (selIdx > 0) {
                        val tmp = clips[selIdx - 1]
                        clips[selIdx - 1] = clips[selIdx]
                        clips[selIdx] = tmp
                        selIdx--
                        pushHistory()
                    }
                },
                onMoveRight = {
                    if (selIdx < clips.lastIndex) {
                        val tmp = clips[selIdx + 1]
                        clips[selIdx + 1] = clips[selIdx]
                        clips[selIdx] = tmp
                        selIdx++
                        pushHistory()
                    }
                },
                onDuplicate = {
                    val c = clips.getOrNull(selIdx) ?: return@AiClipperEditorView
                    val copy = c.copy(id = UUID.randomUUID().toString(), title = "${c.title} (2)")
                    clips.add(selIdx + 1, copy)
                    selIdx++
                    pushHistory()
                    viewModel.showToast("Clip duplicated")
                },
                onSplit = {
                    val c = clips.getOrNull(selIdx) ?: return@AiClipperEditorView
                    val span = c.trimEndSec - c.trimStartSec
                    if (span < 0.9f) {
                        viewModel.showToast("Clip is too short to split")
                        return@AiClipperEditorView
                    }
                    val mid = (((c.trimStartSec + span / 2f) * 100f).toInt()) / 100f
                    clips[selIdx] = c.copy(trimEndSec = mid)
                    clips.add(selIdx + 1, c.copy(id = UUID.randomUUID().toString(), title = "${c.title} B", trimStartSec = mid))
                    selIdx++
                    pushHistory()
                    viewModel.showToast("Clip split into two")
                },
                onDelete = {
                    if (clips.size <= 1) {
                        viewModel.showToast("At least 1 clip is required")
                        return@AiClipperEditorView
                    }
                    clips.removeAt(selIdx)
                    selIdx = selIdx.coerceAtMost(clips.lastIndex)
                    pushHistory()
                    viewModel.showToast("Clip deleted")
                },
            )
        }
    }

    // 2-Column Picker Bottom Sheet (.clSheetBack)
    activeSheet?.let { spec ->
        Dialog(onDismissRequest = { activeSheet = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF16181F))
                    .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Spacer(Modifier.size(34.dp))
                    Text(spec.title, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFF8FAFC))
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0x14FFFFFF))
                            .clickable { activeSheet = null },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(StudioIcons.Check, "Done", tint = Color(0xFFF8FAFC), modifier = Modifier.size(16.dp))
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    spec.options.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { opt ->
                                val isSel = opt == spec.current
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (isSel) Color(0x2E00D5E8) else Color(0xFF262933))
                                        .border(1.dp, if (isSel) Color(0x8C00D5E8) else Color(0x0FFFFFFF), RoundedCornerShape(11.dp))
                                        .clickable {
                                            spec.onSelect(opt)
                                            activeSheet = null
                                        }
                                        .padding(vertical = 13.dp, horizontal = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(opt, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (isSel) Color(0xFF22E4F4) else Color(0xFFE2E8F0))
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    // Exact white "Leave now?" Confirm Dialog (.clLeaveBox)
    if (showLeaveDialog) {
        Dialog(onDismissRequest = { showLeaveDialog = false }) {
            Column(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Leave now?", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color(0xFF0F172A))
                Spacer(modifier = Modifier.height(6.dp))
                Text("Your changes won't be saved.", fontSize = 12.5.sp, color = Color(0xFF64748B))
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ClCyan)
                        .clickable { showLeaveDialog = false },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            showLeaveDialog = false
                            dirty = false
                            stage = ClipperStage.SETUP
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Leave", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                }
            }
        }
    }

    // URL / Social Video Downloader Modal
    if (showUrlModal) {
        UrlImportModal(
            isOnline = isOnline,
            onAttachTextToChat = { title, _, _ ->
                viewModel.showToast("Inspected \"$title\" — import downloaded media into AI Clipper.")
            },
            onAddMediaToTimeline = { name, kind, localUri, durationMs ->
                scope.launch {
                    if (kind == "audio") {
                        val dur = withContext(Dispatchers.IO) {
                            probeMediaDurationSec(context, Uri.parse(localUri), fallback = (durationMs / 1000f).coerceAtLeast(3f))
                        }
                        music = ClipperMusicTrack(name = name, durationSec = dur, uri = localUri)
                        viewModel.showToast("Attached \"$name\" as music track")
                    } else {
                        val info = LocalMediaHelper.inspectAndThumbnail(
                            context = context,
                            uriString = localUri,
                            fallbackName = name,
                            fallbackKind = if (kind == "video") "video" else "image",
                            fallbackDurationMs = durationMs.coerceAtLeast(3000L),
                        )
                        sources.add(
                            ClipperSource(
                                name = info.displayName,
                                kind = info.kind,
                                durationSec = (info.durationMs / 1000f).coerceAtLeast(3f),
                                uri = localUri,
                                thumbUri = info.thumbUri ?: "",
                            ),
                        )
                        viewModel.showToast("Added \"$name\" to AI Clipper")
                    }
                }
            },
            onShowToast = { viewModel.showToast(it) },
            onDismiss = { showUrlModal = false },
        )
    }

    // Pick from completed V-E-AI Social Downloads
    if (showSocialPicker) {
        SocialDownloadsPickerModal(
            tasks = socialTasks.filter { it.status == SocialDownloadTaskStatus.COMPLETED && it.outputPath.isNotBlank() },
            onPickTask = { task ->
                showSocialPicker = false
                scope.launch {
                    val uri = SocialDownloaderEngine.taskFileUri(task)
                    if (uri.isNullOrBlank()) {
                        viewModel.showToast("Downloaded file missing on device")
                        return@launch
                    }
                    if (task.mode == DownloadMediaMode.AUDIO) {
                        val dur = withContext(Dispatchers.IO) {
                            probeMediaDurationSec(context, Uri.parse(uri), fallback = task.durationSec.toFloat().coerceAtLeast(3f))
                        }
                        music = ClipperMusicTrack(name = task.title.take(36), durationSec = dur, uri = uri)
                        viewModel.showToast("Attached \"${task.title.take(24)}\" as music track")
                    } else {
                        val info = LocalMediaHelper.inspectAndThumbnail(
                            context = context,
                            uriString = uri,
                            fallbackName = task.title.take(36),
                            fallbackKind = "video",
                            fallbackDurationMs = (task.durationSec * 1000L).coerceAtLeast(4000L),
                        )
                        sources.add(
                            ClipperSource(
                                name = info.displayName,
                                kind = "video",
                                durationSec = (info.durationMs / 1000f).coerceAtLeast(3f),
                                uri = uri,
                                thumbUri = task.localThumbPath?.let { "file://$it" } ?: info.thumbUri ?: "",
                            ),
                        )
                        viewModel.showToast("Added \"${task.title.take(24)}\" to AI Clipper")
                    }
                }
            },
            onOpenDownloaderModal = {
                showSocialPicker = false
                showUrlModal = true
            },
            onDismiss = { showSocialPicker = false },
        )
    }

    // Direct MP4 Export Dialog (matches Main Workspace Editor's ExportEngine + Movies/Video-Editor-AI)
    if (showExportDialog && clips.isNotEmpty()) {
        val exportProject = remember(prompt, stylePreset, resolvedAspect, directorNote, clips.size, music) {
            viewModel.buildClipperVideoProject(
                prompt = prompt,
                stylePreset = stylePreset,
                aspectRatio = resolvedAspect,
                directorNote = directorNote,
                sources = sources.toList(),
                clips = clips.toList(),
                music = music,
                includeCaptions = features.autoCaptions,
            )
        }
        ClipperExportModal(
            project = exportProject,
            onToast = { viewModel.showToast(it) },
            onDismiss = { showExportDialog = false },
        )
    }
}

@Composable
private fun ClHeroButton(
    label: String,
    icon: ImageVector,
    isCyan: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isCyan) Color(0x2900D5E8) else Color(0x12FFFFFF))
            .border(1.dp, if (isCyan) Color(0x6B00D5E8) else Color(0x1CFFFFFF), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = label, tint = if (isCyan) ClCyanSoft else Color(0xFFF1F5F9), modifier = Modifier.size(14.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isCyan) ClCyanSoft else Color(0xFFF1F5F9))
    }
}

@Composable
private fun ClPrefRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF1F5F9))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF94A3B8))
            Icon(StudioIcons.ChevRight, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun ClFeatureChip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (on) Color(0x2900D5E8) else Color(0xFF1C1F29))
            .border(1.dp, if (on) ClCyan else Color(0x17FFFFFF), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (on) ClCyanSoft else Color(0xFF94A3B8))
    }
}

@Composable
private fun SocialDownloadsPickerModal(
    tasks: List<SocialDownloadTask>,
    onPickTask: (SocialDownloadTask) -> Unit,
    onOpenDownloaderModal: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    StudioModalShell(title = "V-E-AI Social Downloads", onDismiss = onDismiss) {
        if (tasks.isEmpty()) {
            Text(
                "No completed social downloads found yet. Download videos or audio first from Social Downloader.",
                fontSize = 12.5.sp,
                color = palette.mut,
                lineHeight = 18.sp,
            )
            Spacer(modifier = Modifier.height(12.dp))
            StudioPrimaryButton(
                label = "Open Social Downloader",
                icon = StudioIcons.Link,
                onClick = onOpenDownloaderModal,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tasks.take(15).forEach { task ->
                    Surface(
                        onClick = { onPickTask(task) },
                        shape = RoundedCornerShape(12.dp),
                        color = palette.inputBg,
                        border = BorderStroke(1.dp, palette.line),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (task.mode == DownloadMediaMode.AUDIO) StudioIcons.Music else StudioIcons.Film,
                                contentDescription = task.mode.label,
                                tint = if (task.mode == DownloadMediaMode.AUDIO) Color(0xFF2DD4BF) else palette.acc,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val dur = formatMediaDuration(task.durationSec)
                                Text(
                                    listOf(task.platformName, task.mode.label, dur).filter { it.isNotBlank() }.joinToString(" · "),
                                    fontSize = 10.5.sp,
                                    color = palette.mut,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text("Add", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2DD4BF))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClipperExportModal(
    project: VideoProject,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedHeight by remember { mutableIntStateOf(1080) }
    var selectedFps by remember { mutableIntStateOf(30) }
    var highBitrate by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<ExportProgress?>(null) }
    var result by remember { mutableStateOf<ExportResult?>(null) }
    var savedToMovies by remember { mutableStateOf(false) }
    var exportJob by remember { mutableStateOf<Job?>(null) }

    StudioModalShell(
        title = "Export Clipper MP4",
        onDismiss = {
            if (!isExporting) onDismiss()
        },
    ) {
        if (!isExporting && result == null) {
            Text(
                text = "Render your ${project.aspectRatio} AI Clipper cut to MP4 and auto-save to Movies/Video-Editor-AI.",
                fontSize = 12.sp,
                color = palette.mut,
                lineHeight = 17.sp,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text("Resolution", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.mut)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(720 to "720p", 1080 to "1080p", 2160 to "4K").forEach { (h, label) ->
                    val active = selectedHeight == h
                    Surface(
                        onClick = { selectedHeight = h },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) palette.acc.copy(alpha = 0.20f) else palette.inputBg,
                        border = BorderStroke(1.dp, if (active) palette.acc else palette.line),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = if (active) palette.acc else palette.txt)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(24, 30, 60).forEach { fps ->
                    val active = selectedFps == fps
                    Surface(
                        onClick = { selectedFps = fps },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) palette.acc.copy(alpha = 0.20f) else palette.inputBg,
                        border = BorderStroke(1.dp, if (active) palette.acc else palette.line),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("${fps}fps", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) palette.acc else palette.txt)
                        }
                    }
                }
                val activeQ = highBitrate
                Surface(
                    onClick = { highBitrate = !highBitrate },
                    shape = RoundedCornerShape(10.dp),
                    color = if (activeQ) palette.acc.copy(alpha = 0.20f) else palette.inputBg,
                    border = BorderStroke(1.dp, if (activeQ) palette.acc else palette.line),
                    modifier = Modifier.weight(1.2f).heightIn(min = 48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(if (highBitrate) "High Mbps" else "Balanced", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (activeQ) palette.acc else palette.txt)
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel", fontWeight = FontWeight.Bold, color = palette.txt)
                }
                StudioPrimaryButton(
                    label = "Export MP4",
                    icon = StudioIcons.Download,
                    onClick = {
                        isExporting = true
                        result = null
                        savedToMovies = false
                        progress = ExportProgress("Preparing H.264 encoder", 0.02f, 0, 1, "Initializing Clipper render")
                        exportJob = scope.launch {
                            try {
                                val res = ExportEngine.exportProjectToMp4(
                                    context = context,
                                    project = project,
                                    config = ExportConfig(heightPx = selectedHeight, fps = selectedFps, highBitrate = highBitrate),
                                    onProgress = { progress = it },
                                )
                                result = res
                                savedToMovies = res.savedToMoviesUri != null
                                onToast(if (res.ok && savedToMovies) "Saved to Movies/Video-Editor-AI!" else if (res.ok) "Export complete!" else "Export failed")
                            } catch (_: CancellationException) {
                                progress = null
                                onToast("Export cancelled")
                            } finally {
                                isExporting = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("clipper_export_start_btn"),
                )
            }
        } else if (isExporting) {
            val p = progress
            val pct = ((p?.progress ?: 0f) * 100f).toInt().coerceIn(0, 100)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p?.stage ?: "Rendering MP4", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
                        Text(p?.phaseDetail?.ifBlank { "Encoding clips" } ?: "Encoding clips", fontSize = 11.5.sp, color = palette.mut)
                    }
                    Text("$pct%", fontSize = 20.sp, fontWeight = FontWeight.Black, color = palette.acc)
                }
                Box(modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(999.dp)).background(palette.line)) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((p?.progress ?: 0.02f).coerceIn(0.02f, 1f))
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.horizontalGradient(AccentGradient)),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = { exportJob?.cancel() }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Cancel Export", fontWeight = FontWeight.Bold, color = Color(0xFFFB7185))
                    }
                }
            }
        } else {
            val res = result!!
            if (res.ok && res.file != null) {
                val sizeMb = res.fileSizeBytes / (1024.0 * 1024.0)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF10B981).copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("MP4 Ready · ${res.width}×${res.height} · ${String.format(Locale.US, "%.2f", sizeMb)} MB", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF34D399))
                        Text(res.audioNote, fontSize = 11.5.sp, color = palette.txt.copy(alpha = 0.85f))
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { runCatching { ExportEngine.openVideo(context, res.file) }.onFailure { onToast("No video player found") } },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(StudioIcons.Play, contentDescription = "Play exported video", tint = palette.txt, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play", fontWeight = FontWeight.Bold, color = palette.txt)
                    }
                    OutlinedButton(
                        onClick = { runCatching { ExportEngine.shareVideo(context, res.file, project.title) }.onFailure { onToast("Share failed") } },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(StudioIcons.Share, contentDescription = "Share exported video", tint = palette.txt, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share", fontWeight = FontWeight.Bold, color = palette.txt)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioPrimaryButton(
                        label = if (savedToMovies) "Saved to Movies" else "Save to Movies",
                        enabled = !savedToMovies,
                        onClick = {
                            scope.launch {
                                val saved = ExportEngine.saveToGallery(context, res.file, project.title)
                                if (saved.isSuccess) {
                                    savedToMovies = true
                                    onToast("Saved to Movies/Video-Editor-AI")
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Done", fontWeight = FontWeight.Bold, color = palette.txt)
                    }
                }
            } else {
                Text(res.error.ifBlank { "Export failed on this device." }, fontSize = 12.5.sp, color = Color(0xFFFB7185))
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Close", fontWeight = FontWeight.Bold, color = palette.txt)
                    }
                    StudioPrimaryButton(label = "Try Again", onClick = { result = null })
                }
            }
        }
    }
}

private fun probeMediaDurationSec(context: android.content.Context, uri: Uri, fallback: Float): Float =
    runCatching {
        val mmr = MediaMetadataRetriever()
        mmr.setDataSource(context, uri)
        val ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        mmr.release()
        if (ms != null && ms > 0L) (ms / 1000f).coerceAtLeast(1f) else fallback
    }.getOrDefault(fallback)
