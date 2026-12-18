package com.showden.hop.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.hop.data.db.HistoryEntity
import com.showden.hop.data.db.SpeedDialEntity
import com.showden.hop.domain.commands.BuiltInData
import com.showden.hop.ui.BrowserTab
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette
import com.showden.hop.ui.theme.contrastForeground
import com.showden.hop.ui.theme.parseHexColorOrNull
import java.io.File
import java.io.FileOutputStream

private val iconColorSwatches = listOf("", "#E86A50", "#F4F2ED", "#6B9AD4", "#D98A3C", "#D4727E", "#88C0D0", "#1A1917")
private val bgColorSwatches = listOf("", "#18181B", "#222226", "#E86A50", "#151C28", "#2B241F", "#3B4252", "#EFECE4")

@Composable
fun SpeedDialSheet(
    initial: SpeedDialEntity?,
    totalCount: Int,
    httpsFirst: Boolean,
    openTabs: List<BrowserTab>,
    recentHistory: List<HistoryEntity>,
    existingFolders: List<String>,
    onSave: (
        id: Long?,
        title: String,
        url: String,
        folder: String,
        iconType: String,
        iconValue: String,
        iconColorHex: String,
        bgColorHex: String,
        position: Int
    ) -> Unit,
    onDelete: ((Long) -> Unit)?,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    val context = LocalContext.current

    var urlText by remember(initial?.id) { mutableStateOf(initial?.url.orEmpty()) }
    var titleText by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var autoFilledTitle by remember(initial?.id) { mutableStateOf(false) }
    var urlError by remember(initial?.id) { mutableStateOf<String?>(null) }

    var folderText by remember(initial?.id) { mutableStateOf(initial?.folder?.ifBlank { "general" } ?: "general") }
    var iconType by remember(initial?.id) { mutableStateOf(initial?.iconType?.ifBlank { "letter" } ?: "letter") }
    var iconValue by remember(initial?.id) { mutableStateOf(initial?.iconValue.orEmpty()) }
    var iconColorHex by remember(initial?.id) { mutableStateOf(initial?.iconColorHex.orEmpty()) }
    var bgColorHex by remember(initial?.id) { mutableStateOf(initial?.bgColorHex.orEmpty()) }
    var iconSearch by remember { mutableStateOf("") }

    val maxPos = if (initial != null) totalCount.coerceAtLeast(1) else totalCount + 1
    var position1Based by remember(initial?.id, totalCount) {
        mutableIntStateOf(
            if (initial != null) (initial.sortOrder + 1).coerceIn(1, maxPos) else maxPos
        )
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val dir = File(context.filesDir, "dial_icons").apply { mkdirs() }
                val dest = File(dir, "dial_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                iconType = "image"
                iconValue = dest.absolutePath
            }
        }
    }

    val previewValidation = remember(urlText, httpsFirst) { validateSpeedDialUrl(urlText, httpsFirst) }
    val resolvedPreviewUrl = (previewValidation as? SpeedDialUrlValidation.Valid)?.normalizedUrl ?: urlText
    val resolvedHost = (previewValidation as? SpeedDialUrlValidation.Valid)?.host.orEmpty()
    val previewEntity = SpeedDialEntity(
        id = initial?.id ?: 0L,
        title = titleText.ifBlank { resolvedHost.substringBefore(".").ifBlank { "hop" } },
        url = resolvedPreviewUrl,
        sortOrder = position1Based - 1,
        folder = folderText.ifBlank { "general" },
        iconType = iconType,
        iconValue = iconValue,
        iconColorHex = iconColorHex,
        bgColorHex = bgColorHex
    )

    fun applyQuickPick(title: String, url: String) {
        urlText = url
        urlError = null
        val host = FaviconLoader.extractCleanHost(url)
        val cleanTitle = title.trim().ifBlank { host.substringBefore(".") }
        titleText = cleanTitle
        autoFilledTitle = false
    }

    HopSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (initial == null) "new speed dial" else "edit speed dial",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.onBackground
                )
                if (initial != null && onDelete != null) {
                    Text(
                        text = "delete",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.danger,
                        modifier = Modifier
                            .clip(RoundedCornerShape(palette.cornerRadius))
                            .clickable {
                                onDelete(initial.id)
                                onDismiss()
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }

            // Live tile preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(palette.cornerRadius))
                    .background(palette.background)
                    .border(1.dp, palette.divider, RoundedCornerShape(palette.cornerRadius))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SpeedDialGlyph(dial = previewEntity, size = 54.dp)
                    Text(
                        text = previewEntity.title.lowercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("live tile preview", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    Text(
                        text = resolvedHost.ifBlank { "enter url to preview favicon & host" },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "folder: ${folderText.ifBlank { "general" }} · slot #$position1Based",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = palette.muted
                    )
                }
            }

            // Quick picks from open tabs & history
            val quickTabs = remember(openTabs) {
                openTabs.filter { !it.isPrivate && it.url != BuiltInData.START_URL }.take(4)
            }
            val quickHist = remember(recentHistory, quickTabs) {
                val tabUrls = quickTabs.map { it.url }.toSet()
                recentHistory.distinctBy { it.url }.filter { it.url !in tabUrls && it.url.startsWith("http") }.take(5)
            }
            if (quickTabs.isNotEmpty() || quickHist.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("quick picks (open tabs & history)", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickTabs.forEach { t ->
                            HopChip(label = "tab: ${t.title.take(16)}") {
                                applyQuickPick(t.title, t.url)
                            }
                        }
                        quickHist.forEach { h ->
                            val host = FaviconLoader.extractCleanHost(h.url)
                            HopChip(label = host.ifBlank { h.title.take(16) }) {
                                applyQuickPick(h.title, h.url)
                            }
                        }
                    }
                }
            }

            // URL FIRST — auto-fills title and triggers favicon preview
            HopTextField(
                value = urlText,
                onValueChange = { next ->
                    urlText = next
                    urlError = null
                    val check = validateSpeedDialUrl(next, httpsFirst)
                    if (check is SpeedDialUrlValidation.Valid && (titleText.isBlank() || autoFilledTitle)) {
                        val suggested = check.host.substringBefore(".").ifBlank { check.host }
                        titleText = suggested
                        autoFilledTitle = true
                    }
                },
                label = "url",
                placeholder = "https://example.com",
                errorText = urlError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.testTag("speed_dial_url_input")
            )

            // Label
            HopTextField(
                value = titleText,
                onValueChange = {
                    titleText = it
                    autoFilledTitle = false
                },
                label = "label",
                placeholder = "site name",
                modifier = Modifier.testTag("speed_dial_title_input")
            )

            // Icon Type selector: letter (default), favicon, icon, emoji, image
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("icon style", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "letter" to "first letter",
                        "favicon" to "site favicon",
                        "icon" to "icon library",
                        "emoji" to "emoji",
                        "image" to "my image"
                    ).forEach { (id, label) ->
                        HopChip(label = label, selected = iconType == id) {
                            if (id == "image") {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            } else {
                                iconType = id
                                if (id == "icon" && iconValue !in speedDialIconCatalog.map { it.first }) {
                                    iconValue = "globe"
                                } else if (id == "emoji" && iconValue.isBlank()) {
                                    iconValue = "⚡"
                                }
                            }
                        }
                    }
                }

                when (iconType) {
                    "icon" -> {
                        HopTextField(
                            value = iconSearch,
                            onValueChange = { iconSearch = it },
                            placeholder = "search icons (e.g. code, globe, shield)..."
                        )
                        val matching = remember(iconSearch) {
                            if (iconSearch.isBlank()) speedDialIconCatalog
                            else speedDialIconCatalog.filter { it.first.contains(iconSearch.trim(), ignoreCase = true) }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            matching.forEach { (id, vec) ->
                                val active = iconValue == id
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(palette.cornerRadius))
                                        .background(if (active) palette.accent.copy(alpha = 0.18f) else palette.background)
                                        .border(1.dp, if (active) palette.accent else palette.divider, RoundedCornerShape(palette.cornerRadius))
                                        .clickable { iconValue = id },
                                    contentAlignment = Alignment.Center
                                ) {
                                    HopIcon(vec, contentDescription = id, tint = if (active) palette.accent else palette.onSurface, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    "emoji" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            speedDialEmojiCatalog.forEach { em ->
                                val active = iconValue == em
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(palette.cornerRadius))
                                        .background(if (active) palette.accent.copy(alpha = 0.18f) else palette.background)
                                        .border(1.dp, if (active) palette.accent else palette.divider, RoundedCornerShape(palette.cornerRadius))
                                        .clickable { iconValue = em },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(em, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }
                    "letter" -> {
                        HopTextField(
                            value = iconValue,
                            onValueChange = { iconValue = it.take(2) },
                            placeholder = "auto first letter (or custom character)"
                        )
                    }
                    "image" -> {
                        HopButton(text = "choose another image", onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        })
                    }
                }
            }

            // Icon color & background color swatches
            if (iconType != "image" && iconType != "favicon") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("icon color", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                    ColorSwatchStrip(iconColorSwatches, iconColorHex) { iconColorHex = it }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("tile background color", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                ColorSwatchStrip(bgColorSwatches, bgColorHex) { bgColorHex = it }
            }

            // Folder + Position row
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HopTextField(
                    value = folderText,
                    onValueChange = { folderText = it },
                    label = "folder",
                    placeholder = "general"
                )
                val folderChips = remember(existingFolders) {
                    (listOf("general", "dev", "read", "tools") + existingFolders).distinct()
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    folderChips.forEach { f ->
                        HopChip(label = f, selected = folderText.equals(f, ignoreCase = true)) {
                            folderText = f
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("position", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HopChip(label = "-") {
                        if (position1Based > 1) position1Based--
                    }
                    Text(
                        text = "#$position1Based / $maxPos",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = palette.accent
                    )
                    HopChip(label = "+") {
                        if (position1Based < maxPos) position1Based++
                    }
                }
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HopButton(text = "cancel", modifier = Modifier.weight(1f), onClick = onDismiss)
                HopButton(
                    text = "save",
                    primary = true,
                    modifier = Modifier.weight(1f).testTag("speed_dial_save_button"),
                    onClick = {
                        when (val check = validateSpeedDialUrl(urlText, httpsFirst)) {
                            is SpeedDialUrlValidation.Invalid -> {
                                urlError = check.message
                            }
                            is SpeedDialUrlValidation.Valid -> {
                                val finalTitle = titleText.trim().ifBlank { check.host.substringBefore(".").ifBlank { check.host } }
                                onSave(
                                    initial?.id,
                                    finalTitle,
                                    check.normalizedUrl,
                                    folderText.trim().ifBlank { "general" },
                                    iconType,
                                    iconValue.trim(),
                                    iconColorHex,
                                    bgColorHex,
                                    position1Based - 1
                                )
                                onDismiss()
                            }
                        }
                    }
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ColorSwatchStrip(
    swatches: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    val palette = LocalHopPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        swatches.forEach { hex ->
            val selected = selectedHex.equals(hex, ignoreCase = true)
            val parsed = parseHexColorOrNull(hex)
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(palette.cornerRadius))
                    .background(parsed ?: palette.surfaceElevated)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) palette.accent else palette.divider,
                        shape = RoundedCornerShape(palette.cornerRadius)
                    )
                    .clickable { onSelect(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (hex.isBlank()) {
                    Text(
                        text = "auto",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) palette.accent else palette.muted
                    )
                } else if (selected) {
                    Text(
                        text = "✓",
                        style = MaterialTheme.typography.labelSmall,
                        color = (parsed ?: palette.surfaceElevated).contrastForeground()
                    )
                }
            }
        }
    }
}
