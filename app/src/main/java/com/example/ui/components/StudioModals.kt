package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ProjectSort
import com.example.data.VideoProject
import com.example.ui.theme.AccentGradient
import com.example.ui.theme.LocalStudioPalette

@Composable
fun StudioModalShell(
    title: String,
    showCloseX: Boolean = true,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = LocalStudioPalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            val modalMaxH = (maxHeight * 0.9f).coerceIn(240.dp, 600.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.verticalGradient(listOf(palette.modalBgTop, palette.modalBgBot)))
                    .border(1.dp, palette.line2, RoundedCornerShape(20.dp))
                    .padding(18.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = modalMaxH)
                        .verticalScroll(rememberScrollState()),
                ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.txt,
                    )
                    if (showCloseX) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = StudioIcons.X,
                                contentDescription = "Close",
                                tint = palette.mut,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                    content()
                }
            }
        }
    }
}

@Composable
fun StudioInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    isMonospace: Boolean = false,
) {
    val palette = LocalStudioPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.inputBg)
            .border(1.dp, palette.line, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                color = palette.mut,
                fontSize = if (isMonospace) 13.sp else 14.sp,
                fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
                maxLines = if (singleLine) 1 else maxLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            visualTransformation = visualTransformation,
            textStyle = TextStyle(
                color = palette.txt,
                fontSize = if (isMonospace) 13.sp else 14.sp,
                lineHeight = 20.sp,
                fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
            ),
            cursorBrush = SolidColor(palette.acc),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun StudioPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(13.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(AccentGradient), alpha = if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun StudioGhostButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    compact: Boolean = false,
) {
    val palette = LocalStudioPalette.current
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(if (compact) 11.dp else 13.dp),
        color = if (palette.isLight) Color.White else Color(0xB3162040),
        border = BorderStroke(1.dp, palette.line),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 12.dp else 16.dp,
                vertical = if (compact) 8.dp else 11.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.txt,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                color = palette.txt,
                fontSize = if (compact) 12.sp else 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun StudioDangerButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    compact: Boolean = false,
) {
    val palette = LocalStudioPalette.current
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(if (compact) 11.dp else 13.dp),
        color = palette.dangerBg,
        border = BorderStroke(1.dp, palette.dangerBorder),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 12.dp else 16.dp,
                vertical = if (compact) 8.dp else 11.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.dangerText,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                color = palette.dangerText,
                fontSize = if (compact) 12.sp else 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun NewProjectModal(
    defaultName: String,
    folders: List<String>,
    initialFolder: String,
    onAddFolder: (String) -> Unit,
    onCreate: (name: String, folder: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    var name by remember { mutableStateOf(defaultName) }
    var selectedFolder by remember { mutableStateOf(initialFolder.ifBlank { folders.firstOrNull() ?: "General" }) }
    var newFolderInput by remember { mutableStateOf("") }

    // Mirrors newProject() modal in app.js (noX: true)
    StudioModalShell(title = "New project", showCloseX = false, onDismiss = onDismiss) {
        Text(
            text = "Project name",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.mut,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        StudioInputField(
            value = name,
            onValueChange = { name = it },
            placeholder = "Project name",
            modifier = Modifier.testTag("new_project_name_input"),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "FOLDER",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.mut,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(bottom = 6.dp),
        )

        // 2-column .folderGrid
        folders.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { folder ->
                    val isSel = selectedFolder == folder
                    FolderOptionCard(
                        label = folder,
                        selected = isSel,
                        onClick = { selectedFolder = folder },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // New folder inline row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StudioInputField(
                value = newFolderInput,
                onValueChange = { newFolderInput = it },
                placeholder = "New folder...",
                modifier = Modifier.weight(1f),
            )
            StudioGhostButton(
                label = "Add",
                compact = true,
                onClick = {
                    val clean = newFolderInput.trim()
                    if (clean.isNotEmpty()) {
                        onAddFolder(clean)
                        selectedFolder = clean
                        newFolderInput = ""
                    }
                },
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StudioGhostButton(
                label = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.testTag("new_project_cancel_btn"),
            )
            Spacer(modifier = Modifier.width(8.dp))
            StudioPrimaryButton(
                label = "Create",
                icon = StudioIcons.Plus,
                onClick = { onCreate(name.trim().ifEmpty { "Untitled" }, selectedFolder) },
                modifier = Modifier.testTag("new_project_create_btn"),
            )
        }
    }
}

@Composable
private fun FolderOptionCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) palette.acc.copy(alpha = 0.16f) else palette.optionBg,
        border = BorderStroke(1.dp, if (selected) palette.acc else palette.line),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = StudioIcons.Folder,
                contentDescription = null,
                tint = palette.txt,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.txt,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun FilterModal(
    folders: List<String>,
    projects: List<VideoProject>,
    currentFilter: String,
    currentSort: ProjectSort,
    onReset: () -> Unit,
    onApply: (folder: String, sort: ProjectSort) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    var selFolder by remember { mutableStateOf(currentFilter) }
    var selSort by remember { mutableStateOf(currentSort) }
    val activeProjects = remember(projects) { projects.filter { !it.trashed } }

    val options = remember(folders, activeProjects) {
        listOf("" to "All (${activeProjects.size})") + folders.map { f ->
            f to "$f · ${activeProjects.count { it.folder == f }}"
        }
    }

    StudioModalShell(title = "Filters", onDismiss = onDismiss) {
        Text(
            text = "FOLDER",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.mut,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        options.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { (value, display) ->
                    FolderOptionCard(
                        label = display,
                        selected = selFolder == value,
                        onClick = { selFolder = value },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "SORT",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.mut,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ProjectSort.entries.forEach { sort ->
                val isSel = selSort == sort
                Surface(
                    onClick = { selSort = sort },
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSel) palette.sortPillSelectedBg else palette.sortPillBg,
                    border = BorderStroke(
                        1.dp,
                        if (isSel) palette.sortPillSelectedBg else palette.line,
                    ),
                ) {
                    Text(
                        text = sort.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSel) palette.sortPillSelectedTxt else palette.mut,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            StudioGhostButton(
                label = "Reset",
                onClick = {
                    onReset()
                    onDismiss()
                },
            )
            Spacer(modifier = Modifier.width(8.dp))
            StudioPrimaryButton(
                label = "Apply",
                icon = StudioIcons.Check,
                onClick = {
                    onApply(selFolder, selSort)
                    onDismiss()
                },
            )
        }
    }
}

@Composable
fun VideoGeneratorModal(
    onGenerate: (title: String, prompt: String, aspect: String, duration: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    var title by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var aspect by remember { mutableStateOf("16:9") }
    var duration by remember { mutableStateOf("30s") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val aspects = listOf("16:9" to "16:9 Wide", "9:16" to "9:16 Reels", "1:1" to "1:1 Square", "4:5" to "4:5 Feed")
    val durations = listOf("15s" to "~15s Short", "30s" to "~30s Reel", "60s" to "~60s Clip", "auto" to "Auto")

    StudioModalShell(title = "Video Generator", onDismiss = onDismiss) {
        Text(
            text = "Project Title (optional)",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.mut,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        StudioInputField(
            value = title,
            onValueChange = { title = it },
            placeholder = "e.g. Product Launch Teaser",
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Video Prompt & Creative Direction",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.mut,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        StudioInputField(
            value = prompt,
            onValueChange = {
                prompt = it
                validationError = null
            },
            placeholder = "Describe your video concept, scenes, pacing, voiceover tone, music mood, and edits you want the AI Director to build...",
            singleLine = false,
            minLines = 4,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Aspect Ratio",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.mut,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            aspects.forEach { (valKey, label) ->
                val isSel = aspect == valKey
                Surface(
                    onClick = { aspect = valKey },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSel) palette.acc.copy(alpha = 0.2f) else palette.optionBg,
                    border = BorderStroke(1.dp, if (isSel) palette.acc else palette.line),
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSel) palette.txt else palette.mut,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Target Duration",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.mut,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            durations.forEach { (valKey, label) ->
                val isSel = duration == valKey
                Surface(
                    onClick = { duration = valKey },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSel) palette.acc.copy(alpha = 0.2f) else palette.optionBg,
                    border = BorderStroke(1.dp, if (isSel) palette.acc else palette.line),
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSel) palette.txt else palette.mut,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    )
                }
            }
        }
        if (validationError != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = validationError.orEmpty(),
                fontSize = 12.sp,
                color = palette.danger,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            StudioGhostButton(label = "Cancel", onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            StudioPrimaryButton(
                label = "Generate in Workspace",
                icon = StudioIcons.Spark,
                onClick = {
                    val trimmedPrompt = prompt.trim()
                    if (trimmedPrompt.isEmpty() && title.trim().isEmpty()) {
                        validationError = "Enter a prompt or title to start"
                    } else {
                        val finalTitle = title.trim().ifEmpty { trimmedPrompt.take(38) }
                        onGenerate(finalTitle, trimmedPrompt, aspect, duration)
                    }
                },
            )
        }
    }
}

@Composable
fun RenameProjectModal(
    currentName: String,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit,
    title: String = "Rename project",
) {
    val palette = LocalStudioPalette.current
    var name by remember { mutableStateOf(currentName) }
    StudioModalShell(title = title, onDismiss = onDismiss) {
        Text(
            text = "Name",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.mut,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        StudioInputField(value = name, onValueChange = { name = it }, placeholder = "Name")
        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            StudioGhostButton(label = "Cancel", onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            StudioPrimaryButton(
                label = "Rename",
                onClick = {
                    onRename(name.trim().ifEmpty { currentName })
                    onDismiss()
                },
            )
        }
    }
}

@Composable
fun ConfirmActionModal(
    title: String,
    message: String,
    confirmLabel: String,
    isDanger: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    StudioModalShell(title = title, onDismiss = onDismiss) {
        Text(
            text = message,
            fontSize = 13.sp,
            color = palette.mut,
            lineHeight = 20.sp,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            StudioGhostButton(label = "Cancel", onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            if (isDanger) {
                Button(
                    onClick = {
                        onConfirm()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.danger,
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                ) {
                    Text(confirmLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                StudioPrimaryButton(
                    label = confirmLabel,
                    onClick = {
                        onConfirm()
                        onDismiss()
                    },
                )
            }
        }
    }
}
