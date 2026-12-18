package com.showden.hop.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.hop.ui.CommandSuggestion
import com.showden.hop.ui.SuggestionKind
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette

@Composable
fun CommandOverlay(
    query: String,
    suggestions: List<CommandSuggestion>,
    isPrivate: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onSelectSuggestion: (CommandSuggestion) -> Unit,
    onScanQr: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    val clipboard = LocalClipboardManager.current
    val focusRequester = remember { FocusRequester() }
    val corner = RoundedCornerShape(palette.cornerRadius)

    BackHandler { onDismiss() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background.copy(alpha = 0.75f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            if (suggestions.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp)
                        .background(palette.surface.copy(alpha = 0.96f))
                        .border(1.dp, palette.divider, RoundedCornerShape(0.dp)),
                    reverseLayout = true
                ) {
                    items(suggestions, key = { "${it.kind}_${it.insertText}_${it.title}" }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSuggestion(item) }
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            when (item.kind) {
                                SuggestionKind.OPEN_TAB,
                                SuggestionKind.BOOKMARK,
                                SuggestionKind.HISTORY -> {
                                    FaviconBadge(
                                        url = item.insertText,
                                        title = item.title,
                                        size = 20.dp
                                    )
                                }
                                else -> {
                                    val glyph = when (item.kind) {
                                        SuggestionKind.COMMAND -> ":"
                                        SuggestionKind.BANG -> "!"
                                        SuggestionKind.SEARCH -> "?"
                                        SuggestionKind.DIRECT_URL -> "->"
                                        else -> ""
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(corner)
                                            .background(palette.surfaceElevated),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = glyph,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = palette.accent
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = highlightSubstring(item.title, query, palette.accent),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.subtitle.isNotBlank()) {
                                    Text(
                                        text = highlightSubstring(item.subtitle, query, palette.accent),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            val tag = when (item.kind) {
                                SuggestionKind.OPEN_TAB -> "[tab]"
                                SuggestionKind.BOOKMARK -> "[bm]"
                                SuggestionKind.HISTORY -> "[hist]"
                                SuggestionKind.COMMAND -> "[cmd]"
                                SuggestionKind.BANG -> "[bang]"
                                SuggestionKind.SEARCH -> "[search]"
                                SuggestionKind.DIRECT_URL -> "[url]"
                            }
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = palette.muted
                            )
                        }
                        HopDivider()
                    }
                }
            }

            // Above-keyboard quick key row with right-edge horizontal fade
            val quickKeys = remember(isPrivate) {
                buildList {
                    add(":")
                    add("!")
                    add("/")
                    add(".com")
                    add("https://")
                    add("paste")
                    add(":security")
                    add(":route")
                    if (isPrivate) add(":shred")
                    add("qr")
                    add(":help")
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .border(1.dp, palette.divider)
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(quickKeys) { token ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(corner)
                                .background(palette.background)
                                .border(1.dp, if (token == ":shred") palette.danger.copy(alpha = 0.7f) else palette.divider, corner)
                                .clickable {
                                    when (token) {
                                        "paste" -> {
                                            val clip = clipboard.getText()?.text.orEmpty()
                                            if (clip.isNotBlank()) {
                                                onQueryChange(if (query.isBlank()) clip else "$query$clip")
                                            }
                                        }
                                        ":help", ":route", ":security", ":shred" -> onSubmit(token)
                                        "qr" -> onScanQr()
                                        else -> onQueryChange("$query$token")
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = token,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = when {
                                    token == ":shred" -> palette.danger
                                    token.startsWith(":") || token == "qr" -> palette.accent
                                    else -> palette.onSurface
                                }
                            )
                        }
                    }
                    item { Spacer(Modifier.width(20.dp)) }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(28.dp)
                        .height(40.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, palette.surface)
                            )
                        )
                )
            }

            // Command / URL input row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(corner)
                        .background(palette.background)
                        .border(1.dp, palette.accent, corner)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPrivate) "priv>" else ">",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = palette.accent
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.onSurface),
                            cursorBrush = SolidColor(palette.accent),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = { onSubmit(query) }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .testTag("command_overlay_input"),
                            decorationBox = { inner ->
                                if (query.isEmpty()) {
                                    Text(
                                        text = "url, search, !bang, or :command",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                inner()
                            }
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.minimumInteractiveComponentSize().size(32.dp)
                        ) {
                            HopIcon(
                                imageVector = HopIcons.Close,
                                contentDescription = "Clear",
                                tint = palette.muted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))
                HopButton(
                    text = "go",
                    primary = true,
                    onClick = { onSubmit(query) },
                    modifier = Modifier.testTag("command_overlay_go")
                )
            }
        }
    }
}

private fun highlightSubstring(text: String, query: String, accentColor: Color): AnnotatedString {
    val cleanQuery = query.trim().removePrefix(":").removePrefix("!")
    if (cleanQuery.length < 2) return AnnotatedString(text)
    val idx = text.indexOf(cleanQuery, ignoreCase = true)
    if (idx < 0) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        addStyle(
            style = SpanStyle(color = accentColor, fontWeight = FontWeight.SemiBold),
            start = idx,
            end = (idx + cleanQuery.length).coerceAtMost(text.length)
        )
    }
}
