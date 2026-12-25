package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
    data class BulletItem(val text: String, val indent: Int = 0) : MdBlock
    data class NumberedItem(val index: String, val text: String) : MdBlock
    data class BlockQuote(val text: String) : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data object Divider : MdBlock
}

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    val lines = raw.replace("\r\n", "\n").split('\n')
    val blocks = mutableListOf<MdBlock>()
    var i = 0
    val paraBuf = mutableListOf<String>()

    fun flushPara() {
        if (paraBuf.isNotEmpty()) {
            blocks.add(MdBlock.Paragraph(paraBuf.joinToString("\n")))
            paraBuf.clear()
        }
    }

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        // Fenced code block
        if (trimmed.startsWith("```")) {
            flushPara()
            val lang = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size) i++
            blocks.add(MdBlock.CodeBlock(lang, codeLines.joinToString("\n")))
            continue
        }

        // Blank line
        if (trimmed.isEmpty()) {
            flushPara()
            i++
            continue
        }

        // Horizontal rule
        if (trimmed.matches(Regex("^(-{3,}|\\*{3,}|_{3,})$"))) {
            flushPara()
            blocks.add(MdBlock.Divider)
            i++
            continue
        }

        // Markdown table (| a | b | followed by | --- | --- |)
        if (
            trimmed.startsWith("|") &&
            i + 1 < lines.size &&
            lines[i + 1].trim().matches(Regex("^\\|?\\s*:?-+:?\\s*(\\|\\s*:?-+:?\\s*)+\\|?$"))
        ) {
            flushPara()
            val headers = splitTableRow(trimmed)
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().startsWith("|")) {
                rows.add(splitTableRow(lines[i].trim()))
                i++
            }
            if (headers.isNotEmpty()) {
                blocks.add(MdBlock.Table(headers, rows))
            }
            continue
        }

        // Headings (# .. ######)
        val headingMatch = Regex("^(#{1,6})\\s+(.*)$").find(trimmed)
        if (headingMatch != null) {
            flushPara()
            blocks.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2].trim()))
            i++
            continue
        }

        // Blockquote
        if (trimmed.startsWith(">")) {
            flushPara()
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteLines.add(lines[i].trim().removePrefix(">").trim())
                i++
            }
            blocks.add(MdBlock.BlockQuote(quoteLines.joinToString("\n")))
            continue
        }

        // Bullet list item
        val bulletMatch = Regex("^(\\s*)[-*•+]\\s+(.*)$").find(line)
        if (bulletMatch != null) {
            flushPara()
            val indent = (bulletMatch.groupValues[1].length / 2).coerceIn(0, 3)
            blocks.add(MdBlock.BulletItem(bulletMatch.groupValues[2], indent))
            i++
            continue
        }

        // Numbered list item
        val numMatch = Regex("^\\s*(\\d+[.)])\\s+(.*)$").find(line)
        if (numMatch != null) {
            flushPara()
            blocks.add(MdBlock.NumberedItem(numMatch.groupValues[1], numMatch.groupValues[2]))
            i++
            continue
        }

        paraBuf.add(line)
        i++
    }
    flushPara()
    return blocks
}

private fun splitTableRow(row: String): List<String> =
    row.trim()
        .removePrefix("|")
        .removeSuffix("|")
        .split('|')
        .map { it.trim() }

private fun buildInlineMarkdown(
    text: String,
    baseColor: Color,
    codeBg: Color,
    codeFg: Color,
    linkColor: Color,
): AnnotatedString = buildAnnotatedString {
    var idx = 0
    val len = text.length

    while (idx < len) {
        // Inline link [label](url)
        if (text[idx] == '[') {
            val closeBracket = text.indexOf(']', idx + 1)
            if (closeBracket > idx + 1 && closeBracket + 1 < len && text[closeBracket + 1] == '(') {
                val closeParen = text.indexOf(')', closeBracket + 2)
                if (closeParen > closeBracket + 2) {
                    val label = text.substring(idx + 1, closeBracket)
                    val url = text.substring(closeBracket + 2, closeParen).trim()
                    val start = length
                    pushStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.SemiBold))
                    append(label)
                    pop()
                    addStringAnnotation(tag = "URL", annotation = url, start = start, end = length)
                    idx = closeParen + 1
                    continue
                }
            }
        }

        // Inline code `code`
        if (text[idx] == '`') {
            val end = text.indexOf('`', idx + 1)
            if (end > idx + 1) {
                pushStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBg,
                        color = codeFg,
                        fontSize = 12.5.sp,
                    ),
                )
                append(" ")
                append(text.substring(idx + 1, end))
                append(" ")
                pop()
                idx = end + 1
                continue
            }
        }

        // Bold+Italic ***text***
        if (text.startsWith("***", idx)) {
            val end = text.indexOf("***", idx + 3)
            if (end > idx + 3) {
                pushStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic))
                append(text.substring(idx + 3, end))
                pop()
                idx = end + 3
                continue
            }
        }

        // Bold **text** or __text__
        if (text.startsWith("**", idx) || text.startsWith("__", idx)) {
            val marker = text.substring(idx, idx + 2)
            val end = text.indexOf(marker, idx + 2)
            if (end > idx + 2) {
                pushStyle(SpanStyle(fontWeight = FontWeight.ExtraBold))
                append(text.substring(idx + 2, end))
                pop()
                idx = end + 2
                continue
            }
        }

        // Strikethrough ~~text~~
        if (text.startsWith("~~", idx)) {
            val end = text.indexOf("~~", idx + 2)
            if (end > idx + 2) {
                pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = baseColor.copy(alpha = 0.7f)))
                append(text.substring(idx + 2, end))
                pop()
                idx = end + 2
                continue
            }
        }

        // Italic *text*
        if (text[idx] == '*' && idx + 1 < len && text[idx + 1] != ' ' && text[idx + 1] != '*') {
            val end = text.indexOf('*', idx + 1)
            if (end > idx + 1 && text[end - 1] != ' ') {
                pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                append(text.substring(idx + 1, end))
                pop()
                idx = end + 1
                continue
            }
        }

        // Bare URL https://...
        if (text.startsWith("https://", idx) || text.startsWith("http://", idx)) {
            val end = text.indexOfAny(charArrayOf(' ', '\n', '\t', ')', ']', '"', '>'), idx)
                .let { if (it == -1) len else it }
            val url = text.substring(idx, end).trimEnd('.', ',', ';', ':')
            if (url.length > 8) {
                val start = length
                pushStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
                append(url)
                pop()
                addStringAnnotation(tag = "URL", annotation = url, start = start, end = length)
                idx += url.length
                continue
            }
        }

        append(text[idx])
        idx++
    }
}

/**
 * Clean, card-safe Markdown renderer for chat bubbles.
 * Handles headings, bold/italic/strikethrough, inline code, fenced code blocks with copy,
 * bullets, numbered lists, blockquotes, dividers, links, and horizontally scrollable tables
 * without ever overflowing its parent card bounds.
 */
@Composable
fun ChatMarkdownText(
    markdown: String,
    textColor: Color,
    mutedColor: Color,
    accentColor: Color,
    isLight: Boolean,
    isUserBubble: Boolean = false,
    onOpenUrl: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val codeBg = when {
        isUserBubble -> Color.White.copy(alpha = 0.22f)
        isLight -> Color(0xFFE2E8F0)
        else -> Color(0xFF1E293B)
    }
    val codeFg = when {
        isUserBubble -> Color.White
        isLight -> Color(0xFF3730A3)
        else -> Color(0xFF67E8F9)
    }
    val linkColor = when {
        isUserBubble -> Color.White
        isLight -> Color(0xFF2563EB)
        else -> Color(0xFF7DD3FC)
    }
    val blockBg = if (isLight) Color(0xFFF1F5F9) else Color(0xFF060A16)
    val blockBorder = if (isLight) Color(0xFFCBD5E1) else Color(0x3394A3B8)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val fs = when (block.level) {
                        1 -> 17.sp
                        2 -> 15.5.sp
                        3 -> 14.5.sp
                        else -> 13.5.sp
                    }
                    InlineMdLine(
                        text = block.text,
                        style = TextStyle(
                            color = textColor,
                            fontSize = fs,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = (fs.value + 5f).sp,
                        ),
                        baseColor = textColor,
                        codeBg = codeBg,
                        codeFg = codeFg,
                        linkColor = linkColor,
                        onOpenUrl = onOpenUrl,
                    )
                }

                is MdBlock.Paragraph -> {
                    InlineMdLine(
                        text = block.text,
                        style = TextStyle(
                            color = textColor,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                        ),
                        baseColor = textColor,
                        codeBg = codeBg,
                        codeFg = codeFg,
                        linkColor = linkColor,
                        onOpenUrl = onOpenUrl,
                    )
                }

                is MdBlock.BulletItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indent * 12).dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(
                            text = if (block.indent > 0) "◦" else "•",
                            color = if (isUserBubble) Color.White else accentColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 20.sp,
                        )
                        InlineMdLine(
                            text = block.text,
                            style = TextStyle(
                                color = textColor,
                                fontSize = 13.5.sp,
                                lineHeight = 19.5.sp,
                            ),
                            baseColor = textColor,
                            codeBg = codeBg,
                            codeFg = codeFg,
                            linkColor = linkColor,
                            onOpenUrl = onOpenUrl,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MdBlock.NumberedItem -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = block.index,
                            color = if (isUserBubble) Color.White else accentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 19.5.sp,
                        )
                        InlineMdLine(
                            text = block.text,
                            style = TextStyle(
                                color = textColor,
                                fontSize = 13.5.sp,
                                lineHeight = 19.5.sp,
                            ),
                            baseColor = textColor,
                            codeBg = codeBg,
                            codeFg = codeFg,
                            linkColor = linkColor,
                            onOpenUrl = onOpenUrl,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MdBlock.BlockQuote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isUserBubble) Color.White.copy(alpha = 0.12f) else accentColor.copy(alpha = 0.10f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(20.dp)
                                .background(if (isUserBubble) Color.White else accentColor),
                        )
                        InlineMdLine(
                            text = block.text,
                            style = TextStyle(
                                color = if (isUserBubble) Color.White.copy(alpha = 0.92f) else mutedColor,
                                fontSize = 13.sp,
                                fontStyle = FontStyle.Italic,
                                lineHeight = 18.5.sp,
                            ),
                            baseColor = mutedColor,
                            codeBg = codeBg,
                            codeFg = codeFg,
                            linkColor = linkColor,
                            onOpenUrl = onOpenUrl,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                        )
                    }
                }

                is MdBlock.CodeBlock -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(blockBg)
                            .border(1.dp, blockBorder, RoundedCornerShape(10.dp))
                            .clipToBounds(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isLight) Color(0xFFE2E8F0) else Color(0xFF0F172A))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = block.language.ifBlank { "code" }.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = mutedColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { clipboard.setText(AnnotatedString(block.code)) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(StudioIcons.Copy, contentDescription = "Copy code", tint = accentColor, modifier = Modifier.size(11.dp))
                                Text("Copy", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accentColor)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp),
                        ) {
                            Text(
                                text = block.code,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = if (isLight) Color(0xFF0F172A) else Color(0xFFE2E8F0),
                                softWrap = false,
                            )
                        }
                    }
                }

                is MdBlock.Table -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, blockBorder, RoundedCornerShape(10.dp))
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.background(if (isLight) Color(0xFFE2E8F0) else Color(0xFF1E293B)),
                            ) {
                                block.headers.forEach { h ->
                                    Text(
                                        text = h,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = textColor,
                                        modifier = Modifier
                                            .width(116.dp)
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            block.rows.forEachIndexed { rIdx, row ->
                                HorizontalDivider(thickness = 0.8.dp, color = blockBorder)
                                Row(
                                    modifier = Modifier.background(
                                        if (rIdx % 2 == 1) blockBg else Color.Transparent,
                                    ),
                                ) {
                                    block.headers.indices.forEach { cIdx ->
                                        Text(
                                            text = row.getOrElse(cIdx) { "" },
                                            fontSize = 11.5.sp,
                                            color = mutedColor,
                                            modifier = Modifier
                                                .width(116.dp)
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                MdBlock.Divider -> {
                    Spacer(modifier = Modifier.height(2.dp))
                    HorizontalDivider(thickness = 1.dp, color = blockBorder)
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun InlineMdLine(
    text: String,
    style: TextStyle,
    baseColor: Color,
    codeBg: Color,
    codeFg: Color,
    linkColor: Color,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val annotated = remember(text, baseColor, codeBg, codeFg, linkColor) {
        buildInlineMarkdown(text, baseColor, codeBg, codeFg, linkColor)
    }
    val hasLinks = remember(annotated) {
        annotated.getStringAnnotations("URL", 0, annotated.length).isNotEmpty()
    }
    if (hasLinks) {
        ClickableText(
            text = annotated,
            style = style,
            softWrap = true,
            modifier = modifier.fillMaxWidth(),
            onClick = { offset ->
                annotated.getStringAnnotations("URL", offset, offset).firstOrNull()?.let { ann ->
                    onOpenUrl(ann.item)
                }
            },
        )
    } else {
        Text(
            text = annotated,
            style = style,
            softWrap = true,
            modifier = modifier.fillMaxWidth(),
        )
    }
}
