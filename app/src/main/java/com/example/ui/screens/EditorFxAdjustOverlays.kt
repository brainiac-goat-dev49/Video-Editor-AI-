package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.TimelineClip
import com.example.data.TrackType
import com.example.data.displayThumbUri
import com.example.ui.components.StudioIcons
import com.example.ui.theme.LocalStudioPalette
import kotlin.math.abs
import kotlin.math.roundToInt

private val TEAL_ACCENT = Color(0xFF2DD4BF)

/**
 * Exact port of edMakeRuler() from index.html (lines 8127-8149):
 * 40 vertical ticks (major every 5th, teal center tick if symmetric -N..+N),
 * white vertical pill thumb, drag anywhere on ruler to scrub, double-tap to reset.
 */
@Composable
fun StudioTickRuler(
    label: String,
    valueText: String,
    value: Float,
    min: Float,
    max: Float,
    defaultValue: Float = 0f,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    val density = LocalDensity.current
    val span = (max - min).coerceAtLeast(0.0001f)
    val frac = ((value - min) / span).coerceIn(0f, 1f)
    val hasZeroCenter = min < 0f && max > 0f
    var trackWidthPx by remember { mutableIntStateOf(1) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.mut,
                maxLines = 1,
            )
            Text(
                text = valueText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (abs(value - defaultValue) > span * 0.01f) TEAL_ACCENT else palette.txt,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (palette.isLight) Color(0xFFE2E8F0) else Color(0xFF131722))
                .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(min, max, defaultValue) {
                    detectTapGestures(
                        onDoubleTap = { onValueChange(defaultValue) },
                        onTap = { pos ->
                            val f = (pos.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                            onValueChange(min + f * span)
                        },
                    )
                }
                .pointerInput(min, max) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val f = (change.position.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                        onValueChange(min + f * span)
                    }
                }
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ticks = 40
                val padX = 2.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val centerY = size.height / 2f
                val zeroIdx = if (hasZeroCenter) (((0f - min) / span) * ticks).roundToInt() else -1

                for (i in 0..ticks) {
                    val x = padX + (i / ticks.toFloat()) * usableW
                    val isMaj = i % 5 == 0
                    val isZero = hasZeroCenter && abs(i - zeroIdx) == 0
                    val h = when {
                        isZero -> 18.dp.toPx()
                        isMaj -> 14.dp.toPx()
                        else -> 8.dp.toPx()
                    }
                    val tickCol = when {
                        isZero -> TEAL_ACCENT
                        isMaj -> if (palette.isLight) Color(0xFF475569) else Color(0xFF94A3B8)
                        else -> if (palette.isLight) Color(0xFF94A3B8) else Color(0xFF475569)
                    }
                    drawLine(
                        color = tickCol,
                        start = Offset(x, centerY - h / 2f),
                        end = Offset(x, centerY + h / 2f),
                        strokeWidth = if (isZero) 2.2.dp.toPx() else if (isMaj) 1.5.dp.toPx() else 1.dp.toPx(),
                    )
                }

                // Active vertical white pill thumb (.edRulerThumb)
                val thumbX = padX + frac * usableW
                val thumbW = 6.dp.toPx()
                val thumbH = 22.dp.toPx()
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(thumbX - thumbW / 2f, centerY - thumbH / 2f),
                    size = Size(thumbW, thumbH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
                drawRoundRect(
                    color = TEAL_ACCENT,
                    topLeft = Offset(thumbX - thumbW / 2f + 1.5f, centerY - thumbH / 2f + 3f),
                    size = Size((thumbW - 3f).coerceAtLeast(1.5f), (thumbH - 6f).coerceAtLeast(4f)),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
        }
    }
}

@Composable
fun FxOrFilterGridOverlay(
    clip: TimelineClip?,
    isFilter: Boolean,
    onSelectFx: (String) -> Unit,
    onChangeFxSpeed: (Float) -> Unit,
    onChangeFxRange: (Float) -> Unit,
    onResetSheet: () -> Unit,
    onOpenSub: ((String, String) -> Unit)? = null,
    onApplyToAll: (() -> Unit)? = null,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    if (clip == null) {
        EmptyOverlayNote("Select a clip on the timeline to apply ${if (isFilter) "filters" else "effects"}.")
        return
    }
    val items = if (isFilter) ED_FILTER_LIST_V2 else ED_FX_LIST_V2
    val tabs = if (isFilter) FILTER_TABS else FX_TABS
    var curTab by remember(isFilter) { mutableStateOf("Trending") }
    var search by remember(isFilter) { mutableStateOf("") }
    var showAdjustSheet by remember(isFilter) { mutableStateOf(false) }
    var showFavsOnly by remember(isFilter) { mutableStateOf(false) }
    var savedKeys by remember(isFilter) { mutableStateOf(setOf<String>()) }
    val thumbUri = remember(clip.id, clip.mediaUri, clip.thumbUri) { clip.displayThumbUri() }

    val activeKey = if (clip.fx == "bw") "noir" else clip.fx.ifBlank { "none" }
    val filtered = remember(items, curTab, search, showFavsOnly, savedKeys) {
        val q = search.trim().lowercase()
        items.filter { item ->
            val tabOk = showFavsOnly || q.isNotEmpty() || item.cats.contains(curTab)
            val qOk = q.isEmpty() || item.label.lowercase().contains(q)
            val favOk = !showFavsOnly || item.key == "none" || item.key in savedKeys
            tabOk && qOk && favOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF0A0D16)),
    ) {
        // Optional Top Tabs for Filter suite (.edFxTopTabs) matching Screenshot_20261119-151052.png
        if (isFilter && onOpenSub != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (palette.isLight) Color.White else Color(0xFF0E1320))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OverlayHeaderTab("Presets", active = false, dot = true) { curTab = "Trending" }
                    OverlayHeaderTab("Filters", active = true, dot = false) {}
                    OverlayHeaderTab("Adjust", active = false, dot = false) { onOpenSub("adjust", "adjust_all") }
                    OverlayHeaderTab("Video quality", active = false, dot = false) { onOpenSub("edit", "quality") }
                }
                IconButton(onClick = onDone) {
                    Icon(StudioIcons.Check, contentDescription = "Done", tint = TEAL_ACCENT, modifier = Modifier.size(19.dp))
                }
            }
            HorizontalDivider(thickness = 1.dp, color = palette.line)
        }

        // Search row (+ Done check for Effects; + Apply to all for Filters)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (palette.isLight) Color(0xFFE2E8F0) else Color(0xFF1A1F2E))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(StudioIcons.Search, contentDescription = null, tint = palette.mut, modifier = Modifier.size(14.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (search.isEmpty()) {
                        Text(
                            text = if (isFilter) "Search filters" else "People are searching blur",
                            fontSize = 12.sp,
                            color = palette.mut,
                        )
                    }
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.txt, fontSize = 12.sp),
                        cursorBrush = SolidColor(TEAL_ACCENT),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            IconButton(
                onClick = { showFavsOnly = !showFavsOnly },
            ) {
                Icon(
                    imageVector = if (showFavsOnly) StudioIcons.BookmarkFill else StudioIcons.Bookmark,
                    contentDescription = if (showFavsOnly) "Show all" else "Show saved",
                    tint = if (showFavsOnly) TEAL_ACCENT else palette.mut,
                    modifier = Modifier.size(17.dp),
                )
            }
            if (isFilter && onApplyToAll != null) {
                Surface(
                    onClick = onApplyToAll,
                    shape = RoundedCornerShape(9.dp),
                    color = if (palette.isLight) Color(0xFFE2E8F0) else Color(0xFF1A1F2E),
                    border = BorderStroke(1.dp, palette.line),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(
                        text = "Apply to all",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.txt,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            } else {
                IconButton(onClick = onDone) {
                    Icon(StudioIcons.Check, contentDescription = "Done", tint = TEAL_ACCENT, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Category tabs with teal underline & optional active dot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            tabs.forEach { tab ->
                val on = tab == curTab
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { curTab = tab }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = tab,
                            fontSize = 11.5.sp,
                            fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (on) palette.txt else palette.mut,
                        )
                        if (tab == "Trending") {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(TEAL_ACCENT),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (on) TEAL_ACCENT else Color.Transparent),
                    )
                }
            }
        }

        // 4-Column Grid of FX / Filter Thumbnails
        if (filtered.isEmpty()) {
            EmptyOverlayNote("No matches")
        } else {
            val rows = filtered.chunked(4)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 176.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { item ->
                            val isOn = activeKey == item.key
                            val isSaved = item.key in savedKeys
                            val tileFilter = remember(item.key, clip.id) {
                                if (item.key == "none") null else ColorFilter.colorMatrix(buildClipColorMatrix(clip.copy(fx = item.key, fxRange = 100f), item.key))
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (isOn && item.key != "none") {
                                            showAdjustSheet = !showAdjustSheet
                                        } else {
                                            onSelectFx(item.key)
                                        }
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(62.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (item.key == "none") {
                                                Brush.linearGradient(listOf(Color(0xFF1F2937), Color(0xFF111827)))
                                            } else {
                                                Brush.linearGradient(listOf(Color(item.c1), Color(item.c2)))
                                            },
                                        )
                                        .border(
                                            width = if (isOn) 2.dp else 1.dp,
                                            color = if (isOn) TEAL_ACCENT else Color.White.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(10.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (item.key != "none" && thumbUri != null) {
                                        AsyncImage(
                                            model = thumbUri,
                                            contentDescription = item.label,
                                            contentScale = ContentScale.Crop,
                                            colorFilter = tileFilter,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        // Subtle cinematic tint hint for non-color FX presets
                                        if (item.key in listOf("leak", "glow", "disco", "partyflash", "chromatic", "glitch", "oldtv", "noir", "grim")) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.linearGradient(
                                                            listOf(
                                                                Color(item.c1).copy(alpha = 0.24f),
                                                                Color.Transparent,
                                                                Color(item.c2).copy(alpha = 0.26f),
                                                            ),
                                                        ),
                                                    ),
                                            )
                                        }
                                    }
                                    if (item.key != "none") {
                                        // Top-right bookmark toggle dot mirroring Screenshot_20261119-150431.png
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(3.dp)
                                                .clip(CircleShape)
                                                .background(Color(0x88000000))
                                                .clickable {
                                                    savedKeys = if (isSaved) savedKeys - item.key else savedKeys + item.key
                                                }
                                                .padding(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (isSaved) StudioIcons.BookmarkFill else StudioIcons.Bookmark,
                                                contentDescription = if (isSaved) "Unsave" else "Save",
                                                tint = if (isSaved) TEAL_ACCENT else Color.White.copy(alpha = 0.78f),
                                                modifier = Modifier.size(9.dp),
                                            )
                                        }
                                    }
                                    if (item.key == "none") {
                                        Text("⊘", fontSize = 18.sp, color = Color(0xFFCBD5E1))
                                    } else if (isOn) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color(0xCC000000))
                                                .clickable { showAdjustSheet = true }
                                                .padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(StudioIcons.Sliders, contentDescription = "Adjust", tint = Color.White, modifier = Modifier.size(11.dp))
                                            Text("Adjust", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = item.label,
                                    fontSize = 10.sp,
                                    fontWeight = if (isOn) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isOn) TEAL_ACCENT else palette.txt,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        repeat(4 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Bottom Adjust Sheet (Reset | Effect Name | Collapse chevron + sliders)
        if ((showAdjustSheet || isFilter) && activeKey != "none") {
            HorizontalDivider(thickness = 1.dp, color = palette.line)
            val activeLabel = items.firstOrNull { it.key == activeKey }?.label ?: "Adjust"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (palette.isLight) Color.White else Color(0xFF101524))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onResetSheet)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(StudioIcons.Regen, contentDescription = "Reset", tint = palette.mut, modifier = Modifier.size(13.dp))
                        Text("Reset", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.mut)
                    }
                    Text(activeLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                    if (showAdjustSheet) {
                        IconButton(onClick = { showAdjustSheet = false }) {
                            Icon(StudioIcons.ChevDown, contentDescription = "Close adjust", tint = palette.mut, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Text(
                            text = "${clip.fxRange.roundToInt()}%",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TEAL_ACCENT,
                            modifier = Modifier.padding(end = 4.dp),
                        )
                    }
                }
                if (!isFilter) {
                    StudioTickRuler(
                        label = "Speed",
                        valueText = "${"%.2f".format(clip.fxSpeed)}x",
                        value = clip.fxSpeed,
                        min = 0f,
                        max = 2f,
                        defaultValue = 1f,
                        onValueChange = { onChangeFxSpeed((it * 20f).roundToInt() / 20f) },
                    )
                }
                StudioTickRuler(
                    label = if (isFilter) "Intensity" else "Range",
                    valueText = "${clip.fxRange.roundToInt()}%",
                    value = clip.fxRange,
                    min = 0f,
                    max = 100f,
                    defaultValue = 100f,
                    onValueChange = { onChangeFxRange(it.roundToInt().toFloat()) },
                )
            }
        }
    }
}

@Composable
fun AdjustColorOverlay(
    clip: TimelineClip?,
    onOpenSub: (String, String) -> Unit,
    onApplySmart: () -> Unit,
    onChangeParam: (String, Int) -> Unit,
    onChangeHsl: (Int, Int, Int) -> Unit,
    onResetAll: () -> Unit,
    onApplyToAll: () -> Unit,
    onDone: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    var mode by remember { mutableStateOf("customize") }
    var selectedParamId by remember { mutableStateOf("brightness") }
    val kindOk = clip != null && clip.trackType != TrackType.AUDIO && clip.trackType != TrackType.TEXT

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF0A0D16)),
    ) {
        // Top Tabs: Presets • | Filters | Adjust | Video quality | Check
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (palette.isLight) Color.White else Color(0xFF0E1320))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OverlayHeaderTab("Presets", active = false, dot = true) { onOpenSub("filters", "filter_presets") }
                OverlayHeaderTab("Filters", active = false, dot = false) { onOpenSub("filters", "filter_presets") }
                OverlayHeaderTab("Adjust", active = true, dot = false) {}
                OverlayHeaderTab("Video quality", active = false, dot = false) { onOpenSub("edit", "quality") }
            }
            IconButton(onClick = onDone) {
                Icon(StudioIcons.Check, contentDescription = "Done", tint = TEAL_ACCENT, modifier = Modifier.size(19.dp))
            }
        }

        // Smart / Customize toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            listOf("smart" to "Smart", "customize" to "Customize").forEach { (id, label) ->
                val on = mode == id
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { mode = id }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (on) TEAL_ACCENT else palette.mut,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(2.dp)
                            .background(if (on) TEAL_ACCENT else Color.Transparent),
                    )
                }
            }
        }

        if (mode == "smart") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (kindOk) {
                        "Smart gives this clip a balanced auto-enhance — a touch of brightness, contrast, saturation, clarity and shadow lift. Fine-tune afterwards in Customize."
                    } else {
                        "Select a video or image clip to use Smart adjust."
                    },
                    fontSize = 12.sp,
                    color = palette.mut,
                )
                if (kindOk) {
                    Surface(
                        onClick = onApplySmart,
                        shape = RoundedCornerShape(10.dp),
                        color = TEAL_ACCENT,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(StudioIcons.Spark, contentDescription = null, tint = Color(0xFF042F2E), modifier = Modifier.size(14.dp))
                            Text("Apply Smart look", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF042F2E))
                        }
                    }
                }
            }
        } else if (!kindOk || clip == null) {
            EmptyOverlayNote("Adjust applies to video and image clips — select one on the timeline (or an effect/filter clip).")
        } else {
            // 17 parameter horizontal strip (with Free badge on Clarity + cyan pdot)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ED_ADJ_PARAMS.forEach { p ->
                    val isSel = selectedParamId == p.id
                    val mod = adjIsModified(clip, p.id)
                    Column(
                        modifier = Modifier
                            .width(62.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedParamId = p.id }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel) TEAL_ACCENT.copy(alpha = 0.2f) else if (palette.isLight) Color(0xFFE2E8F0) else Color(0xFF171B26))
                                    .border(
                                        width = if (isSel) 1.5.dp else 1.dp,
                                        color = if (isSel) TEAL_ACCENT else Color.White.copy(alpha = 0.1f),
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (p.id == "hsl") {
                                    Text(
                                        "HSL",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isSel) TEAL_ACCENT else palette.txt,
                                    )
                                } else {
                                    Icon(
                                        imageVector = adjParamIcon(p.id),
                                        contentDescription = p.label,
                                        tint = if (isSel) TEAL_ACCENT else palette.txt,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            if (p.tag != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = TEAL_ACCENT,
                                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-3).dp),
                                ) {
                                    Text(
                                        p.tag,
                                        fontSize = 6.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF042F2E),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                        Text(p.label, fontSize = 9.5.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium, color = if (isSel) TEAL_ACCENT else palette.mut, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (mod) TEAL_ACCENT else Color.Transparent),
                        )
                    }
                }
            }

            // Active tick ruler(s) (matching StudioTickRuler in index.html lines 8879-8916)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (selectedParamId == "hsl") {
                    StudioTickRuler(
                        label = "Hue",
                        valueText = "${clip.hslH}°",
                        value = clip.hslH.toFloat(),
                        min = -180f,
                        max = 180f,
                        defaultValue = 0f,
                        onValueChange = { onChangeHsl(it.roundToInt(), clip.hslS, clip.hslL) },
                    )
                    StudioTickRuler(
                        label = "Saturation",
                        valueText = "${clip.hslS}",
                        value = clip.hslS.toFloat(),
                        min = -100f,
                        max = 100f,
                        defaultValue = 0f,
                        onValueChange = { onChangeHsl(clip.hslH, it.roundToInt(), clip.hslL) },
                    )
                    StudioTickRuler(
                        label = "Luminance",
                        valueText = "${clip.hslL}",
                        value = clip.hslL.toFloat(),
                        min = -100f,
                        max = 100f,
                        defaultValue = 0f,
                        onValueChange = { onChangeHsl(clip.hslH, clip.hslS, it.roundToInt()) },
                    )
                } else if (selectedParamId == "graphs") {
                    val gv = adjGetValue(clip, "graphs")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Mini live tone-curve preview responding to graphs value
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (palette.isLight) Color(0xFFE2E8F0) else Color(0xFF131722))
                                .border(1.dp, palette.line, RoundedCornerShape(8.dp))
                                .padding(4.dp),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                for (i in 1..2) {
                                    drawLine(Color.White.copy(alpha = 0.08f), Offset(w * i / 3f, 0f), Offset(w * i / 3f, h), 1f)
                                    drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, h * i / 3f), Offset(w, h * i / 3f), 1f)
                                }
                                drawLine(Color.White.copy(alpha = 0.18f), Offset(0f, h), Offset(w, 0f), 1f)
                                val bend = (gv / 100f) * h * 0.36f
                                val path = Path().apply {
                                    moveTo(0f, h)
                                    cubicTo(w * 0.3f, h * 0.72f + bend, w * 0.7f, h * 0.28f - bend, w, 0f)
                                }
                                drawPath(path, TEAL_ACCENT, style = Stroke(width = 2.dp.toPx()))
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            StudioTickRuler(
                                label = "Tone Curve",
                                valueText = "$gv",
                                value = gv.toFloat(),
                                min = -100f,
                                max = 100f,
                                defaultValue = 0f,
                                onValueChange = { onChangeParam("graphs", it.roundToInt()) },
                            )
                        }
                    }
                } else {
                    val def = ED_ADJ_PARAMS.firstOrNull { it.id == selectedParamId } ?: ED_ADJ_PARAMS.first()
                    val v = adjGetValue(clip, def.id)
                    StudioTickRuler(
                        label = def.label,
                        valueText = if (def.id == "hue") "${v}°" else "$v",
                        value = v.toFloat(),
                        min = def.min.toFloat(),
                        max = def.max.toFloat(),
                        defaultValue = 0f,
                        onValueChange = { onChangeParam(def.id, it.roundToInt()) },
                    )
                }
            }
        }

        // Footer: Reset | Apply to all
        HorizontalDivider(thickness = 1.dp, color = palette.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = { if (kindOk) onResetAll() },
                enabled = kindOk,
                shape = RoundedCornerShape(8.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(StudioIcons.Regen, contentDescription = null, tint = if (kindOk) palette.txt else palette.mut, modifier = Modifier.size(13.dp))
                    Text("Reset", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (kindOk) palette.txt else palette.mut)
                }
            }
            Surface(
                onClick = { if (kindOk) onApplyToAll() },
                enabled = kindOk,
                shape = RoundedCornerShape(8.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(StudioIcons.Layers, contentDescription = null, tint = if (kindOk) palette.txt else palette.mut, modifier = Modifier.size(13.dp))
                    Text("Apply to all", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (kindOk) palette.txt else palette.mut)
                }
            }
        }
    }
}

@Composable
private fun OverlayHeaderTab(
    label: String,
    active: Boolean,
    dot: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (active) palette.txt else palette.mut,
            )
            if (dot) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(TEAL_ACCENT),
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(2.dp)
                .background(if (active) TEAL_ACCENT else Color.Transparent),
        )
    }
}

@Composable
fun LabeledIntSlider(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    unit: String,
    onValueChange: (Int) -> Unit,
) {
    val defVal = remember(min, max) { if (min == 0) 0 else if (min < 0 && max > 0) 0 else ((min + max) / 2) }
    StudioTickRuler(
        label = label,
        valueText = "$value$unit",
        value = value.toFloat(),
        min = min.toFloat(),
        max = max.toFloat(),
        defaultValue = defVal.toFloat(),
        onValueChange = { onValueChange(it.roundToInt()) },
    )
}

private fun adjParamIcon(id: String): ImageVector = when (id) {
    "brightness" -> StudioIcons.Sun
    "contrast" -> StudioIcons.Contrast
    "saturation" -> StudioIcons.Droplet
    "brilliance" -> StudioIcons.Brilliance
    "sharpen" -> StudioIcons.Triangle
    "clarity" -> StudioIcons.Clarity
    "graphs" -> StudioIcons.Curve
    "highlights" -> StudioIcons.Highlights
    "shadows" -> StudioIcons.Shadows
    "whites" -> StudioIcons.Whites
    "blacks" -> StudioIcons.Blacks
    "temp" -> StudioIcons.Temp
    "hue" -> StudioIcons.Hue
    "fade" -> StudioIcons.Fade
    "vignette" -> StudioIcons.Vignette
    "grain" -> StudioIcons.Grain
    else -> StudioIcons.Sliders
}

@Composable
fun EmptyOverlayNote(text: String) {
    val palette = LocalStudioPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 12.sp, color = palette.mut)
    }
}
