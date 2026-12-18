package com.showden.hop.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.hop.data.db.BookmarkEntity
import com.showden.hop.data.db.HistoryEntity
import com.showden.hop.data.db.ReadingListEntity
import com.showden.hop.domain.commands.BuiltInData
import com.showden.hop.domain.commands.CommandParser
import com.showden.hop.ui.TabHistoryNode
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PanelTopBar(
    title: String,
    onClose: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    HopTopBar(title = title, onBackOrClose = onClose, isBack = false, actions = actions)
}

@Composable
fun EmptyStateBlock(message: String) {
    val palette = LocalHopPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkEntity>,
    currentUrl: String?,
    currentTitle: String?,
    onOpenUrl: (String) -> Unit,
    onAddBookmark: (String, String, String) -> Unit,
    onUpdateBookmark: (BookmarkEntity) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onDeleteSelected: (List<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("all") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }
    var multiSelect by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    BackHandler {
        if (multiSelect) {
            multiSelect = false
            selectedIds = emptySet()
        } else {
            onDismiss()
        }
    }

    val folders = remember(bookmarks) {
        listOf("all") + bookmarks.map { it.folder.ifBlank { "default" } }.distinct().sorted()
    }
    val filtered = remember(bookmarks, searchQuery, selectedFolder) {
        bookmarks.filter { bm ->
            val matchFolder = selectedFolder == "all" || bm.folder.ifBlank { "default" } == selectedFolder
            val q = searchQuery.trim()
            val matchQ = q.isEmpty() || bm.title.contains(q, true) || bm.url.contains(q, true)
            matchFolder && matchQ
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
            title = if (multiSelect) "selected [${selectedIds.size}]" else "bookmarks [${bookmarks.size}]",
            onBackOrClose = {
                if (multiSelect) {
                    multiSelect = false
                    selectedIds = emptySet()
                } else onDismiss()
            },
            actions = {
                if (!multiSelect) {
                    IconButton(onClick = { showAddDialog = true }) {
                        HopIcon(HopIcons.Plus, contentDescription = "Add bookmark", tint = palette.accent, modifier = Modifier.size(18.dp))
                    }
                    if (bookmarks.isNotEmpty()) {
                        Text(
                            text = "select",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.muted,
                            modifier = Modifier
                                .clickable { multiSelect = true; selectedIds = emptySet() }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Text(
                        text = "delete (${selectedIds.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.danger,
                        modifier = Modifier
                            .clickable(enabled = selectedIds.isNotEmpty()) {
                                onDeleteSelected(selectedIds.toList())
                                multiSelect = false
                                selectedIds = emptySet()
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        )

        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            HopTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "search bookmarks...",
                trailing = if (searchQuery.isNotEmpty()) {
                    { Text("clear", style = MaterialTheme.typography.labelSmall, color = palette.accent, modifier = Modifier.clickable { searchQuery = "" }) }
                } else null
            )
        }

        if (folders.size > 2) {
            LazyRow(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(folders) { folder ->
                    HopChip(label = folder, selected = selectedFolder == folder, onClick = { selectedFolder = folder })
                }
            }
        }

        HopDivider()

        if (filtered.isEmpty()) {
            EmptyStateBlock("no bookmarks match")
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(filtered, key = { it.id }) { bm ->
                    val checked = bm.id in selectedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    if (multiSelect) {
                                        selectedIds = if (checked) selectedIds - bm.id else selectedIds + bm.id
                                    } else {
                                        onOpenUrl(bm.url)
                                        onDismiss()
                                    }
                                },
                                onLongClick = {
                                    if (!multiSelect) {
                                        multiSelect = true
                                        selectedIds = setOf(bm.id)
                                    }
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (multiSelect) {
                            HopSquareCheckbox(
                                checked = checked,
                                onCheckedChange = { c -> selectedIds = if (c) selectedIds + bm.id else selectedIds - bm.id }
                            )
                        } else {
                            FaviconBadge(url = bm.url, title = bm.title, size = 24.dp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bm.title, style = MaterialTheme.typography.bodyMedium, color = palette.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${CommandParser.extractHost(bm.url).ifBlank { bm.url }} · ${bm.folder}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!multiSelect) {
                            IconButton(onClick = { editingBookmark = bm }, modifier = Modifier.size(34.dp)) {
                                HopIcon(HopIcons.Edit, contentDescription = "Edit bookmark", tint = palette.muted, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { onDeleteBookmark(bm.id) }, modifier = Modifier.size(34.dp)) {
                                HopIcon(HopIcons.Trash, contentDescription = "Delete bookmark", tint = palette.muted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    HopDivider()
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf(currentTitle?.takeIf { currentUrl != BuiltInData.START_URL }.orEmpty()) }
        var url by remember { mutableStateOf(currentUrl?.takeIf { it != BuiltInData.START_URL }.orEmpty()) }
        var folder by remember { mutableStateOf("default") }

        HopDialog(
            onDismiss = { showAddDialog = false },
            title = "add bookmark",
            buttons = {
                HopButton(text = "cancel", onClick = { showAddDialog = false })
                Spacer(Modifier.width(8.dp))
                HopButton(
                    text = "save",
                    primary = true,
                    enabled = url.isNotBlank(),
                    onClick = {
                        onAddBookmark(title.ifBlank { url }, url.trim(), folder.ifBlank { "default" })
                        showAddDialog = false
                    }
                )
            }
        ) {
            HopTextField(value = title, onValueChange = { title = it }, placeholder = "Site title", label = "title")
            HopTextField(value = url, onValueChange = { url = it }, placeholder = "https://example.com", label = "url")
            HopTextField(value = folder, onValueChange = { folder = it }, placeholder = "default", label = "folder")
        }
    }

    editingBookmark?.let { bm ->
        var title by remember(bm.id) { mutableStateOf(bm.title) }
        var url by remember(bm.id) { mutableStateOf(bm.url) }
        var folder by remember(bm.id) { mutableStateOf(bm.folder) }

        HopDialog(
            onDismiss = { editingBookmark = null },
            title = "edit bookmark",
            buttons = {
                HopButton(text = "cancel", onClick = { editingBookmark = null })
                Spacer(Modifier.width(8.dp))
                HopButton(
                    text = "save",
                    primary = true,
                    enabled = url.isNotBlank(),
                    onClick = {
                        onUpdateBookmark(
                            bm.copy(
                                title = title.trim().ifBlank { url.trim() },
                                url = url.trim(),
                                folder = folder.trim().ifBlank { "default" }
                            )
                        )
                        editingBookmark = null
                    }
                )
            }
        ) {
            HopTextField(value = title, onValueChange = { title = it }, placeholder = "Title", label = "title")
            HopTextField(value = url, onValueChange = { url = it }, placeholder = "https://...", label = "url")
            HopTextField(value = folder, onValueChange = { folder = it }, placeholder = "default", label = "folder")
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(
    history: List<HistoryEntity>,
    onOpenUrl: (String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onDeleteSelected: (List<Long>) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    var searchQuery by remember { mutableStateOf("") }
    var multiSelect by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var confirmClear by remember { mutableStateOf(false) }

    BackHandler {
        if (multiSelect) {
            multiSelect = false
            selectedIds = emptySet()
        } else {
            onDismiss()
        }
    }

    val fmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }
    val filtered = remember(history, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) history
        else history.filter { it.title.contains(q, true) || it.url.contains(q, true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        HopTopBar(
            title = if (multiSelect) "selected [${selectedIds.size}]" else "history [${history.size}]",
            onBackOrClose = {
                if (multiSelect) {
                    multiSelect = false
                    selectedIds = emptySet()
                } else onDismiss()
            },
            actions = {
                if (!multiSelect && history.isNotEmpty()) {
                    Text(
                        text = "select",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.muted,
                        modifier = Modifier
                            .clickable { multiSelect = true; selectedIds = emptySet() }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                    Text(
                        text = "clear",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.danger,
                        modifier = Modifier
                            .clickable { confirmClear = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                } else if (multiSelect) {
                    Text(
                        text = "delete (${selectedIds.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.danger,
                        modifier = Modifier
                            .clickable(enabled = selectedIds.isNotEmpty()) {
                                onDeleteSelected(selectedIds.toList())
                                multiSelect = false
                                selectedIds = emptySet()
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        )

        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            HopTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "search history...",
                trailing = if (searchQuery.isNotEmpty()) {
                    { Text("clear", style = MaterialTheme.typography.labelSmall, color = palette.accent, modifier = Modifier.clickable { searchQuery = "" }) }
                } else null
            )
        }

        HopDivider()

        if (filtered.isEmpty()) {
            EmptyStateBlock("no history recorded")
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(filtered, key = { it.id }) { item ->
                    val checked = item.id in selectedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    if (multiSelect) {
                                        selectedIds = if (checked) selectedIds - item.id else selectedIds + item.id
                                    } else {
                                        onOpenUrl(item.url)
                                        onDismiss()
                                    }
                                },
                                onLongClick = {
                                    if (!multiSelect) {
                                        multiSelect = true
                                        selectedIds = setOf(item.id)
                                    }
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (multiSelect) {
                            HopSquareCheckbox(
                                checked = checked,
                                onCheckedChange = { c -> selectedIds = if (c) selectedIds + item.id else selectedIds - item.id }
                            )
                        } else {
                            FaviconBadge(url = item.url, title = item.title, size = 22.dp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title.ifBlank { item.url }, style = MaterialTheme.typography.bodyMedium, color = palette.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${CommandParser.extractHost(item.url)} · ${fmt.format(Date(item.visitedAt))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!multiSelect) {
                            IconButton(onClick = { onDeleteItem(item.id) }, modifier = Modifier.size(34.dp)) {
                                HopIcon(HopIcons.Trash, contentDescription = "Delete", tint = palette.muted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    HopDivider()
                }
            }
        }
    }

    if (confirmClear) {
        HopDialog(
            onDismiss = { confirmClear = false },
            title = "clear all history?",
            buttons = {
                HopButton(text = "cancel", onClick = { confirmClear = false })
                Spacer(Modifier.width(8.dp))
                HopButton(
                    text = "clear",
                    primary = true,
                    danger = true,
                    onClick = {
                        confirmClear = false
                        onClearAll()
                    }
                )
            }
        ) {
            Text("removes all ${history.size} recorded visits.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReadingListScreen(
    items: List<ReadingListEntity>,
    onOpenOfflineArticle: (ReadingListEntity) -> Unit,
    onToggleRead: (Long, Boolean) -> Unit,
    onUpdateItem: (ReadingListEntity) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onDeleteSelected: (List<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    var searchQuery by remember { mutableStateOf("") }
    var unreadOnly by remember { mutableStateOf(false) }
    var multiSelect by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var editingItem by remember { mutableStateOf<ReadingListEntity?>(null) }

    BackHandler {
        if (multiSelect) {
            multiSelect = false
            selectedIds = emptySet()
        } else onDismiss()
    }

    val filtered = remember(items, searchQuery, unreadOnly) {
        val q = searchQuery.trim()
        items.filter { item ->
            val matchRead = !unreadOnly || !item.isRead
            val matchQ = q.isEmpty() || item.title.contains(q, true) || item.url.contains(q, true) || item.siteName.contains(q, true)
            matchRead && matchQ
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
            title = if (multiSelect) "selected [${selectedIds.size}]" else "reading list [${items.size}]",
            onBackOrClose = {
                if (multiSelect) {
                    multiSelect = false
                    selectedIds = emptySet()
                } else onDismiss()
            },
            actions = {
                if (!multiSelect && items.isNotEmpty()) {
                    Text(
                        text = "select",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.muted,
                        modifier = Modifier
                            .clickable { multiSelect = true; selectedIds = emptySet() }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                } else if (multiSelect) {
                    Text(
                        text = "delete (${selectedIds.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.danger,
                        modifier = Modifier
                            .clickable(enabled = selectedIds.isNotEmpty()) {
                                onDeleteSelected(selectedIds.toList())
                                multiSelect = false
                                selectedIds = emptySet()
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HopTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "search saved articles...",
                trailing = if (searchQuery.isNotEmpty()) {
                    { Text("clear", style = MaterialTheme.typography.labelSmall, color = palette.accent, modifier = Modifier.clickable { searchQuery = "" }) }
                } else null
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HopChip(label = "all (${items.size})", selected = !unreadOnly, onClick = { unreadOnly = false })
                HopChip(label = "unread (${items.count { !it.isRead }})", selected = unreadOnly, onClick = { unreadOnly = true })
            }
        }

        HopDivider()

        if (filtered.isEmpty()) {
            EmptyStateBlock("no saved offline articles")
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(filtered, key = { it.id }) { item ->
                    val checked = item.id in selectedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    if (multiSelect) {
                                        selectedIds = if (checked) selectedIds - item.id else selectedIds + item.id
                                    } else {
                                        onOpenOfflineArticle(item)
                                    }
                                },
                                onLongClick = {
                                    if (!multiSelect) {
                                        multiSelect = true
                                        selectedIds = setOf(item.id)
                                    }
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (multiSelect) {
                            HopSquareCheckbox(
                                checked = checked,
                                onCheckedChange = { c -> selectedIds = if (c) selectedIds + item.id else selectedIds - item.id }
                            )
                        } else {
                            FaviconBadge(url = item.url, title = item.title, size = 22.dp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (item.isRead) palette.muted else palette.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.siteName.ifBlank { CommandParser.extractHost(item.url) }} · ${if (item.isRead) "read" else "unread"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!multiSelect) {
                            IconButton(onClick = { onToggleRead(item.id, !item.isRead) }, modifier = Modifier.size(34.dp)) {
                                HopIcon(
                                    imageVector = HopIcons.Check,
                                    contentDescription = "Mark read",
                                    tint = if (item.isRead) palette.accent else palette.muted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(onClick = { editingItem = item }, modifier = Modifier.size(34.dp)) {
                                HopIcon(HopIcons.Edit, contentDescription = "Edit", tint = palette.muted, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { onDeleteItem(item.id) }, modifier = Modifier.size(34.dp)) {
                                HopIcon(HopIcons.Trash, contentDescription = "Delete", tint = palette.muted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    HopDivider()
                }
            }
        }
    }

    editingItem?.let { item ->
        var title by remember(item.id) { mutableStateOf(item.title) }
        var siteName by remember(item.id) { mutableStateOf(item.siteName) }

        HopDialog(
            onDismiss = { editingItem = null },
            title = "edit saved article",
            buttons = {
                HopButton(text = "cancel", onClick = { editingItem = null })
                Spacer(Modifier.width(8.dp))
                HopButton(
                    text = "save",
                    primary = true,
                    onClick = {
                        onUpdateItem(item.copy(title = title.trim().ifBlank { item.title }, siteName = siteName.trim()))
                        editingItem = null
                    }
                )
            }
        ) {
            HopTextField(value = title, onValueChange = { title = it }, placeholder = "Article title", label = "title")
            HopTextField(value = siteName, onValueChange = { siteName = it }, placeholder = "Site name", label = "source")
        }
    }
}

@Composable
fun TabHistoryScreen(
    entries: List<TabHistoryNode>,
    onJumpToIndex: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)
    BackHandler { onDismiss() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        HopTopBar(title = "trail // tab tree", onBackOrClose = onDismiss)

        if (entries.isEmpty()) {
            EmptyStateBlock("no navigation trail in this tab yet")
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                items(entries, key = { "${it.index}_${it.url}" }) { node ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(corner)
                            .background(if (node.isCurrent) palette.accent.copy(alpha = 0.14f) else palette.surface)
                            .border(1.dp, if (node.isCurrent) palette.accent else palette.divider, corner)
                            .clickable {
                                onJumpToIndex(node.index)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (node.isCurrent) "*" else String.format(Locale.US, "%02d", node.index + 1),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (node.isCurrent) palette.accent else palette.muted
                        )
                        FaviconBadge(url = node.url, title = node.title, size = 18.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = node.title.ifBlank { node.url },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (node.isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                color = palette.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = node.url,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun HelpScreen(
    onRunCommand: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)
    BackHandler { onDismiss() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        HopTopBar(title = ":help — commands & bangs", onBackOrClose = onDismiss)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Spacer(Modifier.height(4.dp))
                Text("colon commands", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
            }
            items(CommandParser.allCommands) { spec ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(corner)
                        .background(palette.surface)
                        .border(1.dp, palette.divider, corner)
                        .clickable { onRunCommand(spec.command) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = spec.syntax,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                        color = palette.accent,
                        modifier = Modifier.width(118.dp)
                    )
                    Text(
                        text = spec.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text("search !bangs", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
            }
            items(BuiltInData.defaultSearchEngines) { eng ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(corner)
                        .background(palette.surface)
                        .border(1.dp, palette.divider, corner)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("!${eng.bang}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
                    Text(eng.name, style = MaterialTheme.typography.bodySmall, color = palette.onSurface)
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
