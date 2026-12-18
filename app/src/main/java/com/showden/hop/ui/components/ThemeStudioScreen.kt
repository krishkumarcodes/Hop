package com.showden.hop.ui.components

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.hop.data.db.CustomThemeEntity
import com.showden.hop.data.prefs.HopSettings
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.AnimSpeed
import com.showden.hop.ui.theme.AppFontChoice
import com.showden.hop.ui.theme.HopThemeId
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette
import com.showden.hop.ui.theme.UiDensity
import com.showden.hop.ui.theme.parseHexColorOrNull
import java.io.File
import kotlin.math.roundToInt

private val CURATED_ACCENT_SWATCHES = listOf(
    "#E86A50", "#D98A3C", "#D4727E", "#6B9AD4",
    "#88C0D0", "#C68AC9", "#5D9CEC", "#D45B4E", "#D4D4D4"
)

@Composable
fun ThemeStudioScreen(
    settings: HopSettings,
    customThemes: List<CustomThemeEntity>,
    onSelectPresetTheme: (HopThemeId) -> Unit,
    onSetCustomAccent: (String) -> Unit,
    onApplyFullCustomSeed: (seedHex: String, forceLight: Boolean) -> Unit,
    onSaveNamedCustomTheme: (name: String, seedHex: String, forceLight: Boolean) -> Unit,
    onDeleteCustomTheme: (String) -> Unit,
    onSetInt: (String, Int) -> Unit,
    onSetFloat: (String, Float) -> Unit,
    onSetString: (String, String) -> Unit,
    onPickWallpaper: () -> Unit,
    onOpenWallpaperCrop: () -> Unit,
    onClearWallpaper: () -> Unit,
    onExtractWallpaperAccent: () -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)

    var accentHexInput by remember(settings.customAccentHex) { mutableStateOf(settings.customAccentHex) }
    var fullSeedHex by remember(settings.fullCustomThemeSeed) {
        mutableStateOf(settings.fullCustomThemeSeed.ifBlank { "#E86A50" })
    }
    var fullSeedLight by remember(settings.fullCustomThemeLight) { mutableStateOf(settings.fullCustomThemeLight) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var customThemeName by remember { mutableStateOf("") }

    BackHandler { onDismiss() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        HopTopBar(
            title = "theme studio",
            onBackOrClose = onDismiss,
            actions = {
                Text(
                    text = "reset",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.danger,
                    modifier = Modifier
                        .clip(corner)
                        .clickable { showResetConfirm = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Spacer(Modifier.height(2.dp)) }

            // Live Compact Terminal Preview (no legacy rail)
            item {
                val wpBitmap = remember(settings.wallpaperPath) {
                    if (settings.wallpaperPath.isNotBlank() && File(settings.wallpaperPath).exists()) {
                        BitmapFactory.decodeFile(settings.wallpaperPath)?.asImageBitmap()
                    } else null
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(corner)
                        .background(palette.background)
                        .border(1.dp, palette.accent.copy(alpha = 0.7f), corner)
                ) {
                    if (wpBitmap != null) {
                        Image(
                            bitmap = wpBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(palette.background.copy(alpha = settings.wallpaperDim))
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                HopLogoMark(size = 20.dp)
                                Text("hop_", style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.onBackground)
                            }
                            Text(
                                text = settings.uiFontChoice.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(corner)
                                .background(palette.surface.copy(alpha = 0.92f))
                                .border(1.dp, palette.divider, corner)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("> ~/start", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            Box(
                                modifier = Modifier
                                    .size(width = 20.dp, height = 18.dp)
                                    .clip(corner)
                                    .border(1.dp, palette.accent, corner),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("3", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
                            }
                        }
                    }
                }
            }

            // Curated Themes
            item {
                Text("12 terminal palettes", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HopThemeId.entries) { tid ->
                        val active = settings.themeId == tid && settings.fullCustomThemeSeed.isBlank()
                        Column(
                            modifier = Modifier
                                .width(84.dp)
                                .clip(corner)
                                .background(tid.surface)
                                .border(if (active) 2.dp else 1.dp, if (active) tid.defaultAccent else tid.divider, corner)
                                .clickable { onSelectPresetTheme(tid) }
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(12.dp).background(tid.background).border(1.dp, tid.divider))
                                Box(Modifier.size(12.dp).background(tid.defaultAccent))
                            }
                            Text(
                                text = tid.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = tid.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Custom Accent
            item {
                Text("accent override", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        HopChip(
                            label = "preset default",
                            selected = settings.customAccentHex.isBlank(),
                            onClick = { onSetCustomAccent("") }
                        )
                    }
                    items(CURATED_ACCENT_SWATCHES) { hex ->
                        val col = parseHexColorOrNull(hex) ?: palette.accent
                        val selected = settings.customAccentHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(corner)
                                .background(col)
                                .border(if (selected) 2.dp else 1.dp, if (selected) palette.onBackground else palette.divider, corner)
                                .clickable {
                                    accentHexInput = hex
                                    onSetCustomAccent(hex)
                                }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HopTextField(
                        value = accentHexInput,
                        onValueChange = { accentHexInput = it },
                        placeholder = "#E86A50",
                        modifier = Modifier.weight(1f)
                    )
                    HopButton(
                        text = "apply",
                        enabled = parseHexColorOrNull(accentHexInput) != null,
                        onClick = { onSetCustomAccent(accentHexInput.trim()) }
                    )
                }
            }

            // Full Theme Seed Generator
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(corner)
                        .background(palette.surface)
                        .border(1.dp, palette.divider, corner)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("custom theme generator", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
                    HopTextField(
                        value = fullSeedHex,
                        onValueChange = { fullSeedHex = it },
                        placeholder = "#5D9CEC",
                        label = "seed hex color"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("light mode background", style = MaterialTheme.typography.bodySmall, color = palette.onSurface)
                        HopSquareSwitch(checked = fullSeedLight, onCheckedChange = { fullSeedLight = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HopButton(
                            text = "preview seed",
                            enabled = parseHexColorOrNull(fullSeedHex) != null,
                            onClick = { onApplyFullCustomSeed(fullSeedHex.trim(), fullSeedLight) },
                            modifier = Modifier.weight(1f)
                        )
                        HopButton(
                            text = "save theme",
                            primary = true,
                            enabled = parseHexColorOrNull(fullSeedHex) != null,
                            onClick = { showSaveDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (customThemes.isNotEmpty()) {
                        HopDivider()
                        customThemes.forEach { ct ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onApplyFullCustomSeed(ct.seedHex, ct.forceLight) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(16.dp)
                                        .clip(corner)
                                        .background(parseHexColorOrNull(ct.seedHex) ?: palette.accent)
                                )
                                Text(ct.name, style = MaterialTheme.typography.bodySmall, color = palette.onSurface, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDeleteCustomTheme(ct.id) }, modifier = Modifier.size(30.dp)) {
                                    HopIcon(HopIcons.Trash, contentDescription = "Delete", tint = palette.muted, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Typography & Geometry
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("typography & geometry", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppFontChoice.entries.forEach { f ->
                            HopChip(
                                label = f.label,
                                selected = settings.uiFontChoice == f,
                                onClick = { onSetString("ui_font", f.id) }
                            )
                        }
                    }
                    StudioSliderRow(
                        label = "font scale",
                        valueText = "${(settings.uiFontScale * 100).roundToInt()}%",
                        value = settings.uiFontScale,
                        range = 0.85f..1.25f,
                        onValueChange = { onSetFloat("ui_font_scale", it) }
                    )
                    StudioSliderRow(
                        label = "corner radius",
                        valueText = "${settings.cornerRadiusDp}dp",
                        value = settings.cornerRadiusDp.toFloat(),
                        range = 0f..8f,
                        onValueChange = { onSetInt("corner_radius", it.roundToInt()) }
                    )
                    StudioSliderRow(
                        label = "icon stroke weight",
                        valueText = "${((settings.iconStrokeScale * 10).roundToInt() / 10f)}x",
                        value = settings.iconStrokeScale,
                        range = 0.8f..1.4f,
                        onValueChange = { onSetFloat("icon_weight", it) }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UiDensity.entries.forEach { d ->
                            HopChip(
                                label = d.label,
                                selected = settings.uiDensity == d,
                                onClick = { onSetString("ui_density", d.id) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnimSpeed.entries.forEach { s ->
                            HopChip(
                                label = s.label,
                                selected = settings.animSpeed == s,
                                onClick = { onSetString("anim_speed", s.id) }
                            )
                        }
                    }
                }
            }

            // Start Page Wallpaper
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(corner)
                        .background(palette.surface)
                        .border(1.dp, palette.divider, corner)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("start page wallpaper", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HopButton(
                            text = if (settings.wallpaperPath.isBlank()) "pick photo" else "change photo",
                            primary = true,
                            onClick = onPickWallpaper,
                            modifier = Modifier.weight(1f)
                        )
                        if (settings.wallpaperPath.isNotBlank()) {
                            HopButton(
                                text = "crop & blur",
                                onClick = onOpenWallpaperCrop,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (settings.wallpaperPath.isNotBlank()) {
                        StudioSliderRow(
                            label = "wallpaper dim",
                            valueText = "${(settings.wallpaperDim * 100).roundToInt()}%",
                            value = settings.wallpaperDim,
                            range = 0.15f..0.9f,
                            onValueChange = { onSetFloat("wallpaper_dim", it) }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HopButton(text = "match accent", onClick = onExtractWallpaperAccent, modifier = Modifier.weight(1f))
                            HopButton(text = "clear", danger = true, onClick = onClearWallpaper, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showSaveDialog) {
        HopDialog(
            onDismiss = { showSaveDialog = false },
            title = "save custom theme",
            buttons = {
                HopButton(text = "cancel", onClick = { showSaveDialog = false })
                Spacer(Modifier.width(8.dp))
                HopButton(
                    text = "save",
                    primary = true,
                    onClick = {
                        val finalName = customThemeName.trim().ifBlank { "custom ${fullSeedHex.trim()}" }
                        onSaveNamedCustomTheme(finalName, fullSeedHex.trim(), fullSeedLight)
                        customThemeName = ""
                        showSaveDialog = false
                    }
                )
            }
        ) {
            HopTextField(
                value = customThemeName,
                onValueChange = { customThemeName = it },
                placeholder = "e.g. slate ember",
                label = "theme name"
            )
        }
    }

    if (showResetConfirm) {
        HopDialog(
            onDismiss = { showResetConfirm = false },
            title = "reset look to defaults?",
            subtitle = "restores Ink Dark theme, Mono font, 2dp square corners, and default icon weight.",
            buttons = {
                HopButton(text = "cancel", onClick = { showResetConfirm = false })
                Spacer(Modifier.width(8.dp))
                HopButton(
                    text = "reset",
                    primary = true,
                    danger = true,
                    onClick = {
                        showResetConfirm = false
                        onResetDefaults()
                    }
                )
            }
        ) {
            Text(
                text = "saved custom themes stay in your list.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val palette = LocalHopPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = palette.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.divider
            )
        )
    }
}
