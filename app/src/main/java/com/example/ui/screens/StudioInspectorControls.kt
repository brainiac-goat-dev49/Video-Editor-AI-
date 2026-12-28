package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.StudioIcons
import com.example.ui.theme.LocalStudioPalette
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Shared inspector controls implementing Concat's tactile Rail dragger, scrub NumberField,
 * KeyCluster, Param row, SwitchRow, and collapsible SectionHeader — styled in Video-Editor-AI's
 * own dark/cyan studio palette.
 */
internal val STUDIO_ACCENT_TEAL = Color(0xFF2DD4BF)

fun linearGainToDb(gain: Float): Float =
    if (gain <= 0.0005f) -60f else (20f * log10(gain)).coerceIn(-60f, 24f)

fun dbToLinearGain(db: Float): Float =
    if (db <= -59.5f) 0f else 10f.pow(db / 20f).coerceIn(0f, 16f)

fun formatParamDb(db: Float): String = when {
    db <= -59.5f -> "Silent"
    abs(db) < 0.05f -> "0.0 dB"
    db > 0f -> "+${String.format(Locale.US, "%.1f", db)} dB"
    else -> "${String.format(Locale.US, "%.1f", db)} dB"
}

private fun snapToStep(raw: Float, min: Float, max: Float, step: Float): Float {
    val safeStep = if (step > 0f) step else 0.01f
    val snapped = min + ((raw - min) / safeStep).roundToInt() * safeStep
    return snapped.coerceIn(min, max)
}

/**
 * Concat-style `Rail` slider:
 * - 4dp hairline groove track with accent fill running to the center of the dragger
 * - Flat-sided vertical chip grip (`11dp` wide, `18dp` -> `22dp` tall while pressed), light fill
 *   contrasting the accent bar so it always reads clearly
 * - Tap to jump, drag to ride smoothly, double-tap to reset to [defaultValue]
 */
@Composable
fun StudioRail(
    value: Float,
    min: Float,
    max: Float,
    step: Float = 0.01f,
    defaultValue: Float = min,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    val density = LocalDensity.current
    val span = (max - min).coerceAtLeast(0.00001f)
    val frac = ((value - min) / span).coerceIn(0f, 1f)
    var widthPx by remember { mutableIntStateOf(1) }
    var isPressed by remember { mutableStateOf(false) }
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestMin by rememberUpdatedState(min)
    val latestMax by rememberUpdatedState(max)
    val latestStep by rememberUpdatedState(step)
    val latestDefault by rememberUpdatedState(defaultValue)
    val gripHeight by animateDpAsState(
        targetValue = if (isPressed) 22.dp else 18.dp,
        animationSpec = tween(durationMillis = 100),
        label = "railGripHeight",
    )
    val insetDp = 5.5.dp
    val insetPx = with(density) { insetDp.toPx() }
    val grooveFill = if (palette.isLight) Color(0xFFCBD5E1) else Color(0xFF0A0D16)
    val grooveBorder = if (palette.isLight) Color(0xFF94A3B8) else Color(0xFF283147)
    val gripFill = when {
        isPressed -> Color.White
        palette.isLight -> Color(0xFFF8FAFC)
        else -> Color(0xFFE2E8F0)
    }
    val gripBorder = if (palette.isLight) Color(0xFF334155) else Color(0xFF0F172A)

    fun applyAtX(xPx: Float) {
        val usable = (widthPx - 2f * insetPx).coerceAtLeast(1f)
        val f = ((xPx - insetPx) / usable).coerceIn(0f, 1f)
        val next = snapToStep(latestMin + f * (latestMax - latestMin).coerceAtLeast(0.00001f), latestMin, latestMax, latestStep)
        latestOnChange(next)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onDoubleTap = {
                        latestOnChange(snapToStep(latestDefault, latestMin, latestMax, latestStep))
                    },
                    onTap = { pos -> applyAtX(pos.x) },
                )
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { start ->
                        isPressed = true
                        applyAtX(start.x)
                    },
                    onDragEnd = { isPressed = false },
                    onDragCancel = { isPressed = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        applyAtX(change.position.x)
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(28.dp)) {
            val usableW = (size.width - 2f * insetPx).coerceAtLeast(1f)
            val cy = size.height / 2f
            val trackH = 4.dp.toPx()
            val trackR = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            val trackTop = cy - trackH / 2f

            // Hairline groove track
            drawRoundRect(
                color = grooveFill,
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackH),
                cornerRadius = trackR,
            )
            // Accent fill running to center of the chip grip
            val centerFillX = insetPx + usableW * frac
            drawRoundRect(
                color = if (enabled) STUDIO_ACCENT_TEAL else STUDIO_ACCENT_TEAL.copy(alpha = 0.4f),
                topLeft = Offset(0f, trackTop),
                size = Size(centerFillX.coerceIn(0f, size.width), trackH),
                cornerRadius = trackR,
            )
            // Thin groove border
            drawRoundRect(
                color = grooveBorder,
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackH),
                cornerRadius = trackR,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
            )

            // Raised flat-sided vertical chip grip
            val gripW = 11.dp.toPx()
            val gripH = gripHeight.toPx()
            val gx = (centerFillX - gripW / 2f).coerceIn(0f, (size.width - gripW).coerceAtLeast(0f))
            val gy = cy - gripH / 2f
            val gripR = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.32f),
                topLeft = Offset(gx, gy + 1.dp.toPx()),
                size = Size(gripW, gripH),
                cornerRadius = gripR,
            )
            drawRoundRect(
                color = if (enabled) gripFill else gripFill.copy(alpha = 0.5f),
                topLeft = Offset(gx, gy),
                size = Size(gripW, gripH),
                cornerRadius = gripR,
            )
            drawRoundRect(
                color = if (isPressed) STUDIO_ACCENT_TEAL else gripBorder,
                topLeft = Offset(gx, gy),
                size = Size(gripW, gripH),
                cornerRadius = gripR,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = if (isPressed) 1.5.dp.toPx() else 1.dp.toPx()),
            )
        }
    }
}

/**
 * Concat-style `NumberField`: compact chip with monospace value and separated muted trailing unit
 * segment. Drag left/right anywhere on the chip to scrub; tap to type an exact number.
 */
@Composable
fun StudioScrubNumberField(
    value: Float,
    min: Float,
    max: Float,
    step: Float = 1f,
    unit: String = "",
    unitScale: Float = 1f,
    enabled: Boolean = true,
    displayOverride: String? = null,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    var showTypeDialog by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var dragAccPx by remember { mutableFloatStateOf(0f) }
    var dragStartVal by remember { mutableFloatStateOf(value) }
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestVal by rememberUpdatedState(value)
    val latestMin by rememberUpdatedState(min)
    val latestMax by rememberUpdatedState(max)
    val latestStep by rememberUpdatedState(step)

    val scaledVal = value * unitScale
    val decimals = when {
        step * unitScale < 0.01f -> 3
        step * unitScale < 0.1f -> 2
        step * unitScale < 1f -> 1
        else -> 0
    }
    val formatted = displayOverride ?: when (decimals) {
        0 -> "${scaledVal.roundToInt()}"
        1 -> String.format(Locale.US, "%.1f", scaledVal)
        2 -> String.format(Locale.US, "%.2f", scaledVal)
        else -> String.format(Locale.US, "%.3f", scaledVal)
    }

    val fieldBg = if (isScrubbing) {
        if (palette.isLight) Color(0xFFDBEAFE) else Color(0xFF1F2A44)
    } else {
        if (palette.isLight) Color(0xFFE2E8F0) else Color(0xFF171D2E)
    }
    val unitBg = if (palette.isLight) Color(0xFFCBD5E1) else Color(0xFF0F1422)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(fieldBg)
            .border(
                width = 1.dp,
                color = if (isScrubbing) STUDIO_ACCENT_TEAL else palette.line2,
                shape = RoundedCornerShape(7.dp),
            )
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(onTap = { showTypeDialog = true })
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = {
                        isScrubbing = true
                        dragAccPx = 0f
                        dragStartVal = latestVal
                    },
                    onDragEnd = { isScrubbing = false },
                    onDragCancel = { isScrubbing = false },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccPx += dragAmount
                        val pxPerStep = 4f
                        val next = snapToStep(
                            dragStartVal + (dragAccPx / pxPerStep) * latestStep,
                            latestMin,
                            latestMax,
                            latestStep,
                        )
                        latestOnChange(next)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(30.dp),
        ) {
            Text(
                text = formatted,
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = if (enabled) palette.txt else palette.mut,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            if (unit.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(unitBg)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = unit,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.mut,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    if (showTypeDialog) {
        var draft by remember(value) { mutableStateOf(formatted) }
        AlertDialog(
            onDismissRequest = { showTypeDialog = false },
            containerColor = palette.cardSolid,
            title = {
                Text(
                    text = "Enter value${if (unit.isNotBlank()) " ($unit)" else ""}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.txt,
                )
            },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            val parsed = draft.trim().toFloatOrNull()
                            if (parsed != null) {
                                onValueChange((parsed / unitScale).coerceIn(min, max))
                            }
                            showTypeDialog = false
                        },
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("param_number_input"),
                )
            },
            dismissButton = {
                TextButton(onClick = { showTypeDialog = false }) {
                    Text("Cancel", color = palette.mut)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = draft.trim().toFloatOrNull()
                        if (parsed != null) {
                            onValueChange((parsed / unitScale).coerceIn(min, max))
                        }
                        showTypeDialog = false
                    },
                ) {
                    Text("Apply", color = STUDIO_ACCENT_TEAL, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

/**
 * Concat-style `KeyCluster`: `[‹ ◆ ›]` stepping playhead between keyframes and toggling a key.
 */
@Composable
fun StudioKeyCluster(
    hasKeyHere: Boolean,
    hasAnyKey: Boolean,
    canPrev: Boolean,
    canNext: Boolean,
    onPrev: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(24.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(enabled = canPrev, onClick = onPrev),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                StudioIcons.ChevLeft,
                contentDescription = "Previous keyframe",
                tint = if (canPrev) palette.txt else palette.mut.copy(alpha = 0.3f),
                modifier = Modifier.size(13.dp),
            )
        }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(26.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (hasKeyHere) StudioIcons.KeyframeFilled else StudioIcons.Keyframe,
                contentDescription = if (hasKeyHere) "Remove keyframe" else "Add keyframe",
                tint = when {
                    hasKeyHere -> Color(0xFFFACC15)
                    hasAnyKey -> STUDIO_ACCENT_TEAL
                    else -> palette.mut
                },
                modifier = Modifier.size(14.dp),
            )
        }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(24.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(enabled = canNext, onClick = onNext),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                StudioIcons.ChevRight,
                contentDescription = "Next keyframe",
                tint = if (canNext) palette.txt else palette.mut.copy(alpha = 0.3f),
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

/**
 * Concat-style `Param` row:
 * - Line 1: Label (double-tap resets) + optional formatted readout + optional `KeyCluster`
 * - Line 2 (when [showRail] is true): `StudioRail` + scrubbable `StudioScrubNumberField`
 */
@Composable
fun StudioParamRow(
    label: String,
    value: Float,
    min: Float,
    max: Float,
    step: Float = 1f,
    defaultValue: Float = min,
    unit: String = "",
    unitScale: Float = 1f,
    readoutText: String? = null,
    showRail: Boolean = true,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    trailingKeyCluster: (@Composable () -> Unit)? = null,
) {
    val palette = LocalStudioPalette.current
    val isModified = abs(value - defaultValue) > ((max - min).coerceAtLeast(0.01f) * 0.005f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (isModified) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isModified) palette.txt else palette.mut,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .pointerInput(defaultValue, enabled) {
                        if (!enabled) return@pointerInput
                        detectTapGestures(onDoubleTap = { onValueChange(defaultValue) })
                    }
                    .padding(vertical = 2.dp),
            )
            Spacer(modifier = Modifier.weight(1f))
            if (readoutText != null) {
                Text(
                    text = readoutText,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = if (isModified) STUDIO_ACCENT_TEAL else palette.mut,
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
            if (!showRail) {
                StudioScrubNumberField(
                    value = value,
                    min = min,
                    max = max,
                    step = step,
                    unit = unit,
                    unitScale = unitScale,
                    enabled = enabled,
                    onValueChange = onValueChange,
                )
            }
            if (trailingKeyCluster != null) {
                Spacer(modifier = Modifier.width(4.dp))
                trailingKeyCluster()
            }
        }
        if (showRail) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudioRail(
                    value = value,
                    min = min,
                    max = max,
                    step = step,
                    defaultValue = defaultValue,
                    enabled = enabled,
                    onValueChange = onValueChange,
                    modifier = Modifier.weight(1f),
                )
                StudioScrubNumberField(
                    value = value,
                    min = min,
                    max = max,
                    step = step,
                    unit = unit,
                    unitScale = unitScale,
                    enabled = enabled,
                    onValueChange = onValueChange,
                )
            }
        }
    }
}

@Composable
fun StudioSwitchRow(
    label: String,
    checked: Boolean,
    subtitle: String? = null,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) palette.txt else palette.mut,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = palette.mut,
                    maxLines = 2,
                )
            }
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = STUDIO_ACCENT_TEAL,
            ),
        )
    }
}

@Composable
fun StudioSubhead(
    title: String,
    summary: String = "",
    modifier: Modifier = Modifier,
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp,
                color = palette.mut,
                modifier = Modifier.weight(1f),
            )
            if (summary.isNotBlank()) {
                Text(
                    text = summary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = STUDIO_ACCENT_TEAL,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.line),
        )
    }
}
