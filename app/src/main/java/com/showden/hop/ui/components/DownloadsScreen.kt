package com.showden.hop.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.hop.data.db.DownloadEntity
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette

@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onRetry: (String) -> Unit,
    onOpen: (DownloadEntity) -> Unit,
    onShare: (DownloadEntity) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        PanelTopBar(title = "downloads [${downloads.size}]", onClose = onDismiss)

        if (downloads.isEmpty()) {
            EmptyStateBlock("no downloads yet")
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(downloads, key = { it.id }) { item ->
                    val progress = if (item.totalBytes > 0) {
                        (item.bytesDownloaded.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = item.status == "COMPLETED") { onOpen(item) }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.fileName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = palette.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sizeLabel = if (item.totalBytes > 0) {
                                    "${formatByteSize(item.bytesDownloaded)} / ${formatByteSize(item.totalBytes)}"
                                } else {
                                    formatByteSize(item.bytesDownloaded)
                                }
                                Text(
                                    text = "${item.status.lowercase()} · $sizeLabel",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (item.status == "FAILED") palette.danger else palette.muted
                                )
                                if (!item.errorMessage.isNullOrBlank()) {
                                    Text(
                                        text = item.errorMessage,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = palette.danger,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                when (item.status) {
                                    "RUNNING", "QUEUED" -> {
                                        IconButton(onClick = { onPause(item.id) }, modifier = Modifier.size(36.dp)) {
                                            Icon(HopIcons.Pause, contentDescription = "Pause", tint = palette.onSurface, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    "PAUSED" -> {
                                        IconButton(onClick = { onResume(item.id) }, modifier = Modifier.size(36.dp)) {
                                            Icon(HopIcons.Play, contentDescription = "Resume", tint = palette.accent, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    "FAILED" -> {
                                        IconButton(onClick = { onRetry(item.id) }, modifier = Modifier.size(36.dp)) {
                                            Icon(HopIcons.Refresh, contentDescription = "Retry", tint = palette.accent, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    "COMPLETED" -> {
                                        IconButton(onClick = { onShare(item) }, modifier = Modifier.size(36.dp)) {
                                            Icon(HopIcons.Share, contentDescription = "Share", tint = palette.onSurface, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                IconButton(onClick = { onDelete(item.id) }, modifier = Modifier.size(36.dp)) {
                                    Icon(HopIcons.Trash, contentDescription = "Delete", tint = palette.muted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        if (item.status == "RUNNING" || item.status == "PAUSED") {
                            Spacer(Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(palette.divider)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .height(2.dp)
                                        .background(palette.accent)
                                )
                            }
                        }
                    }
                    HopDivider()
                }
            }
        }
    }
}
