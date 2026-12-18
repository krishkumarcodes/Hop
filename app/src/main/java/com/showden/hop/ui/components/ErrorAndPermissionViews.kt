package com.showden.hop.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.hop.browser.BlockedRequestEntry
import com.showden.hop.browser.BrowsingDataSizes
import com.showden.hop.ui.PendingPermissionPrompt
import com.showden.hop.ui.TabErrorState
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette

@Composable
fun TabErrorOverlay(
    error: TabErrorState,
    onReload: () -> Unit,
    onGoBack: () -> Unit,
    onRetryWithSecureDns: () -> Unit,
    onRetryWithTor: () -> Unit,
    onOpenExternal: (String) -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HopIcon(
            imageVector = if (error.isSslError) HopIcons.AlertTriangle else HopIcons.WifiOff,
            contentDescription = null,
            tint = if (error.isSslError) palette.danger else palette.warning,
            modifier = Modifier.size(34.dp)
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = if (error.isSslError) "certificate warning" else "connection failed",
            style = MaterialTheme.typography.titleMedium,
            color = palette.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = error.description,
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = error.failingUrl,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = palette.muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(corner)
                .background(palette.surface)
                .border(1.dp, palette.divider, corner)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )

        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HopButton(text = "go back", onClick = onGoBack, modifier = Modifier.weight(1f))
            HopButton(text = "retry", primary = true, onClick = onReload, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HopButton(text = "try secure dns", onClick = onRetryWithSecureDns, modifier = Modifier.weight(1f))
            HopButton(text = "try tor", onClick = onRetryWithTor, modifier = Modifier.weight(1f))
        }
        if (error.failingUrl.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            HopButton(
                text = "open in external app",
                onClick = { onOpenExternal(error.failingUrl) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun SiteShieldDialog(
    host: String,
    isHttps: Boolean,
    blockedCount: Int,
    blockedRequests: List<BlockedRequestEntry>,
    isAllowlisted: Boolean,
    onToggleAllowlist: () -> Unit,
    onReportBrokenPage: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)

    HopSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HopIcon(
                    imageVector = if (isAllowlisted) HopIcons.ShieldOff else HopIcons.Shield,
                    contentDescription = null,
                    tint = if (isAllowlisted) palette.warning else palette.accent,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = host.ifBlank { "~/start" },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isHttps) "https verified · $blockedCount blocked on tab" else "unencrypted http · $blockedCount blocked",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHttps) palette.muted else palette.warning
                    )
                }
            }

            HopDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "shields enabled for site",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurface
                    )
                    Text(
                        text = if (isAllowlisted) "allowlisted — trackers permitted here" else "blocking ads, trackers & cosmetics",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                }
                HopSquareSwitch(
                    checked = !isAllowlisted,
                    onCheckedChange = { onToggleAllowlist() }
                )
            }

            if (blockedRequests.isNotEmpty()) {
                HopDivider()
                Text(
                    text = "recent blocked hosts (${blockedRequests.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.muted
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp)
                        .clip(corner)
                        .background(palette.background)
                        .border(1.dp, palette.divider, corner)
                ) {
                    items(blockedRequests.take(25)) { req ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = req.host,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = palette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = req.url,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HopDivider()
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HopButton(
                    text = "report broken page",
                    onClick = onReportBrokenPage,
                    modifier = Modifier.weight(1f)
                )
                HopButton(
                    text = "done",
                    primary = true,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun ClearDataDialog(
    sizes: BrowsingDataSizes,
    historyCount: Int,
    downloadsCount: Int,
    onConfirm: (
        clearHistory: Boolean,
        clearCache: Boolean,
        clearCookies: Boolean,
        clearSiteStorage: Boolean,
        clearDownloadsList: Boolean,
        clearFormData: Boolean,
        timeRangeHours: Int
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    var clearHistory by remember { mutableStateOf(true) }
    var clearCache by remember { mutableStateOf(true) }
    var clearCookies by remember { mutableStateOf(false) }
    var clearSiteStorage by remember { mutableStateOf(false) }
    var clearDownloads by remember { mutableStateOf(false) }
    var clearFormData by remember { mutableStateOf(false) }
    var timeRangeHours by remember { mutableIntStateOf(-1) }
    var confirming by remember { mutableStateOf(false) }

    val anySelected = clearHistory || clearCache || clearCookies || clearSiteStorage || clearDownloads || clearFormData

    if (confirming) {
        HopDialog(
            onDismiss = { confirming = false },
            title = "confirm clear data?",
            subtitle = "selected local browsing data will be removed permanently.",
            buttons = {
                HopButton(text = "back", onClick = { confirming = false })
                Spacer(Modifier.width(8.dp))
                HopButton(
                    text = "wipe selected",
                    primary = true,
                    danger = true,
                    onClick = {
                        confirming = false
                        onConfirm(clearHistory, clearCache, clearCookies, clearSiteStorage, clearDownloads, clearFormData, timeRangeHours)
                    }
                )
            }
        ) {
            val summary = buildList {
                if (clearHistory) add("history ($historyCount items)")
                if (clearCache) add("cache (${formatByteSize(sizes.cacheBytes)})")
                if (clearCookies) add("cookies (${formatByteSize(sizes.cookiesBytes)})")
                if (clearSiteStorage) add("site storage (${formatByteSize(sizes.siteStorageBytes)})")
                if (clearDownloads) add("downloads list ($downloadsCount items)")
                if (clearFormData) add("form data (${formatByteSize(sizes.formDataBytes)})")
            }.joinToString(", ")
            Text(text = summary, style = MaterialTheme.typography.bodySmall, color = palette.onSurface)
        }
        return
    }

    HopDialog(
        onDismiss = onDismiss,
        title = "clear browsing data",
        subtitle = "choose what to remove and the time window.",
        buttons = {
            HopButton(text = "cancel", onClick = onDismiss)
            Spacer(Modifier.width(8.dp))
            HopButton(
                text = "clear",
                primary = true,
                danger = true,
                enabled = anySelected,
                onClick = { confirming = true }
            )
        }
    ) {
        ClearOptionRow("browsing history", "$historyCount entries", clearHistory) { clearHistory = it }
        ClearOptionRow("webview cache", formatByteSize(sizes.cacheBytes), clearCache) { clearCache = it }
        ClearOptionRow("cookies", formatByteSize(sizes.cookiesBytes), clearCookies) { clearCookies = it }
        ClearOptionRow("site storage", formatByteSize(sizes.siteStorageBytes), clearSiteStorage) { clearSiteStorage = it }
        ClearOptionRow("downloads list", "$downloadsCount entries", clearDownloads) { clearDownloads = it }
        ClearOptionRow("form data", formatByteSize(sizes.formDataBytes), clearFormData) { clearFormData = it }

        HopDivider()
        Text("time range", style = MaterialTheme.typography.labelMedium, color = palette.muted)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1 to "1h", 24 to "24h", 168 to "7d", -1 to "all").forEach { (hrs, label) ->
                HopChip(
                    label = label,
                    selected = timeRangeHours == hrs,
                    onClick = { timeRangeHours = hrs },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ClearOptionRow(
    label: String,
    sizeOrCount: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalHopPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HopSquareCheckbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = sizeOrCount,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = palette.muted
        )
    }
}

@Composable
fun SitePermissionDialog(
    prompt: PendingPermissionPrompt,
    onResolve: (allow: Boolean, remember: Boolean) -> Unit
) {
    val palette = LocalHopPalette.current
    var rememberChoice by remember(prompt) { mutableStateOf(true) }

    HopDialog(
        onDismiss = { onResolve(false, false) },
        title = "${prompt.origin} requests ${prompt.permissionType.lowercase()}",
        subtitle = "only allow if you trust this site with hardware access.",
        buttons = {
            HopButton(text = "deny", onClick = { onResolve(false, rememberChoice) })
            Spacer(Modifier.width(8.dp))
            HopButton(text = "allow", primary = true, onClick = { onResolve(true, rememberChoice) })
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { rememberChoice = !rememberChoice }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HopSquareCheckbox(checked = rememberChoice, onCheckedChange = { rememberChoice = it })
            Text(
                text = "remember decision for this site",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurface
            )
        }
    }
}

@Composable
fun BiometricLockScreen(
    onUnlock: () -> Unit
) {
    val palette = LocalHopPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HopLogoMark(size = 44.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            text = "hop_ locked",
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
            color = palette.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "authenticate to unlock your browser session.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))
        HopButton(
            text = "unlock hop_",
            primary = true,
            onClick = onUnlock
        )
    }
}
