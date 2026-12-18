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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.showden.hop.data.prefs.HopSettings
import com.showden.hop.data.prefs.ReaderFont
import com.showden.hop.data.prefs.ReaderThemeMode
import com.showden.hop.data.prefs.ReaderWidthMode
import com.showden.hop.ui.ReaderArticle
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette
import com.showden.hop.ui.theme.LoraSerifFamily
import com.showden.hop.ui.theme.SpaceGroteskFamily

@Composable
fun ReaderModeScreen(
    article: ReaderArticle,
    settings: HopSettings,
    ttsActive: Boolean,
    ttsPaused: Boolean,
    ttsRate: Float,
    onToggleTts: () -> Unit,
    onCycleTtsRate: () -> Unit,
    onSetFont: (ReaderFont) -> Unit,
    onSetFontSize: (Int) -> Unit,
    onSetWidth: (ReaderWidthMode) -> Unit,
    onSetTheme: (ReaderThemeMode) -> Unit,
    onSaveOffline: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    var showControls by remember { mutableStateOf(false) }

    val (bgColor, textColor, mutedColor) = when (settings.readerTheme) {
        ReaderThemeMode.APP -> Triple(palette.background, palette.onBackground, palette.muted)
        ReaderThemeMode.PAPER -> Triple(Color(0xFFF6F1E7), Color(0xFF1E1B18), Color(0xFF6F675C))
        ReaderThemeMode.INK -> Triple(Color(0xFF111113), Color(0xFFF2EFE9), Color(0xFF8C8982))
        ReaderThemeMode.AMOLED -> Triple(Color(0xFF000000), Color(0xFFECE9E2), Color(0xFF807E79))
    }

    val bodyFont = when (settings.readerFont) {
        ReaderFont.SERIF -> LoraSerifFamily
        ReaderFont.SANS -> SpaceGroteskFamily
        ReaderFont.MONO -> JetBrainsMonoFamily
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "reader // ${article.siteName}",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = mutedColor,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onToggleTts,
                modifier = Modifier.size(38.dp)
            ) {
                HopIcon(
                    imageVector = if (ttsActive && !ttsPaused) HopIcons.Pause else HopIcons.Volume,
                    contentDescription = if (ttsActive && !ttsPaused) "Pause speech" else "Read aloud",
                    tint = if (ttsActive) palette.accent else textColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (article.savedOfflineId == null) {
                IconButton(onClick = onSaveOffline, modifier = Modifier.size(38.dp)) {
                    HopIcon(HopIcons.Download, contentDescription = "Save offline", tint = textColor, modifier = Modifier.size(18.dp))
                }
            }
            IconButton(onClick = { showControls = !showControls }, modifier = Modifier.size(38.dp)) {
                HopIcon(
                    HopIcons.Sliders,
                    contentDescription = "Reader typography",
                    tint = if (showControls) palette.accent else textColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(38.dp)) {
                HopIcon(HopIcons.Close, contentDescription = "Exit reader", tint = textColor, modifier = Modifier.size(18.dp))
            }
        }

        HopDivider()

        if (showControls) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("font:", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.muted, modifier = Modifier.width(56.dp))
                    ReaderFont.entries.forEach { rf ->
                        ReaderChip(rf.label.substringBefore(" "), settings.readerFont == rf) { onSetFont(rf) }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("size:", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.muted, modifier = Modifier.width(56.dp))
                    ReaderChip("a-", false) { onSetFontSize(settings.readerFontSizeSp - 2) }
                    Text("${settings.readerFontSizeSp}sp", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = palette.onSurface)
                    ReaderChip("a+", false) { onSetFontSize(settings.readerFontSizeSp + 2) }
                    Spacer(Modifier.weight(1f))
                    ReaderChip("${ttsRate}x", false) { onCycleTtsRate() }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("width:", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.muted, modifier = Modifier.width(56.dp))
                    ReaderWidthMode.entries.forEach { rw ->
                        ReaderChip(rw.label, settings.readerWidth == rw) { onSetWidth(rw) }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("theme:", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.muted, modifier = Modifier.width(56.dp))
                    ReaderThemeMode.entries.forEach { rt ->
                        ReaderChip(rt.id, settings.readerTheme == rt) { onSetTheme(rt) }
                    }
                }
            }
            HopDivider()
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            SelectionContainer {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = settings.readerWidth.maxWidthDp.dp)
                        .padding(horizontal = 22.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = (settings.readerFontSizeSp + 8).sp,
                            lineHeight = (settings.readerFontSizeSp + 14).sp
                        ),
                        color = textColor
                    )
                    if (article.byline.isNotBlank()) {
                        Text(
                            text = article.byline,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = mutedColor
                        )
                    }
                    HopDivider()

                    val paragraphs = remember(article.content) {
                        article.content.split("\n\n").filter { it.isNotBlank() }
                    }
                    paragraphs.forEach { block ->
                        val isHeading = block.startsWith("## ")
                        val isQuote = block.startsWith("> ")
                        val clean = block.removePrefix("## ").removePrefix("> ")
                        Text(
                            text = clean,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = if (block.startsWith("```")) JetBrainsMonoFamily else bodyFont,
                                fontWeight = if (isHeading) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = if (isHeading) (settings.readerFontSizeSp + 3).sp else settings.readerFontSizeSp.sp,
                                lineHeight = (settings.readerFontSizeSp * 1.55f).sp
                            ),
                            color = if (isQuote) mutedColor else textColor,
                            modifier = if (isQuote) {
                                Modifier
                                    .border(1.dp, palette.divider, RoundedCornerShape(palette.cornerRadius))
                                    .padding(12.dp)
                            } else Modifier
                        )
                    }
                    Spacer(Modifier.height(48.dp))
                }
            }
        }
    }
}

@Composable
private fun ReaderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalHopPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(palette.cornerRadius))
            .background(if (selected) palette.accent.copy(alpha = 0.16f) else palette.background)
            .border(1.dp, if (selected) palette.accent else palette.divider, RoundedCornerShape(palette.cornerRadius))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = if (selected) palette.accent else palette.onSurface
        )
    }
}
