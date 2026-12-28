package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AudioFormatOption
import com.example.data.DownloadMediaMode
import com.example.data.DownloaderPreferences
import com.example.data.SUPPORTED_SOCIAL_PLATFORMS
import com.example.data.VideoQualityOption
import com.example.data.YtDlpChannel
import com.example.data.YtDlpStatus
import com.example.ui.components.StudioGhostButton
import com.example.ui.components.StudioIcons
import com.example.ui.components.StudioModalShell
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.theme.LocalStudioPalette

@Composable
fun SupportedPlatformsDialog(onDismiss: () -> Unit) {
    val palette = LocalStudioPalette.current
    StudioModalShell(title = "Supported Platforms (1,000+ via yt-dlp)", onDismiss = onDismiss) {
        Text(
            text = "Powered by the same open-source yt-dlp extractor engine used by Seal. Any site supported by yt-dlp works automatically — popular examples below:",
            fontSize = 12.sp,
            color = palette.mut,
            lineHeight = 17.sp,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SUPPORTED_SOCIAL_PLATFORMS.forEach { p ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(palette.inputBg)
                        .border(1.dp, palette.line, RoundedCornerShape(11.dp))
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(p.badgeColor))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.txt)
                        Text(p.supports, fontSize = 10.5.sp, color = palette.mut)
                    }
                }
            }
        }
    }
}

@Composable
fun DownloaderSettingsDialog(
    prefs: DownloaderPreferences,
    ytStatus: YtDlpStatus,
    onUpdatePrefs: ((DownloaderPreferences) -> DownloaderPreferences) -> Unit,
    onCheckUpdate: (YtDlpChannel) -> Unit,
    onClearCompleted: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalStudioPalette.current
    StudioModalShell(title = "Downloader & yt-dlp Settings", onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // yt-dlp Auto-update section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.inputBg)
                    .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("yt-dlp Engine", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2DD4BF))
                Text(ytStatus.message, fontSize = 11.5.sp, color = palette.txt)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-update on app open", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.txt)
                        Text("Checks for the newest extractors every launch", fontSize = 10.5.sp, color = palette.mut)
                    }
                    Switch(
                        checked = prefs.autoUpdateOnOpen,
                        onCheckedChange = { on -> onUpdatePrefs { it.copy(autoUpdateOnOpen = on) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF14B8A6)),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    YtDlpChannel.entries.forEach { ch ->
                        val sel = prefs.channel == ch
                        Surface(
                            onClick = { onUpdatePrefs { it.copy(channel = ch) } },
                            shape = RoundedCornerShape(9.dp),
                            color = if (sel) Color(0x2814B8A6) else Color.Transparent,
                            border = BorderStroke(1.dp, if (sel) Color(0xFF14B8A6) else palette.line),
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(ch.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color(0xFF2DD4BF) else palette.txt)
                            }
                        }
                    }
                }
                StudioPrimaryButton(
                    label = "Check for yt-dlp Update Now",
                    icon = StudioIcons.Regen,
                    onClick = { onCheckUpdate(prefs.channel) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            HorizontalDivider(color = palette.line)

            // Default Mode
            Text("Default Download Mode", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.mut)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DownloadMediaMode.entries.forEach { m ->
                    val sel = prefs.defaultMode == m
                    Surface(
                        onClick = { onUpdatePrefs { it.copy(defaultMode = m) } },
                        shape = RoundedCornerShape(9.dp),
                        color = if (sel) palette.acc else palette.inputBg,
                        border = BorderStroke(1.dp, if (sel) palette.acc else palette.line),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(m.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else palette.txt)
                        }
                    }
                }
            }

            // Default Video Quality
            Text("Default Video Quality", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.mut)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VideoQualityOption.entries.forEach { q ->
                    val sel = prefs.defaultVideoQuality == q
                    Surface(
                        onClick = { onUpdatePrefs { it.copy(defaultVideoQuality = q) } },
                        shape = RoundedCornerShape(9.dp),
                        color = if (sel) palette.acc else palette.inputBg,
                        border = BorderStroke(1.dp, if (sel) palette.acc else palette.line),
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp)) {
                            Text(q.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else palette.txt)
                        }
                    }
                }
            }

            // Default Audio Format
            Text("Default Audio Format", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.mut)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AudioFormatOption.entries.forEach { fmt ->
                    val sel = prefs.defaultAudioFormat == fmt
                    Surface(
                        onClick = { onUpdatePrefs { it.copy(defaultAudioFormat = fmt) } },
                        shape = RoundedCornerShape(9.dp),
                        color = if (sel) palette.acc else palette.inputBg,
                        border = BorderStroke(1.dp, if (sel) palette.acc else palette.line),
                        modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(fmt.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else palette.txt)
                        }
                    }
                }
            }

            // Metadata / Thumbnail / Fragments
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Embed metadata & cover art", fontSize = 12.5.sp, color = palette.txt)
                Switch(
                    checked = prefs.embedMetadata && prefs.embedThumbnail,
                    onCheckedChange = { on -> onUpdatePrefs { it.copy(embedMetadata = on, embedThumbnail = on) } },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF14B8A6)),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Download subtitles by default", fontSize = 12.5.sp, color = palette.txt)
                Switch(
                    checked = prefs.downloadSubtitles,
                    onCheckedChange = { on -> onUpdatePrefs { it.copy(downloadSubtitles = on) } },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF14B8A6)),
                )
            }

            Text("Concurrent Fragments (${prefs.concurrentFragments}x)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.mut)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 4, 8).forEach { count ->
                    val sel = prefs.concurrentFragments == count
                    Surface(
                        onClick = { onUpdatePrefs { it.copy(concurrentFragments = count) } },
                        shape = RoundedCornerShape(9.dp),
                        color = if (sel) Color(0x2814B8A6) else palette.inputBg,
                        border = BorderStroke(1.dp, if (sel) Color(0xFF14B8A6) else palette.line),
                        modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("${count}x", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color(0xFF2DD4BF) else palette.txt)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            StudioGhostButton(
                label = "Clear Completed History",
                onClick = {
                    onClearCompleted()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
