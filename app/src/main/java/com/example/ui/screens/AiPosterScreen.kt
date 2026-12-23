package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import coil.compose.AsyncImage
import com.example.data.GeminiByokClient
import com.example.data.IMAGE_MODEL_OPTIONS
import com.example.ui.components.StudioGhostButton
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioInputField
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.theme.LocalStudioPalette
import com.example.viewmodel.EditorViewModel
import kotlinx.coroutines.launch

private val POSTER_ASPECTS = listOf("3:4" to "3:4 Poster", "1:1" to "1:1 Square", "9:16" to "9:16 Story", "16:9" to "16:9 Wide", "4:3" to "4:3 Classic")
private val POSTER_STYLES = listOf("Auto", "Cinematic Movie Poster", "Photorealistic Editorial", "3D Octane Product Render", "Minimalist Swiss Graphic", "Cyberpunk Neon Noir", "Anime Key Visual", "Vintage 35mm Film Still", "Luxury Magazine Cover", "Bold Commercial Ad", "Fine Art Oil Painting")
private val POSTER_LIGHTS = listOf("Auto", "Golden Hour Sun", "Dramatic Rim Light", "Soft Studio Softbox", "Neon Volumetric Fog", "Moody Chiaroscuro", "High-Key Commercial")
private val POSTER_CAMS = listOf("Auto", "Wide Establishing Shot", "Medium Hero Portrait", "Extreme Close-Up Macro", "Low-Angle Dramatic", "Overhead Flat-Lay", "35mm Anamorphic Cinema", "85mm Shallow DoF")
private val POSTER_PALETTES = listOf("Auto", "Teal & Orange Cinema", "Warm Vintage Film", "Monochrome High-Contrast", "Vibrant Electric Pop", "Pastel Editorial Dream", "Luxury Gold & Obsidian", "Cyber Violet & Cyan")
private val POSTER_MOODS = listOf("Auto", "Epic & Dramatic", "Clean & Minimal", "Playful & Energetic", "Dark & Mysterious", "Serene & Artistic", "Bold High-Impact")
private val POSTER_LAYOUTS = listOf("None (Pure Artwork)", "Bold Headline Movie Poster", "Minimalist Bottom Title", "Magazine Cover Masthead", "YouTube High-CTR Thumbnail", "Social Promo Ad Card")
private val POSTER_STRENGTHS = listOf("Subtle Retouch", "Balanced Restyle", "Creative Reimagine")

private data class GeneratedPosterItem(
    val uri: String,
    val prompt: String,
    val aspect: String,
    val modelUsed: String,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiPosterScreen(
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

    var mode by remember { mutableStateOf("t2i") } // t2i | i2i | i2p
    var refUri by remember { mutableStateOf<String?>(null) }
    var prompt by remember { mutableStateOf("") }
    var refinedNote by remember { mutableStateOf("") }
    var negativePrompt by remember { mutableStateOf("") }
    var useWebGrounding by remember { mutableStateOf(false) }

    var selectedModel by remember { mutableStateOf(viewModel.globalAiConfig.value.imageModel) }
    var aspect by remember { mutableStateOf("3:4") }
    var style by remember { mutableStateOf(POSTER_STYLES.first()) }
    var light by remember { mutableStateOf(POSTER_LIGHTS.first()) }
    var camera by remember { mutableStateOf(POSTER_CAMS.first()) }
    var colorPal by remember { mutableStateOf(POSTER_PALETTES.first()) }
    var mood by remember { mutableStateOf(POSTER_MOODS.first()) }
    var layout by remember { mutableStateOf(POSTER_LAYOUTS.first()) }
    var strength by remember { mutableStateOf(POSTER_STRENGTHS[1]) }
    var batchCount by remember { mutableIntStateOf(1) }

    var isBusy by remember { mutableStateOf(false) }
    var busyLabel by remember { mutableStateOf("Working on your visual...") }
    var errorMsg by remember { mutableStateOf("") }
    var i2pResult by remember { mutableStateOf("") }
    val gallery = remember { mutableStateListOf<GeneratedPosterItem>() }
    var mainItem by remember { mutableStateOf<GeneratedPosterItem?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            refUri = uri.toString()
            errorMsg = ""
        }
    }

    val bgMod = if (palette.isLight) {
        Modifier.background(Brush.verticalGradient(0f to palette.hmGradTop, 0.35f to palette.hmGradMid, 1f to palette.hmBg))
    } else {
        Modifier.background(palette.bg)
    }

    fun runPrimaryAction() {
        val eff = viewModel.effectiveAiConfigForCurrentProject()
        if (eff.apiKey.isBlank()) {
            errorMsg = "Add your Gemini API key in AI Settings to run AI Poster Studio."
            return
        }
        if ((mode == "i2i" || mode == "i2p") && refUri == null) {
            errorMsg = "Upload a reference image first for this mode."
            return
        }
        isBusy = true
        errorMsg = ""
        if (mode == "i2p") {
            busyLabel = "Analyzing visual composition..."
            scope.launch {
                val res = GeminiByokClient.imageToPrompt(
                    context = context,
                    apiKey = eff.apiKey,
                    selectedModelId = eff.model,
                    imageUri = refUri.orEmpty(),
                    extraDirection = prompt.trim(),
                )
                isBusy = false
                if (res.ok) {
                    i2pResult = res.text
                    viewModel.showToast("Breakdown ready (${res.modelUsed})")
                } else {
                    errorMsg = res.text
                }
            }
            return
        }

        val composedPrompt = buildString {
            append(prompt.trim().ifEmpty { "Bold cinematic studio poster artwork" })
            if (style != "Auto") append(". Visual style: $style")
            if (light != "Auto") append(". Lighting: $light")
            if (camera != "Auto") append(". Camera: $camera")
            if (colorPal != "Auto") append(". Color palette: $colorPal")
            if (mood != "Auto") append(". Mood: $mood")
            if (!layout.startsWith("None")) append(". Layout: $layout")
            if (mode == "i2i") append(". Transform strength: $strength")
        }
        scope.launch {
            var successes = 0
            for (i in 1..batchCount) {
                busyLabel = if (batchCount > 1) "Generating variation $i of $batchCount..." else "Generating poster..."
                val res = GeminiByokClient.generatePosterImage(
                    context = context,
                    apiKey = eff.apiKey,
                    selectedImageModelId = selectedModel,
                    prompt = if (batchCount > 1) "$composedPrompt (variation $i)" else composedPrompt,
                    aspectRatio = aspect,
                    negativePrompt = negativePrompt,
                    referenceImageUri = if (mode == "i2i") refUri else null,
                )
                if (res.ok && res.localUri != null) {
                    val item = GeneratedPosterItem(res.localUri, composedPrompt, aspect, res.modelUsed)
                    gallery.add(0, item)
                    mainItem = item
                    successes++
                } else {
                    errorMsg = res.error
                    break
                }
            }
            isBusy = false
            if (successes > 0) viewModel.showToast("Generated $successes poster(s) offline")
        }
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
            // Header (.stTopBar)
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
                        Text("AI Poster Studio", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
                        Text("Text-to-Image, Img2Img, Image-to-Prompt & Batch", fontSize = 11.5.sp, color = palette.mut)
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.card)
                        .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                        .padding(3.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("t2i" to "Text → Image", "i2i" to "Img → Img", "i2p" to "Img → Prompt").forEach { (k, label) ->
                        val active = mode == k
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) palette.acc else Color.Transparent)
                                .clickable { mode = k; errorMsg = "" }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                        ) {
                            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else palette.mut)
                        }
                    }
                }
            }

            // Stage Preview Panel
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val ratioVal = when (mainItem?.aspect ?: aspect) {
                        "1:1" -> 1f
                        "9:16" -> 9f / 16f
                        "16:9" -> 16f / 9f
                        "4:3" -> 4f / 3f
                        else -> 3f / 4f
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(ratioVal.coerceIn(0.6f, 1.9f))
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF070A14))
                            .border(1.dp, palette.line2, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (mainItem != null) {
                            AsyncImage(
                                model = mainItem!!.uri,
                                contentDescription = "Generated poster",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(StudioIcons.Image, contentDescription = null, tint = Color(0xFF818CF8), modifier = Modifier.size(34.dp))
                                Text("Poster Canvas Ready", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text(
                                    "Generate single or batch posters via your Gemini BYOK image model, or switch to Img → Prompt for a deep visual breakdown.",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF94A3B8),
                                    textAlign = TextAlign.Center,
                                    lineHeight = 16.sp,
                                )
                            }
                        }
                        if (isBusy) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(Color(0xCC060913)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(color = palette.acc, strokeWidth = 3.dp)
                                    Text(busyLabel, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }

                    if (mainItem != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            StudioPrimaryButton(
                                label = "Send to Workspace",
                                icon = StudioIcons.Film,
                                onClick = {
                                    viewModel.openPosterInWorkspace(
                                        title = prompt.trim().take(28).ifEmpty { "AI Poster" },
                                        localUri = mainItem!!.uri,
                                        aspectRatio = mainItem!!.aspect,
                                    )
                                    onOpenInWorkspace()
                                },
                            )
                            StudioGhostButton(
                                label = "Edit in Img2Img",
                                icon = StudioIcons.Image,
                                compact = true,
                                onClick = { refUri = mainItem!!.uri; mode = "i2i" },
                            )
                            StudioGhostButton(
                                label = "Img → Prompt",
                                icon = StudioIcons.Search,
                                compact = true,
                                onClick = { refUri = mainItem!!.uri; mode = "i2p"; runPrimaryAction() },
                            )
                        }
                    }

                    if (gallery.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("SESSION GALLERY (${gallery.size})", fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = palette.mut)
                            Text(
                                "Clear",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.acc,
                                modifier = Modifier.clickable { gallery.clear(); mainItem = null },
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            gallery.forEach { item ->
                                AsyncImage(
                                    model = item.uri,
                                    contentDescription = item.prompt,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(if (mainItem?.uri == item.uri) 2.dp else 1.dp, if (mainItem?.uri == item.uri) palette.acc else palette.line, RoundedCornerShape(10.dp))
                                        .clickable { mainItem = item },
                                )
                            }
                        }
                    }

                    if (i2pResult.isNotBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.optionBg)
                                .border(1.dp, palette.line2, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Forensic Image-to-Prompt", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.txt)
                                StudioGhostButton(
                                    label = "Copy",
                                    icon = StudioIcons.Copy,
                                    compact = true,
                                    onClick = {
                                        clipboard.setText(AnnotatedString(i2pResult))
                                        viewModel.showToast("Prompt analysis copied")
                                    },
                                )
                            }
                            Text(i2pResult, fontSize = 11.5.sp, color = palette.txt, lineHeight = 17.sp)
                        }
                    }
                }
            }

            // Controls Panel
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Reference image drop zone
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.optionBg)
                            .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                            .clickable { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (refUri != null) {
                            AsyncImage(
                                model = refUri,
                                contentDescription = "Reference image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(9.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Reference image attached", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                                Text("Tap to replace", fontSize = 10.5.sp, color = palette.mut)
                            }
                            StudioGhostButton(label = "Remove", compact = true, onClick = { refUri = null })
                        } else {
                            Icon(StudioIcons.Upload, contentDescription = null, tint = palette.acc, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (mode == "t2i") "Reference Image (optional)" else "Upload Reference Image (required)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.txt,
                                )
                                Text("PNG, JPG, WebP from Photo Picker", fontSize = 10.5.sp, color = palette.mut)
                            }
                        }
                    }

                    // Prompt + Refine button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (mode == "i2p") "Optional Focus Note" else "Creative Prompt",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.txt,
                        )
                        if (mode != "i2p") {
                            StudioGhostButton(
                                label = "AI Refine",
                                icon = StudioIcons.Spark,
                                compact = true,
                                onClick = {
                                    val eff = viewModel.effectiveAiConfigForCurrentProject()
                                    if (eff.apiKey.isBlank()) {
                                        errorMsg = "Add your Gemini API key in AI Settings first."
                                        return@StudioGhostButton
                                    }
                                    isBusy = true
                                    busyLabel = "Refining prompt..."
                                    scope.launch {
                                        val res = GeminiByokClient.refinePosterPrompt(
                                            apiKey = eff.apiKey,
                                            selectedModelId = eff.model,
                                            rawPrompt = prompt,
                                            style = style,
                                            lighting = light,
                                            camera = camera,
                                            palette = colorPal,
                                            mood = mood,
                                            layout = layout,
                                            webSearch = useWebGrounding,
                                        )
                                        isBusy = false
                                        if (res.ok) {
                                            prompt = res.text.trim()
                                            refinedNote = "Refined via ${res.modelUsed}"
                                        } else {
                                            errorMsg = res.text
                                        }
                                    }
                                },
                            )
                        }
                    }
                    StudioInputField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        placeholder = "Describe your poster, subject, mood, lighting, typography, and composition...",
                        singleLine = false,
                        minLines = 3,
                    )
                    if (refinedNote.isNotBlank()) {
                        Text(refinedNote, fontSize = 10.5.sp, color = Color(0xFF14B8A6), fontWeight = FontWeight.SemiBold)
                    }

                    if (mode != "i2p") {
                        PosterDropdownRow(
                            leftLabel = "Image Model",
                            leftVal = IMAGE_MODEL_OPTIONS.firstOrNull { it.first == selectedModel }?.second?.substringBefore("·")?.trim() ?: selectedModel,
                            leftOptions = IMAGE_MODEL_OPTIONS.map { it.first to it.second },
                            onLeftPick = { selectedModel = it },
                            rightLabel = "Aspect Ratio",
                            rightVal = POSTER_ASPECTS.firstOrNull { it.first == aspect }?.second ?: aspect,
                            rightOptions = POSTER_ASPECTS,
                            onRightPick = { aspect = it },
                        )
                        PosterDropdownRow(
                            leftLabel = "Visual Style",
                            leftVal = style,
                            leftOptions = POSTER_STYLES.map { it to it },
                            onLeftPick = { style = it },
                            rightLabel = "Lighting",
                            rightVal = light,
                            rightOptions = POSTER_LIGHTS.map { it to it },
                            onRightPick = { light = it },
                        )
                        PosterDropdownRow(
                            leftLabel = "Camera",
                            leftVal = camera,
                            leftOptions = POSTER_CAMS.map { it to it },
                            onLeftPick = { camera = it },
                            rightLabel = "Palette",
                            rightVal = colorPal,
                            rightOptions = POSTER_PALETTES.map { it to it },
                            onRightPick = { colorPal = it },
                        )
                        PosterDropdownRow(
                            leftLabel = "Mood",
                            leftVal = mood,
                            leftOptions = POSTER_MOODS.map { it to it },
                            onLeftPick = { mood = it },
                            rightLabel = "Layout",
                            rightVal = layout,
                            rightOptions = POSTER_LAYOUTS.map { it to it },
                            onRightPick = { layout = it },
                        )
                        PosterDropdownRow(
                            leftLabel = "Batch Count",
                            leftVal = "$batchCount image${if (batchCount > 1) "s" else ""}",
                            leftOptions = (1..4).map { "$it" to "$it Variation${if (it > 1) "s" else ""}" },
                            onLeftPick = { batchCount = it.toIntOrNull() ?: 1 },
                            rightLabel = "Img2Img Strength",
                            rightVal = strength,
                            rightOptions = POSTER_STRENGTHS.map { it to it },
                            onRightPick = { strength = it },
                        )
                        StudioInputField(
                            value = negativePrompt,
                            onValueChange = { negativePrompt = it },
                            placeholder = "Negative / Avoid (optional): watermark, blurry text, clutter...",
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { useWebGrounding = !useWebGrounding },
                        ) {
                            Checkbox(
                                checked = useWebGrounding,
                                onCheckedChange = { useWebGrounding = it },
                                colors = CheckboxDefaults.colors(checkedColor = palette.acc),
                            )
                            Text("Use Web Search grounding context when refining prompt", fontSize = 11.5.sp, color = palette.txt)
                        }
                    }

                    if (errorMsg.isNotBlank()) {
                        Text(errorMsg, fontSize = 11.5.sp, color = palette.dangerText, lineHeight = 16.sp)
                    }

                    StudioPrimaryButton(
                        label = when {
                            isBusy -> busyLabel
                            mode == "i2p" -> "Analyze Image → Prompt"
                            mode == "i2i" -> "Restyle Image ($batchCount)"
                            else -> "Generate Poster ($batchCount)"
                        },
                        icon = if (mode == "i2p") StudioIcons.Search else StudioIcons.Spark,
                        enabled = !isBusy,
                        onClick = ::runPrimaryAction,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterDropdownRow(
    leftLabel: String,
    leftVal: String,
    leftOptions: List<Pair<String, String>>,
    onLeftPick: (String) -> Unit,
    rightLabel: String,
    rightVal: String,
    rightOptions: List<Pair<String, String>>,
    onRightPick: (String) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PosterSelectBox(leftLabel, leftVal, leftOptions, onLeftPick, Modifier.weight(1f))
        PosterSelectBox(rightLabel, rightVal, rightOptions, onRightPick, Modifier.weight(1f))
    }
}

@Composable
private fun PosterSelectBox(
    label: String,
    valueLabel: String,
    options: List<Pair<String, String>>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = palette.mut)
        Box {
            Surface(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = palette.inputBg,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Text(
                    text = valueLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.txt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (k, disp) ->
                    DropdownMenuItem(
                        text = { Text(disp, fontSize = 12.5.sp) },
                        onClick = { expanded = false; onPick(k) },
                    )
                }
            }
        }
    }
}
