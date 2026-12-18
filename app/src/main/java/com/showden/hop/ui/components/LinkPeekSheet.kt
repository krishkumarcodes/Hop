package com.showden.hop.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.hop.domain.commands.CommandParser
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette

data class LinkPeekTarget(
    val url: String,
    val sourceHost: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkPeekSheet(
    target: LinkPeekTarget,
    onOpenHere: (String) -> Unit,
    onOpenBackground: (String) -> Unit,
    onOpenSplit: (String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val host = CommandParser.extractHost(target.url).removePrefix("www.")
    val isHttps = target.url.startsWith("https://", ignoreCase = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.onSurface,
        shape = RoundedCornerShape(topStart = palette.cornerRadius, topEnd = palette.cornerRadius),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(16.dp)
                .testTag("link_peek_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HopIcon(
                    imageVector = HopIcons.Eye,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "link peek",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.onBackground,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (isHttps) "https" else "http",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = if (isHttps) palette.accent else palette.warning
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(palette.cornerRadius))
                    .background(palette.background)
                    .border(1.dp, palette.divider, RoundedCornerShape(palette.cornerRadius))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = host.ifBlank { "link target" },
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = target.url,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.muted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(palette.cornerRadius))
                        .background(palette.accent)
                        .clickable {
                            onDismiss()
                            onOpenHere(target.url)
                        }
                        .padding(vertical = 12.dp)
                        .testTag("link_peek_open"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("open", style = MaterialTheme.typography.labelLarge, color = palette.onAccent)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(palette.cornerRadius))
                        .border(1.dp, palette.divider, RoundedCornerShape(palette.cornerRadius))
                        .background(palette.background)
                        .clickable {
                            onDismiss()
                            onOpenBackground(target.url)
                        }
                        .padding(vertical = 12.dp)
                        .testTag("link_peek_background"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("open bg", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                }
            }

            HopDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PeekSecondaryBtn("split", Modifier.weight(1f)) {
                    onDismiss()
                    onOpenSplit(target.url)
                }
                PeekSecondaryBtn("copy", Modifier.weight(1f)) {
                    onDismiss()
                    onCopy(target.url)
                }
                PeekSecondaryBtn("share", Modifier.weight(1f)) {
                    onDismiss()
                    onShare(target.url)
                }
                PeekSecondaryBtn("close", Modifier.weight(1f)) {
                    onDismiss()
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun PeekSecondaryBtn(label: String, modifier: Modifier, onClick: () -> Unit) {
    val palette = LocalHopPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(palette.cornerRadius))
            .border(1.dp, palette.divider, RoundedCornerShape(palette.cornerRadius))
            .background(palette.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
            color = palette.onSurface
        )
    }
}
