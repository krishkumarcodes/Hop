package com.showden.hop.ui.components

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.hop.data.prefs.TabViewMode
import com.showden.hop.domain.commands.BuiltInData
import com.showden.hop.domain.commands.CommandParser
import com.showden.hop.ui.BrowserTab
import com.showden.hop.ui.ClosedTabEntry
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette
import java.io.File
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TabOverviewScreen(
    tabs: List<BrowserTab>,
    activeTabId: String?,
    recentlyClosed: List<ClosedTabEntry>,
    viewMode: TabViewMode,
    onChangeViewMode: (TabViewMode) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onRestoreClosed: () -> Unit,
    onTogglePin: (String) -> Unit,
    onDuplicateTab: (String) -> Unit,
    onSetGroup: (String, String) -> Unit,
    onMoveTab: (String, Int) -> Unit,
    onCloseMultipleTabs: (List<String>) -> Unit,
    onGroupMultipleTabs: (List<String>, String) -> Unit,
    onCloseAllPrivateTabs: () -> Unit,
    onPanicShredPrivate: () -> Unit = onCloseAllPrivateTabs,
    onCloseAllTabs: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)

    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("all") }
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var contextTab by remember { mutableStateOf<BrowserTab?>(null) }
    var groupTargetIds by remember { mutableStateOf<List<String>?>(null) }
    var groupNameDraft by remember { mutableStateOf("") }
    var showOverflowSheet by remember { mutableStateOf(false) }
    var confirmCloseAll by remember { mutableStateOf(false) }

    BackHandler {
        when {
            multiSelectMode -> {
                multiSelectMode = false
                selectedIds = emptySet()
            }
            searchExpanded -> {
                searchExpanded = false
                searchQuery = ""
            }
            else -> onDismiss()
        }
    }

    val groupNames = remember(tabs) {
        tabs.mapNotNull { it.groupName.takeIf(String::isNotBlank) }.distinct().sorted()
    }

    val filteredTabs = remember(tabs, searchQuery, selectedFilter) {
        tabs.filter { t ->
            val matchFilter = when (selectedFilter) {
                "all" -> true
                "private" -> t.isPrivate
                else -> t.groupName == selectedFilter
            }
            val q = searchQuery.trim()
            val matchQuery = q.isEmpty() ||
                t.title.contains(q, ignoreCase = true) ||
                t.url.contains(q, ignoreCase = true) ||
                t.groupName.contains(q, ignoreCase = true)
            matchFilter && matchQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        HopTopBar(
            title = if (multiSelectMode) "selected [${selectedIds.size}]" else "tabs [${tabs.size}]",
            onBackOrClose = {
                if (multiSelectMode) {
                    multiSelectMode = false
                    selectedIds = emptySet()
                } else onDismiss()
            },
            actions = {
                IconButton(onClick = {
                    searchExpanded = !searchExpanded
                    if (!searchExpanded) searchQuery = ""
                }) {
                    HopIcon(HopIcons.Search, contentDescription = "Search tabs", tint = if (searchExpanded) palette.accent else palette.onSurface, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = {
                        val next = if (viewMode == TabViewMode.CARDS) TabViewMode.LIST else TabViewMode.CARDS
                        onChangeViewMode(next)
                    },
                    modifier = Modifier.testTag("tab_view_switcher")
                ) {
                    HopIcon(
                        imageVector = if (viewMode == TabViewMode.CARDS) HopIcons.ListIcon else HopIcons.Grid,
                        contentDescription = "Switch view mode",
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        )

        if (searchExpanded) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                HopTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "filter open tabs...",
                    trailing = if (searchQuery.isNotEmpty()) {
                        {
                            Text(
                                text = "clear",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                modifier = Modifier.clickable { searchQuery = "" }
                            )
                        }
                    } else null
                )
            }
        }

        // Filter strip
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                HopChip(
                    label = "tabs (${tabs.size})",
                    selected = selectedFilter == "all",
                    onClick = { selectedFilter = "all" }
                )
            }
            val privCount = tabs.count { it.isPrivate }
            if (privCount > 0) {
                item {
                    HopChip(
                        label = "private ($privCount)",
                        selected = selectedFilter == "private",
                        onClick = { selectedFilter = "private" }
                    )
                }
                item {
                    HopChip(
                        label = "shred private",
                        danger = true,
                        onClick = onPanicShredPrivate,
                        modifier = Modifier.testTag("tabs_shred_private_chip")
                    )
                }
            }
            items(groupNames) { g ->
                HopChip(
                    label = g,
                    selected = selectedFilter == g,
                    onClick = { selectedFilter = g }
                )
            }
            if (recentlyClosed.isNotEmpty()) {
                item {
                    HopChip(
                        label = "closed (${recentlyClosed.size}) · undo",
                        selected = false,
                        onClick = onRestoreClosed
                    )
                }
            }
        }

        HopDivider()

        Box(modifier = Modifier.weight(1f)) {
            if (filteredTabs.isEmpty()) {
                EmptyStateBlock("no tabs match filter")
            } else when (viewMode) {
                TabViewMode.CARDS -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredTabs, key = { it.id }) { tab ->
                            val isActive = tab.id == activeTabId
                            val isSelected = tab.id in selectedIds
                            var swipeX by remember(tab.id) { mutableFloatStateOf(0f) }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.76f)
                                    .graphicsLayer {
                                        translationX = swipeX
                                        alpha = (1f - (abs(swipeX) / 260f)).coerceIn(0.35f, 1f)
                                    }
                                    .clip(corner)
                                    .background(palette.surface)
                                    .border(
                                        width = if (isActive || isSelected) 2.dp else 1.dp,
                                        color = when {
                                            isSelected || isActive -> palette.accent
                                            tab.isPrivate -> palette.warning.copy(alpha = 0.65f)
                                            else -> palette.divider
                                        },
                                        shape = corner
                                    )
                                    .pointerInput(tab.id, multiSelectMode) {
                                        if (multiSelectMode) return@pointerInput
                                        var dx = 0f
                                        detectHorizontalDragGestures(
                                            onDragStart = { dx = 0f },
                                            onDragEnd = {
                                                if (abs(dx) > 120f) onCloseTab(tab.id)
                                                swipeX = 0f
                                                dx = 0f
                                            },
                                            onDragCancel = { swipeX = 0f; dx = 0f },
                                            onHorizontalDrag = { change, amount ->
                                                change.consume()
                                                dx += amount
                                                swipeX = dx
                                            }
                                        )
                                    }
                                    .combinedClickable(
                                        onClick = {
                                            if (multiSelectMode) {
                                                selectedIds = if (isSelected) selectedIds - tab.id else selectedIds + tab.id
                                            } else {
                                                onSelectTab(tab.id)
                                            }
                                        },
                                        onLongClick = { contextTab = tab }
                                    )
                            ) {
                                // Card header strip
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isActive) palette.accent.copy(alpha = 0.16f) else palette.background)
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (multiSelectMode) {
                                        HopSquareCheckbox(
                                            checked = isSelected,
                                            onCheckedChange = { checked ->
                                                selectedIds = if (checked) selectedIds + tab.id else selectedIds - tab.id
                                            }
                                        )
                                    } else {
                                        FaviconBadge(url = tab.url, title = tab.title, size = 16.dp)
                                    }
                                    Text(
                                        text = tab.title.ifBlank { "~/start" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isActive) palette.onBackground else palette.onSurface,
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!multiSelectMode) {
                                        IconButton(
                                            onClick = { onCloseTab(tab.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize().size(28.dp)
                                        ) {
                                            HopIcon(HopIcons.Close, contentDescription = "Close tab", tint = palette.muted, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }

                                HopDivider()

                                // Preview area
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    val thumb = remember(tab.thumbnailPath) {
                                        val path = tab.thumbnailPath
                                        if (!path.isNullOrBlank() && File(path).exists()) {
                                            BitmapFactory.decodeFile(path)?.asImageBitmap()
                                        } else null
                                    }
                                    if (tab.url == BuiltInData.START_URL || thumb == null) {
                                        StartPageMiniPreview(isPrivate = tab.isPrivate, modifier = Modifier.fillMaxSize())
                                    } else {
                                        Image(
                                            bitmap = thumb,
                                            contentDescription = tab.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth()
                                            .background(palette.background.copy(alpha = 0.86f))
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (isActive) {
                                            Text(
                                                text = "here",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = palette.accent
                                            )
                                        }
                                        if (tab.isPinned) {
                                            Text(
                                                text = "pin",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = palette.accent
                                            )
                                        }
                                        if (tab.isPrivate) {
                                            Text(
                                                text = "priv",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = palette.warning
                                            )
                                        }
                                        if (tab.isMuted) {
                                            Text(
                                                text = "mute",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = palette.warning
                                            )
                                        }
                                        Text(
                                            text = if (tab.url == BuiltInData.START_URL) "~/start" else CommandParser.extractHost(tab.url).removePrefix("www."),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                TabViewMode.LIST -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(filteredTabs, key = { it.id }) { tab ->
                            val isActive = tab.id == activeTabId
                            val isSelected = tab.id in selectedIds
                            var swipeX by remember(tab.id) { mutableFloatStateOf(0f) }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        translationX = swipeX
                                        alpha = (1f - (abs(swipeX) / 280f)).coerceIn(0.35f, 1f)
                                    }
                                    .background(if (isActive) palette.accent.copy(alpha = 0.1f) else palette.background)
                                    .pointerInput(tab.id, multiSelectMode) {
                                        if (multiSelectMode) return@pointerInput
                                        var dx = 0f
                                        detectHorizontalDragGestures(
                                            onDragStart = { dx = 0f },
                                            onDragEnd = {
                                                if (abs(dx) > 130f) onCloseTab(tab.id)
                                                swipeX = 0f
                                                dx = 0f
                                            },
                                            onDragCancel = { swipeX = 0f; dx = 0f },
                                            onHorizontalDrag = { change, amount ->
                                                change.consume()
                                                dx += amount
                                                swipeX = dx
                                            }
                                        )
                                    }
                                    .combinedClickable(
                                        onClick = {
                                            if (multiSelectMode) {
                                                selectedIds = if (isSelected) selectedIds - tab.id else selectedIds + tab.id
                                            } else {
                                                onSelectTab(tab.id)
                                            }
                                        },
                                        onLongClick = { contextTab = tab }
                                    )
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (multiSelectMode) {
                                    HopSquareCheckbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            selectedIds = if (checked) selectedIds + tab.id else selectedIds - tab.id
                                        }
                                    )
                                } else {
                                    FaviconBadge(url = tab.url, title = tab.title, size = 24.dp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = tab.title.ifBlank { "~/start" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isActive) palette.onBackground else palette.onSurface,
                                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isActive) {
                                            Text(
                                                text = "here",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = palette.accent
                                            )
                                        }
                                        if (tab.isPinned) {
                                            Text(
                                                text = "pin",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = palette.accent
                                            )
                                        }
                                        if (tab.isPrivate) {
                                            Text(
                                                text = "priv",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = palette.warning
                                            )
                                        }
                                        if (tab.isMuted) {
                                            Text(
                                                text = "mute",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = palette.warning
                                            )
                                        }
                                    }
                                    val hostLabel = if (tab.url == BuiltInData.START_URL) "~/start" else CommandParser.extractHost(tab.url).ifBlank { tab.url }
                                    Text(
                                        text = if (tab.groupName.isNotBlank()) "$hostLabel · ${tab.groupName}" else hostLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!multiSelectMode) {
                                    IconButton(
                                        onClick = { onCloseTab(tab.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)
                                    ) {
                                        HopIcon(HopIcons.Close, contentDescription = "Close tab", tint = palette.muted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            HopDivider()
                        }
                    }
                }
            }
        }

        HopDivider()
        if (multiSelectMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HopButton(
                    text = "group (${selectedIds.size})",
                    enabled = selectedIds.isNotEmpty(),
                    onClick = {
                        groupTargetIds = selectedIds.toList()
                        groupNameDraft = ""
                    },
                    modifier = Modifier.weight(1f)
                )
                HopButton(
                    text = "close (${selectedIds.size})",
                    danger = true,
                    primary = true,
                    enabled = selectedIds.isNotEmpty(),
                    onClick = {
                        onCloseMultipleTabs(selectedIds.toList())
                        multiSelectMode = false
                        selectedIds = emptySet()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HopButton(
                    text = "+ new tab",
                    primary = true,
                    onClick = { onNewTab(false) },
                    modifier = Modifier.weight(1f).testTag("tabs_new_tab_button")
                )
                HopButton(
                    text = "more",
                    onClick = { showOverflowSheet = true }
                )
            }
        }
    }

    contextTab?.let { tab ->
        val idx = tabs.indexOfFirst { it.id == tab.id }
        HopSheet(onDismiss = { contextTab = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = tab.title.ifBlank { "~/start" },
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (tab.url == BuiltInData.START_URL) "~/start" else tab.url,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                HopDivider()
                SheetRowItem(if (tab.isPinned) "unpin tab" else "pin tab") {
                    onTogglePin(tab.id); contextTab = null
                }
                SheetRowItem("set group") {
                    groupTargetIds = listOf(tab.id)
                    groupNameDraft = tab.groupName
                    contextTab = null
                }
                SheetRowItem("duplicate tab") {
                    onDuplicateTab(tab.id); contextTab = null
                }
                if (idx > 0) {
                    SheetRowItem("move up") {
                        onMoveTab(tab.id, -1); contextTab = null
                    }
                }
                if (idx in 0 until tabs.lastIndex) {
                    SheetRowItem("move down") {
                        onMoveTab(tab.id, 1); contextTab = null
                    }
                }
                SheetRowItem("multi-select") {
                    multiSelectMode = true
                    selectedIds = setOf(tab.id)
                    contextTab = null
                }
                SheetRowItem("close tab", danger = true) {
                    onCloseTab(tab.id); contextTab = null
                }
            }
        }
    }

    if (showOverflowSheet) {
        HopSheet(onDismiss = { showOverflowSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "tab actions",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.onBackground
                )
                Spacer(Modifier.height(4.dp))
                HopDivider()
                SheetRowItem("new private tab") {
                    showOverflowSheet = false
                    onNewTab(true)
                }
                SheetRowItem("multi-select tabs") {
                    showOverflowSheet = false
                    multiSelectMode = true
                    selectedIds = emptySet()
                }
                if (tabs.any { it.isPrivate }) {
                    SheetRowItem("close all private tabs", danger = true) {
                        showOverflowSheet = false
                        onCloseAllPrivateTabs()
                    }
                }
                SheetRowItem("close all tabs", danger = true) {
                    showOverflowSheet = false
                    confirmCloseAll = true
                }
            }
        }
    }

    groupTargetIds?.let { targets ->
        HopDialog(
            onDismiss = { groupTargetIds = null },
            title = "assign tab group",
            subtitle = "leave blank to clear the group.",
            buttons = {
                HopButton(text = "cancel", onClick = { groupTargetIds = null })
                Spacer(Modifier.width(8.dp))
                HopButton(
                    text = "save",
                    primary = true,
                    onClick = {
                        if (targets.size == 1) onSetGroup(targets.first(), groupNameDraft.trim())
                        else onGroupMultipleTabs(targets, groupNameDraft.trim())
                        groupTargetIds = null
                        multiSelectMode = false
                        selectedIds = emptySet()
                    }
                )
            }
        ) {
            HopTextField(
                value = groupNameDraft,
                onValueChange = { groupNameDraft = it },
                placeholder = "e.g. research, work",
                label = "group name"
            )
        }
    }

    if (confirmCloseAll) {
        HopDialog(
            onDismiss = { confirmCloseAll = false },
            title = "close all tabs?",
            subtitle = "closes all ${tabs.size} open tabs and opens a fresh start tab.",
            buttons = {
                HopButton(text = "cancel", onClick = { confirmCloseAll = false })
                Spacer(Modifier.width(8.dp))
                HopButton(
                    text = "close all",
                    primary = true,
                    danger = true,
                    onClick = {
                        confirmCloseAll = false
                        onCloseAllTabs()
                    }
                )
            }
        ) {
            Text(
                text = "recently closed tabs can be undone from the closed chip.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
        }
    }
}

@Composable
private fun SheetRowItem(
    label: String,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalHopPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (danger) palette.danger else palette.onSurface
        )
    }
}
