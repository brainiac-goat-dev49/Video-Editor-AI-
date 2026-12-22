package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TimelineClip
import com.example.data.TrackType
import com.example.ui.components.StudioIcons
import com.example.ui.theme.LocalStudioPalette
import kotlin.math.roundToInt

private val TEAL_ACCENT = Color(0xFF14B8A6)

@Composable
fun FxOrFilterGridOverlay(
    clip: TimelineClip?,
    isFilter: Boolean,
    onSelectFx: (String) -> Unit,
    onChangeFxSpeed: (Float) -> Unit,
    onChangeFxRange: (Float) -> Unit,
    onResetSheet: () -> Unit,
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

    val activeKey = if (clip.fx == "bw") "noir" else clip.fx.ifBlank { "none" }
    val filtered = remember(items, curTab, search) {
        val q = search.trim().lowercase()
        items.filter { it.cats.contains(curTab) && (q.isEmpty() || it.label.lowercase().contains(q)) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (palette.isLight) Color(0xFFF8FAFC) else Color(0xFF0A0D16)),
    ) {
        // Search row + Done checkmark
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
                            text = if (isFilter) "Search filters" else "Search effects",
                            fontSize = 12.sp,
                            color = palette.mut,
                        )
                    }
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.txt, fontSize = 12.sp),
                        cursorBrush = SolidColor(palette.acc),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            IconButton(onClick = onDone) {
                Icon(StudioIcons.Check, contentDescription = "Done", tint = palette.txt, modifier = Modifier.size(20.dp))
            }
        }

        // Category tabs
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
                    Text(
                        text = tab,
                        fontSize = 11.5.sp,
                        fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (on) palette.txt else palette.mut,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.dp)
                            .background(if (on) TEAL_ACCENT else Color.Transparent),
                    )
                }
            }
        }

        // Grid of thumbnails
        if (filtered.isEmpty()) {
            EmptyOverlayNote("No matches")
        } else {
            val rows = filtered.chunked(4)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 172.dp)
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
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(9.dp))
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
                                            shape = RoundedCornerShape(9.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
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

        // Bottom Speed / Range adjust sheet
        if (showAdjustSheet && activeKey != "none") {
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
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onResetSheet)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(StudioIcons.Regen, contentDescription = "Reset", tint = palette.mut, modifier = Modifier.size(13.dp))
                        Text("Reset", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.mut)
                    }
                    Text(activeLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                    IconButton(onClick = { showAdjustSheet = false }) {
                        Icon(StudioIcons.Check, contentDescription = "Close adjust", tint = palette.txt, modifier = Modifier.size(16.dp))
                    }
                }
                if (!isFilter) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Speed", fontSize = 11.sp, color = palette.mut, modifier = Modifier.width(44.dp))
                        Slider(
                            value = clip.fxSpeed,
                            onValueChange = onChangeFxSpeed,
                            valueRange = 0f..2f,
                            colors = SliderDefaults.colors(thumbColor = TEAL_ACCENT, activeTrackColor = TEAL_ACCENT),
                            modifier = Modifier.weight(1f),
                        )
                        Text("${"%.2f".format(clip.fxSpeed)}x", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt, modifier = Modifier.width(40.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Range", fontSize = 11.sp, color = palette.mut, modifier = Modifier.width(44.dp))
                    Slider(
                        value = clip.fxRange,
                        onValueChange = onChangeFxRange,
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = TEAL_ACCENT, activeTrackColor = TEAL_ACCENT),
                        modifier = Modifier.weight(1f),
                    )
                    Text("${clip.fxRange.roundToInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt, modifier = Modifier.width(40.dp))
                }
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
        // Top Tabs: Presets | Filters | Adjust | Video quality | Check
        Row(
            modifier = Modifier
                .fillMaxWidth()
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
                Icon(StudioIcons.Check, contentDescription = "Done", tint = palette.txt, modifier = Modifier.size(19.dp))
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
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (on) TEAL_ACCENT else palette.mut,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { mode = id }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                )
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
                            Icon(StudioIcons.Spark, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text("Apply Smart look", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        } else if (!kindOk || clip == null) {
            EmptyOverlayNote("Adjust applies to video and image clips — select one on the timeline (or an effect/filter clip).")
        } else {
            // 17 parameter horizontal strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ED_ADJ_PARAMS.forEach { p ->
                    val isSel = selectedParamId == p.id
                    val mod = adjIsModified(clip, p.id)
                    Column(
                        modifier = Modifier
                            .width(60.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) palette.acc.copy(alpha = 0.2f) else Color.Transparent)
                            .border(1.dp, if (isSel) TEAL_ACCENT else Color.Transparent, RoundedCornerShape(10.dp))
                            .clickable { selectedParamId = p.id }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (p.tag != null) {
                            Text(p.tag, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = TEAL_ACCENT)
                        }
                        if (p.id == "hsl") {
                            Text("HSL", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = if (isSel) TEAL_ACCENT else palette.txt)
                        } else {
                            Icon(
                                StudioIcons.Sliders,
                                contentDescription = p.label,
                                tint = if (isSel) TEAL_ACCENT else palette.txt,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(p.label, fontSize = 9.5.sp, color = if (isSel) TEAL_ACCENT else palette.mut, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (mod) TEAL_ACCENT else Color.Transparent),
                        )
                    }
                }
            }

            // Active slider(s)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
            ) {
                if (selectedParamId == "hsl") {
                    LabeledIntSlider("Hue", clip.hslH, -180, 180, "°") { onChangeHsl(it, clip.hslS, clip.hslL) }
                    LabeledIntSlider("Saturation", clip.hslS, -100, 100, "") { onChangeHsl(clip.hslH, it, clip.hslL) }
                    LabeledIntSlider("Luminance", clip.hslL, -100, 100, "") { onChangeHsl(clip.hslH, clip.hslS, it) }
                } else {
                    val def = ED_ADJ_PARAMS.firstOrNull { it.id == selectedParamId } ?: ED_ADJ_PARAMS.first()
                    val v = adjGetValue(clip, def.id)
                    LabeledIntSlider(def.label, v, def.min, def.max, if (def.id == "hue") "°" else "") {
                        onChangeParam(def.id, it)
                    }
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
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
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
    val palette = LocalStudioPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, fontSize = 11.sp, color = palette.mut, modifier = Modifier.width(68.dp), maxLines = 1)
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = min.toFloat()..max.toFloat(),
            colors = SliderDefaults.colors(thumbColor = TEAL_ACCENT, activeTrackColor = TEAL_ACCENT),
            modifier = Modifier.weight(1f),
        )
        Text("$value$unit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.txt, modifier = Modifier.width(42.dp))
    }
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
