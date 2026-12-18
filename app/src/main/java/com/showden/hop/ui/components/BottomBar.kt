package com.showden.hop.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.showden.hop.data.prefs.HopSettings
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
import java.io.File
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BottomCommandBar(
    tabs: List<BrowserTab>,
    focusedTab: BrowserTab?,
    activeTabId: String?,
    settings: HopSettings,
    routeState: RouteState,
    isBookmarked: Boolean,
    isSplitMode: Boolean,
    isTop: Boolean,
    visible: Boolean,
    onBack: () -> Unit,
    onLongPressBack: () -> Unit,
    onFocusCommand: () -> Unit,
    onNavigateUrl: (String) -> Unit,
    onReload: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenTabs: () -> Unit,
    onSelectTab: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenRoute: () -> Unit,
    onOpenTrail: () -> Unit,
    onShowQr: () -> Unit,
    onScanQr: () -> Unit,
    onCopyUrl: () -> Unit,
    onShareUrl: () -> Unit,
    onPasteAndGo: () -> Unit,
    onSwipeBarLeft: () -> Unit,
    onSwipeBarRight: () -> Unit,
    onToggleMute: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalHopPalette.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val corner = RoundedCornerShape(palette.cornerRadius)
    val paddingModifier = if (isTop) Modifier.windowInsetsPadding(WindowInsets.statusBars)
    else Modifier.windowInsetsPadding(WindowInsets.navigationBars)

    var showAddressMenu by remember { mutableStateOf(false) }
    var barDragOffsetX by remember { mutableFloatStateOf(0f) }

    // Hop List gesture state
    var showHopList by remember { mutableStateOf(false) }
    var hopSelectedIndex by remember { mutableIntStateOf(-1) }
    var hopDragAccumY by remember { mutableFloatStateOf(0f) }

    val rowHeightPx = with(density) { 46.dp.toPx() }
    val displayedTabs = remember(tabs, activeTabId, isTop) {
        val windowed = if (tabs.size <= 10) {
            tabs
        } else {
            val activeIdx = tabs.indexOfFirst { it.id == activeTabId }.takeIf { it >= 0 } ?: tabs.lastIndex
            val start = (activeIdx - 5).coerceIn(0, (tabs.size - 10).coerceAtLeast(0))
            tabs.subList(start, (start + 10).coerceAtMost(tabs.size))
        }
        if (isTop) windowed else windowed.reversed()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .then(paddingModifier)
            ) {
                if (isTop) {
                    BarContentRow(
                        focusedTab = focusedTab,
                        tabCount = tabs.size,
                        settings = settings,
                        routeState = routeState,
                        isBookmarked = isBookmarked,
                        isSplitMode = isSplitMode,
                        barDragOffsetX = barDragOffsetX,
                        showAddressMenu = showAddressMenu,
                        onSetAddressMenu = { showAddressMenu = it },
                        onBack = onBack,
                        onLongPressBack = onLongPressBack,
                        onFocusCommand = onFocusCommand,
                        onNavigateUrl = onNavigateUrl,
                        onReload = onReload,
                        onToggleBookmark = onToggleBookmark,
                        onOpenTabs = onOpenTabs,
                        onOpenMenu = onOpenMenu,
                        onOpenShield = onOpenShield,
                        onOpenRoute = onOpenRoute,
                        onOpenTrail = onOpenTrail,
                        onShowQr = onShowQr,
                        onScanQr = onScanQr,
                        onCopyUrl = onCopyUrl,
                        onShareUrl = onShareUrl,
                        onPasteAndGo = onPasteAndGo,
                        onToggleMute = onToggleMute,
                        onBarDragChange = { barDragOffsetX = it },
                        onBarDragEnd = { dx ->
                            if (dx > 64f) onSwipeBarLeft() else if (dx < -64f) onSwipeBarRight()
                            barDragOffsetX = 0f
                        },
                        onHopStart = {
                            if (displayedTabs.isNotEmpty()) {
                                if (settings.hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                showHopList = true
                                hopDragAccumY = 0f
                                val currentIdx = displayedTabs.indexOfFirst { it.id == activeTabId }
                                hopSelectedIndex = if (currentIdx >= 0) currentIdx else 0
                            }
                        },
                        onHopDrag = { dy ->
                            hopDragAccumY += dy
                            val stepDelta = (hopDragAccumY / rowHeightPx).toInt()
                            val currentIdx = displayedTabs.indexOfFirst { it.id == activeTabId }.coerceAtLeast(0)
                            val nextIdx = (currentIdx + stepDelta)
                            if (nextIdx in displayedTabs.indices && nextIdx != hopSelectedIndex) {
                                hopSelectedIndex = nextIdx
                                if (settings.hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            } else if (nextIdx !in displayedTabs.indices) {
                                hopSelectedIndex = -1
                            }
                        },
                        onHopEnd = {
                            val chosen = displayedTabs.getOrNull(hopSelectedIndex)
                            showHopList = false
                            hopSelectedIndex = -1
                            hopDragAccumY = 0f
                            if (chosen != null) onSelectTab(chosen.id)
                        },
                        onHopCancel = {
                            showHopList = false
                            hopSelectedIndex = -1
                            hopDragAccumY = 0f
                        },
                        corner = corner
                    )
                    ProgressTrack(focusedTab)
                    HopDivider()
                } else {
                    HopDivider()
                    ProgressTrack(focusedTab)
                    BarContentRow(
                        focusedTab = focusedTab,
                        tabCount = tabs.size,
                        settings = settings,
                        routeState = routeState,
                        isBookmarked = isBookmarked,
                        isSplitMode = isSplitMode,
                        barDragOffsetX = barDragOffsetX,
                        showAddressMenu = showAddressMenu,
                        onSetAddressMenu = { showAddressMenu = it },
                        onBack = onBack,
                        onLongPressBack = onLongPressBack,
                        onFocusCommand = onFocusCommand,
                        onNavigateUrl = onNavigateUrl,
                        onReload = onReload,
                        onToggleBookmark = onToggleBookmark,
                        onOpenTabs = onOpenTabs,
                        onOpenMenu = onOpenMenu,
                        onOpenShield = onOpenShield,
                        onOpenRoute = onOpenRoute,
                        onOpenTrail = onOpenTrail,
                        onShowQr = onShowQr,
                        onScanQr = onScanQr,
                        onCopyUrl = onCopyUrl,
                        onShareUrl = onShareUrl,
                        onPasteAndGo = onPasteAndGo,
                        onToggleMute = onToggleMute,
                        onBarDragChange = { barDragOffsetX = it },
                        onBarDragEnd = { dx ->
                            if (dx > 64f) onSwipeBarLeft() else if (dx < -64f) onSwipeBarRight()
                            barDragOffsetX = 0f
                        },
                        onHopStart = {
                            if (displayedTabs.isNotEmpty()) {
                                if (settings.hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                showHopList = true
                                hopDragAccumY = 0f
                                val currentIdx = displayedTabs.indexOfFirst { it.id == activeTabId }
                                hopSelectedIndex = if (currentIdx >= 0) currentIdx else 0
                            }
                        },
                        onHopDrag = { dy ->
                            hopDragAccumY += dy
                            val stepDelta = if (isTop) {
                                (hopDragAccumY / rowHeightPx).toInt()
                            } else {
                                // Bottom bar: dragging UP (negative dy) moves up the list (decreasing index)
                                (hopDragAccumY / rowHeightPx).toInt()
                            }
                            val baseIdx = displayedTabs.indexOfFirst { it.id == activeTabId }.coerceAtLeast(0)
                            val candidate = baseIdx + stepDelta
                            if (candidate in displayedTabs.indices) {
                                if (candidate != hopSelectedIndex) {
                                    hopSelectedIndex = candidate
                                    if (settings.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            } else {
                                hopSelectedIndex = -1
                            }
                        },
                        onHopEnd = {
                            val chosen = displayedTabs.getOrNull(hopSelectedIndex)
                            showHopList = false
                            hopSelectedIndex = -1
                            hopDragAccumY = 0f
                            if (chosen != null) onSelectTab(chosen.id)
                        },
                        onHopCancel = {
                            showHopList = false
                            hopSelectedIndex = -1
                            hopDragAccumY = 0f
                        },
                        corner = corner
                    )
                }
            }

            if (showHopList && displayedTabs.isNotEmpty()) {
                val popupOffsetY = with(density) { if (isTop) 64.dp.roundToPx() else -16.dp.roundToPx() }
                Popup(
                    alignment = if (isTop) Alignment.TopEnd else Alignment.BottomEnd,
                    offset = IntOffset(with(density) { -12.dp.roundToPx() }, popupOffsetY),
                    properties = PopupProperties(focusable = false)
                ) {
                    HopListOverlay(
                        tabs = displayedTabs,
                        activeTabId = activeTabId,
                        highlightedIndex = hopSelectedIndex,
                        corner = corner
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressTrack(focusedTab: BrowserTab?) {
    val palette = LocalHopPalette.current
    if (focusedTab != null && focusedTab.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(palette.divider)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((focusedTab.progress / 100f).coerceIn(0.05f, 1f))
                    .height(2.dp)
                    .background(palette.accent)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BarContentRow(
    focusedTab: BrowserTab?,
    tabCount: Int,
    settings: HopSettings,
    routeState: RouteState,
    isBookmarked: Boolean,
    isSplitMode: Boolean,
    barDragOffsetX: Float,
    showAddressMenu: Boolean,
    onSetAddressMenu: (Boolean) -> Unit,
    onBack: () -> Unit,
    onLongPressBack: () -> Unit,
    onFocusCommand: () -> Unit,
    onNavigateUrl: (String) -> Unit,
    onReload: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenRoute: () -> Unit,
    onOpenTrail: () -> Unit,
    onShowQr: () -> Unit,
    onScanQr: () -> Unit,
    onCopyUrl: () -> Unit,
    onShareUrl: () -> Unit,
    onPasteAndGo: () -> Unit,
    onToggleMute: () -> Unit,
    onBarDragChange: (Float) -> Unit,
    onBarDragEnd: (Float) -> Unit,
    onHopStart: () -> Unit,
    onHopDrag: (Float) -> Unit,
    onHopEnd: () -> Unit,
    onHopCancel: () -> Unit,
    corner: RoundedCornerShape
) {
    val palette = LocalHopPalette.current
    val haptics = LocalHapticFeedback.current
    val canGoBack = focusedTab?.canGoBack == true
    val url = focusedTab?.url
    val isPrivate = focusedTab?.isPrivate == true
    val isMuted = focusedTab?.isMuted == true
    val isStartPage = url.isNullOrBlank() || url == BuiltInData.START_URL
    val isHttps = url?.startsWith("https://") == true
    val blockedCount = focusedTab?.blockedCount ?: 0

    val breadcrumbs = remember(url, isPrivate) {
        CommandParser.parseBreadcrumbs(url, isPrivate)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Back button with long-press -> Tab Trail
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(corner)
                .combinedClickable(
                    onClick = { if (canGoBack) onBack() },
                    onLongClick = {
                        if (settings.hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onLongPressBack()
                    }
                )
                .testTag("bottom_back_button"),
            contentAlignment = Alignment.Center
        ) {
            HopIcon(
                imageVector = HopIcons.ArrowLeft,
                contentDescription = "Back",
                tint = if (canGoBack) palette.onSurface else palette.muted.copy(alpha = 0.35f),
                modifier = Modifier.size(18.dp)
            )
        }

        // Address pill with horizontal swipe tab-switch, breadcrumbs, route tag & long-press menu
        Box(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .graphicsLayer { translationX = barDragOffsetX }
                    .clip(corner)
                    .background(palette.background)
                    .border(
                        width = 1.dp,
                        color = if (isSplitMode || isPrivate) palette.accent.copy(alpha = 0.7f) else palette.divider,
                        shape = corner
                    )
                    .pointerInput(settings.swipeBarToSwitchTabs) {
                        if (!settings.swipeBarToSwitchTabs) return@pointerInput
                        var accum = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { accum = 0f },
                            onDragEnd = { onBarDragEnd(accum); accum = 0f },
                            onDragCancel = { accum = 0f; onBarDragChange(0f) },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                accum += dragAmount
                                onBarDragChange(accum.coerceIn(-90f, 90f))
                            }
                        )
                    }
                    .combinedClickable(
                        onClick = onFocusCommand,
                        onLongClick = {
                            if (settings.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onSetAddressMenu(true)
                        }
                    )
                    .padding(horizontal = 8.dp)
                    .testTag("address_bar_pill"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isStartPage) {
                    HopIcon(
                        imageVector = if (isHttps) HopIcons.Lock else HopIcons.Unlock,
                        contentDescription = if (isHttps) "HTTPS" else "HTTP",
                        tint = if (isHttps) palette.accent else palette.warning,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(14.dp)
                            .clickable(onClick = onOpenShield)
                    )
                    Spacer(Modifier.width(4.dp))
                } else {
                    Text(
                        text = if (isPrivate) "priv>" else ">",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                        color = palette.accent
                    )
                    Spacer(Modifier.width(6.dp))
                }

                // Tappable path breadcrumbs
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isStartPage) {
                        Text(
                            text = if (isPrivate) "private ~/start" else "~/start",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isPrivate) palette.accent else palette.muted,
                            maxLines = 1
                        )
                    } else {
                        breadcrumbs.forEachIndexed { idx, crumb ->
                            val isHost = idx == 1
                            val isLast = idx == breadcrumbs.lastIndex
                            Text(
                                text = crumb.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    isHost -> palette.onBackground
                                    isLast -> palette.onSurface
                                    else -> palette.muted
                                },
                                fontWeight = if (isHost) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(corner)
                                    .clickable {
                                        if (idx == 0) onNavigateUrl(BuiltInData.START_URL)
                                        else if (!isLast) onNavigateUrl(crumb.targetUrl)
                                        else onFocusCommand()
                                    }
                                    .padding(horizontal = 2.dp, vertical = 2.dp)
                            )
                            if (!isLast) {
                                Text(
                                    text = "/",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = palette.muted.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }

                if (!isStartPage && isMuted) {
                    HopIcon(
                        imageVector = HopIcons.VolumeOff,
                        contentDescription = "Unmute tab",
                        tint = palette.warning,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .padding(start = 4.dp)
                            .size(14.dp)
                            .clickable(onClick = onToggleMute)
                            .testTag("bottom_muted_indicator")
                    )
                }

                // Compact Route tag (only when active/connecting/failed)
                if (routeState.mode != RouteMode.DIRECT) {
                    val routeLabel = when (routeState.mode) {
                        RouteMode.SECURE_DNS -> "dns"
                        RouteMode.TOR -> if (routeState.status == RouteStatus.CONNECTING) "tor ${routeState.bootstrapPct}%" else "tor"
                        RouteMode.DIRECT -> ""
                    }
                    val routeColor = when (routeState.status) {
                        RouteStatus.CONNECTED -> palette.accent
                        RouteStatus.CONNECTING -> palette.warning
                        RouteStatus.FAILED -> palette.danger
                        RouteStatus.DIRECT -> palette.muted
                    }
                    Text(
                        text = routeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = routeColor,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .padding(start = 4.dp)
                            .clip(corner)
                            .background(routeColor.copy(alpha = 0.14f))
                            .border(1.dp, routeColor.copy(alpha = 0.55f), corner)
                            .clickable(onClick = onOpenRoute)
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                            .testTag("bottom_route_badge")
                    )
                }

                if (!isStartPage && blockedCount > 0) {
                    Text(
                        text = "$blockedCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = palette.accent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .padding(start = 4.dp)
                            .clip(corner)
                            .background(palette.accent.copy(alpha = 0.14f))
                            .clickable(onClick = onOpenShield)
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }

                if (!isStartPage) {
                    IconButton(
                        onClick = onReload,
                        modifier = Modifier.minimumInteractiveComponentSize().size(32.dp)
                    ) {
                        HopIcon(
                            imageVector = HopIcons.Refresh,
                            contentDescription = "Reload",
                            tint = palette.muted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            DropdownMenu(
                expanded = showAddressMenu,
                onDismissRequest = { onSetAddressMenu(false) },
                modifier = Modifier.background(palette.surface)
            ) {
                DropdownMenuItem(
                    text = { Text("copy url", style = MaterialTheme.typography.bodySmall, color = palette.onSurface) },
                    onClick = { onSetAddressMenu(false); onCopyUrl() }
                )
                DropdownMenuItem(
                    text = { Text("paste & go", style = MaterialTheme.typography.bodySmall, color = palette.onSurface) },
                    onClick = { onSetAddressMenu(false); onPasteAndGo() }
                )
                DropdownMenuItem(
                    text = { Text("share url", style = MaterialTheme.typography.bodySmall, color = palette.onSurface) },
                    onClick = { onSetAddressMenu(false); onShareUrl() }
                )
                DropdownMenuItem(
                    text = { Text("qr code", style = MaterialTheme.typography.bodySmall, color = palette.onSurface) },
                    onClick = { onSetAddressMenu(false); onShowQr() }
                )
                DropdownMenuItem(
                    text = { Text("scan qr", style = MaterialTheme.typography.bodySmall, color = palette.onSurface) },
                    onClick = { onSetAddressMenu(false); onScanQr() }
                )
                DropdownMenuItem(
                    text = { Text("view tab trail", style = MaterialTheme.typography.bodySmall, color = palette.accent) },
                    onClick = { onSetAddressMenu(false); onOpenTrail() }
                )
            }
        }

        // Bookmark toggle
        IconButton(
            onClick = onToggleBookmark,
            modifier = Modifier
                .size(48.dp)
                .testTag("bottom_bookmark_button")
        ) {
            HopIcon(
                imageVector = if (isBookmarked) HopIcons.BookmarkFilled else HopIcons.Bookmark,
                contentDescription = "Bookmark",
                tint = if (isBookmarked) palette.accent else palette.onSurface,
                modifier = Modifier.size(17.dp)
            )
        }

        // Tab count button with tap -> Tab Overview & press-hold + drag -> Hop List
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(corner)
                .pointerInput(tabCount) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { onHopStart() },
                        onDragEnd = { onHopEnd() },
                        onDragCancel = { onHopCancel() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onHopDrag(dragAmount.y)
                        }
                    )
                }
                .clickable(onClick = onOpenTabs)
                .testTag("bottom_tabs_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 24.dp, height = 22.dp)
                    .clip(corner)
                    .border(
                        width = 1.4.dp,
                        color = if (isPrivate) palette.accent else palette.onSurface,
                        shape = corner
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tabCount.coerceAtMost(99).toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (isPrivate) palette.accent else palette.onSurface
                )
            }
        }

        // Menu trigger
        IconButton(
            onClick = onOpenMenu,
            modifier = Modifier
                .size(48.dp)
                .testTag("bottom_menu_button")
        ) {
            HopIcon(
                imageVector = HopIcons.Menu,
                contentDescription = "Menu",
                tint = palette.onSurface,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun HopListOverlay(
    tabs: List<BrowserTab>,
    activeTabId: String?,
    highlightedIndex: Int,
    corner: RoundedCornerShape
) {
    val palette = LocalHopPalette.current
    Column(
        modifier = Modifier
            .width(268.dp)
            .clip(corner)
            .background(palette.surface)
            .border(1.dp, palette.accent, corner)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.background)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "hop list",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = palette.accent
            )
            Text(
                text = "slide & release",
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted
            )
        }
        HorizontalDivider(thickness = 1.dp, color = palette.divider)

        tabs.forEachIndexed { idx, tab ->
            val isHighlighted = idx == highlightedIndex
            val isCurrent = tab.id == activeTabId
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isHighlighted) palette.accent.copy(alpha = 0.14f) else Color.Transparent)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FaviconBadge(url = tab.url, title = tab.title, size = 18.dp)
                    Text(
                        text = tab.title.ifBlank { "~/start" },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isHighlighted || isCurrent) palette.onBackground else palette.onSurface,
                        fontWeight = if (isHighlighted || isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isCurrent) {
                        Text(
                            text = "here",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = palette.accent
                        )
                    } else if (tab.isPrivate) {
                        Text(
                            text = "priv",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = palette.warning
                        )
                    }
                }

                if (isHighlighted) {
                    Spacer(Modifier.height(8.dp))
                    val thumb = remember(tab.thumbnailPath) {
                        val path = tab.thumbnailPath
                        if (!path.isNullOrBlank() && File(path).exists()) {
                            BitmapFactory.decodeFile(path)?.asImageBitmap()
                        } else null
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(corner)
                            .border(1.dp, palette.accent, corner)
                    ) {
                        if (tab.url == BuiltInData.START_URL || thumb == null) {
                            StartPageMiniPreview(isPrivate = tab.isPrivate, modifier = Modifier.fillMaxWidth().height(92.dp))
                        } else {
                            Image(
                                bitmap = thumb,
                                contentDescription = tab.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(92.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (tab.url == BuiltInData.START_URL) "~/start" else CommandParser.extractHost(tab.url).ifBlank { tab.url },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (idx < tabs.lastIndex) {
                HorizontalDivider(thickness = 1.dp, color = palette.divider)
            }
        }
    }
}
