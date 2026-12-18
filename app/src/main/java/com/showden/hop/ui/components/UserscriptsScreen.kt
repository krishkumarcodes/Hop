package com.showden.hop.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.hop.data.db.UserscriptEntity
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette

@Composable
fun UserscriptsScreen(
    scripts: List<UserscriptEntity>,
    onToggle: (Long, Boolean) -> Unit,
    onSave: (UserscriptEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    var editing by remember { mutableStateOf<UserscriptEntity?>(null) }

    BackHandler { onDismiss() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        HopTopBar(
            title = "userscripts [${scripts.size}]",
            onBackOrClose = onDismiss,
            actions = {
                IconButton(onClick = {
                    editing = UserscriptEntity(
                        name = "",
                        matchPattern = "*://*/*",
                        code = "// console.log('hop userscript active');",
                        runAt = "document-end",
                        enabled = true
                    )
                }) {
                    HopIcon(HopIcons.Plus, contentDescription = "Add script", tint = palette.accent, modifier = Modifier.size(18.dp))
                }
            }
        )

        if (scripts.isEmpty()) {
            EmptyStateBlock("no userscripts installed. tap + to add a custom js rule.")
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(scripts, key = { it.id }) { script ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editing = script }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(script.name, style = MaterialTheme.typography.bodyMedium, color = palette.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${script.matchPattern} · ${script.runAt}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HopSquareSwitch(
                            checked = script.enabled,
                            onCheckedChange = { onToggle(script.id, it) }
                        )
                        IconButton(onClick = { onDelete(script.id) }, modifier = Modifier.size(34.dp)) {
                            HopIcon(HopIcons.Trash, contentDescription = "Delete", tint = palette.muted, modifier = Modifier.size(16.dp))
                        }
                    }
                    HopDivider()
                }
            }
        }
    }

    editing?.let { target ->
        var name by remember(target.id) { mutableStateOf(target.name) }
        var match by remember(target.id) { mutableStateOf(target.matchPattern) }
        var runAt by remember(target.id) { mutableStateOf(target.runAt) }
        var code by remember(target.id) { mutableStateOf(target.code) }

        HopDialog(
            onDismiss = { editing = null },
            title = if (target.id == 0L) "new userscript" else "edit userscript",
            buttons = {
                HopButton(text = "cancel", onClick = { editing = null })
                Spacer(Modifier.width(8.dp))
                HopButton(
                    text = "save",
                    primary = true,
                    enabled = name.isNotBlank() && code.isNotBlank(),
                    onClick = {
                        onSave(
                            target.copy(
                                name = name.trim(),
                                matchPattern = match.trim().ifBlank { "*://*/*" },
                                runAt = runAt,
                                code = code,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                        editing = null
                    }
                )
            }
        ) {
            HopTextField(value = name, onValueChange = { name = it }, placeholder = "Script name", label = "name")
            HopTextField(value = match, onValueChange = { match = it }, placeholder = "*://*.wikipedia.org/*", label = "match pattern")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HopChip(label = "document-start", selected = runAt == "document-start", onClick = { runAt = "document-start" })
                HopChip(label = "document-end", selected = runAt == "document-end", onClick = { runAt = "document-end" })
            }
            HopTextField(
                value = code,
                onValueChange = { code = it },
                placeholder = "// javascript...",
                label = "javascript",
                singleLine = false,
                minLines = 4,
                maxLines = 8,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
            )
        }
    }
}
