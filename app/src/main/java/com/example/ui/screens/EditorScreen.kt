package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ScriptNote
import com.example.data.VideoProject
import com.example.ui.components.RenameProjectModal
import com.example.ui.components.StudioDangerButton
import com.example.ui.components.StudioGhostButton
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioInputField
import com.example.ui.components.StudioModalShell
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import java.util.Locale

private enum class WorkspaceMobileTab { CHAT, EDITOR }

/**
 * Mirrors #workspaceViewEl from index.html:
 * - Wide screens (>= 840.dp): side-by-side Chat + Timeline Editor split view
 * - Compact screens (< 840.dp): full-height pane switching via #wsMobileTabsEl (Chat | Editor)
 */
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val project by viewModel.currentProject.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(WorkspaceMobileTab.CHAT) }
    var showRenameModal by remember { mutableStateOf(false) }
    var showScriptsModal by remember { mutableStateOf(false) }
    var showExportModal by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding(),
    ) {
        val isWide = maxWidth >= 840.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                WorkspaceChatPane(
                    viewModel = viewModel,
                    project = project,
                    onBack = onBack,
                    onRenameClick = { showRenameModal = true },
                    onOpenScripts = { showScriptsModal = true },
                    modifier = Modifier
                        .weight(0.4f)
                        .fillMaxHeight(),
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(palette.line),
                )
                WorkspaceTimelinePane(
                    viewModel = viewModel,
                    project = project,
                    showMobileBack = false,
                    onBack = onBack,
                    onExportClick = { showExportModal = true },
                    modifier = Modifier
                        .weight(0.6f)
                        .fillMaxHeight(),
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        WorkspaceMobileTab.CHAT -> WorkspaceChatPane(
                            viewModel = viewModel,
                            project = project,
                            onBack = onBack,
                            onRenameClick = { showRenameModal = true },
                            onOpenScripts = { showScriptsModal = true },
                        )
                        WorkspaceMobileTab.EDITOR -> WorkspaceTimelinePane(
                            viewModel = viewModel,
                            project = project,
                            showMobileBack = true,
                            onBack = onBack,
                            onExportClick = { showExportModal = true },
                        )
                    }
                }

                // Exact #wsMobileTabsEl (Chat | Editor)
                HorizontalDivider(thickness = 1.dp, color = palette.navBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.navBg)
                        .navigationBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WsMobileTabButton(
                        label = "Chat",
                        icon = StudioIcons.Chat,
                        active = activeTab == WorkspaceMobileTab.CHAT,
                        onClick = { activeTab = WorkspaceMobileTab.CHAT },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ws_tab_chat"),
                    )
                    WsMobileTabButton(
                        label = "Editor",
                        icon = StudioIcons.Film,
                        active = activeTab == WorkspaceMobileTab.EDITOR,
                        onClick = { activeTab = WorkspaceMobileTab.EDITOR },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ws_tab_editor"),
                    )
                }
            }
        }
    }

    if (showRenameModal) {
        RenameProjectModal(
            currentName = project.title,
            onRename = { viewModel.renameProject(project.id, it) },
            onDismiss = { showRenameModal = false },
        )
    }

    if (showScriptsModal) {
        ScriptsModal(
            project = project,
            onSaveScript = { title, kind, body, id ->
                viewModel.addOrUpdateScript(title, kind, body, id)
            },
            onDeleteScript = { viewModel.deleteScript(it) },
            onDismiss = { showScriptsModal = false },
        )
    }

    if (showExportModal) {
        ExportSummaryModal(
            project = project,
            onDismiss = { showExportModal = false },
        )
    }
}

@Composable
private fun WsMobileTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    val tint = if (active) palette.navActiveTxt else palette.navInactiveTxt
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) palette.navActiveBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp, color = tint)
    }
}

@Composable
private fun ScriptsModal(
    project: VideoProject,
    onSaveScript: (title: String, kind: String, body: String, existingId: String?) -> Unit,
    onDeleteScript: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    var editing by remember { mutableStateOf<ScriptNote?>(null) }
    var isCreating by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("script") }
    var body by remember { mutableStateOf("") }

    StudioModalShell(title = "Scripts & AI Notes (${project.scripts.size})", onDismiss = onDismiss) {
        if (isCreating || editing != null) {
            StudioInputField(value = title, onValueChange = { title = it }, placeholder = "Script title")
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("script", "captions", "voiceover", "note").forEach { k ->
                    val sel = kind == k
                    Surface(
                        onClick = { kind = k },
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) palette.acc else palette.optionBg,
                        border = BorderStroke(1.dp, if (sel) palette.acc else palette.line),
                    ) {
                        Text(
                            k.replaceFirstChar { it.uppercase() },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) Color.White else palette.mut,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            StudioInputField(
                value = body,
                onValueChange = { body = it },
                placeholder = "Write markdown here — headings, lists, timestamps...",
                singleLine = false,
                minLines = 5,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                editing?.let { note ->
                    StudioDangerButton(
                        label = "Delete",
                        icon = StudioIcons.Trash,
                        compact = true,
                        onClick = {
                            onDeleteScript(note.id)
                            editing = null
                            isCreating = false
                        },
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                StudioGhostButton(
                    label = "Back",
                    compact = true,
                    onClick = {
                        editing = null
                        isCreating = false
                    },
                )
                StudioPrimaryButton(
                    label = "Save",
                    icon = StudioIcons.Check,
                    onClick = {
                        onSaveScript(title, kind, body, editing?.id)
                        editing = null
                        isCreating = false
                    },
                )
            }
        } else {
            StudioPrimaryButton(
                label = "New Script / Note",
                icon = StudioIcons.Plus,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    title = ""
                    kind = "script"
                    body = ""
                    isCreating = true
                },
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (project.scripts.isEmpty()) {
                Text(
                    "No scripts or AI notes yet. Save scripts, captions, or voiceover drafts locally in this project.",
                    fontSize = 12.5.sp,
                    color = palette.mut,
                    lineHeight = 18.sp,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    project.scripts.forEach { note ->
                        Surface(
                            onClick = {
                                editing = note
                                title = note.title
                                kind = note.kind
                                body = note.body
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = palette.optionBg,
                            border = BorderStroke(1.dp, palette.line),
                        ) {
                            Column(modifier = Modifier.padding(11.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(note.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.txt, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(note.kind.uppercase(), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.acc)
                                }
                                if (note.body.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(note.body, fontSize = 11.5.sp, color = palette.mut, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
private fun ExportSummaryModal(
    project: VideoProject,
    onDismiss: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val totalSec = (project.durationMs.coerceAtLeast(5000L)) / 1000.0
    StudioModalShell(title = "Export Project", onDismiss = onDismiss) {
        Text(
            text = "${project.title} · ${project.aspectRatio} · ${String.format(Locale.US, "%.1f", totalSec)}s · ${project.clips.size} clip(s)",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = palette.txt,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Timeline data, scripts, and chat history are saved locally on this device. Native MP4 rendering pipeline can be connected here in the next build step.",
            fontSize = 12.5.sp,
            color = palette.mut,
            lineHeight = 19.sp,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            StudioPrimaryButton(label = "Close", onClick = onDismiss)
        }
    }
}
