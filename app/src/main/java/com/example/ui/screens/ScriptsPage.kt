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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ScriptNote
import com.example.data.TrackType
import com.example.data.VideoProject
import com.example.data.VoiceAndSpeechEngine
import com.example.data.VoiceCloneProfile
import com.example.ui.components.StudioDangerButton
import com.example.ui.components.StudioGhostButton
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioInputField
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.theme.AccentGradient
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SC_KINDS: List<Pair<String, String>> = listOf(
    "script" to "Script",
    "transcription" to "Transcription",
    "captions" to "Captions",
    "voiceover" to "Voiceover",
    "stt" to "STT",
    "web" to "Web note",
    "note" to "Note",
)

private fun scKindLabel(k: String): String =
    SC_KINDS.firstOrNull { it.first == k }?.second ?: k.replaceFirstChar { it.uppercase() }

private data class ProjectArtifactEntry(
    val title: String,
    val kind: String,
    val trackType: String,
    val durationMs: Long,
    val summary: String,
    val uri: String?,
)

/**
 * Full-page #scriptsPageEl inside the Workspace (mirrors index.html lines 659-709, 1834-1838, 5160-5339):
 * - Header with Back button, Scripts / Artifacts segmented switcher, and "+ New" button
 * - Horizontal kind filter chips (All, Script, Transcription, Captions, Voiceover, STT, Web note, Note)
 * - Script Library list cards & Artifacts grid ("Add to Timeline")
 * - Full Markdown Script Editor + Live Markdown Preview + Delete / Copy / Speak / Captions to timeline / Save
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
    val scope = rememberCoroutineScope()
    val voiceEngine = remember { VoiceAndSpeechEngine(context) }

    DisposableEffect(Unit) {
        onDispose { voiceEngine.release() }
    }

    var activeTab by remember { mutableStateOf("scripts") } // "scripts" | "artifacts"
    var kindFilter by remember { mutableStateOf("all") }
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

    val artifacts = remember(project.messages, project.mediaLibrary) {
        val out = mutableListOf<ProjectArtifactEntry>()
        project.messages.asReversed().forEach { msg ->
            msg.artifacts.forEach { art ->
                out.add(
                    ProjectArtifactEntry(
                        title = art.title,
                        kind = art.kind,
                        trackType = art.trackType,
                        durationMs = art.durationMs,
                        summary = art.summary,
                        uri = null,
                    ),
                )
            }
            msg.attachments.forEach { att ->
                val trk = when (att.kind.lowercase()) {
                    "audio" -> "AUDIO"
                    "image", "video", "youtube" -> "VIDEO"
                    else -> "VIDEO"
                }
                out.add(
                    ProjectArtifactEntry(
                        title = att.name,
                        kind = att.kind,
                        trackType = trk,
                        durationMs = 4000L,
                        summary = att.durationLabel ?: att.uri.orEmpty(),
                        uri = att.uri,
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
        // .scTopBar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (palette.isLight) Color.White else Color(0x99080C1C))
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
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(AccentGradient)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(StudioIcons.Script, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Scripts & AI Notes",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.txt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${project.scripts.size} script(s) · ${artifacts.size} artifact(s) — AI sees this library",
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
                                    "First check if live web research would help (use web_search if needed), then autonomously write complete, production-ready " +
                                    "sections using write_script: (1) main scene-by-scene 'script', (2) clean spoken 'voiceover' lines, and " +
                                    "(3) timestamped 'captions' formatted as [0.0s -> 2.5s] so I can import them directly onto T1.",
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

        // Segmented .scTabs bar + kind filters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (palette.isLight) Color.White else Color(0x99080C1C))
                .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (palette.isLight) Color(0xFFEEF2F7) else Color(0xA60F172A))
                    .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf("scripts" to "Scripts (${project.scripts.size})", "artifacts" to "Artifacts (${artifacts.size})").forEach { (tabId, label) ->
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
        }
        HorizontalDivider(thickness = 1.dp, color = palette.line)

        // .scKindRow (only on Scripts tab list view)
        if (activeTab == "scripts" && !isEditorOpen) {
            val counts = remember(project.scripts) {
                project.scripts.groupingBy { it.kind }.eachCount()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val chips = listOf("all" to "All") + SC_KINDS
                chips.forEach { (valKey, label) ->
                    val selected = kindFilter == valKey
                    val cnt = counts[valKey] ?: 0
                    val text = if (valKey != "all" && cnt > 0) "$label · $cnt" else label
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
                                }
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

        // Main .scBody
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
                val filtered = remember(project.scripts, kindFilter) {
                    project.scripts
                        .sortedByDescending { it.updatedAt }
                        .filter { kindFilter == "all" || it.kind == kindFilter }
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
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.5.dp, palette.line2, RoundedCornerShape(16.dp))
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(StudioIcons.Script, contentDescription = null, tint = palette.acc, modifier = Modifier.size(28.dp))
                            Text(
                                text = if (kindFilter == "all") {
                                    "No scripts yet. Everything the AI writes — scripts, transcripts, captions, voiceovers — lands here automatically. Or tap New to start one."
                                } else {
                                    "No ${scKindLabel(kindFilter).lowercase()}s yet."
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
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        items(filtered, key = { it.id }) { script ->
                            ScriptLibraryCard(
                                script = script,
                                onClick = { openEditor(script) },
                                modifier = Modifier.widthIn(max = 860.dp),
                            )
                        }
                    }
                }
            } else {
                // Artifacts Tab (#scArtView)
                if (artifacts.isEmpty()) {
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
                                text = "No artifacts yet. Generated images, voiceovers, and imported clips appear on chat cards — and are mirrored here.",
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
                        items(artifacts) { art ->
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
                                modifier = Modifier.widthIn(max = 860.dp),
                            )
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

@Composable
private fun ScriptLibraryCard(
    script: ScriptNote,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    val timeStr = remember(script.updatedAt) {
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(script.updatedAt))
    }
    val (kBg, kBorder, kFg) = when (script.kind.lowercase()) {
        "transcription" -> Triple(Color(0x2414B8A6), Color(0x662DD4BF), if (palette.isLight) Color(0xFF0F766E) else Color(0xFF99F6E4))
        "captions" -> Triple(Color(0x21F59E0B), Color(0x66F59E0B), if (palette.isLight) Color(0xFFB45309) else Color(0xFFFDE68A))
        "voiceover" -> Triple(Color(0x26A855F7), Color(0x73A855F7), if (palette.isLight) Color(0xFF7E22CE) else Color(0xFFDDD6FE))
        "stt" -> Triple(Color(0x2138BDF8), Color(0x6638BDF8), if (palette.isLight) Color(0xFF0369A1) else Color(0xFFBAE6FD))
        "web" -> Triple(Color(0x1F22C55E), Color(0x6622C55E), if (palette.isLight) Color(0xFF15803D) else Color(0xFFBBF7D0))
        else -> Triple(Color(0x2E6366F1), Color(0x596366F1), if (palette.isLight) Color(0xFF4338CA) else Color(0xFFC7D2FE))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(if (palette.isLight) Color.White else Color(0xD90F1634))
            .border(1.dp, palette.line, RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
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
            Spacer(modifier = Modifier.weight(1f))
            Text(timeStr, fontSize = 10.5.sp, color = palette.mut)
        }
        Text(
            text = script.title.ifBlank { "Untitled" },
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = palette.txt,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = script.body.ifBlank { "(empty)" },
            fontSize = 12.sp,
            color = palette.mut,
            lineHeight = 18.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ScriptArtifactCard(
    entry: ProjectArtifactEntry,
    onAddToTimeline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (palette.isLight) Color.White else Color(0xD90F1634))
            .border(1.dp, palette.line, RoundedCornerShape(14.dp)),
    ) {
        if (entry.kind == "image" && !entry.uri.isNullOrBlank()) {
            AsyncImage(
                model = entry.uri,
                contentDescription = entry.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(Color.Black),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.acc.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when (entry.kind.lowercase()) {
                        "audio" -> StudioIcons.Music
                        "video", "youtube" -> StudioIcons.Film
                        "image" -> StudioIcons.Image
                        else -> StudioIcons.File
                    },
                    contentDescription = null,
                    tint = palette.acc,
                    modifier = Modifier.size(17.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(entry.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${entry.kind.uppercase()} · ${"%.1f".format(entry.durationMs / 1000f)}s" +
                        if (entry.summary.isNotBlank()) " · ${entry.summary}" else "",
                    fontSize = 11.sp,
                    color = palette.mut,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            StudioGhostButton(
                label = "Add to Timeline",
                icon = StudioIcons.Plus,
                compact = true,
                onClick = onAddToTimeline,
            )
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
    onSpeak: () -> Unit,
    onCaptionsToTimeline: () -> Unit,
    onSave: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val metaText = remember(existingScript, body.length) {
        val left = if (existingScript != null) {
            val d = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()).format(Date(existingScript.updatedAt))
            "Updated $d"
        } else {
            "New script — saved into this project"
        }
        "$left · ${body.length} chars"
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
                .widthIn(max = 860.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // .scEdTopRow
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
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(scKindLabel(kind), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                            Icon(StudioIcons.ChevRight, contentDescription = "Pick script type", tint = palette.mut, modifier = Modifier.size(14.dp))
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

            // .scEdMeta
            Text(text = metaText, fontSize = 11.sp, color = palette.mut)

            // .scEdGrid (2 columns on >= 760.dp, stacked on narrow screens)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoCol = maxWidth >= 700.dp
                if (twoCol) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        StudioInputField(
                            value = body,
                            onValueChange = onBodyChange,
                            placeholder = "Write markdown here — headings, lists, timestamps…",
                            singleLine = false,
                            minLines = 12,
                            isMonospace = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sc_body_inp"),
                        )
                        LiveMarkdownPreviewBox(
                            body = body,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 240.dp),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StudioInputField(
                            value = body,
                            onValueChange = onBodyChange,
                            placeholder = "Write markdown here — headings, lists, timestamps…",
                            singleLine = false,
                            minLines = 9,
                            isMonospace = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sc_body_inp"),
                        )
                        LiveMarkdownPreviewBox(
                            body = body,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp),
                        )
                    }
                }
            }

            // .scEdFoot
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
                if (kind == "voiceover" || kind == "script" || kind == "note") {
                    StudioGhostButton(
                        label = if (isSpeaking) "Synthesizing..." else "Speak",
                        icon = StudioIcons.Mic,
                        compact = true,
                        onClick = onSpeak,
                        modifier = Modifier.testTag("sc_speak_btn"),
                    )
                }
                if (kind == "captions" || kind == "transcription") {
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
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0x66020617))
            .border(1.dp, palette.line, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "LIVE MARKDOWN PREVIEW",
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.6.sp,
            color = palette.mut,
        )
        if (body.isBlank()) {
            Text("Live markdown preview…", fontSize = 12.5.sp, color = palette.mut)
        } else {
            val formatted = remember(body, palette.txt, palette.acc) {
                buildAnnotatedString {
                    body.lines().forEachIndexed { idx, line ->
                        if (idx > 0) append("\n")
                        val trimmed = line.trimStart()
                        when {
                            trimmed.startsWith("### ") -> withStyle(SpanStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.txt)) {
                                append(trimmed.removePrefix("### "))
                            }
                            trimmed.startsWith("## ") -> withStyle(SpanStyle(fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)) {
                                append(trimmed.removePrefix("## "))
                            }
                            trimmed.startsWith("# ") -> withStyle(SpanStyle(fontSize = 17.sp, fontWeight = FontWeight.Black, color = palette.txt)) {
                                append(trimmed.removePrefix("# "))
                            }
                            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                                withStyle(SpanStyle(color = palette.acc, fontWeight = FontWeight.Bold)) { append("• ") }
                                append(trimmed.drop(2))
                            }
                            else -> {
                                if (trimmed.contains("`")) {
                                    var codeMode = false
                                    trimmed.split("`").forEach { part ->
                                        if (codeMode) {
                                            withStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = palette.acc)) { append(part) }
                                        } else {
                                            append(part)
                                        }
                                        codeMode = !codeMode
                                    }
                                } else {
                                    append(line)
                                }
                            }
                        }
                    }
                }
            }
            Text(
                text = formatted,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = palette.txt,
            )
        }
    }
}
