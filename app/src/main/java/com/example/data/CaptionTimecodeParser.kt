package com.example.data

import kotlin.math.roundToLong

data class ParsedCaptionCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val sourceFormat: String,
)

/**
 * Unified caption & timecoded script parser for Video-Editor-AI.
 *
 * Supports:
 * 1. `MM:SS:FF == caption text` (Minutes:Seconds:Frames @ 30fps, e.g. `01:00:00 == this starts at 1m 00s`)
 * 2. Range `MM:SS:FF -> MM:SS:FF == caption text`
 * 3. Bracket seconds `[0.0s -> 2.5s] caption text`
 * 4. Short `MM:SS == caption text` or `[MM:SS -> MM:SS] caption text`
 * 5. Standard SRT / VTT (`00:01:00,000 --> 00:01:03,500`)
 * 6. Plain prose lines with smart pacing fallback
 */
object CaptionTimecodeParser {

    private val timecodeDoubleEqRegex = Regex(
        """^(?:\d+\.\s*)?(?:[-*]\s*)?(\d{1,3}):(\d{1,2}):(\d{1,2})(?:\s*(?:->|→|-->|-|to)\s*(\d{1,3}):(\d{1,2}):(\d{1,2}))?\s*(?:==|=>|::)\s*(.+)$""",
        RegexOption.IGNORE_CASE,
    )

    private val mmSsDoubleEqRegex = Regex(
        """^(?:\d+\.\s*)?(?:[-*]\s*)?(\d{1,3}):(\d{1,2})(?:\s*(?:->|→|-->|-|to)\s*(\d{1,3}):(\d{1,2}))?\s*(?:==|=>)\s*(.+)$""",
        RegexOption.IGNORE_CASE,
    )

    private val bracketSecondsRegex = Regex(
        """\[(\d+\.?\d*)s?\s*(?:→|->|-->|-|to)+\s*(\d+\.?\d*)s?\]""",
        RegexOption.IGNORE_CASE,
    )

    private val srtTimeLineRegex = Regex(
        """^(?:(\d{1,2}):)?(\d{1,2}):(\d{2})[.,](\d{1,3})\s*(?:-->|->|→)\s*(?:(\d{1,2}):)?(\d{1,2}):(\d{2})[.,](\d{1,3})""",
    )

    private val numPrefixRegex = Regex("""^\d+\.\s*""")
    private val bracketRegex = Regex("""\[.*?\]\s*""")

    fun timecodeToMs(minutes: Int, seconds: Int, frames: Int, fps: Int = 30): Long {
        val safeFps = fps.coerceIn(12, 120)
        val clampedSec = seconds.coerceIn(0, 59)
        val clampedFrames = frames.coerceIn(0, safeFps - 1)
        val totalMs = ((minutes.coerceAtLeast(0) * 60L + clampedSec) * 1000L) +
            ((clampedFrames * 1000.0) / safeFps).roundToLong()
        return totalMs.coerceAtLeast(0L)
    }

    fun msToMmSsFf(ms: Long, fps: Int = 30): String {
        val safeFps = fps.coerceIn(12, 120)
        val safeMs = ms.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000L
        val mins = totalSeconds / 60L
        val secs = totalSeconds % 60L
        val remMs = safeMs % 1000L
        val frames = ((remMs * safeFps) / 1000.0).roundToLong().coerceIn(0L, (safeFps - 1).toLong())
        return "%02d:%02d:%02d".format(java.util.Locale.US, mins, secs, frames)
    }

    fun hasTimecodedCues(body: String): Boolean =
        body.lineSequence().any { raw ->
            val ln = raw.trim()
            timecodeDoubleEqRegex.matches(ln) ||
                mmSsDoubleEqRegex.matches(ln) ||
                bracketSecondsRegex.containsMatchIn(ln) ||
                srtTimeLineRegex.containsMatchIn(ln)
        }

    fun isTimecodeCueLine(line: String): Boolean {
        val ln = line.trim()
        return timecodeDoubleEqRegex.matches(ln) ||
            mmSsDoubleEqRegex.matches(ln) ||
            bracketSecondsRegex.containsMatchIn(ln)
    }

    fun parseCues(body: String, fps: Int = 30, targetDurationSec: Float = 15f): List<ParsedCaptionCue> {
        val lines = body.lines()
        val explicitCues = mutableListOf<ParsedCaptionCue>()
        val hasExplicit = hasTimecodedCues(body)

        if (hasExplicit) {
            var i = 0
            while (i < lines.size) {
                val ln = lines[i].trim()
                if (ln.isEmpty() || ln == "---" || ln == "WEBVTT") {
                    i++
                    continue
                }

                // 1) Check MM:SS:FF == caption text (or MM:SS:FF -> MM:SS:FF == text)
                val tcMatch = timecodeDoubleEqRegex.matchEntire(ln)
                if (tcMatch != null) {
                    val m1 = tcMatch.groupValues[1].toIntOrNull() ?: 0
                    val s1 = tcMatch.groupValues[2].toIntOrNull() ?: 0
                    val f1 = tcMatch.groupValues[3].toIntOrNull() ?: 0
                    val startMs = timecodeToMs(m1, s1, f1, fps)
                    val endMs = if (tcMatch.groupValues[4].isNotBlank()) {
                        val m2 = tcMatch.groupValues[4].toIntOrNull() ?: m1
                        val s2 = tcMatch.groupValues[5].toIntOrNull() ?: s1
                        val f2 = tcMatch.groupValues[6].toIntOrNull() ?: f1
                        timecodeToMs(m2, s2, f2, fps).takeIf { it > startMs } ?: -1L
                    } else {
                        -1L
                    }
                    val txt = cleanCaptionCopy(tcMatch.groupValues[7])
                    if (txt.isNotEmpty()) {
                        explicitCues.add(ParsedCaptionCue(startMs, endMs, txt, "mm_ss_ff"))
                    }
                    i++
                    continue
                }

                // 2) Check MM:SS == caption text
                val mmSsMatch = mmSsDoubleEqRegex.matchEntire(ln)
                if (mmSsMatch != null) {
                    val m1 = mmSsMatch.groupValues[1].toIntOrNull() ?: 0
                    val s1 = mmSsMatch.groupValues[2].toIntOrNull() ?: 0
                    val startMs = ((m1 * 60L) + s1.coerceIn(0, 59)) * 1000L
                    val endMs = if (mmSsMatch.groupValues[3].isNotBlank()) {
                        val m2 = mmSsMatch.groupValues[3].toIntOrNull() ?: m1
                        val s2 = mmSsMatch.groupValues[4].toIntOrNull() ?: s1
                        (((m2 * 60L) + s2.coerceIn(0, 59)) * 1000L).takeIf { it > startMs } ?: -1L
                    } else {
                        -1L
                    }
                    val txt = cleanCaptionCopy(mmSsMatch.groupValues[5])
                    if (txt.isNotEmpty()) {
                        explicitCues.add(ParsedCaptionCue(startMs, endMs, txt, "mm_ss"))
                    }
                    i++
                    continue
                }

                // 3) Check [0.0s -> 2.5s] Caption text
                val bMatch = bracketSecondsRegex.find(ln)
                if (bMatch != null) {
                    val a = bMatch.groupValues[1].toDoubleOrNull() ?: 0.0
                    val b = bMatch.groupValues[2].toDoubleOrNull() ?: (a + 2.5)
                    val startMs = (a * 1000.0).roundToLong().coerceAtLeast(0L)
                    val endMs = if (b > a) (b * 1000.0).roundToLong() else startMs + 2500L
                    val txt = cleanCaptionCopy(ln.replaceFirst(numPrefixRegex, "").replaceFirst(bracketRegex, ""))
                    if (txt.isNotEmpty()) {
                        explicitCues.add(ParsedCaptionCue(startMs, maxOf(startMs + 600L, endMs), txt, "bracket_sec"))
                    }
                    i++
                    continue
                }

                // 4) Check SRT / VTT cue block
                val srtMatch = srtTimeLineRegex.find(ln)
                if (srtMatch != null) {
                    val h1 = srtMatch.groupValues[1].toIntOrNull() ?: 0
                    val m1 = srtMatch.groupValues[2].toIntOrNull() ?: 0
                    val s1 = srtMatch.groupValues[3].toIntOrNull() ?: 0
                    val ms1 = srtMatch.groupValues[4].padEnd(3, '0').take(3).toIntOrNull() ?: 0
                    val h2 = srtMatch.groupValues[5].toIntOrNull() ?: 0
                    val m2 = srtMatch.groupValues[6].toIntOrNull() ?: 0
                    val s2 = srtMatch.groupValues[7].toIntOrNull() ?: 0
                    val ms2 = srtMatch.groupValues[8].padEnd(3, '0').take(3).toIntOrNull() ?: 0
                    val startMs = ((h1 * 3600L + m1 * 60L + s1) * 1000L) + ms1
                    val endMs = ((h2 * 3600L + m2 * 60L + s2) * 1000L) + ms2
                    val textLines = mutableListOf<String>()
                    var j = i + 1
                    while (j < lines.size && lines[j].trim().isNotEmpty()) {
                        val sub = lines[j].trim()
                        if (srtTimeLineRegex.containsMatchIn(sub) || timecodeDoubleEqRegex.matches(sub)) break
                        textLines.add(sub.replace(Regex("<[^>]+>"), ""))
                        j++
                    }
                    val txt = cleanCaptionCopy(textLines.joinToString(" "))
                    if (txt.isNotEmpty()) {
                        explicitCues.add(ParsedCaptionCue(startMs, maxOf(startMs + 700L, endMs), txt, "srt"))
                    }
                    i = j
                    continue
                }

                i++
            }

            if (explicitCues.isNotEmpty()) {
                val sorted = explicitCues.sortedBy { it.startMs }
                return sorted.mapIndexed { idx, cue ->
                    val resolvedEnd = if (cue.endMs > cue.startMs) {
                        cue.endMs
                    } else {
                        val nextStart = sorted.getOrNull(idx + 1)?.startMs
                        val wordEstMs = (cue.text.split(Regex("\\s+")).size * 440L).coerceIn(1800L, 5500L)
                        if (nextStart != null && nextStart > cue.startMs + 400L) {
                            minOf(nextStart - 40L, cue.startMs + 8000L).coerceAtLeast(cue.startMs + 800L)
                        } else {
                            cue.startMs + wordEstMs
                        }
                    }
                    cue.copy(endMs = maxOf(cue.startMs + 600L, resolvedEnd))
                }
            }
        }

        // Plain text fallback when no explicit timestamps were present
        val parts = body
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && it != "---" }
            .flatMap { ln ->
                val cleaned = cleanCaptionCopy(ln.replaceFirst(numPrefixRegex, ""))
                if (cleaned.length <= 100) listOf(cleaned)
                else cleaned.split(Regex("(?<=[.!?])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
            }
            .filter { it.isNotEmpty() }
            .ifEmpty { return emptyList() }

        val stepMs = ((targetDurationSec.coerceAtLeast(parts.size * 1.5f) / parts.size).coerceIn(1.5f, 5.5f) * 1000f).roundToLong()
        var cursorMs = 0L
        return parts.map { txt ->
            val end = cursorMs + stepMs
            val out = ParsedCaptionCue(cursorMs, end, txt, "plain")
            cursorMs = end + 120L
            out
        }
    }

    fun parseToTimelineClips(
        body: String,
        fps: Int = 30,
        maxClips: Int = 25_000,
    ): List<TimelineClip> {
        val baseTs = System.currentTimeMillis()
        return parseCues(body, fps = fps).take(maxClips).mapIndexed { idx, cue ->
            TimelineClip(
                id = "clip_sc_cap_${baseTs}_$idx",
                trackType = TrackType.TEXT,
                trackId = "T1",
                name = "caption",
                startTimeMs = cue.startMs.coerceAtLeast(0L),
                durationMs = (cue.endMs - cue.startMs).coerceAtLeast(600L),
                colorHex = "#9333ea",
                textContent = cue.text.take(300),
                fontSize = 28,
                textColor = "#ffffff",
                textBg = "rgba(2,6,23,.72)",
                y = 82f,
            )
        }
    }

    fun parseToStudioCaptionLines(
        body: String,
        fps: Int = 30,
        targetDurationSec: Float = 15f,
    ): List<GeminiByokClient.StudioCaptionLine> {
        val baseTs = System.currentTimeMillis()
        return parseCues(body, fps = fps, targetDurationSec = targetDurationSec).mapIndexed { idx, cue ->
            GeminiByokClient.StudioCaptionLine(
                id = "cap_tc_${baseTs}_$idx",
                startSec = cue.startMs / 1000f,
                endSec = cue.endMs / 1000f,
                text = cue.text.take(120),
            )
        }
    }

    private fun cleanCaptionCopy(raw: String): String {
        var txt = raw.trim()
        if ((txt.startsWith("\"") && txt.endsWith("\"")) || (txt.startsWith("'") && txt.endsWith("'"))) {
            if (txt.length >= 2) txt = txt.substring(1, txt.length - 1).trim()
        }
        return txt
    }
}
