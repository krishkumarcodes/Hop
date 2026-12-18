package com.showden.hop.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.hop.data.db.DownloadEntity
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette

/**
 * Slim Mini Dock right beside the command bar/rail for active downloads, Read-Aloud TTS, or Split View.
 * Only renders when real active tasks exist.
 */
@Composable
fun MiniDock(
    activeDownload: DownloadEntity?,
    ttsActive: Boolean,
    ttsPaused: Boolean,
    ttsTitle: String,
    splitActive: Boolean,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onToggleTtsPause: () -> Unit,
    onStopTts: () -> Unit,
    onSwapSplit: () -> Unit,
    onCloseSplit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasContent = activeDownload != null || ttsActive || splitActive
    if (!hasContent) return

    val palette = LocalHopPalette.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surfaceElevated)
            .testTag("hop_mini_dock")
    ) {
        HopDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                activeDownload != null -> {
                    val pct = if (activeDownload.totalBytes > 0) {
                        ((activeDownload.bytesDownloaded * 100) / activeDownload.totalBytes).toInt().coerceIn(0, 100)
                    } else -1
                    Text(
                        text = "[↓]",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = palette.accent
                    )
                    Text(
                        text = if (pct >= 0) "${activeDownload.fileName} · $pct%" else activeDownload.fileName,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenDownloads)
                    )
                    if (activeDownload.status == "RUNNING" || activeDownload.status == "QUEUED") {
                        IconButton(onClick = { onPauseDownload(activeDownload.id) }, modifier = Modifier.size(30.dp)) {
                            HopIcon(HopIcons.Pause, contentDescription = "Pause download", tint = palette.onSurface, modifier = Modifier.size(14.dp))
                        }
                    } else if (activeDownload.status == "PAUSED") {
                        IconButton(onClick = { onResumeDownload(activeDownload.id) }, modifier = Modifier.size(30.dp)) {
                            HopIcon(HopIcons.Play, contentDescription = "Resume download", tint = palette.accent, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                ttsActive -> {
                    Text(
                        text = "[tts]",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = palette.accent
                    )
                    Text(
                        text = ttsTitle.ifBlank { "reading aloud..." },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onToggleTtsPause, modifier = Modifier.size(30.dp)) {
                        HopIcon(
                            imageVector = if (ttsPaused) HopIcons.Play else HopIcons.Pause,
                            contentDescription = if (ttsPaused) "Resume speech" else "Pause speech",
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    IconButton(onClick = onStopTts, modifier = Modifier.size(30.dp)) {
                        HopIcon(HopIcons.Close, contentDescription = "Stop speech", tint = palette.muted, modifier = Modifier.size(14.dp))
                    }
                }
                splitActive -> {
                    HopIcon(HopIcons.Split, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                    Text(
                        text = "split view active",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = palette.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(palette.cornerRadius))
                            .border(1.dp, palette.divider, RoundedCornerShape(palette.cornerRadius))
                            .clickable(onClick = onSwapSplit)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text("swap", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                    }
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(palette.cornerRadius))
                            .border(1.dp, palette.divider, RoundedCornerShape(palette.cornerRadius))
                            .clickable(onClick = onCloseSplit)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text("close", style = MaterialTheme.typography.labelSmall, color = palette.danger)
                    }
                }
            }
        }
    }
}
