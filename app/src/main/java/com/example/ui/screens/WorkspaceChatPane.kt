package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChatMessage
import com.example.data.ChatRole
import com.example.data.IMAGE_MODEL_OPTIONS
import com.example.data.ProjectAiOverride
import com.example.data.TEXT_MODELS
import com.example.data.TTS_MODEL_OPTIONS
import com.example.data.TrackType
import com.example.data.VOICE_PERSONA_OPTIONS
import com.example.data.VideoProject
import com.example.ui.components.StudioGhostButton
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioInputField
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.UrlImportModal
import com.example.ui.theme.AccentGradient
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceChatPane(
    viewModel: EditorViewModel,
    project: VideoProject,
    onBack: () -> Unit,
    onRenameClick: () -> Unit,
    onOpenScripts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    val isGenerating by viewModel.isChatGenerating.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val geminiStatus by viewModel.geminiStatus.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var showSettingsPop by remember { mutableStateOf(false) }
    var showUrlModal by remember { mutableStateOf(false) }

    val effAi = viewModel.effectiveAiConfigForCurrentProject()
    val confirmOn = effAi.confirmManual

    // Zero-permission Android Photo Picker cached locally for offline playback
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.cacheAndAddLocalClip(
                trackType = TrackType.VIDEO,
                name = "Image clip",
                durationMs = 4000L,
                colorHex = "#4f46e5",
                sourceUri = uri.toString(),
            )
        }
    }
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.cacheAndAddLocalClip(
                trackType = TrackType.VIDEO,
                name = "Video clip",
                durationMs = 6000L,
                colorHex = "#2563eb",
                sourceUri = uri.toString(),
            )
        }
    }

    LaunchedEffect(project.messages.size) {
        if (project.messages.isNotEmpty()) {
            listState.animateScrollToItem(project.messages.lastIndex)
        }
    }

    val paneBg = if (palette.isLight) Color.White else Color(0xCC0A0F24)
    val headerBrush = if (palette.isLight) {
        Brush.verticalGradient(listOf(Color.White, Color.White))
    } else {
        Brush.verticalGradient(listOf(Color(0xF51E1B4B), Color(0xF0090D1E)))
    }
    val headerBorder = if (palette.isLight) Color(0x1A0F172A) else Color(0x52A855F7)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(paneBg)
            .imePadding(),
    ) {
        // .chatPaneHeader
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBrush)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("ws_back_btn")) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (palette.isLight) Color(0xFFF1F5F9) else Color(0x14FFFFFF))
                        .border(1.dp, palette.line, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(StudioIcons.Back, contentDescription = "Back to Home", tint = palette.txt, modifier = Modifier.size(16.dp))
                }
            }
            // .wsAvatar
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFA855F7), Color(0xFF6366F1)))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = project.title.firstOrNull()?.uppercaseChar()?.toString() ?: "V",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                )
            }
            // .projNameBtn
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onRenameClick)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = project.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.txt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(StudioIcons.Edit, contentDescription = "Rename", tint = palette.mut, modifier = Modifier.size(13.dp))
            }
            // .aiDot
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xB30E1430))
                    .border(1.dp, palette.line, RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isGenerating -> Color(0xFFF59E0B)
                                !isOnline -> Color(0xFFF97316)
                                else -> Color(0xFF22C55E)
                            },
                        ),
                )
                Text(
                    text = when {
                        isGenerating -> "Thinking"
                        !isOnline -> "Offline"
                        else -> "Ready"
                    },
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (!isOnline) Color(0xFFFDBA74) else palette.mut,
                )
            }
            // Scripts button (#scriptsBtn)
            Box {
                IconButton(onClick = onOpenScripts, modifier = Modifier.testTag("ws_scripts_btn")) {
                    Icon(StudioIcons.Script, contentDescription = "Scripts & AI notes", tint = palette.txt, modifier = Modifier.size(18.dp))
                }
                if (project.scripts.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-6).dp, y = 6.dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(palette.acc),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = project.scripts.size.coerceAtMost(9).toString(),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            // Clear chat button (#clearChatBtn)
            IconButton(
                onClick = { viewModel.clearCurrentChat() },
                modifier = Modifier.testTag("ws_clear_chat_btn"),
            ) {
                Icon(StudioIcons.Trash, contentDescription = "Clear chat", tint = palette.mut, modifier = Modifier.size(17.dp))
            }
        }
        HorizontalDivider(thickness = 1.dp, color = headerBorder)

        // #messagesEl
        if (project.messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0x550F172A))
                        .border(1.dp, palette.line, RoundedCornerShape(18.dp))
                        .padding(20.dp),
                ) {
                    Icon(StudioIcons.Spark, contentDescription = null, tint = palette.acc, modifier = Modifier.size(26.dp))
                    Text(
                        text = "Ask AI to plan your video, write scripts, captions, voiceover narration, or edit ideas using your own Gemini API key.",
                        fontSize = 13.sp,
                        color = palette.mut,
                        textAlign = TextAlign.Center,
                        lineHeight = 19.sp,
                    )
                    Text(
                        text = "Folder: ${project.folder} · ${project.aspectRatio}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.acc,
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(project.messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        onCopy = {
                            clipboard.setText(AnnotatedString(msg.text))
                            viewModel.showToast("Copied message")
                        },
                        onOpenSource = { url ->
                            runCatching { uriHandler.openUri(url) }
                        },
                    )
                }
            }
        }

        // #chatDockEl
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (palette.isLight) Color(0xFFF1F5F9) else Color(0xE6080C1C)),
        ) {
            HorizontalDivider(thickness = 1.dp, color = palette.line)

            // Expandable #chatSettingsPopEl
            AnimatedVisibility(
                visible = showSettingsPop,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                ChatSettingsPopover(
                    viewModel = viewModel,
                    geminiStatus = geminiStatus,
                    onClose = { showSettingsPop = false },
                )
            }

            // #inputBarEl
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            ) {
                StudioInputField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = "Ask AI to plan, script, caption, voiceover, or polish your video...",
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.testTag("ws_chat_input"),
                )

                // .toolRow
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // .attachGroup
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (palette.isLight) Color.White else Color(0x66020617))
                                .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    imagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                            ) {
                                Icon(StudioIcons.Image, contentDescription = "Attach image", tint = palette.txt, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    videoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                                    )
                                },
                            ) {
                                Icon(StudioIcons.Film, contentDescription = "Attach video", tint = palette.txt, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    viewModel.addClipToCurrentProject(
                                        trackType = TrackType.AUDIO,
                                        name = "Voiceover cue",
                                        durationMs = 4000L,
                                        colorHex = "#0891b2",
                                    )
                                    viewModel.showToast("Added audio track cue")
                                },
                            ) {
                                Icon(StudioIcons.Mic, contentDescription = "Add audio cue", tint = palette.txt, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = onOpenScripts) {
                                Icon(StudioIcons.File, contentDescription = "Scripts & notes", tint = palette.txt, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { showUrlModal = true },
                                modifier = Modifier.testTag("ws_link_btn"),
                            ) {
                                Icon(StudioIcons.Link, contentDescription = "YouTube & Web Scraper", tint = palette.acc, modifier = Modifier.size(16.dp))
                            }
                        }

                        // Web search toggle pill
                        TogglePillButton(
                            icon = StudioIcons.Globe,
                            label = if (project.webSearch) "Web on" else "Web off",
                            active = project.webSearch,
                            onClick = { viewModel.toggleProjectWebSearch() },
                        )

                        // Confirm manual toggle pill
                        TogglePillButton(
                            icon = StudioIcons.Check,
                            label = if (confirmOn) "Confirm edits" else "Auto edit",
                            active = confirmOn,
                            onClick = { viewModel.toggleProjectConfirmManual() },
                        )

                        // Chat AI settings popover toggle
                        IconButton(
                            onClick = {
                                showSettingsPop = !showSettingsPop
                                if (showSettingsPop) {
                                    viewModel.checkGeminiStatus(effAi.apiKey, effAi.model)
                                }
                            },
                            modifier = Modifier.testTag("ws_chat_settings_btn"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (showSettingsPop) palette.acc.copy(alpha = 0.2f) else Color.Transparent)
                                    .border(1.dp, if (showSettingsPop) palette.acc else palette.line, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(StudioIcons.Sliders, contentDescription = "Chat AI settings", tint = palette.txt, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // .sendFab (Send / Stop)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isGenerating) {
                                    Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFDC2626)))
                                } else {
                                    Brush.linearGradient(AccentGradient)
                                },
                            )
                            .clickable {
                                if (isGenerating) {
                                    viewModel.stopChatGeneration()
                                } else if (inputText.isNotBlank()) {
                                    val msg = inputText
                                    inputText = ""
                                    viewModel.sendChatMessage(msg)
                                }
                            }
                            .testTag("ws_send_btn"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isGenerating) StudioIcons.X else StudioIcons.Send,
                            contentDescription = if (isGenerating) "Stop" else "Send",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    if (showUrlModal) {
        UrlImportModal(
            isOnline = isOnline,
            onAttachTextToChat = { title, url, content ->
                viewModel.addScrapedContextToChat(title, url, content)
            },
            onAddMediaToTimeline = { name, kind, localUri, durMs ->
                viewModel.addImportedWebMediaClip(name, kind, localUri, durMs)
            },
            onShowToast = { viewModel.showToast(it) },
            onDismiss = { showUrlModal = false },
        )
    }
}

@Composable
private fun TogglePillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val bg = when {
        active && palette.isLight -> Color(0x296366F1)
        active -> Color(0x336366F1)
        palette.isLight -> Color.White
        else -> Color(0x59020617)
    }
    val txtColor = when {
        active && palette.isLight -> Color(0xFF4338CA)
        active -> Color.White
        else -> palette.mut
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, if (active) Color(0x996366F1) else palette.line),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = null, tint = txtColor, modifier = Modifier.size(13.dp))
            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = txtColor, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    onCopy: () -> Unit,
    onOpenSource: (String) -> Unit,
) {
    val palette = LocalStudioPalette.current
    val isUser = message.role == ChatRole.USER
    val timeStr = remember(message.timestamp) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(message.timestamp))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    when {
                        isUser -> Brush.linearGradient(AccentGradient)
                        message.error -> Brush.linearGradient(listOf(Color(0x26EF4444), Color(0x1AEF4444)))
                        palette.isLight -> Brush.linearGradient(listOf(Color(0xFFF8FAFC), Color(0xFFF1F5F9)))
                        else -> Brush.linearGradient(listOf(Color(0xFF111834), Color(0xFF0D142B)))
                    },
                )
                .border(
                    width = 1.dp,
                    color = when {
                        isUser -> Color.Transparent
                        message.error -> Color(0x73EF4444)
                        else -> palette.line
                    },
                    shape = RoundedCornerShape(16.dp),
                )
                .padding(horizontal = 13.dp, vertical = 10.dp),
        ) {
            if (!isUser && message.seconds > 0f) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(bottom = 5.dp),
                ) {
                    Icon(StudioIcons.Spark, contentDescription = null, tint = palette.acc, modifier = Modifier.size(12.dp))
                    Text(
                        text = if (message.error) "API Error" else "Gemini response",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (message.error) palette.dangerText else palette.mut,
                    )
                    Text(
                        text = "${"%.1f".format(message.seconds)}s",
                        fontSize = 10.sp,
                        color = palette.mut,
                    )
                }
            }
            Text(
                text = message.text,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = when {
                    isUser -> Color.White
                    message.error -> palette.dangerText
                    else -> palette.txt
                },
            )
            if (message.sources.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    message.sources.take(6).forEach { src ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.acc.copy(alpha = 0.14f))
                                .clickable { onOpenSource(src.url) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(StudioIcons.Globe, contentDescription = "Open source", tint = palette.acc, modifier = Modifier.size(10.dp))
                            Text(src.title, fontSize = 10.sp, color = palette.txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = timeStr,
                    fontSize = 10.sp,
                    color = if (isUser) Color.White.copy(alpha = 0.78f) else palette.mut,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onCopy)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        StudioIcons.Copy,
                        contentDescription = "Copy",
                        tint = if (isUser) Color.White.copy(alpha = 0.85f) else palette.mut,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = "Copy",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isUser) Color.White.copy(alpha = 0.85f) else palette.mut,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatSettingsPopover(
    viewModel: EditorViewModel,
    geminiStatus: com.example.data.GeminiConnectionStatus,
    onClose: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val eff = viewModel.effectiveAiConfigForCurrentProject()

    var keyDraft by remember { mutableStateOf(eff.apiKey) }
    var showKey by remember { mutableStateOf(false) }
    var modelDraft by remember { mutableStateOf(eff.model) }
    var imageDraft by remember { mutableStateOf(eff.imageModel) }
    var ttsDraft by remember { mutableStateOf(eff.ttsModel) }
    var voiceDraft by remember { mutableStateOf(eff.voice) }
    var tokensDraft by remember { mutableIntStateOf(eff.maxTokens) }
    var tempDraft by remember { mutableFloatStateOf(eff.temperature) }
    var confirmDraft by remember { mutableStateOf(eff.confirmManual) }
    var sysDraft by remember { mutableStateOf(eff.systemInstruction) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .background(if (palette.isLight) Color.White else Color(0xFF0D132A))
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(StudioIcons.Sliders, contentDescription = null, tint = palette.acc, modifier = Modifier.size(15.dp))
                Text("Chat AI & Model Defaults", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.txt)
            }
            IconButton(onClick = onClose) {
                Icon(StudioIcons.X, contentDescription = "Close", tint = palette.mut, modifier = Modifier.size(16.dp))
            }
        }

        Text("GEMINI API KEY — BYOK OVERRIDE", fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = palette.mut)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            StudioInputField(
                value = keyDraft,
                onValueChange = { keyDraft = it },
                placeholder = "AIza... — stored locally",
                isMonospace = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                modifier = Modifier.weight(1f),
            )
            StudioGhostButton(label = if (showKey) "Hide" else "Show", compact = true, onClick = { showKey = !showKey })
        }

        GeminiStatusBadge(status = geminiStatus)

        Text("TEXT & MULTIMODAL MODEL", fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = palette.mut)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TEXT_MODELS.forEach { option ->
                AiModelCard(
                    option = option,
                    selected = modelDraft == option.id,
                    onClick = { modelDraft = option.id },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        StudioCustomDropdown(label = "Image model", items = IMAGE_MODEL_OPTIONS, selectedValue = imageDraft, onSelect = { imageDraft = it })
        StudioCustomDropdown(label = "TTS model", items = TTS_MODEL_OPTIONS, selectedValue = ttsDraft, onSelect = { ttsDraft = it })
        StudioCustomDropdown(label = "Voice", items = VOICE_PERSONA_OPTIONS, selectedValue = voiceDraft, onSelect = { voiceDraft = it })

        Text("Max tokens: $tokensDraft", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.mut)
        Slider(
            value = tokensDraft.toFloat(),
            onValueChange = { tokensDraft = ((it.toInt() + 64) / 128 * 128).coerceIn(128, 8192) },
            valueRange = 128f..8192f,
            colors = SliderDefaults.colors(thumbColor = palette.acc, activeTrackColor = palette.acc),
        )

        Text("Temperature: ${"%.1f".format(tempDraft)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.mut)
        Slider(
            value = tempDraft,
            onValueChange = { tempDraft = ((it * 10).toInt() / 10f).coerceIn(0f, 1.5f) },
            valueRange = 0f..1.5f,
            colors = SliderDefaults.colors(thumbColor = palette.acc, activeTrackColor = palette.acc),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { confirmDraft = !confirmDraft },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = confirmDraft,
                onCheckedChange = { confirmDraft = it },
                colors = CheckboxDefaults.colors(checkedColor = palette.acc),
            )
            Text("Confirm every AI timeline change manually", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.txt)
        }

        Text("System instruction", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.mut)
        StudioInputField(value = sysDraft, onValueChange = { sysDraft = it }, placeholder = "System instruction...", singleLine = false, minLines = 2)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StudioPrimaryButton(
                label = "Save chat settings",
                icon = StudioIcons.Check,
                onClick = {
                    viewModel.saveProjectAiOverride(
                        ProjectAiOverride(
                            model = modelDraft,
                            imageModel = imageDraft,
                            ttsModel = ttsDraft,
                            voice = voiceDraft,
                            maxTokens = tokensDraft,
                            temperature = tempDraft,
                            confirmManual = confirmDraft,
                            systemInstruction = sysDraft,
                            apiKey = keyDraft.trim().ifEmpty { null },
                        ),
                    )
                    onClose()
                },
            )
            StudioGhostButton(
                label = "Reset to Defaults",
                icon = StudioIcons.Regen,
                compact = true,
                onClick = {
                    viewModel.saveProjectAiOverride(null)
                    onClose()
                },
            )
        }
    }
    HorizontalDivider(thickness = 1.dp, color = palette.line)
}
