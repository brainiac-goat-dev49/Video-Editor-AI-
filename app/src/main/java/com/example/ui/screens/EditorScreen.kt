package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import com.example.data.VideoProject
import com.example.ui.components.RenameProjectModal
import com.example.ui.components.StudioIcons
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
@OptIn(ExperimentalLayoutApi::class)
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
    val imeVisible = WindowInsets.isImeVisible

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
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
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
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .then(
                            if (imeVisible) {
                                Modifier.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                            } else {
                                Modifier
                            },
                        ),
                ) {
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

                // Exact #wsMobileTabsEl (Chat | Editor) — collapsed while IME keyboard is active so chat input stays flush above keyboard
                if (!imeVisible) {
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
    }

    if (showRenameModal) {
        RenameProjectModal(
            currentName = project.title,
            onRename = { viewModel.renameProject(project.id, it) },
            onDismiss = { showRenameModal = false },
        )
    }

    if (showScriptsModal) {
        ScriptsAndNotesPage(
            viewModel = viewModel,
            project = project,
            onClose = { showScriptsModal = false },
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
