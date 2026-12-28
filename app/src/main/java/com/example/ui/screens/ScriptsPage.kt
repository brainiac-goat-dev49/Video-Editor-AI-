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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CaptionTimecodeParser
import com.example.data.ScriptNote
import com.example.data.TrackType
import com.example.data.VideoProject
import com.example.data.VoiceAndSpeechEngine
import com.example.data.VoiceCloneProfile
import com.example.ui.components.ChatMarkdownText
import com.example.ui.components.StudioDangerButton
import com.example.ui.components.StudioGhostButton
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioInputField
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.theme.AccentGradient
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private val SC_KINDS: List<Pair<String, String>> = listOf(
    "script" to "Script",
    "captions" to "Captions",
    "voiceover" to "Voiceover",
    "storyboard" to "Storyboard",
    "transcription" to "Transcription",
    "stt" to "STT",
    "web" to "Web note",
    "note" to "Note",
)

private fun scKindLabel(k: String): String =
    SC_KINDS.firstOrNull { it.first.equals(k, ignoreCase = true) }?.second
        ?: k.replaceFirstChar { it.uppercase() }

private enum class ScriptSortMode(val label: String) {
    RECENT("Recent"),
    LONGEST("Longest"),
    TITLE("A–Z"),
}

private data class ProjectArtifactEntry(
    val id: String,
    val title: String,
    val kind: String,
    val trackType: String,
    val durationMs: Long,
    val summary: String,
    val sourceLabel: String,
    val uri: String?,
)

private fun countWords(text: String): Int =
    text.split(Regex("\\s+")).count { it.isNotBlank() }

private fun formatEstReadTime(words: Int): String {
    if (words <= 0) return "0m"
    val totalMin = (words / 145f).coerceAtLeast(0.2f)
    return if (totalMin < 1f) {
        "${(totalMin * 60).toInt()}s"
    } else if (totalMin >= 60f) {
        val h = (totalMin / 60f).toInt()
        val m = (totalMin % 60f).toInt()
        "${h}h ${m}m"
    } else {
        "${totalMin.toInt()}m"
    }
}

private fun extractMarkdownOutline(body: String): List<Pair<Int, String>> = buildList {
    body.lines().forEach { ln ->
        val m = Regex("^(#{1,3})\\s+(.+)$").find(ln.trim())
        if (m != null) {
            add(m.groupValues[1].length to m.groupValues[2].trim())
        }
    }
}

/**
 * Full-page Studio Scripts, Notes & Artifacts Workspace:
 * - Creator-grade library with Search, Sort (Recent / Longest / A–Z), category filter chips,
 *   reading/narration estimates, and 1-tap AI Organize / Sync Captions actions.
 * - Artifacts hub mirroring chat attachments, AI visuals, voiceovers, downloads, & media library
 *   with type filters, search, Add to Timeline, and Vision Auto-Crop handoff.
 * - Unlimited-length Markdown Script Editor with Write / Split / Preview modes, Section Outline,
 *   quick Markdown & `00:00:00 ==` timecode insert bar, and full rich `ChatMarkdownText` preview.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScriptsAndNotesPage(
    viewModel: EditorViewModel,
    project: VideoProject,
    onClose: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val voiceEngine = remember { VoiceAndSpeechEngine(context) }

    DisposableEffect(Unit) {
        onDispose { voiceEngine.release() }
    }

    var activeTab by remember { mutableStateOf("scripts") } // "scripts" | "artifacts"
    var kindFilter by remember { mutableStateOf("all") }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(ScriptSortMode.RECENT) }
    var showSortMenu by remember { mutableStateOf(false) }

    var artifactFilter by remember { mutableStateOf("all") } // all | video | image | audio | other
    var artifactSearch by remember { mutableStateOf("") }

    var openScriptId by remember { mutableStateOf<String?>(null) } // null | "__new" | existing id
    var titleDraft by remember { mutableStateOf("") }
    var kindDraft by remember { mutableStateOf("script") }
    var bodyDraft by remember { mutableStateOf("") }
    var showKindDropdown by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }

    val existingScript = remember(openScriptId, project.scripts) {
        if (openScriptId != null && openScriptId != "__new") {
            project.scripts.firstOrNull { it.id == openScriptId }
        } else {
            null
        }
    }
    val isEditorOpen = openScriptId == "__new" || existingScript != null

    val totalLibraryWords = remember(project.scripts) {
        project.scripts.sumOf { countWords(it.body) }
    }

    val artifacts = remember(project.messages, project.mediaLibrary) {
        val out = mutableListOf<ProjectArtifactEntry>()
        val seenKeys = mutableSetOf<String>()
        project.messages.asReversed().forEachIndexed { mIdx, msg ->
            msg.artifacts.forEachIndexed { aIdx, art ->
                val key = "art:${art.title.lowercase()}:${art.kind}"
                if (seenKeys.add(key)) {
                    out.add(
                        ProjectArtifactEntry(
                            id = "art_${mIdx}_$aIdx",
                            title = art.title,
                            kind = art.kind.lowercase().ifBlank { "clip" },
                            trackType = art.trackType,
                            durationMs = art.durationMs,
                            summary = art.summary,
                            sourceLabel = "AI Action",
                            uri = null,
                        ),
                    )
                }
            }
            msg.attachments.forEachIndexed { atIdx, att ->
                val uriKey = att.uri?.takeIf { it.isNotBlank() } ?: "att:${att.name}:${att.kind}"
                if (seenKeys.add(uriKey)) {
                    val trk = when (att.kind.lowercase()) {
                        "audio" -> "AUDIO"
                        else -> "VIDEO"
                    }
                    out.add(
                        ProjectArtifactEntry(
                            id = "att_${mIdx}_$atIdx",
                            title = att.name,
                            kind = att.kind.lowercase().ifBlank { "file" },
                            trackType = trk,
                            durationMs = 4500L,
                            summary = att.durationLabel ?: att.uri.orEmpty(),
                            sourceLabel = "Chat Media",
                            uri = att.uri,
                        ),
                    )
                }
            }
        }
        project.mediaLibrary.forEach { m ->
            val uriStr = m.uri?.takeIf { it.isNotBlank() }
            val key = uriStr ?: "lib:${m.id}"
            if (seenKeys.add(key)) {
                val trk = if (m.kind.equals("audio", true)) "AUDIO" else "VIDEO"
                out.add(
                    ProjectArtifactEntry(
                        id = "lib_${m.id}",
                        title = m.name,
                        kind = m.kind.lowercase().ifBlank { "image" },
                        trackType = trk,
                        durationMs = m.durationMs.coerceAtLeast(1500L),
                        summary = uriStr?.substringAfterLast('/').orEmpty(),
                        sourceLabel = "Media Library",
                        uri = uriStr,
                    ),
                )
            }
        }
        out
    }

    fun openEditor(note: ScriptNote?) {
        if (note == null) {
            openScriptId = "__new"
            titleDraft = ""
            kindDraft = "script"
            bodyDraft = ""
        } else {
            openScriptId = note.id
            titleDraft = note.title
            kindDraft = note.kind.ifBlank { "note" }
            bodyDraft = note.body
        }
    }

    BackHandler {
        if (isEditorOpen) {
            openScriptId = null
        } else {
            onClose()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
    ) {
        // Studio Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (palette.isLight) Color.White else Color(0xCC080C1C))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconButton(
                onClick = {
                    if (isEditorOpen) openScriptId = null else onClose()
                },
                modifier = Modifier.testTag("sc_back_btn"),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.optionBg)
                        .border(1.dp, palette.line, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(StudioIcons.Back, contentDescription = "Back to workspace", tint = palette.txt, modifier = Modifier.size(17.dp))
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(AccentGradient)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(StudioIcons.Script, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "Scripts & Artifacts",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.txt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${project.scripts.size} scripts • $totalLibraryWords words (~${formatEstReadTime(totalLibraryWords)}) • ${artifacts.size} assets",
                    fontSize = 11.sp,
                    color = palette.mut,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (activeTab == "scripts" && !isEditorOpen) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StudioGhostButton(
                        label = "AI Write",
                        icon = StudioIcons.Spark,
                        compact = true,
                        onClick = {
                            viewModel.sendChatMessage(
                                "Act as my autonomous scriptwriter. Inspect this project (\"${project.title}\") and any existing notes/scripts. " +
                                    "Only run web_search if the topic actually requires live external facts; otherwise write complete, uninterrupted " +
                                    "sections using write_script (and write_script append=true for long parts — there is no length limit): " +
                                    "(1) structured scene-by-scene 'script' with ## headings, " +
                                    "(2) clean spoken 'voiceover' lines, and (3) timestamped 'captions' using `00:00:00 == Caption text` (MM:SS:FF ==) " +
                                    "so I can import them directly onto T1.",
                            )
                            onClose()
                            viewModel.showToast("AI Co-Writer started in Chat")
                        },
                        modifier = Modifier.testTag("sc_ai_write_btn"),
                    )
                    StudioPrimaryButton(
                        label = "New",
                        icon = StudioIcons.Plus,
                        onClick = { openEditor(null) },
                        modifier = Modifier.testTag("sc_new_btn"),
                    )
                }
            }
        }

        // Segmented Tabs (Scripts / Artifacts)
        if (!isEditorOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (palette.isLight) Color.White else Color(0xCC080C1C))
                    .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (palette.isLight) Color(0xFFEEF2F7) else Color(0xA60F172A))
                        .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        "scripts" to "Scripts (${project.scripts.size})",
                        "artifacts" to "Artifacts (${artifacts.size})",
                    ).forEach { (tabId, label) ->
                        val on = activeTab == tabId
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .then(
                                    if (on) Modifier.background(Brush.linearGradient(AccentGradient)) else Modifier,
                                )
                                .clickable {
                                    activeTab = tabId
                                    openScriptId = null
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                                .testTag("sc_tab_$tabId"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (on) Color.White else palette.mut,
                            )
                        }
                    }
                }

                if (activeTab == "scripts" && project.scripts.isNotEmpty()) {
                    Box {
                        Surface(
                            onClick = { showSortMenu = true },
                            shape = RoundedCornerShape(10.dp),
                            color = palette.optionBg,
                            border = BorderStroke(1.dp, palette.line),
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(StudioIcons.Filter, contentDescription = "Sort scripts", tint = palette.acc, modifier = Modifier.size(13.dp))
                                Text(sortMode.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                            }
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            modifier = Modifier.background(palette.menuBg),
                        ) {
                            ScriptSortMode.entries.forEach { sm ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            sm.label,
                                            color = if (sortMode == sm) palette.acc else palette.txt,
                                            fontWeight = if (sortMode == sm) FontWeight.ExtraBold else FontWeight.Normal,
                                        )
                                    },
                                    onClick = {
                                        sortMode = sm
                                        showSortMenu = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = palette.line)

        // Scripts Filter + Search Bar
        if (activeTab == "scripts" && !isEditorOpen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0x4D0B1024))
                    .padding(top = 10.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (project.scripts.size >= 2 || searchQuery.isNotBlank()) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                        StudioInputField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "Search scripts, headings, or cue text…",
                            singleLine = true,
                        )
                    }
                }
                val counts = remember(project.scripts) {
                    project.scripts.groupingBy { it.kind.lowercase() }.eachCount()
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val chips = listOf("all" to "All") + SC_KINDS
                    chips.forEach { (valKey, label) ->
                        val selected = kindFilter == valKey
                        val cnt = if (valKey == "all") project.scripts.size else (counts[valKey] ?: 0)
                        val text = if (cnt > 0) "$label · $cnt" else label
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .then(
                                    if (selected) {
                                        Modifier.background(Brush.linearGradient(AccentGradient))
                                    } else {
                                        Modifier
                                            .background(if (palette.isLight) Color.White else Color(0x99162040))
                                            .border(1.dp, palette.line, RoundedCornerShape(999.dp))
                                    },
                                )
                                .clickable { kindFilter = valKey }
                                .padding(horizontal = 13.dp, vertical = 6.dp)
                                .testTag("sc_kind_$valKey"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = text,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else palette.mut,
                            )
                        }
                    }
                }
            }
        }

        // Main Workspace Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (isEditorOpen) {
                ScriptMarkdownEditorView(
                    existingScript = existingScript,
                    title = titleDraft,
                    onTitleChange = { titleDraft = it },
                    kind = kindDraft,
                    onKindChange = { kindDraft = it },
                    body = bodyDraft,
                    onBodyChange = { bodyDraft = it },
                    showKindDropdown = showKindDropdown,
                    onToggleKindDropdown = { showKindDropdown = it },
                    isSpeaking = isSpeaking,
                    onBackToLibrary = { openScriptId = null },
                    onDeleteRequest = { confirmDelete = true },
                    onCopy = {
                        clipboard.setText(AnnotatedString("${titleDraft}\n\n${bodyDraft}"))
                        viewModel.showToast("Copied script to clipboard")
                    },
                    onAiExpand = {
                        val savedId = viewModel.addOrUpdateScript(
                            title = titleDraft,
                            kind = kindDraft,
                            body = bodyDraft,
                            existingId = existingScript?.id,
                        )
                        openScriptId = savedId
                        viewModel.sendChatMessage(
                            "Inspect scriptId='$savedId' (\"${titleDraft.ifBlank { "Untitled" }}\") using read_script and organize_script. " +
                                "Analyze its sections, strengthen structure and pacing, expand incomplete sections using write_script(scriptId='$savedId', append=true) " +
                                "or organize_script, and ensure any timed captions follow `MM:SS:FF == text`.",
                        )
                        onClose()
                        viewModel.showToast("Sent script to AI Co-Writer")
                    },
                    onSpeak = {
                        val txt = bodyDraft.trim()
                        if (txt.isEmpty()) {
                            viewModel.showToast("Nothing to speak")
                        } else if (!isSpeaking) {
                            isSpeaking = true
                            scope.launch {
                                val activeModelId = voiceEngine.getSelectedTtsModelId()
                                val profile = voiceEngine.loadProfiles().firstOrNull()
                                    ?: VoiceCloneProfile(
                                        id = "default_sys",
                                        name = "Default Voice",
                                        languageTag = "en-US",
                                        engineId = activeModelId,
                                    )
                                val res = voiceEngine.synthesizeToTimelineWav(
                                    text = txt,
                                    profile = profile,
                                    selectedTtsModelId = activeModelId,
                                )
                                isSpeaking = false
                                if (res.ok && res.localUri.isNotBlank()) {
                                    viewModel.addClipToCurrentProject(
                                        trackType = TrackType.AUDIO,
                                        name = titleDraft.ifBlank { "Script Voiceover" }.take(24),
                                        durationMs = res.estimatedDurationMs,
                                        colorHex = "#0f766e",
                                        mediaUri = res.localUri,
                                        mediaKind = "audio",
                                        targetTrackId = "A1",
                                    )
                                    viewModel.showToast("Generated via ${res.engineUsed}")
                                } else {
                                    viewModel.showToast(res.error.ifBlank { "Voice generation failed" })
                                }
                            }
                        }
                    },
                    onCaptionsToTimeline = {
                        viewModel.importCaptionsFromScriptBody(bodyDraft)
                    },
                    onOpenUrl = { url ->
                        runCatching { uriHandler.openUri(url) }
                    },
                    onSave = {
                        val savedId = viewModel.addOrUpdateScript(
                            title = titleDraft,
                            kind = kindDraft,
                            body = bodyDraft,
                            existingId = existingScript?.id,
                        )
                        openScriptId = savedId
                    },
                )
            } else if (activeTab == "scripts") {
                val filtered = remember(project.scripts, kindFilter, searchQuery, sortMode) {
                    val q = searchQuery.trim().lowercase(Locale.US)
                    project.scripts
                        .filter { kindFilter == "all" || it.kind.equals(kindFilter, ignoreCase = true) }
                        .filter {
                            q.isEmpty() ||
                                it.title.lowercase(Locale.US).contains(q) ||
                                it.body.lowercase(Locale.US).contains(q) ||
                                it.kind.lowercase(Locale.US).contains(q)
                        }
                        .let { list ->
                            when (sortMode) {
                                ScriptSortMode.RECENT -> list.sortedByDescending { it.updatedAt }
                                ScriptSortMode.LONGEST -> list.sortedByDescending { it.body.length }
                                ScriptSortMode.TITLE -> list.sortedBy { it.title.lowercase(Locale.US) }
                            }
                        }
                }
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 860.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.card)
                                .border(1.2.dp, palette.line2, RoundedCornerShape(18.dp))
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.acc.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(StudioIcons.Script, contentDescription = null, tint = palette.acc, modifier = Modifier.size(24.dp))
                            }
                            Text(
                                text = when {
                                    searchQuery.isNotBlank() -> "No scripts match \"${searchQuery.trim()}\"."
                                    kindFilter == "all" -> "Your Script & Note Studio is ready"
                                    else -> "No ${scKindLabel(kindFilter).lowercase()}s yet"
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.txt,
                            )
                            Text(
                                text = "Write unlimited-length scripts, storyboards, voiceovers, web research notes, and `MM:SS:FF ==` caption sheets — or ask AI Co-Writer to draft them autonomously.",
                                fontSize = 12.5.sp,
                                color = palette.mut,
                                lineHeight = 19.sp,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StudioPrimaryButton(
                                    label = "New Script",
                                    icon = StudioIcons.Plus,
                                    onClick = { openEditor(null) },
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        items(filtered, key = { it.id }) { script ->
                            ScriptLibraryCard(
                                script = script,
                                onOpen = { openEditor(script) },
                                onCopy = {
                                    clipboard.setText(AnnotatedString("${script.title}\n\n${script.body}"))
                                    viewModel.showToast("Copied \"${script.title.take(20)}\"")
                                },
                                onSyncCaptions = {
                                    viewModel.importCaptionsFromScriptBody(script.body)
                                },
                                onAiOrganize = {
                                    viewModel.sendChatMessage(
                                        "Inspect scriptId='${script.id}' (\"${script.title}\") with organize_script(action='analyze_sections') and read_script. " +
                                            "Cleanly organize its headings/TOC, tighten pacing, and save improvements via organize_script or write_script.",
                                    )
                                    onClose()
                                    viewModel.showToast("Organizing script with AI…")
                                },
                                modifier = Modifier.widthIn(max = 860.dp),
                            )
                        }
                    }
                }
            } else {
                // Artifacts & Media Hub
                val filteredArts = remember(artifacts, artifactFilter, artifactSearch) {
                    val q = artifactSearch.trim().lowercase(Locale.US)
                    artifacts
                        .filter { art ->
                            when (artifactFilter) {
                                "video" -> art.kind in listOf("video", "youtube", "clip")
                                "image" -> art.kind == "image"
                                "audio" -> art.kind == "audio"
                                "other" -> art.kind !in listOf("video", "youtube", "clip", "image", "audio")
                                else -> true
                            }
                        }
                        .filter { art ->
                            q.isEmpty() ||
                                art.title.lowercase(Locale.US).contains(q) ||
                                art.summary.lowercase(Locale.US).contains(q) ||
                                art.sourceLabel.lowercase(Locale.US).contains(q)
                        }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0x4D0B1024))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (artifacts.size >= 2 || artifactSearch.isNotBlank()) {
                            StudioInputField(
                                value = artifactSearch,
                                onValueChange = { artifactSearch = it },
                                placeholder = "Search generated visuals, voiceovers, downloads…",
                                singleLine = true,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                "all" to "All (${artifacts.size})",
                                "video" to "Video",
                                "image" to "Image",
                                "audio" to "Audio",
                                "other" to "Other",
                            ).forEach { (fKey, label) ->
                                val selected = artifactFilter == fKey
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 36.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .then(
                                            if (selected) {
                                                Modifier.background(Brush.linearGradient(AccentGradient))
                                            } else {
                                                Modifier
                                                    .background(if (palette.isLight) Color.White else Color(0x99162040))
                                                    .border(1.dp, palette.line, RoundedCornerShape(999.dp))
                                            },
                                        )
                                        .clickable { artifactFilter = fKey }
                                        .padding(horizontal = 13.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else palette.mut,
                                    )
                                }
                            }
                        }
                    }

                    if (filteredArts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 860.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.5.dp, palette.line2, RoundedCornerShape(16.dp))
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(StudioIcons.Layers, contentDescription = null, tint = palette.acc, modifier = Modifier.size(28.dp))
                                Text(
                                    text = if (artifacts.isEmpty()) {
                                        "No artifacts yet. Generated AI images, TTS voiceovers, webpage screenshots, and downloaded clips mirror here for instant timeline reuse."
                                    } else {
                                        "No artifacts match this filter."
                                    },
                                    fontSize = 13.sp,
                                    color = palette.mut,
                                    lineHeight = 19.sp,
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            items(filteredArts, key = { it.id }) { art ->
                                ScriptArtifactCard(
                                    entry = art,
                                    onAddToTimeline = {
                                        val trk = runCatching { TrackType.valueOf(art.trackType.uppercase()) }
                                            .getOrDefault(TrackType.VIDEO)
                                        val color = when (trk) {
                                            TrackType.AUDIO -> "#0f766e"
                                            TrackType.TEXT -> "#9333ea"
                                            else -> "#4f46e5"
                                        }
                                        viewModel.addClipToCurrentProject(
                                            trackType = trk,
                                            name = art.title.ifBlank { "Artifact" },
                                            durationMs = art.durationMs.coerceAtLeast(1500L),
                                            colorHex = color,
                                            mediaUri = art.uri,
                                            mediaKind = art.kind,
                                        )
                                        viewModel.showToast("Added \"${art.title}\" to timeline")
                                    },
                                    onAnalyzeAndCrop = if (art.kind == "image" && !art.uri.isNullOrBlank()) {
                                        {
                                            viewModel.sendChatMessage(
                                                "Inspect image asset \"${art.title}\" (${art.uri}) using analyze_image, suggest optimal framing/crop for ${project.aspectRatio}, and apply it if on the timeline.",
                                            )
                                            onClose()
                                            viewModel.showToast("Analyzing framing in Chat…")
                                        }
                                    } else {
                                        null
                                    },
                                    onOpenExternal = if (!art.uri.isNullOrBlank() && art.uri.startsWith("http", true)) {
                                        { runCatching { uriHandler.openUri(art.uri) } }
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.widthIn(max = 860.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete && existingScript != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = palette.cardSolid,
            title = { Text("Delete script?", color = palette.txt, fontWeight = FontWeight.Bold) },
            text = { Text("This removes \"${existingScript.title}\" from the project library.", color = palette.mut) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.deleteScript(existingScript.id)
                        openScriptId = null
                    },
                ) {
                    Text("Delete", color = palette.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = palette.txt)
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScriptLibraryCard(
    script: ScriptNote,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onSyncCaptions: () -> Unit,
    onAiOrganize: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    val timeStr = remember(script.updatedAt) {
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(script.updatedAt))
    }
    val words = remember(script.body) { countWords(script.body) }
    val sections = remember(script.body) { extractMarkdownOutline(script.body).size }
    val cueCount = remember(script.body) {
        if (CaptionTimecodeParser.hasTimecodedCues(script.body)) CaptionTimecodeParser.parseCues(script.body).size else 0
    }
    val (kBg, kBorder, kFg) = when (script.kind.lowercase()) {
        "transcription" -> Triple(Color(0x2414B8A6), Color(0x662DD4BF), if (palette.isLight) Color(0xFF0F766E) else Color(0xFF99F6E4))
        "captions" -> Triple(Color(0x21F59E0B), Color(0x66F59E0B), if (palette.isLight) Color(0xFFB45309) else Color(0xFFFDE68A))
        "voiceover" -> Triple(Color(0x26A855F7), Color(0x73A855F7), if (palette.isLight) Color(0xFF7E22CE) else Color(0xFFDDD6FE))
        "storyboard" -> Triple(Color(0x24EC4899), Color(0x66EC4899), if (palette.isLight) Color(0xFFBE185D) else Color(0xFFFBCFE8))
        "stt" -> Triple(Color(0x2138BDF8), Color(0x6638BDF8), if (palette.isLight) Color(0xFF0369A1) else Color(0xFFBAE6FD))
        "web" -> Triple(Color(0x1F22C55E), Color(0x6622C55E), if (palette.isLight) Color(0xFF15803D) else Color(0xFFBBF7D0))
        else -> Triple(Color(0x2E6366F1), Color(0x596366F1), if (palette.isLight) Color(0xFF4338CA) else Color(0xFFC7D2FE))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (palette.isLight) Color.White else Color(0xE00F1634))
            .border(1.dp, palette.line, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(kBg)
                    .border(1.dp, kBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(
                    text = scKindLabel(script.kind).uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp,
                    color = kFg,
                )
            }
            if (sections > 0) {
                Text(
                    text = "$sections sections",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.mut,
                )
            }
            if (cueCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.acc.copy(alpha = 0.14f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "$cueCount cues",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.acc,
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(timeStr, fontSize = 10.5.sp, color = palette.mut)
        }

        Text(
            text = script.title.ifBlank { "Untitled" },
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.txt,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        val snippet = remember(script.body) {
            script.body
                .replace(Regex("==|\\*\\*|__|`|#|>"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(220)
        }
        Text(
            text = snippet.ifBlank { "(empty script — tap to write)" },
            fontSize = 12.5.sp,
            color = palette.mut,
            lineHeight = 18.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )

        HorizontalDivider(thickness = 0.7.dp, color = palette.line.copy(alpha = 0.7f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "$words words · ~${formatEstReadTime(words)}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.mut,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SmallCardActionChip(
                    label = "Copy",
                    icon = StudioIcons.Copy,
                    onClick = onCopy,
                )
                if (cueCount > 0) {
                    SmallCardActionChip(
                        label = "Sync T1",
                        icon = StudioIcons.Captions,
                        accent = true,
                        onClick = onSyncCaptions,
                    )
                } else {
                    SmallCardActionChip(
                        label = "AI Organize",
                        icon = StudioIcons.Spark,
                        accent = true,
                        onClick = onAiOrganize,
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallCardActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    accent: Boolean = false,
) {
    val palette = LocalStudioPalette.current
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(9.dp))
            .background(if (accent) palette.acc.copy(alpha = 0.14f) else palette.optionBg)
            .border(
                1.dp,
                if (accent) palette.acc.copy(alpha = 0.35f) else palette.line,
                RoundedCornerShape(9.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = label, tint = if (accent) palette.acc else palette.txt, modifier = Modifier.size(12.dp))
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (accent) palette.acc else palette.txt)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScriptArtifactCard(
    entry: ProjectArtifactEntry,
    onAddToTimeline: () -> Unit,
    onAnalyzeAndCrop: (() -> Unit)? = null,
    onOpenExternal: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (palette.isLight) Color.White else Color(0xE00F1634))
            .border(1.dp, palette.line, RoundedCornerShape(16.dp)),
    ) {
        if (entry.kind == "image" && !entry.uri.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .background(Color(0xFF060914)),
            ) {
                AsyncImage(
                    model = entry.uri,
                    contentDescription = entry.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xB30F172A))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = entry.sourceLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(palette.acc.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when (entry.kind.lowercase()) {
                            "audio" -> StudioIcons.Music
                            "video", "youtube", "clip" -> StudioIcons.Film
                            "image" -> StudioIcons.Image
                            else -> StudioIcons.File
                        },
                        contentDescription = null,
                        tint = palette.acc,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = entry.title,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.txt,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${entry.kind.uppercase()} · ${"%.1f".format(entry.durationMs / 1000f)}s · ${entry.sourceLabel}" +
                            if (entry.summary.isNotBlank()) " · ${entry.summary}" else "",
                        fontSize = 11.sp,
                        color = palette.mut,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StudioPrimaryButton(
                    label = "Add to Timeline",
                    icon = StudioIcons.Plus,
                    onClick = onAddToTimeline,
                )
                if (onAnalyzeAndCrop != null) {
                    StudioGhostButton(
                        label = "Analyze & Crop",
                        icon = StudioIcons.Crop,
                        compact = true,
                        onClick = onAnalyzeAndCrop,
                    )
                }
                if (onOpenExternal != null) {
                    StudioGhostButton(
                        label = "Open Link",
                        icon = StudioIcons.Link,
                        compact = true,
                        onClick = onOpenExternal,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScriptMarkdownEditorView(
    existingScript: ScriptNote?,
    title: String,
    onTitleChange: (String) -> Unit,
    kind: String,
    onKindChange: (String) -> Unit,
    body: String,
    onBodyChange: (String) -> Unit,
    showKindDropdown: Boolean,
    onToggleKindDropdown: (Boolean) -> Unit,
    isSpeaking: Boolean,
    onBackToLibrary: () -> Unit,
    onDeleteRequest: () -> Unit,
    onCopy: () -> Unit,
    onAiExpand: () -> Unit,
    onSpeak: () -> Unit,
    onCaptionsToTimeline: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSave: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val words = remember(body) { countWords(body) }
    val outline = remember(body) { extractMarkdownOutline(body) }
    val cueCount = remember(body) {
        if (CaptionTimecodeParser.hasTimecodedCues(body)) CaptionTimecodeParser.parseCues(body).size else 0
    }
    val metaText = remember(existingScript, body.length, words, cueCount) {
        val left = if (existingScript != null) {
            val d = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(existingScript.updatedAt))
            "Updated $d"
        } else {
            "New script"
        }
        val cueTxt = if (cueCount > 0) " · $cueCount cues" else ""
        "$left · $words words · ${body.length} chars · ~${formatEstReadTime(words)}$cueTxt"
    }

    var viewMode by remember { mutableStateOf("split") } // "write" | "split" | "preview"

    fun appendSnippet(snippet: String) {
        val next = if (body.isBlank()) snippet else body.trimEnd() + "\n" + snippet
        onBodyChange(next)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 920.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Editor Header Row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudioGhostButton(
                    label = "Library",
                    icon = StudioIcons.Back,
                    compact = true,
                    onClick = onBackToLibrary,
                    modifier = Modifier.testTag("sc_ed_back_btn"),
                )
                Box(modifier = Modifier.widthIn(min = 180.dp).weight(1f, fill = true)) {
                    StudioInputField(
                        value = title,
                        onValueChange = onTitleChange,
                        placeholder = "Script title",
                        singleLine = true,
                        modifier = Modifier.testTag("sc_title_inp"),
                    )
                }
                Box {
                    Surface(
                        onClick = { onToggleKindDropdown(true) },
                        shape = RoundedCornerShape(12.dp),
                        color = palette.inputBg,
                        border = BorderStroke(1.dp, palette.line),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(scKindLabel(kind), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                            Icon(StudioIcons.ChevDown, contentDescription = "Pick script type", tint = palette.mut, modifier = Modifier.size(14.dp))
                        }
                    }
                    DropdownMenu(
                        expanded = showKindDropdown,
                        onDismissRequest = { onToggleKindDropdown(false) },
                        modifier = Modifier.background(palette.menuBg),
                    ) {
                        SC_KINDS.forEach { (valKey, label) ->
                            DropdownMenuItem(
                                text = { Text(label, color = palette.txt, fontWeight = if (kind == valKey) FontWeight.Bold else FontWeight.Normal) },
                                onClick = {
                                    onKindChange(valKey)
                                    onToggleKindDropdown(false)
                                },
                            )
                        }
                    }
                }
            }

            // Stats + Write/Split/Preview Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = metaText,
                    fontSize = 11.sp,
                    color = palette.mut,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.optionBg)
                        .border(1.dp, palette.line, RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    listOf("write" to "Write", "split" to "Split", "preview" to "Preview").forEach { (modeId, lbl) ->
                        val active = viewMode == modeId
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(7.dp))
                                .then(if (active) Modifier.background(Brush.linearGradient(AccentGradient)) else Modifier)
                                .clickable { viewMode = modeId }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = lbl,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else palette.mut,
                            )
                        }
                    }
                }
            }

            // Section Outline Bar (when Markdown headings exist)
            if (outline.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "OUTLINE:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.mut,
                    )
                    outline.take(24).forEach { (lvl, heading) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.acc.copy(alpha = if (lvl == 1) 0.16f else 0.10f))
                                .border(1.dp, palette.acc.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${"#".repeat(lvl)} $heading",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.acc,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Creator Quick-Insert Bar (shown when writing)
            if (viewMode != "preview") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "+ Section" to "## New Scene\n",
                        "+ Timecode" to "00:00:00 == ",
                        "+ Highlight" to "==key point==",
                        "+ Bold" to "**emphasis**",
                        "+ Checklist" to "- [ ] Shot / Check item",
                        "+ Tip Callout" to "> [!TIP] Visual cue or pacing note",
                        "+ Table" to "| Scene | Visual | Audio |\n| --- | --- | --- |\n| 1 | Hook | Voiceover |",
                    ).forEach { (btnLabel, snippet) ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.optionBg)
                                .border(1.dp, palette.line, RoundedCornerShape(8.dp))
                                .clickable { appendSnippet(snippet) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(btnLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                        }
                    }
                }
            }

            // Adaptive Editor / Preview Canvas
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 700.dp
                when {
                    viewMode == "write" -> {
                        StudioInputField(
                            value = body,
                            onValueChange = onBodyChange,
                            placeholder = "Write unlimited-length markdown here — ## headings, ==highlights==, tables, checklists, or 01:00:00 == caption cues…",
                            singleLine = false,
                            minLines = 14,
                            isMonospace = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sc_body_inp"),
                        )
                    }

                    viewMode == "preview" -> {
                        LiveMarkdownPreviewBox(
                            body = body,
                            onOpenUrl = onOpenUrl,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 260.dp),
                        )
                    }

                    wide -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            StudioInputField(
                                value = body,
                                onValueChange = onBodyChange,
                                placeholder = "Write markdown here — headings, lists, ==highlights==, tables, 01:00:00 == cues…",
                                singleLine = false,
                                minLines = 14,
                                isMonospace = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sc_body_inp"),
                            )
                            LiveMarkdownPreviewBox(
                                body = body,
                                onOpenUrl = onOpenUrl,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 280.dp),
                            )
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StudioInputField(
                                value = body,
                                onValueChange = onBodyChange,
                                placeholder = "Write markdown here — headings, lists, ==highlights==, tables, 01:00:00 == cues…",
                                singleLine = false,
                                minLines = 9,
                                isMonospace = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sc_body_inp"),
                            )
                            LiveMarkdownPreviewBox(
                                body = body,
                                onOpenUrl = onOpenUrl,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 180.dp),
                            )
                        }
                    }
                }
            }

            // Action Footer
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (existingScript != null) {
                    StudioDangerButton(
                        label = "Delete",
                        icon = StudioIcons.Trash,
                        compact = true,
                        onClick = onDeleteRequest,
                        modifier = Modifier.testTag("sc_del_btn"),
                    )
                }
                StudioGhostButton(
                    label = "Copy",
                    icon = StudioIcons.Copy,
                    compact = true,
                    onClick = onCopy,
                    modifier = Modifier.testTag("sc_copy_btn"),
                )
                StudioGhostButton(
                    label = "AI Expand",
                    icon = StudioIcons.Spark,
                    compact = true,
                    onClick = onAiExpand,
                )
                if (kind == "voiceover" || kind == "script" || kind == "note") {
                    StudioGhostButton(
                        label = if (isSpeaking) "Synthesizing..." else "Speak",
                        icon = StudioIcons.Mic,
                        compact = true,
                        onClick = onSpeak,
                        modifier = Modifier.testTag("sc_speak_btn"),
                    )
                }
                val hasCues = remember(body) { CaptionTimecodeParser.hasTimecodedCues(body) }
                if (kind == "captions" || kind == "transcription" || kind == "stt" || hasCues) {
                    StudioGhostButton(
                        label = "Captions to timeline",
                        icon = StudioIcons.Captions,
                        compact = true,
                        onClick = onCaptionsToTimeline,
                        modifier = Modifier.testTag("sc_cap_btn"),
                    )
                }
                StudioPrimaryButton(
                    label = "Save",
                    icon = StudioIcons.Check,
                    onClick = onSave,
                    modifier = Modifier.testTag("sc_save_btn"),
                )
            }
        }
    }
}

@Composable
private fun LiveMarkdownPreviewBox(
    body: String,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0x8004091A))
            .border(1.dp, palette.line, RoundedCornerShape(14.dp))
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "LIVE MARKDOWN PREVIEW",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.7.sp,
                color = palette.mut,
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.acc.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "Rich Format",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.acc,
                )
            }
        }
        HorizontalDivider(thickness = 0.7.dp, color = palette.line.copy(alpha = 0.6f))
        if (body.isBlank()) {
            Text(
                text = "Your formatted headings, ==highlights==, checklists, callouts, tables, and `01:00:00 ==` caption cues will render live here.",
                fontSize = 12.5.sp,
                color = palette.mut,
                lineHeight = 18.sp,
            )
        } else {
            ChatMarkdownText(
                markdown = body,
                textColor = palette.txt,
                mutedColor = palette.mut,
                accentColor = palette.acc,
                isLight = palette.isLight,
                isUserBubble = false,
                onOpenUrl = onOpenUrl,
            )
        }
    }
}
