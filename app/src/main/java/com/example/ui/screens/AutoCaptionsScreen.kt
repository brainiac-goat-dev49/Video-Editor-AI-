package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.AppPermissionsHelper
import com.example.data.GeminiByokClient
import com.example.data.LocalMediaHelper
import com.example.data.VoiceAndSpeechEngine
import com.example.data.WebAndMediaTools
import com.example.ui.components.MicrophoneRationaleDialog
import com.example.ui.components.StudioGhostButton
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioInputField
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private val CAP_LANGUAGES = listOf("English (en-US)" to "en-US", "Spanish (es-ES)" to "es-ES", "French (fr-FR)" to "fr-FR", "German (de-DE)" to "de-DE", "Hindi (hi-IN)" to "hi-IN", "Japanese (ja-JP)" to "ja-JP", "Portuguese (pt-BR)" to "pt-BR", "Chinese (zh-CN)" to "zh-CN")

private data class CaptionStyleState(
    val presetName: String = "Hormozi Bold",
    val textColorHex: String = "#ffffff",
    val bgHex: String = "rgba(2,6,23,.78)",
    val fontSizeSp: Int = 22,
    val yPercent: Float = 82f,
    val uppercase: Boolean = false,
    val bold: Boolean = true,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoCaptionsScreen(
    viewModel: EditorViewModel,
    isWideScreen: Boolean,
    onBack: () -> Unit,
    onOpenInWorkspace: () -> Unit,
) {
    BackHandler { onBack() }
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val voiceEngine = remember { VoiceAndSpeechEngine(context) }
    DisposableEffect(Unit) { onDispose { voiceEngine.release() } }

    var mediaUri by remember { mutableStateOf<String?>(null) }
    var mediaThumbUri by remember { mutableStateOf<String?>(null) }
    var mediaTitle by remember { mutableStateOf("Import Video, Audio, or Text to begin") }
    var selectedLangLabel by remember { mutableStateOf(CAP_LANGUAGES.first().first) }
    var selectedLangTag by remember { mutableStateOf(CAP_LANGUAGES.first().second) }
    var scriptText by remember { mutableStateOf("") }
    var aiDirection by remember { mutableStateOf("") }
    var rightTab by remember { mutableIntStateOf(0) } // 0 Lines, 1 Style
    var style by remember { mutableStateOf(CaptionStyleState()) }

    val lines = remember {
        mutableStateListOf<GeminiByokClient.StudioCaptionLine>().apply {
            add(GeminiByokClient.StudioCaptionLine("cap_0", 0f, 3.0f, "Tap Dictate, Import Text, or AI Auto-Caption to begin."))
        }
    }

    var isPlaying by remember { mutableStateOf(false) }
    var playSec by remember { mutableFloatStateOf(0f) }
    val totalDurSec = (lines.maxOfOrNull { it.endSec } ?: 10f).coerceAtLeast(6f)

    var isBusy by remember { mutableStateOf(false) }
    var isDictating by remember { mutableStateOf(false) }
    var showMicRationale by remember { mutableStateOf(false) }
    var statusTxt by remember { mutableStateOf("") }

    LaunchedEffect(isPlaying, totalDurSec) {
        while (isPlaying) {
            delay(80L)
            playSec += 0.08f
            if (playSec >= totalDurSec) {
                playSec = 0f
                isPlaying = false
            }
        }
    }

    val visualPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            statusTxt = "Caching media offline..."
            scope.launch {
                val cached = WebAndMediaTools.copyUriToOfflineCache(context, uri.toString(), "caption_media")
                val info = LocalMediaHelper.inspectAndThumbnail(context, cached, "Imported media")
                mediaUri = cached
                mediaThumbUri = info.thumbUri
                mediaTitle = info.displayName
                statusTxt = "${info.kind.replaceFirstChar { it.uppercase() }} ready offline — run AI Auto-Caption or Dictate"
            }
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            mediaTitle = uri.lastPathSegment?.substringAfterLast('/') ?: "Imported audio"
            statusTxt = "Audio attached — dictate or run AI Auto-Caption"
        }
    }
    val textPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            if (content.isNotBlank()) {
                scriptText = content.take(8000)
                val parsed = GeminiByokClient.splitTextToCaptionLines(scriptText, 18f)
                lines.clear()
                lines.addAll(parsed)
                statusTxt = "Imported ${parsed.size} lines from text file"
            }
        }
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            isDictating = true
            statusTxt = "Listening offline ($selectedLangTag)..."
            voiceEngine.startDictation(
                languageTag = selectedLangTag,
                preferOffline = true,
                onPartial = { statusTxt = "Hearing: $it" },
                onFinal = { text ->
                    isDictating = false
                    scriptText = if (scriptText.isBlank()) text else "$scriptText\n$text"
                    val parsed = GeminiByokClient.splitTextToCaptionLines(scriptText, 15f)
                    lines.clear()
                    lines.addAll(parsed)
                    statusTxt = "Transcribed & timed ${parsed.size} lines"
                },
                onError = { err -> isDictating = false; statusTxt = err },
            )
        } else {
            statusTxt = "Microphone permission required for live STT dictation."
        }
    }

    fun shareSubtitle(format: String) {
        val text = when (format) {
            "srt" -> buildSrt(lines)
            "vtt" -> buildVtt(lines)
            else -> lines.joinToString("\n") { it.text }
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "captions.$format")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(send, "Export .$format")) }
    }

    val activeLine = lines.firstOrNull { playSec >= it.startSec && playSec <= it.endSec }

    val bgMod = if (palette.isLight) {
        Modifier.background(Brush.verticalGradient(0f to palette.hmGradTop, 0.35f to palette.hmGradMid, 1f to palette.hmBg))
    } else {
        Modifier.background(palette.bg)
    }

    val imeVisible = WindowInsets.isImeVisible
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isWideScreen) 24.dp else 16.dp, vertical = 14.dp)
                .padding(bottom = if (isWideScreen || imeVisible) 24.dp else 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top bar
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.widthIn(min = 220.dp),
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
                            Icon(StudioIcons.Back, contentDescription = "Back", tint = palette.txt, modifier = Modifier.size(18.dp))
                        }
                    }
                    Column {
                        Text("Auto Captions Studio", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
                        Text("Transcribe, live STT dictate, style & send to T1", fontSize = 11.5.sp, color = palette.mut)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioGhostButton(label = "SRT", icon = StudioIcons.Download, compact = true, onClick = { shareSubtitle("srt") })
                    StudioGhostButton(label = "VTT", icon = StudioIcons.Download, compact = true, onClick = { shareSubtitle("vtt") })
                    StudioPrimaryButton(
                        label = "Open in Workspace",
                        icon = StudioIcons.Film,
                        onClick = {
                            viewModel.openCaptionsInWorkspace(
                                title = "Captioned Video",
                                mediaUri = mediaUri,
                                lines = lines.toList(),
                                textColorHex = style.textColorHex,
                                textBg = style.bgHex,
                                fontSize = style.fontSizeSp + 6,
                                yPos = style.yPercent,
                            )
                            onOpenInWorkspace()
                        },
                    )
                }
            }

            // Import & AI Trigger Strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioGhostButton(label = "Import Video", icon = StudioIcons.Film, compact = true, onClick = {
                            visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        })
                        StudioGhostButton(label = "Import Audio", icon = StudioIcons.Music, compact = true, onClick = { audioPicker.launch("audio/*") })
                        StudioGhostButton(label = "Import TXT/SRT", icon = StudioIcons.File, compact = true, onClick = { textPicker.launch("text/*") })
                        StudioGhostButton(
                            label = if (isDictating) "Stop Mic" else "Dictate (STT)",
                            icon = StudioIcons.Mic,
                            compact = true,
                            onClick = {
                            if (isDictating) {
                                voiceEngine.stopDictation()
                                isDictating = false
                                statusTxt = "Stopped listening"
                            } else {
                                val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                    PackageManager.PERMISSION_GRANTED
                                if (ok) {
                                    isDictating = true
                                    statusTxt = "Listening offline ($selectedLangTag)..."
                                    voiceEngine.startDictation(
                                        languageTag = selectedLangTag,
                                        preferOffline = true,
                                        onPartial = { statusTxt = "Hearing: $it" },
                                        onFinal = { text ->
                                            isDictating = false
                                            scriptText = if (scriptText.isBlank()) text else "$scriptText\n$text"
                                            val parsed = GeminiByokClient.splitTextToCaptionLines(scriptText, 15f)
                                            lines.clear()
                                            lines.addAll(parsed)
                                            statusTxt = "Transcribed & timed ${parsed.size} lines"
                                        },
                                        onError = { err -> isDictating = false; statusTxt = err },
                                    )
                                } else {
                                    showMicRationale = true
                                }
                            }
                        })
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CAP_LANGUAGES.forEach { (label, tag) ->
                            OverlayPillChip(label.substringBefore(" "), selectedLangTag == tag) {
                                selectedLangLabel = label
                                selectedLangTag = tag
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioPrimaryButton(
                            label = if (isBusy) "Captioning..." else "AI Auto-Caption",
                            icon = StudioIcons.Spark,
                            enabled = !isBusy,
                            onClick = {
                                val eff = viewModel.effectiveAiConfigForCurrentProject()
                                isBusy = true
                                scope.launch {
                                    val (generated, note) = GeminiByokClient.generateAutoCaptions(
                                        apiKey = eff.apiKey,
                                        selectedModelId = eff.model,
                                        sourceText = scriptText.ifBlank { mediaTitle },
                                        language = selectedLangLabel,
                                        direction = aiDirection,
                                        totalDurationSec = totalDurSec,
                                    )
                                    isBusy = false
                                    lines.clear()
                                    lines.addAll(generated)
                                    scriptText = generated.joinToString("\n") { it.text }
                                    statusTxt = note
                                    playSec = 0f
                                }
                            },
                        )
                        if (isBusy || isDictating) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.acc)
                        }
                        if (statusTxt.isNotBlank()) {
                            Text(statusTxt, fontSize = 11.sp, color = palette.mut, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Live Caption Stage Preview
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF070A14)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val previewModel = mediaThumbUri ?: mediaUri
                        if (previewModel != null) {
                            AsyncImage(
                                model = previewModel,
                                contentDescription = mediaTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(StudioIcons.Captions, contentDescription = null, tint = Color(0xFF818CF8), modifier = Modifier.size(28.dp))
                                Text(mediaTitle, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                        val shownTxt = activeLine?.text ?: lines.firstOrNull()?.text.orEmpty()
                        if (shownTxt.isNotBlank()) {
                            val display = if (style.uppercase) shownTxt.uppercase() else shownTxt
                            val txtCol = parseCssColor(style.textColorHex, Color.White)
                            val bgCol = parseCssColor(style.bgHex, Color(0xCC020617))
                            Box(
                                modifier = Modifier
                                    .align(if (style.yPercent < 40f) Alignment.TopCenter else if (style.yPercent < 65f) Alignment.Center else Alignment.BottomCenter)
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(bgCol)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = display,
                                    color = txtCol,
                                    fontSize = style.fontSizeSp.sp,
                                    fontWeight = if (style.bold) FontWeight.ExtraBold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = { isPlaying = !isPlaying }) {
                            Icon(if (isPlaying) StudioIcons.Pause else StudioIcons.Play, contentDescription = "Play preview", tint = palette.txt, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            "${String.format(Locale.US, "%.1f", playSec)}s / ${String.format(Locale.US, "%.1f", totalDurSec)}s",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.txt,
                        )
                        Slider(
                            value = playSec.coerceIn(0f, totalDurSec),
                            onValueChange = { playSec = it },
                            valueRange = 0f..totalDurSec,
                            colors = SliderDefaults.colors(thumbColor = palette.acc, activeTrackColor = palette.acc),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Script Editor
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Script / Transcript Editor", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioGhostButton(label = "Split Lines", icon = StudioIcons.Check, compact = true, onClick = {
                                val parsed = GeminiByokClient.splitTextToCaptionLines(scriptText, totalDurSec)
                                lines.clear()
                                lines.addAll(parsed)
                                statusTxt = "Split into ${parsed.size} timed lines"
                            })
                            StudioGhostButton(label = "Copy", icon = StudioIcons.Copy, compact = true, onClick = {
                                clipboard.setText(AnnotatedString(scriptText))
                                viewModel.showToast("Script copied")
                            })
                        }
                    }
                    StudioInputField(
                        value = scriptText,
                        onValueChange = { scriptText = it },
                        placeholder = "Paste script, dictated speech, or imported subtitles here...",
                        singleLine = false,
                        minLines = 4,
                    )
                    StudioInputField(
                        value = aiDirection,
                        onValueChange = { aiDirection = it },
                        placeholder = "Optional AI direction (e.g. 'Punchy 4-word Reels captions' or 'Translate to Spanish')",
                    )
                }
            }

            // Lines vs Group Styling Panel
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OverlayPillChip("Caption Lines (${lines.size})", rightTab == 0) { rightTab = 0 }
                        OverlayPillChip("Styling Presets", rightTab == 1) { rightTab = 1 }
                        Spacer(modifier = Modifier.weight(1f))
                        if (rightTab == 0) {
                            StudioGhostButton(label = "+ Line", compact = true, onClick = {
                                val s = lines.maxOfOrNull { it.endSec } ?: 0f
                                lines.add(GeminiByokClient.StudioCaptionLine("cap_${System.currentTimeMillis()}", s, s + 2.5f, "New caption line"))
                            })
                        }
                    }

                    if (rightTab == 0) {
                        lines.forEachIndexed { idx, line ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.optionBg)
                                    .border(1.dp, palette.line, RoundedCornerShape(10.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(String.format(Locale.US, "%.1fs", line.startSec), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.acc)
                                    Text(String.format(Locale.US, "%.1fs", line.endSec), fontSize = 9.sp, color = palette.mut)
                                }
                                StudioInputField(
                                    value = line.text,
                                    onValueChange = { lines[idx] = line.copy(text = it) },
                                    placeholder = "Caption text",
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { if (lines.size > 1) lines.removeAt(idx) }) {
                                    Icon(StudioIcons.Trash, contentDescription = "Remove line", tint = palette.dangerText, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                CaptionStyleState("Hormozi Bold", "#fde047", "rgba(0,0,0,.78)", 24, 80f, true, true),
                                CaptionStyleState("Cinematic Minimal", "#ffffff", "rgba(0,0,0,.40)", 18, 86f, false, false),
                                CaptionStyleState("Neon Karaoke", "#22d3ee", "rgba(15,23,42,.85)", 22, 82f, true, true),
                                CaptionStyleState("News Lower-Third", "#ffffff", "rgba(79,70,229,.90)", 19, 86f, false, true),
                                CaptionStyleState("Clean Pill Box", "#0f172a", "#ffffff", 20, 82f, false, true),
                            ).forEach { pr ->
                                OverlayPillChip(pr.presetName, style.presetName == pr.presetName) { style = pr }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Size", fontSize = 11.sp, color = palette.mut, modifier = Modifier.width(38.dp))
                            Slider(
                                value = style.fontSizeSp.toFloat(),
                                onValueChange = { style = style.copy(fontSizeSp = it.toInt()) },
                                valueRange = 14f..34f,
                                colors = SliderDefaults.colors(thumbColor = palette.acc, activeTrackColor = palette.acc),
                                modifier = Modifier.weight(1f),
                            )
                            Text("${style.fontSizeSp}sp", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Pos Y", fontSize = 11.sp, color = palette.mut, modifier = Modifier.width(38.dp))
                            Slider(
                                value = style.yPercent,
                                onValueChange = { style = style.copy(yPercent = it) },
                                valueRange = 18f..90f,
                                colors = SliderDefaults.colors(thumbColor = palette.acc, activeTrackColor = palette.acc),
                                modifier = Modifier.weight(1f),
                            )
                            Text("${style.yPercent.toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { style = style.copy(bold = !style.bold) }) {
                                Checkbox(checked = style.bold, onCheckedChange = { style = style.copy(bold = it) }, colors = CheckboxDefaults.colors(checkedColor = palette.acc))
                                Text("Bold", fontSize = 12.sp, color = palette.txt)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { style = style.copy(uppercase = !style.uppercase) }) {
                                Checkbox(checked = style.uppercase, onCheckedChange = { style = style.copy(uppercase = it) }, colors = CheckboxDefaults.colors(checkedColor = palette.acc))
                                Text("UPPERCASE", fontSize = 12.sp, color = palette.txt)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMicRationale) {
        MicrophoneRationaleDialog(
            featureName = "Live Speech-to-Text Captions",
            onAllow = {
                showMicRationale = false
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onOpenSettings = {
                showMicRationale = false
                AppPermissionsHelper.openAppSettings(context)
            },
            onDismiss = { showMicRationale = false },
        )
    }
}

private fun formatSrtTs(sec: Float, comma: Boolean): String {
    val totalMs = (sec.coerceAtLeast(0f) * 1000f).toLong()
    val h = totalMs / 3_600_000L
    val m = (totalMs % 3_600_000L) / 60_000L
    val s = (totalMs % 60_000L) / 1000L
    val ms = totalMs % 1000L
    val sep = if (comma) ',' else '.'
    return String.format(Locale.US, "%02d:%02d:%02d%c%03d", h, m, s, sep, ms)
}

private fun buildSrt(lines: List<GeminiByokClient.StudioCaptionLine>): String =
    lines.mapIndexed { idx, l ->
        "${idx + 1}\n${formatSrtTs(l.startSec, true)} --> ${formatSrtTs(l.endSec, true)}\n${l.text}"
    }.joinToString("\n\n")

private fun buildVtt(lines: List<GeminiByokClient.StudioCaptionLine>): String =
    "WEBVTT\n\n" + lines.joinToString("\n\n") { l ->
        "${formatSrtTs(l.startSec, false)} --> ${formatSrtTs(l.endSec, false)}\n${l.text}"
    }
