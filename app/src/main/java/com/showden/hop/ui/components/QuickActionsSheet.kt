package com.showden.hop.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette

enum class QuickActionId(
    val id: String,
    val label: String,
    val icon: ImageVector
) {
    NEW_TAB("new_tab", "new tab", HopIcons.Plus),
    PRIVATE("private", "private", HopIcons.EyeOff),
    BOOKMARK("bookmark", "bookmark", HopIcons.Bookmark),
    READER("reader", "reader", HopIcons.BookOpen),
    SPLIT("split", "split view", HopIcons.Split),
    QR("qr", "scan qr", HopIcons.QrCode),
    FOCUS("focus", "focus", HopIcons.FocusTarget),
    TRAIL("trail", "tab trail", HopIcons.GitBranch),
    DOWNLOADS("downloads", "downloads", HopIcons.Download),
    STUDIO("studio", "themes", HopIcons.Palette),
    SETTINGS("settings", "settings", HopIcons.Sliders);

    companion object {
        fun parseOrder(csv: String): List<QuickActionId> {
            val parsed = csv.split(",")
                .mapNotNull { token -> entries.firstOrNull { it.id == token.trim() } }
                .distinct()
            return if (parsed.isEmpty()) listOf(NEW_TAB, PRIVATE, BOOKMARK, READER, SPLIT, QR, FOCUS, SETTINGS) else parsed
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionsSheet(
    orderCsv: String,
    onUpdateOrder: (String) -> Unit,
    onRunAction: (QuickActionId) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editMode by remember { mutableStateOf(false) }
    val activeActions = remember(orderCsv) { QuickActionId.parseOrder(orderCsv) }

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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "quick actions",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.onBackground,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (editMode) "done" else "customize",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.accent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(palette.cornerRadius))
                        .clickable { editMode = !editMode }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("quick_actions_customize")
                )
            }
            HopDivider()

            if (!editMode) {
                val rows = activeActions.chunked(4)
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { action ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(palette.cornerRadius))
                                    .background(palette.background)
                                    .border(1.dp, palette.divider, RoundedCornerShape(palette.cornerRadius))
                                    .clickable {
                                        onDismiss()
                                        onRunAction(action)
                                    }
                                    .padding(vertical = 12.dp, horizontal = 4.dp)
                                    .testTag("quick_action_${action.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                HopIcon(
                                    imageVector = action.icon,
                                    contentDescription = action.label,
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = action.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        repeat(4 - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                Text(
                    text = "reorder active actions or toggle items",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    activeActions.forEachIndexed { idx, action ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.divider, RoundedCornerShape(palette.cornerRadius))
                                .background(palette.background)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HopIcon(action.icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(action.label, style = MaterialTheme.typography.bodySmall, color = palette.onSurface, modifier = Modifier.weight(1f))
                            IconButton(
                                enabled = idx > 0,
                                onClick = {
                                    val mutable = activeActions.toMutableList()
                                    val item = mutable.removeAt(idx)
                                    mutable.add(idx - 1, item)
                                    onUpdateOrder(mutable.joinToString(",") { it.id })
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().size(32.dp)
                            ) {
                                HopIcon(HopIcons.ChevronUp, contentDescription = "Move up", tint = if (idx > 0) palette.onSurface else palette.muted.copy(0.3f), modifier = Modifier.size(15.dp))
                            }
                            IconButton(
                                enabled = idx < activeActions.lastIndex,
                                onClick = {
                                    val mutable = activeActions.toMutableList()
                                    val item = mutable.removeAt(idx)
                                    mutable.add(idx + 1, item)
                                    onUpdateOrder(mutable.joinToString(",") { it.id })
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().size(32.dp)
                            ) {
                                HopIcon(HopIcons.ChevronDown, contentDescription = "Move down", tint = if (idx < activeActions.lastIndex) palette.onSurface else palette.muted.copy(0.3f), modifier = Modifier.size(15.dp))
                            }
                            IconButton(
                                enabled = activeActions.size > 2,
                                onClick = {
                                    val mutable = activeActions.toMutableList()
                                    mutable.removeAt(idx)
                                    onUpdateOrder(mutable.joinToString(",") { it.id })
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().size(32.dp)
                            ) {
                                HopIcon(HopIcons.Close, contentDescription = "Remove", tint = palette.danger, modifier = Modifier.size(15.dp))
                            }
                        }
                    }

                    val inactive = QuickActionId.entries.filterNot { it in activeActions }
                    if (inactive.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("available to add:", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            inactive.forEach { item ->
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(palette.cornerRadius))
                                        .border(1.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(palette.cornerRadius))
                                        .clickable {
                                            val updated = (activeActions + item).joinToString(",") { it.id }
                                            onUpdateOrder(updated)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("+ ${item.label}", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
