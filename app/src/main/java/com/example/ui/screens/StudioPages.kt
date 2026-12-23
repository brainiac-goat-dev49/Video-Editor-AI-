package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiModelOption
import com.example.data.AppPage
import com.example.data.GeminiConnectionStatus
import com.example.data.GlobalAiConfig
import com.example.data.IMAGE_MODEL_OPTIONS
import com.example.data.TEXT_MODELS
import com.example.data.TTS_MODEL_OPTIONS
import com.example.data.VOICE_PERSONA_OPTIONS
import com.example.data.VideoProject
import com.example.ui.components.ConfirmActionModal
import com.example.ui.components.StudioDangerButton
import com.example.ui.components.StudioGhostButton
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioInputField
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.theme.AccentGradient
import com.example.ui.theme.DangerIconGradient
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PageBackgroundContainer(
    isWideScreen: Boolean,
    content: @Composable (PaddingValues) -> Unit,
) {
    val palette = LocalStudioPalette.current
    val imeVisible = WindowInsets.isImeVisible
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
            .statusBarsPadding()
            .then(
                if (imeVisible) {
                    Modifier.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                } else {
                    Modifier
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
                .align(Alignment.TopCenter),
        ) {
            content(
                PaddingValues(
                    start = if (isWideScreen) 24.dp else 18.dp,
                    end = if (isWideScreen) 24.dp else 18.dp,
                    top = 18.dp,
                    bottom = if (isWideScreen || imeVisible) 24.dp else 108.dp,
                ),
            )
        }
    }
}

@Composable
private fun PageHead(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconGradient: List<Color> = AccentGradient,
    trailing: @Composable (() -> Unit)? = null,
) {
    val palette = LocalStudioPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(iconGradient)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt, letterSpacing = (-0.4).sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, fontSize = 12.sp, color = palette.mut, lineHeight = 16.sp)
        }
        if (trailing != null) trailing()
    }
}

@Composable
private fun StudioPanelCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.card)
            .border(1.dp, palette.line, RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        content()
    }
}

@Composable
private fun DashedEmptyBox(text: String) {
    val palette = LocalStudioPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.card),
        contentAlignment = Alignment.Center,
    ) {
        val dashColor = palette.line2
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = dashColor,
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f),
                ),
            )
        }
        Text(
            text = text,
            fontSize = 13.sp,
            color = palette.mut,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(28.dp),
        )
    }
}

// =================================== TRASH PAGE (#trashPage) ===================================

@Composable
fun TrashPage(
    viewModel: EditorViewModel,
    isWideScreen: Boolean,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val palette = LocalStudioPalette.current
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var confirmEmpty by remember { mutableStateOf(false) }
    var confirmDeleteProject by remember { mutableStateOf<VideoProject?>(null) }

    val trashed = remember(projects, query) {
        val q = query.trim().lowercase()
        projects.filter { it.trashed }
            .filter { q.isEmpty() || it.title.lowercase().contains(q) }
            .sortedByDescending { it.updatedAt }
    }

    PageBackgroundContainer(isWideScreen) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                PageHead(
                    title = "Trash",
                    subtitle = "${trashed.size} deleted project(s). Separate from Home — restore or delete forever.",
                    icon = StudioIcons.Trash,
                    iconGradient = DangerIconGradient,
                    trailing = {
                        StudioDangerButton(
                            label = "Empty trash",
                            icon = StudioIcons.Trash,
                            compact = true,
                            onClick = { if (trashed.isNotEmpty()) confirmEmpty = true },
                        )
                    },
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioInputField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = "Search trash...",
                        modifier = Modifier.weight(1f),
                    )
                    StudioGhostButton(
                        label = "Back",
                        icon = StudioIcons.Back,
                        compact = true,
                        onClick = onBack,
                    )
                }
            }
            if (trashed.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    DashedEmptyBox("Trash is empty.")
                }
            } else {
                items(trashed, key = { it.id }) { p ->
                    val dateStr = remember(p.updatedAt) {
                        DateFormat.getDateInstance(DateFormat.SHORT).format(Date(p.updatedAt))
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = palette.card,
                        border = BorderStroke(1.dp, palette.line),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 58.dp, height = 46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.linearGradient(listOf(Color(0xFF7F1D1D), Color(0xFF312E81))),
                                    ),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${p.folder} · ${p.messageCount} msgs · $dateStr",
                                    fontSize = 12.sp,
                                    color = palette.mut,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            StudioGhostButton(
                                label = "Restore",
                                compact = true,
                                onClick = { viewModel.restoreProject(p.id) },
                            )
                            StudioDangerButton(
                                label = "Delete",
                                compact = true,
                                onClick = { confirmDeleteProject = p },
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        ConfirmActionModal(
            title = "Empty trash?",
            message = "Permanently remove all deleted projects.",
            confirmLabel = "Empty trash",
            onConfirm = { viewModel.emptyTrash() },
            onDismiss = { confirmEmpty = false },
        )
    }
    val toDel = confirmDeleteProject
    if (toDel != null) {
        ConfirmActionModal(
            title = "Delete forever?",
            message = "Permanently remove this project.",
            confirmLabel = "Delete",
            onConfirm = { viewModel.deleteProjectForever(toDel.id) },
            onDismiss = { confirmDeleteProject = null },
        )
    }
}

// =================================== AI PAGE (#aiPage — Open-Source BYOK) ===================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiSettingsPage(
    viewModel: EditorViewModel,
    isWideScreen: Boolean,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    BackHandler { onBack() }
    val palette = LocalStudioPalette.current
    val savedConfig by viewModel.globalAiConfig.collectAsStateWithLifecycle()
    val connectionStatus by viewModel.geminiStatus.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val activeCount = remember(projects) { projects.count { !it.trashed } }

    var selectedModel by remember(savedConfig.model) { mutableStateOf(savedConfig.model) }
    var selectedImageModel by remember(savedConfig.imageModel) { mutableStateOf(savedConfig.imageModel) }
    var selectedTtsModel by remember(savedConfig.ttsModel) { mutableStateOf(savedConfig.ttsModel) }
    var selectedVoice by remember(savedConfig.voice) { mutableStateOf(savedConfig.voice) }
    var maxTokens by remember(savedConfig.maxTokens) { mutableIntStateOf(savedConfig.maxTokens) }
    var temperature by remember(savedConfig.temperature) { mutableFloatStateOf(savedConfig.temperature) }
    var systemInst by remember(savedConfig.systemInstruction) { mutableStateOf(savedConfig.systemInstruction) }
    var confirmManual by remember(savedConfig.confirmManual) { mutableStateOf(savedConfig.confirmManual) }
    var apiKey by remember(savedConfig.apiKey) { mutableStateOf(savedConfig.apiKey) }
    var showApiKey by remember { mutableStateOf(false) }

    LaunchedEffect(savedConfig) {
        selectedModel = savedConfig.model
        selectedImageModel = savedConfig.imageModel
        selectedTtsModel = savedConfig.ttsModel
        selectedVoice = savedConfig.voice
        maxTokens = savedConfig.maxTokens
        temperature = savedConfig.temperature
        systemInst = savedConfig.systemInstruction
        confirmManual = savedConfig.confirmManual
        apiKey = savedConfig.apiKey
    }

    fun buildCurrentConfig() = GlobalAiConfig(
        model = selectedModel,
        imageModel = selectedImageModel,
        ttsModel = selectedTtsModel,
        voice = selectedVoice,
        maxTokens = maxTokens,
        temperature = temperature,
        confirmManual = confirmManual,
        systemInstruction = systemInst,
        apiKey = apiKey.trim(),
    )

    PageBackgroundContainer(isWideScreen) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                // Exact #aiPage .pageHead (no top-right Chat button)
                PageHead(
                    title = "AI & Gemini Models",
                    subtitle = "Open-source BYOK defaults — paste your own Gemini API key to call Google's Generative Language API directly from this device. All projects stay local.",
                    icon = StudioIcons.Spark,
                )
            }
            item {
                StudioPanelCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 10.dp),
                    ) {
                        Icon(
                            imageVector = StudioIcons.Chat,
                            contentDescription = null,
                            tint = palette.acc,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Default text & multimodal model",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.txt,
                        )
                    }

                    // Responsive .modelGrid (2 cols >= 520.dp, 1 col on narrow phones)
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val twoColumns = maxWidth >= 520.dp
                        if (twoColumns) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TEXT_MODELS.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        pair.forEach { option ->
                                            AiModelCard(
                                                option = option,
                                                selected = selectedModel == option.id,
                                                onClick = {
                                                    selectedModel = option.id
                                                    val cfg = buildCurrentConfig().copy(model = option.id)
                                                    viewModel.updateGlobalAiConfig(cfg, showToast = false)
                                                    viewModel.checkGeminiStatus(cfg.apiKey, cfg.model)
                                                },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TEXT_MODELS.forEach { option ->
                                    AiModelCard(
                                        option = option,
                                        selected = selectedModel == option.id,
                                        onClick = {
                                            selectedModel = option.id
                                            val cfg = buildCurrentConfig().copy(model = option.id)
                                            viewModel.updateGlobalAiConfig(cfg, showToast = false)
                                            viewModel.checkGeminiStatus(cfg.apiKey, cfg.model)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }

                    // BYOK Gemini API key row (.keyRow)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Gemini API key (BYOK — stored only on your device)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.mut,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StudioInputField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            placeholder = "Paste your AIza... Gemini API key",
                            singleLine = true,
                            isMonospace = true,
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier.weight(1f),
                        )
                        StudioGhostButton(
                            label = if (showApiKey) "Hide" else "Show",
                            compact = true,
                            onClick = { showApiKey = !showApiKey },
                        )
                        StudioGhostButton(
                            label = "Clear",
                            compact = true,
                            onClick = {
                                apiKey = ""
                                val cfg = buildCurrentConfig().copy(apiKey = "")
                                viewModel.updateGlobalAiConfig(cfg, showToast = false)
                                viewModel.checkGeminiStatus("", cfg.model)
                                viewModel.showToast("API key cleared")
                            },
                        )
                    }
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Stored locally in device preferences only. Never sent anywhere except Google's Generative Language API.",
                            fontSize = 11.sp,
                            color = palette.mut,
                            lineHeight = 15.sp,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        StudioGhostButton(
                            label = "Verify key",
                            icon = StudioIcons.Regen,
                            compact = true,
                            onClick = {
                                val cfg = buildCurrentConfig()
                                viewModel.updateGlobalAiConfig(cfg, showToast = false)
                                viewModel.checkGeminiStatus(cfg.apiKey, cfg.model)
                            },
                        )
                    }

                    // Live connection status badge (.apiBadge)
                    Spacer(modifier = Modifier.height(10.dp))
                    if (!isOnline) {
                        ApiStatusBadge(
                            isOk = false,
                            isChecking = true,
                            title = "Offline mode active",
                            subtitle = "Local editing, scripts, and cached media still work. Reconnect to verify keys, run Gemini AI, or search the web.",
                        )
                    } else {
                        GeminiStatusBadge(status = connectionStatus)
                    }

                    // 3 custom dropdowns (.cdrop responsive grid)
                    Spacer(modifier = Modifier.height(12.dp))
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val useRow = maxWidth >= 560.dp
                        if (useRow) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                StudioCustomDropdown(
                                    label = "Image gen model",
                                    items = IMAGE_MODEL_OPTIONS,
                                    selectedValue = selectedImageModel,
                                    onSelect = { v ->
                                        selectedImageModel = v
                                        viewModel.updateGlobalAiConfig(
                                            buildCurrentConfig().copy(imageModel = v),
                                            showToast = false,
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                StudioCustomDropdown(
                                    label = "Voice TTS model",
                                    items = TTS_MODEL_OPTIONS,
                                    selectedValue = selectedTtsModel,
                                    onSelect = { v ->
                                        selectedTtsModel = v
                                        viewModel.updateGlobalAiConfig(
                                            buildCurrentConfig().copy(ttsModel = v),
                                            showToast = false,
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                StudioCustomDropdown(
                                    label = "Voice persona",
                                    items = VOICE_PERSONA_OPTIONS,
                                    selectedValue = selectedVoice,
                                    onSelect = { v ->
                                        selectedVoice = v
                                        viewModel.updateGlobalAiConfig(
                                            buildCurrentConfig().copy(voice = v),
                                            showToast = false,
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                StudioCustomDropdown(
                                    label = "Image gen model",
                                    items = IMAGE_MODEL_OPTIONS,
                                    selectedValue = selectedImageModel,
                                    onSelect = { v ->
                                        selectedImageModel = v
                                        viewModel.updateGlobalAiConfig(
                                            buildCurrentConfig().copy(imageModel = v),
                                            showToast = false,
                                        )
                                    },
                                )
                                StudioCustomDropdown(
                                    label = "Voice TTS model",
                                    items = TTS_MODEL_OPTIONS,
                                    selectedValue = selectedTtsModel,
                                    onSelect = { v ->
                                        selectedTtsModel = v
                                        viewModel.updateGlobalAiConfig(
                                            buildCurrentConfig().copy(ttsModel = v),
                                            showToast = false,
                                        )
                                    },
                                )
                                StudioCustomDropdown(
                                    label = "Voice persona",
                                    items = VOICE_PERSONA_OPTIONS,
                                    selectedValue = selectedVoice,
                                    onSelect = { v ->
                                        selectedVoice = v
                                        viewModel.updateGlobalAiConfig(
                                            buildCurrentConfig().copy(voice = v),
                                            showToast = false,
                                        )
                                    },
                                )
                            }
                        }
                    }

                    // Max tokens & Temperature sliders
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = buildAnnotatedString {
                            append("Max tokens: ")
                            withStyle(SpanStyle(color = palette.txt, fontWeight = FontWeight.ExtraBold)) {
                                append("$maxTokens")
                            }
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.mut,
                    )
                    Slider(
                        value = maxTokens.toFloat(),
                        onValueChange = { maxTokens = ((it.toInt() + 64) / 128 * 128).coerceIn(128, 8192) },
                        valueRange = 128f..8192f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.acc,
                            activeTrackColor = palette.acc,
                            inactiveTrackColor = palette.line,
                        ),
                    )

                    Text(
                        text = buildAnnotatedString {
                            append("Temperature: ")
                            withStyle(SpanStyle(color = palette.txt, fontWeight = FontWeight.ExtraBold)) {
                                append(String.format(Locale.US, "%.1f", temperature))
                            }
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.mut,
                    )
                    Slider(
                        value = temperature,
                        onValueChange = { temperature = ((it * 10).toInt() / 10f).coerceIn(0f, 1.5f) },
                        valueRange = 0f..1.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.acc,
                            activeTrackColor = palette.acc,
                            inactiveTrackColor = palette.line,
                        ),
                    )

                    // Default system instruction
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Default system instruction",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.mut,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    StudioInputField(
                        value = systemInst,
                        onValueChange = { systemInst = it },
                        placeholder = "System instruction...",
                        singleLine = false,
                        minLines = 3,
                    )

                    // Confirm manual checkbox
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { confirmManual = !confirmManual }
                            .padding(end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = confirmManual,
                            onCheckedChange = { confirmManual = it },
                            colors = CheckboxDefaults.colors(checkedColor = palette.acc),
                        )
                        Text(
                            text = "Confirm every AI timeline change manually (show Apply / Skip button before edits)",
                            fontSize = 12.5.sp,
                            color = palette.txt,
                            lineHeight = 17.sp,
                        )
                    }

                    // .sysHint BYOK callout box
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x1A6366F1))
                            .border(1.dp, Color(0x406366F1), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = palette.txt, fontWeight = FontWeight.Bold)) {
                                    append("Open-source BYOK mode: ")
                                }
                                append("No Firebase or backend required. Requests go straight from this device to ")
                                withStyle(SpanStyle(color = palette.txt, fontWeight = FontWeight.Bold)) {
                                    append("your selected Gemini AI models")
                                }
                                append(" using your own API key. You can override the key per project inside the workspace chat settings popover.")
                            },
                            fontSize = 11.sp,
                            color = palette.mut,
                            lineHeight = 16.sp,
                        )
                    }

                    // Local Device Storage status (no Firebase / no cloud)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Storage — Local Device Only",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.mut,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    ApiStatusBadge(
                        isOk = true,
                        isChecking = false,
                        title = "On-device storage active",
                        subtitle = "$activeCount project(s) saved locally on this device. No account or cloud sync required.",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudioGhostButton(
                            label = "Workspace stats",
                            icon = StudioIcons.User,
                            compact = true,
                            onClick = onOpenProfile,
                        )
                    }

                    // Left-aligned footer buttons (.modalFoot)
                    Spacer(modifier = Modifier.height(16.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudioPrimaryButton(
                            label = "Save defaults",
                            icon = StudioIcons.Check,
                            onClick = {
                                val cfg = buildCurrentConfig()
                                viewModel.updateGlobalAiConfig(cfg)
                                viewModel.checkGeminiStatus(cfg.apiKey, cfg.model)
                            },
                        )
                        StudioGhostButton(
                            label = "Reset to defaults",
                            icon = StudioIcons.Regen,
                            compact = true,
                            onClick = { viewModel.resetGlobalAiConfig() },
                        )
                        StudioGhostButton(
                            label = "Back",
                            compact = true,
                            onClick = onBack,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GeminiStatusBadge(status: GeminiConnectionStatus) {
    when (status) {
        GeminiConnectionStatus.Idle -> ApiStatusBadge(
            isOk = false,
            isChecking = true,
            title = "Checking Gemini connection…",
            subtitle = "Ready to verify your BYOK API key.",
        )
        is GeminiConnectionStatus.Checking -> ApiStatusBadge(
            isOk = false,
            isChecking = true,
            title = "Checking Gemini connection…",
            subtitle = "GET v1beta/models/${status.modelId} with your key…",
        )
        is GeminiConnectionStatus.Connected -> ApiStatusBadge(
            isOk = true,
            isChecking = false,
            title = "Gemini Generative API Connected · BYOK",
            subtitle = "Model ${status.modelDisplay} (${status.modelId}) answered using your local API key.",
        )
        is GeminiConnectionStatus.MissingKey -> ApiStatusBadge(
            isOk = false,
            isChecking = false,
            title = "No Gemini API key yet",
            subtitle = "Paste your API key above to verify and chat with ${status.modelDisplay}.",
        )
        is GeminiConnectionStatus.Error -> ApiStatusBadge(
            isOk = false,
            isChecking = false,
            title = "Gemini API check failed",
            subtitle = status.message,
        )
    }
}

@Composable
fun AiModelCard(
    option: AiModelOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(13.dp),
        color = if (selected) palette.acc.copy(alpha = 0.16f) else palette.optionBg,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) palette.acc else palette.line,
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = option.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.txt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (option.badge != null) {
                    val dotColor = if (option.isPaid) Color(0xFF60A5FA) else Color(0xFF34D399)
                    val pillBg = if (palette.isLight) {
                        if (option.isPaid) Color(0x1F3B82F6) else Color(0x1F10B981)
                    } else {
                        Color(0xFF23252A)
                    }
                    val pillBorder = if (palette.isLight) {
                        if (option.isPaid) Color(0x403B82F6) else Color(0x4010B981)
                    } else {
                        Color(0x33FFFFFF)
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(pillBg)
                            .border(1.dp, pillBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        Text(
                            text = option.badge,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.txt,
                            maxLines = 1,
                        )
                    }
                }
            }
            Text(
                text = option.subtitle,
                fontSize = 11.sp,
                color = palette.mut,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ApiStatusBadge(
    isOk: Boolean,
    isChecking: Boolean,
    title: String,
    subtitle: String?,
) {
    val palette = LocalStudioPalette.current
    val dotColor = when {
        isChecking -> Color(0xFFF59E0B)
        isOk -> Color(0xFF22C55E)
        else -> Color(0xFFEF4444)
    }
    val bgColor = when {
        isChecking -> if (palette.isLight) Color(0x146366F1) else Color(0x80020617)
        isOk -> if (palette.isLight) Color(0x1F22C55E) else Color(0x1722C55E)
        else -> if (palette.isLight) Color(0x1FF87171) else Color(0x17F87171)
    }
    val borderColor = when {
        isChecking -> palette.line
        isOk -> Color(0x7322C55E)
        else -> Color(0x73F87171)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = palette.txt,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = palette.mut,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
fun StudioCustomDropdown(
    label: String,
    items: List<Pair<String, String>>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = remember(items, selectedValue) {
        items.firstOrNull { it.first == selectedValue }?.second ?: selectedValue
    }
    val parts = remember(selectedLabel) {
        selectedLabel.split("·").map { it.trim() }
    }
    val triggerBg = if (palette.isLight) Color.White else Color(0xFF0A1028)
    val menuBg = if (palette.isLight) Color.White else Color(0xFA0D132A)

    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.mut,
            modifier = Modifier.padding(bottom = 5.dp),
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = { expanded = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                color = triggerBg,
                border = BorderStroke(1.dp, if (expanded) palette.acc else palette.line),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = parts.firstOrNull().orEmpty(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.txt,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (parts.size > 1) {
                            Text(
                                text = parts.drop(1).joinToString(" · "),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.mut,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Text(
                        text = "▾",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFA5B4FC),
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .background(menuBg)
                    .border(1.dp, palette.line2, RoundedCornerShape(13.dp)),
            ) {
                items.forEach { (value, display) ->
                    val isSel = value == selectedValue
                    val itemParts = display.split("·").map { it.trim() }
                    DropdownMenuItem(
                        onClick = {
                            onSelect(value)
                            expanded = false
                        },
                        modifier = if (isSel) {
                            Modifier
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0x526366F1), Color(0x52A855F7)),
                                    ),
                                )
                        } else {
                            Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = itemParts.firstOrNull().orEmpty(),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.txt,
                                    )
                                    if (itemParts.size > 1) {
                                        Text(
                                            text = itemParts.drop(1).joinToString(" · "),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.mut,
                                        )
                                    }
                                }
                                if (isSel) {
                                    Text(
                                        text = "✓",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFFA5B4FC),
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

// DocsPage and AboutPage live in StudioDocsAndAbout.kt (mirrored from #docsPage & #aboutPage in index.html)

// =================================== PROFILE PAGE (#profilePage) ===================================

@Composable
fun ProfilePage(
    viewModel: EditorViewModel,
    isWideScreen: Boolean,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val palette = LocalStudioPalette.current
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val active = projects.count { !it.trashed }
    val trashed = projects.count { it.trashed }
    val totalMedia = projects.sumOf { it.mediaCount }

    PageBackgroundContainer(isWideScreen) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                PageHead(
                    title = "Local Workspace",
                    subtitle = "On-device projects, folders & BYOK stats.",
                    icon = StudioIcons.User,
                    trailing = {
                        StudioGhostButton(label = "Back", icon = StudioIcons.Back, compact = true, onClick = onBack)
                    },
                )
            }
            item {
                StudioPanelCard {
                    Text("On-Device Mode (No Account)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Video-Editor-AI stores every project, folder, script, chat message, theme preference, and BYOK API key strictly on this device.",
                        fontSize = 12.5.sp,
                        color = palette.mut,
                        lineHeight = 18.sp,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatMiniCard("Projects", active.toString(), Modifier.weight(1f))
                        StatMiniCard("Folders", folders.size.toString(), Modifier.weight(1f))
                        StatMiniCard("Media", totalMedia.toString(), Modifier.weight(1f))
                        StatMiniCard("Trash", trashed.toString(), Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.optionBg)
            .border(1.dp, palette.line, RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
        Text(label, fontSize = 10.5.sp, color = palette.mut)
    }
}

// ======================= TOOL ENTRY PAGES (Poster / Captions / Clipper) =======================

@Composable
fun StudioToolEntryPage(
    title: String,
    subtitle: String,
    icon: ImageVector,
    primaryActionLabel: String,
    chips: List<String>,
    isWideScreen: Boolean,
    onBack: () -> Unit,
    onLaunchProject: (title: String) -> Unit,
) {
    BackHandler { onBack() }
    val palette = LocalStudioPalette.current
    var selectedChip by remember { mutableStateOf(chips.firstOrNull().orEmpty()) }
    var prompt by remember { mutableStateOf("") }

    PageBackgroundContainer(isWideScreen) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.card)
                                .border(1.dp, palette.line, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(StudioIcons.Back, contentDescription = "Back", tint = palette.txt, modifier = Modifier.size(18.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
                        Text(subtitle, fontSize = 12.sp, color = palette.mut, lineHeight = 16.sp)
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    chips.forEach { chip ->
                        val sel = chip == selectedChip
                        Surface(
                            onClick = { selectedChip = chip },
                            shape = RoundedCornerShape(999.dp),
                            color = if (sel) palette.acc else palette.card,
                            border = BorderStroke(1.dp, if (sel) Color.Transparent else palette.line),
                        ) {
                            Text(
                                chip,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) Color.White else palette.mut,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
            item {
                StudioPanelCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 10.dp),
                    ) {
                        Icon(icon, null, tint = palette.acc, modifier = Modifier.size(18.dp))
                        Text(selectedChip.ifEmpty { title }, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                    }
                    StudioInputField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        placeholder = "Describe what you want to create or edit...",
                        singleLine = false,
                        minLines = 4,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    StudioPrimaryButton(
                        label = primaryActionLabel,
                        icon = StudioIcons.Spark,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val projTitle = prompt.trim().take(34).ifEmpty { title }
                            onLaunchProject(projTitle)
                        },
                    )
                }
            }
        }
    }
}
