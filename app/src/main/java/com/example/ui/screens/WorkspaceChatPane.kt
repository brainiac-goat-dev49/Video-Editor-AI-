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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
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
import com.example.data.ChatArtifact
import com.example.data.ChatAttachment
import com.example.data.ChatBlockKind
import com.example.data.ChatContinuationState
import com.example.data.ChatMessage
import com.example.data.ChatPollQuestion
import com.example.data.ChatPollState
import com.example.data.ChatRole
import com.example.data.ChatTimelineBlock
import com.example.data.ChatToolChip
import com.example.data.DownloadMediaMode
import com.example.data.IMAGE_MODEL_OPTIONS
import com.example.data.ProjectAiOverride
import com.example.data.StudioRuntime
import com.example.data.TEXT_MODELS
import com.example.data.TTS_MODEL_OPTIONS
import com.example.data.TrackType
import com.example.data.VideoProject
import com.example.ui.components.ChatMarkdownText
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
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceChatPane(
    viewModel: EditorViewModel,
    project: VideoProject,
    onBack: () -> Unit,
    onRenameClick: () -> Unit,
    onOpenScripts: () -> Unit,
    isChatVisible: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    val generatingIds by viewModel.generatingProjectIds.collectAsStateWithLifecycle()
    val isGenerating = project.id in generatingIds
    val otherBackgroundCount = (generatingIds - project.id).size
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val geminiStatus by viewModel.geminiStatus.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var showSettingsPop by remember { mutableStateOf(false) }
    var showUrlModal by remember { mutableStateOf(false) }
    var urlPrefillUrl by remember { mutableStateOf("") }
    var urlPrefillMode by remember { mutableStateOf<DownloadMediaMode?>(null) }
    val thinkExpandedMap = remember(project.id) { mutableStateMapOf<String, Boolean>() }

    val openDownloaderEvt by StudioRuntime.openSocialDownloaderEvent.collectAsStateWithLifecycle()
    LaunchedEffect(openDownloaderEvt, project.id) {
        val evt = openDownloaderEvt
        if (evt != null && evt.first == project.id) {
            urlPrefillUrl = evt.second
            urlPrefillMode = if (evt.third == "audio") DownloadMediaMode.AUDIO else DownloadMediaMode.VIDEO
            showUrlModal = true
            StudioRuntime.clearOpenSocialDownloaderEvent()
        }
    }

    DisposableEffect(project.id, isChatVisible) {
        viewModel.setViewedChatProject(if (isChatVisible) project.id else null)
        onDispose {
            viewModel.setViewedChatProject(null)
        }
    }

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

    val imeVisible = WindowInsets.isImeVisible
    val lastMsg = project.messages.lastOrNull()

    LaunchedEffect(
        project.messages.size,
        lastMsg?.isStreaming,
        lastMsg?.text?.length,
        lastMsg?.blocks?.size,
        lastMsg?.blocks?.lastOrNull()?.content?.length,
        lastMsg?.tools?.size,
    ) {
        if (project.messages.isNotEmpty()) {
            listState.animateScrollToItem(project.messages.lastIndex)
        }
    }
    LaunchedEffect(imeVisible) {
        if (imeVisible && project.messages.isNotEmpty()) {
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
            .background(paneBg),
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
                        isGenerating -> "Working"
                        otherBackgroundCount > 0 -> "$otherBackgroundCount BG"
                        !isOnline -> "Offline"
                        else -> "Ready"
                    },
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        isGenerating -> Color(0xFFF59E0B)
                        otherBackgroundCount > 0 -> palette.acc
                        !isOnline -> Color(0xFFFDBA74)
                        else -> palette.mut
                    },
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

        val plan = project.aiPlanState
        if (plan != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (palette.isLight) Color(0xFFFAF5FF) else Color(0x33A855F7),
                border = BorderStroke(1.dp, if (palette.isLight) Color(0xFFE9D5FF) else Color(0x66A855F7)),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(StudioIcons.Spark, contentDescription = null, tint = palette.acc, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "AI Plan: ${plan.goal}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = palette.txt,
                            modifier = Modifier.weight(1f),
                        )
                        if (plan.isRunning) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = palette.acc.copy(alpha = 0.15f),
                            ) {
                                Text(
                                    text = "IN PROGRESS",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.acc,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.15f),
                            ) {
                                Text(
                                    text = "COMPLETED",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    plan.steps.forEachIndexed { sIdx, step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (step.status) {
                                            "done" -> Color(0xFF10B981)
                                            "in_progress" -> palette.acc
                                            "failed" -> Color(0xFFEF4444)
                                            else -> palette.line
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = when (step.status) {
                                        "done" -> "✓"
                                        "in_progress" -> "▶"
                                        "failed" -> "✕"
                                        else -> "${sIdx + 1}"
                                    },
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = step.title,
                                fontSize = 12.sp,
                                fontWeight = if (step.status == "in_progress") FontWeight.Bold else FontWeight.Normal,
                                color = if (step.status == "done") palette.mut else palette.txt,
                                modifier = Modifier.weight(1f),
                            )
                            if (step.detail.isNotBlank()) {
                                Text(
                                    text = step.detail,
                                    fontSize = 11.sp,
                                    color = palette.mut,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StudioGhostButton(
                            label = "Clear Plan",
                            onClick = {
                                StudioRuntime.updateProjectById(project.id) { it.copy(aiPlanState = null) }
                            },
                        )
                    }
                }
            }
        }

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
            val lastAiIndex = remember(project.messages) {
                project.messages.indexOfLast { it.role == ChatRole.AI }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(project.messages, key = { _, m -> m.id }) { idx, msg ->
                    ChatMessageBubble(
                        message = msg,
                        isLastAi = !isGenerating && msg.role == ChatRole.AI && idx == lastAiIndex,
                        thinkExpanded = thinkExpandedMap[msg.id] ?: false,
                        onToggleThink = {
                            val cur = thinkExpandedMap[msg.id] ?: false
                            thinkExpandedMap[msg.id] = !cur
                        },
                        onStopGenerating = {
                            viewModel.stopChatGeneration()
                        },
                        onSubmitPoll = { updatedQuestions, summary ->
                            viewModel.submitMultiPollAnswers(msg.id, updatedQuestions, summary)
                        },
                        onCopy = {
                            clipboard.setText(AnnotatedString(msg.text))
                            viewModel.showToast("Copied message")
                        },
                        onRegenerate = {
                            viewModel.regenerateLastAiMessage()
                        },
                        onContinue = {
                            viewModel.continueAiMessage(msg.id)
                        },
                        onOpenSource = { url ->
                            runCatching { uriHandler.openUri(url) }
                        },
                        onOpenAttachment = { att ->
                            att.uri?.takeIf { it.startsWith("http", ignoreCase = true) }?.let { url ->
                                runCatching { uriHandler.openUri(url) }
                            }
                        },
                        onAddArtifactToTimeline = { art ->
                            val track = runCatching { TrackType.valueOf(art.trackType.uppercase()) }
                                .getOrDefault(TrackType.VIDEO)
                            val colorHex = when (track) {
                                TrackType.AUDIO -> "#0f766e"
                                TrackType.TEXT -> "#9333ea"
                                TrackType.EFFECT -> "#7c3aed"
                                TrackType.FILTER -> "#0284c7"
                                TrackType.OVERLAY -> "#db2777"
                                TrackType.VIDEO -> "#4f46e5"
                            }
                            viewModel.addClipToCurrentProject(
                                trackType = track,
                                name = art.title.ifBlank { "AI Clip" },
                                durationMs = art.durationMs.coerceAtLeast(1500L),
                                colorHex = colorHex,
                                textContent = if (track == TrackType.TEXT) art.summary.ifBlank { art.title } else null,
                            )
                            viewModel.showToast("Added \"${art.title}\" to timeline")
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
                    minLines = 1,
                    maxLines = 4,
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
                                onClick = {
                                    urlPrefillUrl = ""
                                    urlPrefillMode = null
                                    showUrlModal = true
                                },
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
            onDismiss = {
                showUrlModal = false
                urlPrefillUrl = ""
                urlPrefillMode = null
            },
            initialUrl = urlPrefillUrl,
            initialMode = urlPrefillMode,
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
    isLastAi: Boolean,
    thinkExpanded: Boolean,
    onToggleThink: () -> Unit,
    onStopGenerating: () -> Unit,
    onSubmitPoll: (updatedQuestions: List<ChatPollQuestion>, summaryText: String) -> Unit,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onContinue: () -> Unit,
    onOpenSource: (String) -> Unit,
    onOpenAttachment: (ChatAttachment) -> Unit,
    onAddArtifactToTimeline: (ChatArtifact) -> Unit,
) {
    val palette = LocalStudioPalette.current
    val isUser = message.role == ChatRole.USER
    val timeStr = remember(message.timestamp) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(message.timestamp))
    }
    var liveElapsedSec by remember(message.id, message.isStreaming) {
        mutableFloatStateOf(message.seconds)
    }
    LaunchedEffect(message.id, message.isStreaming, message.timestamp) {
        if (message.isStreaming) {
            while (true) {
                liveElapsedSec = ((System.currentTimeMillis() - message.timestamp).coerceAtLeast(0L)) / 1000f
                delay(150L)
            }
        } else {
            liveElapsedSec = message.seconds
        }
    }

    val bubbleShape = if (isUser) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 8.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 8.dp, bottomEnd = 18.dp)
    }

    // .msgRow
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        // .avatar for AI messages
        if (!isUser) {
            Box(
                modifier = Modifier
                    .padding(end = 8.dp, bottom = 2.dp)
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(AccentGradient)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = StudioIcons.Spark,
                    contentDescription = "AI assistant",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth(if (isUser) 0.84f else 0.94f)
                .clip(bubbleShape)
                .clipToBounds()
                .background(
                    when {
                        isUser -> Brush.linearGradient(AccentGradient)
                        message.error -> Brush.linearGradient(listOf(Color(0x26EF4444), Color(0x1AEF4444)))
                        palette.isLight -> Brush.linearGradient(listOf(Color(0xFFF8FAFC), Color(0xFFF1F5F9)))
                        else -> Brush.linearGradient(listOf(Color(0xEB131B3A), Color(0xEB0E1430)))
                    },
                )
                .border(
                    width = 1.dp,
                    color = when {
                        isUser -> Color.Transparent
                        message.error -> Color(0x73EF4444)
                        message.isStreaming -> palette.acc.copy(alpha = 0.6f)
                        else -> palette.line
                    },
                    shape = bubbleShape,
                )
                .padding(horizontal = 13.dp, vertical = 11.dp),
        ) {
            // Instant live status pill while waiting / streaming
            if (!isUser && message.isStreaming) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.acc.copy(alpha = 0.14f))
                        .border(1.dp, palette.acc.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("ws_live_ai_status"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF59E0B)),
                    )
                    Text(
                        text = message.statusLabel.ifBlank { "Thinking…" },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.txt,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${"%.1f".format(Locale.US, liveElapsedSec)}s",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.acc,
                    )
                }
            }

            val expandedBlockIds = remember(message.id) { mutableStateMapOf<String, Boolean>() }
            val hasInterleavedBlocks = !isUser && message.blocks.isNotEmpty()

            if (hasInterleavedBlocks) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    message.blocks.forEach { blk ->
                        when (blk.kind) {
                            ChatBlockKind.THINKING -> {
                                val isExp = expandedBlockIds[blk.id] ?: false
                                ThinkingAccordionBlock(
                                    block = blk,
                                    expanded = isExp,
                                    onToggle = { expandedBlockIds[blk.id] = !isExp },
                                )
                            }
                            ChatBlockKind.ACTION -> {
                                val isExp = expandedBlockIds[blk.id] ?: false
                                ActionAccordionBlock(
                                    block = blk,
                                    expanded = isExp,
                                    onToggle = { expandedBlockIds[blk.id] = !isExp },
                                )
                            }
                            ChatBlockKind.TEXT -> {
                                if (blk.content.isNotBlank()) {
                                    ChatMarkdownText(
                                        markdown = blk.content,
                                        textColor = if (message.error) palette.dangerText else palette.txt,
                                        mutedColor = palette.mut,
                                        accentColor = palette.acc,
                                        isLight = palette.isLight,
                                        isUserBubble = false,
                                        onOpenUrl = { url -> onOpenSource(url) },
                                        modifier = Modifier.fillMaxWidth().clipToBounds(),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Legacy flat fallback for older persisted chats or user bubbles
                val hasThought = message.thoughtText.isNotBlank()
                val hasTools = message.tools.isNotEmpty()
                val showThink = !isUser && (hasThought || hasTools || (!message.isStreaming && message.seconds > 0f))
                if (showThink) {
                    val thinkBg = if (palette.isLight) Color(0xFFF8FAFC) else Color(0x85020617)
                    val thinkBorder = if (palette.isLight) Color(0x406366F1) else Color(0x3D818CF8)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 9.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(thinkBg)
                            .border(1.dp, thinkBorder, RoundedCornerShape(12.dp)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(enabled = hasThought || hasTools) {
                                    onToggleThink()
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("ws_think_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = StudioIcons.Spark,
                                contentDescription = null,
                                tint = if (message.error) palette.dangerText else palette.acc,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = buildString {
                                    append(if (message.error) "API Error" else "AI THINKING PROCESS")
                                    if (!thinkExpanded && hasTools) {
                                        append(" · ${message.tools.size} ")
                                        append(if (message.tools.size == 1) "action" else "actions")
                                    }
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (message.error) palette.dangerText else palette.txt,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (message.seconds > 0f) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0x2E6366F1))
                                        .border(1.dp, Color(0x596366F1), RoundedCornerShape(999.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "${"%.1f".format(Locale.US, message.seconds)}s",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (palette.isLight) Color(0xFF4338CA) else Color(0xFFC7D2FE),
                                    )
                                }
                            }
                            if (hasThought || hasTools) {
                                Icon(
                                    imageVector = if (thinkExpanded) StudioIcons.ChevUp else StudioIcons.ChevDown,
                                    contentDescription = if (thinkExpanded) "Collapse thought process" else "Expand thought process",
                                    tint = palette.mut,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = thinkExpanded && (hasThought || hasTools),
                            enter = expandVertically(),
                            exit = shrinkVertically(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                if (hasThought) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 220.dp)
                                            .verticalScroll(rememberScrollState())
                                            .border(
                                                width = 2.dp,
                                                color = Color(0x73818CF8),
                                                shape = RoundedCornerShape(4.dp),
                                            )
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                    ) {
                                        Text(
                                            text = message.thoughtText,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            color = palette.mut,
                                        )
                                    }
                                }
                                if (hasTools) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        message.tools.forEach { chip ->
                                            ToolChipPill(chip = chip)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (message.text.isNotBlank()) {
                    ChatMarkdownText(
                        markdown = message.text,
                        textColor = when {
                            isUser -> Color.White
                            message.error -> palette.dangerText
                            else -> palette.txt
                        },
                        mutedColor = if (isUser) Color.White.copy(alpha = 0.85f) else palette.mut,
                        accentColor = if (isUser) Color(0xFFE0E7FF) else palette.acc,
                        isLight = palette.isLight,
                        isUserBubble = isUser,
                        onOpenUrl = { url -> onOpenSource(url) },
                        modifier = Modifier.fillMaxWidth().clipToBounds(),
                    )
                }
            }

            // MODIFIED footer pills (matches reference screenshot 3)
            if (!isUser && message.modifiedLabels.isNotEmpty() && !message.isStreaming) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(thickness = 1.dp, color = palette.line.copy(alpha = 0.65f))
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = StudioIcons.Layers,
                        contentDescription = null,
                        tint = palette.acc,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = "MODIFIED",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.mut,
                        letterSpacing = 0.6.sp,
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    message.modifiedLabels.forEach { lbl ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (palette.isLight) Color.White else Color(0x8C020617))
                                .border(1.dp, palette.line, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = lbl,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.txt,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Crash / Timeout / Interrupt Resume Card
            val cont = message.continuation
            if (!isUser && !message.isStreaming && cont?.canResume == true) {
                Spacer(modifier = Modifier.height(9.dp))
                ContinuationResumeCard(
                    continuation = cont,
                    onContinue = onContinue,
                )
            }

            // .msgAttGrid attachment cards
            if (message.attachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(9.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    message.attachments.forEach { att ->
                        AttachmentMessageCard(
                            attachment = att,
                            onClick = { onOpenAttachment(att) },
                        )
                    }
                }
            }

            // .aiArtifacts
            if (message.artifacts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(9.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    message.artifacts.forEach { art ->
                        ArtifactMessageCard(
                            artifact = art,
                            onAddToTimeline = { onAddArtifactToTimeline(art) },
                        )
                    }
                }
            }

            // Interactive ask_user_input plan poll card
            if (message.poll != null) {
                Spacer(modifier = Modifier.height(10.dp))
                AiPlanPollCard(
                    poll = message.poll,
                    onSubmit = onSubmitPoll,
                )
            }

            // .srcChips
            if (message.sources.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    message.sources.take(6).forEach { src ->
                        val chipBg = if (palette.isLight) Color(0x140284C7) else Color(0x1A38BDF8)
                        val chipBorder = if (palette.isLight) Color(0x4D0284C7) else Color(0x5938BDF8)
                        val chipFg = if (palette.isLight) Color(0xFF0369A1) else Color(0xFFBAE6FD)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(chipBg)
                                .border(1.dp, chipBorder, RoundedCornerShape(999.dp))
                                .clickable { onOpenSource(src.url) }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                StudioIcons.Globe,
                                contentDescription = "Open source",
                                tint = chipFg,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = src.title,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = chipFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // .msgMeta (timestamp + Stop OR Copy + Regenerate)
            Spacer(modifier = Modifier.height(9.dp))
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (message.isStreaming) "Live" else timeStr,
                    fontSize = 11.sp,
                    color = if (isUser) Color.White.copy(alpha = 0.85f) else palette.mut,
                )
                val metaBorder = if (isUser) Color.White.copy(alpha = 0.35f) else palette.line
                val metaFg = if (isUser) Color.White else palette.mut
                if (message.isStreaming) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(9.dp))
                            .border(1.dp, Color(0x88EF4444), RoundedCornerShape(9.dp))
                            .clickable(onClick = onStopGenerating)
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                            .testTag("ws_live_stop_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            StudioIcons.X,
                            contentDescription = "Stop AI",
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "Stop",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF87171),
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(9.dp))
                            .border(1.dp, metaBorder, RoundedCornerShape(9.dp))
                            .clickable(onClick = onCopy)
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                            .testTag("ws_msg_copy_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            StudioIcons.Copy,
                            contentDescription = "Copy",
                            tint = metaFg,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "Copy",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = metaFg,
                        )
                    }
                    if (isLastAi) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .border(1.dp, metaBorder, RoundedCornerShape(9.dp))
                                .clickable(onClick = onRegenerate)
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                .testTag("ws_msg_regen_btn"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                StudioIcons.Regen,
                                contentDescription = "Regenerate response",
                                tint = metaFg,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "Regenerate",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = metaFg,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinkingAccordionBlock(
    block: ChatTimelineBlock,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val cardBg = if (palette.isLight) Color.White else Color(0x8C020617)
    val cardBorder = if (palette.isLight) Color(0x336366F1) else Color(0x40818CF8)
    val previewLine = remember(block.content) {
        block.content.replace(Regex("\\s+"), " ").trim()
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(10.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(enabled = block.content.isNotBlank()) { onToggle() }
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag("ws_think_block_${block.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = StudioIcons.Spark,
                contentDescription = null,
                tint = if (block.status == "run") Color(0xFFA855F7) else palette.acc,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = block.title.ifBlank { "AI THINKING PROCESS" },
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.txt,
                letterSpacing = 0.4.sp,
                maxLines = 1,
            )
            if (block.durationSec > 0f) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (palette.isLight) Color(0xFFEEF2FF) else Color(0x336366F1))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "${"%.1f".format(Locale.US, block.durationSec)}s",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (palette.isLight) Color(0xFF4338CA) else Color(0xFFC7D2FE),
                    )
                }
            }
            if (!expanded && previewLine.isNotBlank()) {
                Text(
                    text = previewLine,
                    fontSize = 11.sp,
                    color = palette.mut,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            if (block.content.isNotBlank()) {
                Icon(
                    imageVector = if (expanded) StudioIcons.ChevDown else StudioIcons.ChevRight,
                    contentDescription = if (expanded) "Collapse thinking" else "Expand thinking",
                    tint = palette.mut,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        AnimatedVisibility(
            visible = expanded && block.content.isNotBlank(),
            enter = expandVertically(),
            exit = shrinkVertically(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState())
                    .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xB3020617))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Text(
                    text = block.content,
                    fontSize = 11.5.sp,
                    lineHeight = 16.5.sp,
                    color = palette.mut,
                )
            }
        }
    }
}

@Composable
private fun ActionAccordionBlock(
    block: ChatTimelineBlock,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    val hasDetail = block.detail.isNotBlank()
    val isRunning = block.status.equals("run", ignoreCase = true)
    val isErr = block.status.equals("err", ignoreCase = true) || block.status.equals("error", ignoreCase = true)
    val cardBg = if (palette.isLight) Color.White else Color(0x8C020617)
    val borderColor = when {
        isErr -> Color(0x66EF4444)
        isRunning -> palette.acc.copy(alpha = 0.55f)
        else -> palette.line
    }
    val toolIcon = when (block.toolName) {
        "web_search", "inspect_youtube_or_web" -> StudioIcons.Globe
        "social_download_media", "download_web_media" -> StudioIcons.Film
        "read_script", "write_script", "delete_script", "import_script_captions", "generate_auto_captions" -> StudioIcons.File
        "generate_tts_voiceover", "set_audio_params", "set_audio_polish" -> StudioIcons.Mic
        "capture_webpage_screenshot", "analyze_image", "generate_ai_image" -> StudioIcons.Image
        "manage_layers", "set_cutout", "set_canvas_and_blend" -> StudioIcons.Layers
        else -> StudioIcons.Spark
    }
    val statusColor = when {
        isErr -> Color(0xFFEF4444)
        isRunning -> Color(0xFFF59E0B)
        else -> Color(0xFF10B981)
    }
    val statusText = when {
        isErr -> "FAILED"
        isRunning -> "RUNNING"
        else -> "DONE"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(enabled = hasDetail) { onToggle() }
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag("ws_action_block_${block.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (hasDetail) {
                Icon(
                    imageVector = if (expanded) StudioIcons.ChevDown else StudioIcons.ChevRight,
                    contentDescription = if (expanded) "Collapse details" else "Expand details",
                    tint = palette.mut,
                    modifier = Modifier.size(13.dp),
                )
            }
            Icon(
                imageVector = toolIcon,
                contentDescription = null,
                tint = if (isErr) statusColor else palette.acc,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = block.title.ifBlank { block.toolName },
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.txt,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = when {
                        isErr -> StudioIcons.X
                        isRunning -> StudioIcons.Spark
                        else -> StudioIcons.Check
                    },
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(11.dp),
                )
                Text(
                    text = statusText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = statusColor,
                    letterSpacing = 0.4.sp,
                )
            }
        }
        AnimatedVisibility(
            visible = expanded && hasDetail,
            enter = expandVertically(),
            exit = shrinkVertically(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xB3020617))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = block.detail,
                    fontSize = 11.sp,
                    lineHeight = 15.5.sp,
                    color = if (isErr) palette.dangerText else palette.mut,
                )
                if (block.durationSec > 0f) {
                    Text(
                        text = "Completed in ${"%.1f".format(Locale.US, block.durationSec)}s",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.mut,
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinuationResumeCard(
    continuation: ChatContinuationState,
    onContinue: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (palette.isLight) Color(0xFFFFFBEB) else Color(0x33F59E0B))
            .border(1.dp, Color(0x88F59E0B), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "Paused at Step ${continuation.stepIndex + 1}",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (palette.isLight) Color(0xFFB45309) else Color(0xFFFCD34D),
        )
        if (continuation.completedSummary.isNotBlank() || continuation.reason.isNotBlank()) {
            Text(
                text = listOfNotNull(
                    continuation.reason.takeIf { it.isNotBlank() },
                    continuation.completedSummary.takeIf { it.isNotBlank() }?.let { "Saved: $it" },
                ).joinToString(" · "),
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = palette.mut,
            )
        }
        StudioPrimaryButton(
            label = "Continue from step ${continuation.stepIndex + 1}",
            icon = StudioIcons.Play,
            onClick = onContinue,
            modifier = Modifier.testTag("ws_continue_btn"),
        )
    }
}

@Composable
private fun ToolChipPill(chip: ChatToolChip) {
    val palette = LocalStudioPalette.current
    val (bg, border, fg) = when (chip.status.lowercase()) {
        "done" -> Triple(Color(0x2410B981), Color(0x7334D399), if (palette.isLight) Color(0xFF065F46) else Color(0xFFA7F3D0))
        "err", "error" -> Triple(Color(0x24EF4444), Color(0x73F87171), if (palette.isLight) Color(0xFF991B1B) else Color(0xFFFECACA))
        else -> Triple(Color(0x2E6366F1), Color(0x8C818CF8), if (palette.isLight) Color(0xFF3730A3) else Color(0xFFE0E7FF))
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = when (chip.status.lowercase()) {
                "done" -> StudioIcons.Check
                "err", "error" -> StudioIcons.X
                else -> StudioIcons.Spark
            },
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(11.dp),
        )
        Text(
            text = chip.label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AttachmentMessageCard(
    attachment: ChatAttachment,
    onClick: () -> Unit,
) {
    val kind = attachment.kind.lowercase()
    val (icon, badgeColors, badgeLabel) = when (kind) {
        "youtube" -> Triple(StudioIcons.Play, listOf(Color(0xFFB91C1C), Color(0xFFEF4444)), "YT")
        "video" -> Triple(StudioIcons.Film, listOf(Color(0xFF1D4ED8), Color(0xFF3B82F6)), "VID")
        "image" -> Triple(StudioIcons.Image, listOf(Color(0xFF7C3AED), Color(0xFFA855F7)), "IMG")
        "audio" -> Triple(StudioIcons.Music, listOf(Color(0xFF0F766E), Color(0xFF14B8A6)), "AUD")
        "doc" -> Triple(StudioIcons.File, listOf(Color(0xFF334155), Color(0xFF64748B)), "DOC")
        else -> Triple(StudioIcons.Link, listOf(Color(0xFF4338CA), Color(0xFF6366F1)), "LINK")
    }
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x8C080C1C))
            .border(1.dp, Color(0x2EFFFFFF), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(badgeColors)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = attachment.name,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append(badgeLabel)
                    if (!attachment.durationLabel.isNullOrBlank()) {
                        append(" · ")
                        append(attachment.durationLabel)
                    } else if (!attachment.uri.isNullOrBlank()) {
                        append(" · Tap to open")
                    }
                },
                fontSize = 10.sp,
                color = Color(0xBFE2E8F0),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ArtifactMessageCard(
    artifact: ChatArtifact,
    onAddToTimeline: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (palette.isLight) Color(0xFFF1F5F9) else Color(0x8C020617))
            .border(1.dp, palette.line, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(StudioIcons.Layers, contentDescription = null, tint = palette.acc, modifier = Modifier.size(14.dp))
                Text(
                    text = artifact.title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.txt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "${"%.1f".format(artifact.durationMs / 1000f)}s · ${artifact.trackType}",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.mut,
            )
        }
        if (artifact.summary.isNotBlank()) {
            Text(
                text = artifact.summary,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = palette.mut,
            )
        }
        StudioGhostButton(
            label = "Add to Timeline",
            icon = StudioIcons.Plus,
            compact = true,
            onClick = onAddToTimeline,
            modifier = Modifier.testTag("ws_artifact_add_btn"),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiPlanPollCard(
    poll: ChatPollState,
    onSubmit: (updatedQuestions: List<ChatPollQuestion>, summaryText: String) -> Unit,
) {
    val palette = LocalStudioPalette.current
    val questions = remember(poll) { poll.effectiveQuestions() }
    val qCount = questions.size
    var activeIdx by remember(poll.question, qCount, poll.submitted) { mutableIntStateOf(0) }
    val selectionsMap = remember(poll.question, qCount, poll.submitted) {
        mutableStateMapOf<Int, Set<String>>().apply {
            questions.forEachIndexed { idx, q -> put(idx, q.selectedLabels.toSet()) }
        }
    }
    val customMap = remember(poll.question, qCount, poll.submitted) {
        mutableStateMapOf<Int, String>().apply {
            questions.forEachIndexed { idx, q -> put(idx, q.customAnswer) }
        }
    }

    val safeIdx = activeIdx.coerceIn(0, (qCount - 1).coerceAtLeast(0))
    val currentQ = questions.getOrNull(safeIdx)
    val answeredCount = questions.indices.count { i ->
        !selectionsMap[i].isNullOrEmpty() || !customMap[i].isNullOrBlank()
    }

    fun buildSubmission(): Pair<List<ChatPollQuestion>, String> {
        val updated = questions.mapIndexed { idx, q ->
            q.copy(
                selectedLabels = selectionsMap[idx]?.toList().orEmpty(),
                customAnswer = customMap[idx].orEmpty().trim(),
            )
        }
        val summary = if (updated.size == 1) {
            val q0 = updated.first()
            val parts = buildList {
                addAll(q0.selectedLabels.filter { it.isNotBlank() })
                if (q0.customAnswer.isNotBlank()) add(q0.customAnswer)
            }
            if (parts.isEmpty()) "Proceed with your best autonomous recommendation."
            else parts.joinToString(", ")
        } else {
            updated.mapIndexed { idx, q ->
                val parts = buildList {
                    addAll(q.selectedLabels.filter { it.isNotBlank() })
                    if (q.customAnswer.isNotBlank()) add(q.customAnswer)
                }
                val ans = if (parts.isEmpty()) "You decide" else parts.joinToString(", ")
                "${idx + 1}. ${q.question}\n→ $ans"
            }.joinToString("\n\n")
        }
        return updated to summary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clipToBounds()
            .background(if (palette.isLight) Color(0xFFEEF2FF) else Color(0xB30F172A))
            .border(1.dp, if (poll.submitted) Color(0x6610B981) else Color(0x886366F1), RoundedCornerShape(14.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (poll.submitted) StudioIcons.Check else StudioIcons.Spark,
                contentDescription = null,
                tint = if (poll.submitted) Color(0xFF10B981) else palette.acc,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = when {
                    poll.submitted -> if (qCount > 1) "Plan answers sent ($qCount)" else "Plan choice sent"
                    qCount > 1 -> "Planning poll · Q${safeIdx + 1}/$qCount"
                    else -> "Choose your direction"
                },
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (poll.submitted) Color(0xFF10B981) else palette.acc,
                modifier = Modifier.weight(1f),
            )
            if (!poll.submitted && qCount > 1) {
                Text(
                    text = "$answeredCount/$qCount answered",
                    fontSize = 10.sp,
                    color = palette.mut,
                    fontWeight = FontWeight.SemiBold,
                )
            } else if (currentQ?.multiSelect == true && !poll.submitted) {
                Text("Multi-select", fontSize = 10.sp, color = palette.mut, fontWeight = FontWeight.SemiBold)
            }
        }

        // Step indicator pills when there are multiple questions (2..10)
        if (qCount > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                questions.indices.forEach { idx ->
                    val isDone = !selectionsMap[idx].isNullOrEmpty() || !customMap[idx].isNullOrBlank()
                    val isActive = idx == safeIdx
                    Surface(
                        onClick = { activeIdx = idx },
                        shape = RoundedCornerShape(999.dp),
                        color = when {
                            isActive -> palette.acc
                            isDone -> Color(0x2E10B981)
                            palette.isLight -> Color.White
                            else -> Color(0x66020617)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isActive -> palette.acc
                                isDone -> Color(0x9910B981)
                                else -> palette.line
                            },
                        ),
                        modifier = Modifier.heightIn(min = 36.dp).minimumInteractiveComponentSize(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (isDone && !isActive) {
                                Icon(
                                    StudioIcons.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                            Text(
                                text = "Q${idx + 1}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isActive -> Color.White
                                    isDone -> Color(0xFF10B981)
                                    else -> palette.mut
                                },
                            )
                        }
                    }
                }
            }
        }

        if (currentQ != null) {
            val selectedSet = selectionsMap[safeIdx].orEmpty()
            val customDraft = customMap[safeIdx].orEmpty()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = currentQ.question,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.txt,
                    lineHeight = 17.sp,
                    modifier = Modifier.weight(1f),
                )
            }
            if (!poll.submitted) {
                Text(
                    text = if (currentQ.multiSelect) {
                        "Select one or more options (checkboxes)"
                    } else {
                        "Choose one option (or type your own)"
                    },
                    fontSize = 10.sp,
                    color = palette.mut,
                    fontWeight = FontWeight.Medium,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                currentQ.options.forEach { opt ->
                    val isPicked = opt.label in selectedSet
                    Surface(
                        onClick = {
                            if (!poll.submitted) {
                                selectionsMap[safeIdx] = if (currentQ.multiSelect) {
                                    if (isPicked) selectedSet - opt.label else selectedSet + opt.label
                                } else {
                                    setOf(opt.label)
                                }
                            }
                        },
                        enabled = !poll.submitted,
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            isPicked -> Color(0x2E6366F1)
                            palette.isLight -> Color.White
                            else -> Color(0x80020617)
                        },
                        border = BorderStroke(
                            width = if (isPicked) 1.5.dp else 1.dp,
                            color = if (isPicked) palette.acc else palette.line,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(if (currentQ.multiSelect) RoundedCornerShape(5.dp) else CircleShape)
                                    .background(if (isPicked) palette.acc else Color.Transparent)
                                    .border(
                                        1.5.dp,
                                        if (isPicked) palette.acc else palette.mut,
                                        if (currentQ.multiSelect) RoundedCornerShape(5.dp) else CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isPicked) {
                                    Icon(StudioIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(opt.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                                if (opt.detail.isNotBlank()) {
                                    Text(opt.detail, fontSize = 10.5.sp, color = palette.mut, lineHeight = 14.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (currentQ.allowCustom && !poll.submitted) {
                StudioInputField(
                    value = customDraft,
                    onValueChange = { customMap[safeIdx] = it },
                    placeholder = "Or write your own option / note...",
                    singleLine = true,
                    modifier = Modifier.testTag("ws_poll_custom_input"),
                )
            } else if (poll.submitted && currentQ.customAnswer.isNotBlank()) {
                Text(
                    text = "Custom note: ${currentQ.customAnswer}",
                    fontSize = 11.sp,
                    color = palette.mut,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        if (!poll.submitted) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (qCount > 1 && safeIdx > 0) {
                    StudioGhostButton(
                        label = "Prev",
                        compact = true,
                        onClick = { activeIdx = (safeIdx - 1).coerceAtLeast(0) },
                    )
                }
                if (qCount > 1 && safeIdx < qCount - 1) {
                    StudioPrimaryButton(
                        label = "Next (${safeIdx + 2}/$qCount)",
                        icon = StudioIcons.ChevRight,
                        onClick = { activeIdx = (safeIdx + 1).coerceAtMost(qCount - 1) },
                        modifier = Modifier.testTag("ws_poll_next_btn"),
                    )
                    if (answeredCount > 0) {
                        StudioGhostButton(
                            label = "Submit All",
                            compact = true,
                            onClick = {
                                val (qs, summary) = buildSubmission()
                                onSubmit(qs, summary)
                            },
                            modifier = Modifier.testTag("ws_poll_submit_all_early_btn"),
                        )
                    }
                } else {
                    StudioPrimaryButton(
                        label = if (qCount > 1) "Submit All ($answeredCount/$qCount)" else "Submit Choice",
                        icon = StudioIcons.Check,
                        enabled = answeredCount > 0,
                        onClick = {
                            val (qs, summary) = buildSubmission()
                            onSubmit(qs, summary)
                        },
                        modifier = Modifier.testTag("ws_poll_submit_btn"),
                    )
                }
                StudioGhostButton(
                    label = "You Decide",
                    compact = true,
                    onClick = {
                        val (qs, _) = buildSubmission()
                        onSubmit(qs, "Proceed with your best autonomous recommendation for all questions.")
                    },
                )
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
            .heightIn(max = 280.dp)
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
        StudioCustomDropdown(label = "Voice TTS engine", items = TTS_MODEL_OPTIONS, selectedValue = ttsDraft, onSelect = { ttsDraft = it })
        Text(
            text = "Manage installed offline voices (including Google TTS voice packs), language accents, bookmarks, and voice cloning inside the Editor → Voiceover tool.",
            fontSize = 10.5.sp,
            color = palette.mut,
            lineHeight = 14.sp,
        )

        Text("Max tokens: $tokensDraft", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.mut)
        Slider(
            value = tokensDraft.toFloat().coerceIn(256f, 32768f),
            onValueChange = { tokensDraft = ((it.toInt() + 128) / 256 * 256).coerceIn(256, 32768) },
            valueRange = 256f..32768f,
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
