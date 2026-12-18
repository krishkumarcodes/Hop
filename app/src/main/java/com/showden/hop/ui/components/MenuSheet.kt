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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.hop.data.prefs.RouteMode
import com.showden.hop.domain.commands.BuiltInData
import com.showden.hop.domain.commands.CommandParser
import com.showden.hop.route.RouteState
import com.showden.hop.route.RouteStatus
import com.showden.hop.ui.BrowserTab
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette

@Composable
fun MenuSheet(
    focusedTab: BrowserTab?,
    isSplitMode: Boolean,
    isFocusMode: Boolean,
    isDesktopMode: Boolean,
    isForceDark: Boolean,
    isReaderMode: Boolean,
    hasPrivateTabs: Boolean = false,
    routeState: RouteState,
    onNewTab: () -> Unit,
    onNewPrivateTab: () -> Unit,
    onToggleSplit: () -> Unit,
    onToggleFocus: () -> Unit,
    onToggleReader: () -> Unit,
    onToggleDesktop: () -> Unit,
    onToggleForceDark: () -> Unit,
    onToggleMute: () -> Unit = {},
    onPanicShred: () -> Unit = {},
    onFindInPage: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenReadingList: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenUserscripts: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenRoute: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenTrail: () -> Unit,
    onSaveOffline: () -> Unit,
    onShare: () -> Unit,
    onShowQr: () -> Unit,
    onScanQr: () -> Unit,
    onSavePdf: () -> Unit,
    onTranslate: () -> Unit,
    onOpenExternal: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)
    val url = focusedTab?.url
    val isStartPage = url.isNullOrBlank() || url == BuiltInData.START_URL
    val host = CommandParser.extractHost(url).removePrefix("www.").ifBlank { "~/start" }
    val isHttps = url?.startsWith("https://") == true
    val blockedCount = focusedTab?.blockedCount ?: 0

    HopSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Site / Session Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(corner)
                    .background(palette.background)
                    .border(1.dp, palette.divider, corner)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isStartPage) {
                    HopLogoMark(size = 24.dp)
                } else {
                    FaviconBadge(url = url, title = focusedTab?.title.orEmpty(), size = 24.dp)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!isStartPage) {
                            HopIcon(
                                imageVector = if (isHttps) HopIcons.Lock else HopIcons.Unlock,
                                contentDescription = if (isHttps) "HTTPS" else "HTTP",
                                tint = if (isHttps) palette.accent else palette.warning,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = host,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (isStartPage) "start page" else focusedTab?.title?.ifBlank { url.orEmpty() }.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isStartPage) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(corner)
                            .background(palette.surface)
                            .border(1.dp, palette.divider, corner)
                            .clickable { onDismiss(); onOpenShield() }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HopIcon(
                            imageVector = HopIcons.Shield,
                            contentDescription = "Site shield",
                            tint = palette.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "$blockedCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = palette.onSurface
                        )
                    }
                }

                IconButton(
                    onClick = {
                        onDismiss()
                        if (isStartPage) onScanQr() else onShowQr()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)
                ) {
                    HopIcon(
                        imageVector = HopIcons.QrCode,
                        contentDescription = if (isStartPage) "Scan QR" else "Show QR",
                        tint = palette.onSurface,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Route Status Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(corner)
                    .background(palette.background)
                    .border(
                        width = 1.dp,
                        color = when {
                            routeState.status == RouteStatus.FAILED -> palette.danger
                            routeState.mode != RouteMode.DIRECT -> palette.accent.copy(alpha = 0.65f)
                            else -> palette.divider
                        },
                        shape = corner
                    )
                    .clickable { onDismiss(); onOpenRoute() }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HopIcon(HopIcons.Globe, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                    Text(
                        text = "route: ${routeState.mode.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSurface
                    )
                }
                Text(
                    text = routeState.statusMessage,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = when (routeState.status) {
                        RouteStatus.CONNECTED -> palette.accent
                        RouteStatus.CONNECTING -> palette.warning
                        RouteStatus.FAILED -> palette.danger
                        RouteStatus.DIRECT -> palette.muted
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Quick Toggles & Primary Actions (page-only actions hidden on Start Page)
            val tiles = buildList {
                add(MenuTileSpec("new tab", HopIcons.Plus, false) { onDismiss(); onNewTab() })
                add(MenuTileSpec("private tab", HopIcons.EyeOff, focusedTab?.isPrivate == true) { onDismiss(); onNewPrivateTab() })
                add(MenuTileSpec("split view", HopIcons.Split, isSplitMode) { onDismiss(); onToggleSplit() })
                add(MenuTileSpec("focus mode", HopIcons.Maximize, isFocusMode) { onDismiss(); onToggleFocus() })
                if (!isStartPage) {
                    add(MenuTileSpec("find in page", HopIcons.Search, false) { onDismiss(); onFindInPage() })
                    add(MenuTileSpec("reader mode", HopIcons.BookOpen, isReaderMode) { onDismiss(); onToggleReader() })
                    add(MenuTileSpec("desktop site", HopIcons.Monitor, isDesktopMode) { onDismiss(); onToggleDesktop() })
                    add(MenuTileSpec("force dark", HopIcons.Moon, isForceDark) { onDismiss(); onToggleForceDark() })
                    add(MenuTileSpec(if (focusedTab?.isMuted == true) "unmute audio" else "mute audio", if (focusedTab?.isMuted == true) HopIcons.VolumeOff else HopIcons.Volume, focusedTab?.isMuted == true) { onDismiss(); onToggleMute() })
                    add(MenuTileSpec("site security", HopIcons.Shield, false) { onDismiss(); onOpenShield() })
                }
            }

            tiles.chunked(2).forEach { rowTiles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowTiles.forEach { tile ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(corner)
                                .background(if (tile.active) palette.accent.copy(alpha = 0.14f) else palette.background)
                                .border(1.dp, if (tile.active) palette.accent else palette.divider, corner)
                                .clickable(onClick = tile.onClick)
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HopIcon(
                                imageVector = tile.icon,
                                contentDescription = tile.label,
                                tint = if (tile.active) palette.accent else palette.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = tile.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (tile.active) palette.accent else palette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (rowTiles.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            HopDivider()

            // Destinations & Tools
            MenuActionRow("bookmarks", HopIcons.Bookmark) { onDismiss(); onOpenBookmarks() }
            MenuActionRow("history", HopIcons.Clock) { onDismiss(); onOpenHistory() }
            MenuActionRow("reading list", HopIcons.FileText) { onDismiss(); onOpenReadingList() }
            MenuActionRow("downloads", HopIcons.Download) { onDismiss(); onOpenDownloads() }
            MenuActionRow("theme studio", HopIcons.Palette) { onDismiss(); onOpenThemeStudio() }
            MenuActionRow("route & tor / dns", HopIcons.Globe) { onDismiss(); onOpenRoute() }
            MenuActionRow("userscripts", HopIcons.Code) { onDismiss(); onOpenUserscripts() }
            MenuActionRow("stats.today", HopIcons.Sliders) { onDismiss(); onOpenStats() }
            MenuActionRow("scan qr code", HopIcons.Camera) { onDismiss(); onScanQr() }

            if (!isStartPage) {
                HopDivider()
                MenuActionRow("tab trail", HopIcons.GitBranch) { onDismiss(); onOpenTrail() }
                MenuActionRow("save offline copy", HopIcons.Download) { onDismiss(); onSaveOffline() }
                MenuActionRow("share page", HopIcons.Share) { onDismiss(); onShare() }
                MenuActionRow("save as pdf", HopIcons.Printer) { onDismiss(); onSavePdf() }
                MenuActionRow("translate page", HopIcons.Languages) { onDismiss(); onTranslate() }
                MenuActionRow("open in external app", HopIcons.ExternalLink) { onDismiss(); onOpenExternal() }
            }

            if (hasPrivateTabs) {
                HopDivider()
                MenuActionRow("shred private session", HopIcons.Trash, danger = true, testTag = "menu_shred_private") {
                    onDismiss()
                    onPanicShred()
                }
            }

            HopDivider()
            MenuActionRow("settings", HopIcons.Sliders, testTag = "menu_settings_row") {
                onDismiss()
                onOpenSettings()
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

private data class MenuTileSpec(
    val label: String,
    val icon: ImageVector,
    val active: Boolean,
    val onClick: () -> Unit
)

@Composable
private fun MenuActionRow(
    label: String,
    icon: ImageVector,
    danger: Boolean = false,
    testTag: String = "",
    onClick: () -> Unit
) {
    val palette = LocalHopPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HopIcon(
            imageVector = icon,
            contentDescription = null,
            tint = if (danger) palette.danger else palette.muted,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (danger) palette.danger else palette.onSurface,
            modifier = Modifier.weight(1f)
        )
        HopIcon(
            imageVector = HopIcons.ChevronRight,
            contentDescription = null,
            tint = palette.muted,
            modifier = Modifier.size(15.dp)
        )
    }
}
