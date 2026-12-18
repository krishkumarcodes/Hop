package com.showden.hop.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.hop.BuildConfig
import com.showden.hop.browser.SecurityHardening
import com.showden.hop.data.db.SearchEngineEntity
import com.showden.hop.data.db.SitePermissionEntity
import com.showden.hop.data.prefs.BarPosition
import com.showden.hop.data.prefs.DataSaverImageMode
import com.showden.hop.data.prefs.DnsPreset
import com.showden.hop.data.prefs.GestureAction
import com.showden.hop.data.prefs.HeroStyle
import com.showden.hop.data.prefs.HopSettings
import com.showden.hop.data.prefs.RouteMode
import com.showden.hop.data.prefs.SpeedDialStyle
import com.showden.hop.data.prefs.StartGreetingMode
import com.showden.hop.data.prefs.TabViewMode
import com.showden.hop.data.prefs.TorBridgeMode
import com.showden.hop.privacy.FilterStats
import com.showden.hop.route.RouteState
import com.showden.hop.route.RouteStatus
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.AnimSpeed
import com.showden.hop.ui.theme.AppFontChoice
import com.showden.hop.ui.theme.HopThemeId
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette
import com.showden.hop.ui.theme.UiDensity
import kotlin.math.roundToInt

private enum class SettingsCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    GENERAL("general", "general", "search engine, start page, toolbar & behavior", HopIcons.Terminal),
    LOOK("look", "look & theme", "theme studio, fonts, corner radius & density", HopIcons.Palette),
    GESTURES("gestures", "gestures", "address bar swipes & long-press actions", HopIcons.Sliders),
    PRIVACY("privacy", "privacy & shields", "adblock, cookies, https, biometric & permissions", HopIcons.Shield),
    ROUTE("route", "route", "secure dns (doh) & embedded tor routing", HopIcons.Globe),
    DATA("data", "data & scripts", "backups, bookmarks html & userscripts", HopIcons.Folder),
    ABOUT("about", "about & diagnostics", "version, diagnostics, licenses & commands", HopIcons.Info)
}

@Composable
fun SettingsScreen(
    settings: HopSettings,
    engines: List<SearchEngineEntity>,
    filterStats: FilterStats,
    sitePermissions: List<SitePermissionEntity>,
    routeState: RouteState,
    initialCategory: String? = null,
    onSelectSearchEngine: (String) -> Unit,
    onAddCustomEngine: (name: String, bang: String, template: String) -> Unit,
    onDeleteCustomEngine: (String) -> Unit,
    onSelectTheme: (HopThemeId) -> Unit,
    onSetBoolean: (String, Boolean) -> Unit,
    onSetInt: (String, Int) -> Unit,
    onSetString: (String, String) -> Unit,
    onSetDataSaverImages: (DataSaverImageMode) -> Unit,
    onApplyRoute: (RouteMode, DnsPreset, TorBridgeMode, String) -> Unit,
    onNewTorIdentity: () -> Unit,
    onUpdateFiltersNow: () -> Unit,
    onRevokePermission: (String, String) -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onOpenClearData: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenUserscripts: () -> Unit,
    onExportBookmarksHtml: () -> Unit,
    onImportBookmarksHtml: () -> Unit,
    onExportFullJson: () -> Unit,
    onImportFullJson: () -> Unit,
    onReplayTutorial: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenLicenses: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)

    var activeCategory by remember(initialCategory) {
        mutableStateOf(
            SettingsCategory.entries.firstOrNull { it.id.equals(initialCategory, ignoreCase = true) }
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var showAddEngineDialog by remember { mutableStateOf(false) }
    var gesturePickerTarget by remember { mutableStateOf<Triple<String, String, GestureAction>?>(null) }

    BackHandler {
        if (activeCategory != null && initialCategory == null) {
            activeCategory = null
        } else if (activeCategory != null) {
            onDismiss()
        } else if (searchQuery.isNotBlank()) {
            searchQuery = ""
        } else {
            onDismiss()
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
            title = activeCategory?.let { "settings // ${it.title}" } ?: "hop.conf // settings",
            isBack = activeCategory != null && initialCategory == null,
            onBackOrClose = {
                if (activeCategory != null && initialCategory == null) {
                    activeCategory = null
                } else {
                    onDismiss()
                }
            }
        )

        val currentCat = activeCategory
        if (currentCat == null) {
            val q = searchQuery.trim()
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Spacer(Modifier.height(2.dp)) }
                item {
                    HopTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "search all settings...",
                        prefix = "/",
                        trailing = if (q.isNotEmpty()) {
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

                if (q.isEmpty()) {
                    items(SettingsCategory.entries) { cat ->
                        val statusTag = when (cat) {
                            SettingsCategory.ROUTE -> routeState.mode.label
                            SettingsCategory.LOOK -> settings.themeId.displayName
                            SettingsCategory.PRIVACY -> if (settings.adBlockEnabled) "shields on" else "shields off"
                            else -> null
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(corner)
                                .background(palette.surface)
                                .border(1.dp, palette.divider, corner)
                                .clickable { activeCategory = cat }
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                                .testTag("settings_cat_${cat.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HopIcon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = cat.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.onBackground
                                )
                                Text(
                                    text = cat.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.muted
                                )
                            }
                            if (statusTag != null) {
                                Text(
                                    text = statusTag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = palette.accent
                                )
                            }
                            HopIcon(
                                imageVector = HopIcons.ChevronRight,
                                contentDescription = null,
                                tint = palette.muted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else {
                    val searchHits = buildSearchableSettingEntries(q)
                    if (searchHits.isEmpty()) {
                        item {
                            Text(
                                text = "no settings matched \"$q\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        items(searchHits) { (cat, title, desc) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(corner)
                                    .background(palette.surface)
                                    .border(1.dp, palette.divider, corner)
                                    .clickable { activeCategory = cat }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(title, style = MaterialTheme.typography.bodyMedium, color = palette.onBackground)
                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                }
                                Text(
                                    text = cat.title,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = palette.accent
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Spacer(Modifier.height(2.dp)) }

                when (currentCat) {
                    SettingsCategory.GENERAL -> {
                        item {
                            SettingSubHeader("search")
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("default search engine", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(engines, key = { it.id }) { eng ->
                                        HopChip(
                                            label = "${eng.name} (!${eng.bang})",
                                            selected = eng.id == settings.defaultSearchEngineId,
                                            onClick = { onSelectSearchEngine(eng.id) }
                                        )
                                    }
                                }
                                val customEngines = engines.filter { !it.isBuiltIn }
                                if (customEngines.isNotEmpty()) {
                                    customEngines.forEach { ce ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${ce.name} (!${ce.bang})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.muted
                                            )
                                            Text(
                                                text = "remove",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.danger,
                                                modifier = Modifier.clickable { onDeleteCustomEngine(ce.id) }.padding(4.dp)
                                            )
                                        }
                                    }
                                }
                                HopButton(text = "+ add custom engine", onClick = { showAddEngineDialog = true })
                            }
                        }
                        item {
                            SettingToggleRow(
                                title = "live search suggestions",
                                subtitle = "query the selected engine for autocomplete suggestions as you type.",
                                checked = settings.searchSuggestionsEnabled,
                                onCheckedChange = { onSetBoolean("search_suggestions", it) }
                            )
                        }

                        item { SettingSubHeader("start page & hero") }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("hero animation", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                                Text("subtle canvas backdrop on the start page (pauses automatically in battery saver).", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(HeroStyle.entries) { hero ->
                                        HopChip(
                                            label = hero.label,
                                            selected = settings.heroStyle == hero,
                                            onClick = { onSetString("hero_style", hero.id) }
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("start greeting", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(StartGreetingMode.entries) { mode ->
                                        HopChip(
                                            label = mode.label,
                                            selected = settings.startGreeting == mode,
                                            onClick = { onSetString("start_greeting", mode.id) }
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("speed dial style", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SpeedDialStyle.entries.forEach { st ->
                                        HopChip(
                                            label = st.label,
                                            selected = settings.speedDialStyle == st,
                                            onClick = { onSetString("speed_dial_style", st.id) }
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            SettingToggleRow(
                                title = "show hero block",
                                subtitle = "display the hop_ hero header, clock, and greeting on start page.",
                                checked = settings.startShowWordmark,
                                onCheckedChange = { onSetBoolean("start_wordmark", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "show speed dial",
                                subtitle = "show pinned sites grid or list on the start page.",
                                checked = settings.startShowSpeedDial,
                                onCheckedChange = { onSetBoolean("start_speed_dial", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "show recent tabs",
                                subtitle = "quick strip of currently open non-private pages.",
                                checked = settings.startShowRecentTabs,
                                onCheckedChange = { onSetBoolean("start_recent_tabs", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "show stats.today card",
                                subtitle = "display today's blocked trackers and 7-day chart.",
                                checked = settings.startShowStats,
                                onCheckedChange = { onSetBoolean("start_stats", it) }
                            )
                        }

                        item { SettingSubHeader("navigation & chrome") }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("command bar position", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BarPosition.entries.forEach { pos ->
                                        HopChip(
                                            label = pos.label,
                                            selected = settings.barPosition == pos,
                                            onClick = { onSetString("bar_position", pos.id) }
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("ticker notification position", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BarPosition.entries.forEach { pos ->
                                        HopChip(
                                            label = pos.label,
                                            selected = settings.tickerPosition == pos,
                                            onClick = { onSetString("ticker_position", pos.id) }
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("tab overview style", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TabViewMode.entries.forEach { mode ->
                                        HopChip(
                                            label = mode.label,
                                            selected = settings.tabViewMode == mode,
                                            onClick = { onSetString("tab_view_mode", mode.id) }
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            SettingToggleRow(
                                title = "pull to refresh",
                                subtitle = "pull down from the top of any web page to reload.",
                                checked = settings.pullToRefreshEnabled,
                                onCheckedChange = { onSetBoolean("pull_to_refresh", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "immersive fullscreen",
                                subtitle = "hide Android status and navigation bars while browsing.",
                                checked = settings.immersiveMode,
                                onCheckedChange = { onSetBoolean("immersive_mode", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "haptic feedback",
                                subtitle = "tactile confirmation on Hop list, swipe, and long-press.",
                                checked = settings.hapticsEnabled,
                                onCheckedChange = { onSetBoolean("haptics", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "startup boot line",
                                subtitle = "show brief terminal boot status line on cold start.",
                                checked = settings.bootLineEnabled,
                                onCheckedChange = { onSetBoolean("boot_line", it) }
                            )
                        }
                        item {
                            HopButton(text = "replay gesture tutorial", onClick = onReplayTutorial, modifier = Modifier.fillMaxWidth())
                        }
                    }

                    SettingsCategory.LOOK -> {
                        item {
                            HopButton(
                                text = "open theme studio",
                                primary = true,
                                onClick = onOpenThemeStudio,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            Text("quick theme preset", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(HopThemeId.entries) { tid ->
                                    HopChip(
                                        label = tid.displayName,
                                        selected = settings.themeId == tid && settings.fullCustomThemeSeed.isBlank(),
                                        onClick = { onSelectTheme(tid) }
                                    )
                                }
                            }
                        }
                        item {
                            Text("ui font", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppFontChoice.entries.forEach { f ->
                                    HopChip(
                                        label = f.label,
                                        selected = settings.uiFontChoice == f,
                                        onClick = { onSetString("ui_font", f.id) }
                                    )
                                }
                            }
                        }
                        item {
                            Text("density", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UiDensity.entries.forEach { d ->
                                    HopChip(
                                        label = d.label,
                                        selected = settings.uiDensity == d,
                                        onClick = { onSetString("ui_density", d.id) }
                                    )
                                }
                            }
                        }
                        item {
                            Text("animation speed", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AnimSpeed.entries.forEach { sp ->
                                    HopChip(
                                        label = sp.label,
                                        selected = settings.animSpeed == sp,
                                        onClick = { onSetString("anim_speed", sp.id) }
                                    )
                                }
                            }
                        }
                        item {
                            SettingToggleRow(
                                title = "site theme color tint",
                                subtitle = "subtly match the accent color to a site's meta theme-color when available.",
                                checked = settings.siteThemeColorTint,
                                onCheckedChange = { onSetBoolean("site_theme_color", it) }
                            )
                        }
                    }

                    SettingsCategory.GESTURES -> {
                        item {
                            SettingToggleRow(
                                title = "swipe address bar",
                                subtitle = "swipe left or right on the address pill to trigger the action below.",
                                checked = settings.swipeBarToSwitchTabs,
                                onCheckedChange = { onSetBoolean("swipe_bar_tabs", it) }
                            )
                        }
                        item {
                            GestureSettingRow(
                                title = "horizontal bar swipe",
                                description = "triggered when swiping left or right across the address bar.",
                                current = settings.gestureSwipeBar,
                                onClick = { gesturePickerTarget = Triple("g_swipe_bar", "horizontal bar swipe", settings.gestureSwipeBar) }
                            )
                        }
                        item {
                            GestureSettingRow(
                                title = "swipe up on bar",
                                description = "triggered when flicking up from the bottom bar.",
                                current = settings.gestureSwipeUpBar,
                                onClick = { gesturePickerTarget = Triple("g_swipe_up", "swipe up on bar", settings.gestureSwipeUpBar) }
                            )
                        }
                        item {
                            GestureSettingRow(
                                title = "long-press back",
                                description = "hold the back button to jump directly to your tab trail or another tool.",
                                current = settings.gestureLongPressBack,
                                onClick = { gesturePickerTarget = Triple("g_long_back", "long-press back", settings.gestureLongPressBack) }
                            )
                        }
                        item {
                            GestureSettingRow(
                                title = "long-press address bar",
                                description = "hold the address pill for URL copy/paste/QR options or a direct shortcut.",
                                current = settings.gestureLongPressBar,
                                onClick = { gesturePickerTarget = Triple("g_long_bar", "long-press address bar", settings.gestureLongPressBar) }
                            )
                        }
                    }

                    SettingsCategory.PRIVACY -> {
                        item {
                            val posture = remember(settings, routeState) {
                                SecurityHardening.computeSecurityPosture(settings, routeState)
                            }
                            val scoreColor = when {
                                posture.score >= 85 -> palette.accent
                                posture.score >= 60 -> palette.warning
                                else -> palette.danger
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(corner)
                                    .background(palette.surface)
                                    .border(1.dp, scoreColor.copy(alpha = 0.65f), corner)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "security posture // ${posture.gradeLabel}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                        color = scoreColor
                                    )
                                    Text(
                                        text = "${posture.score}/100",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = scoreColor
                                    )
                                }
                                Text(
                                    text = "${posture.checks.count { it.enabled }} of ${posture.checks.size} Chromium & TLS hardening layers active",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.muted
                                )
                            }
                        }

                        item { SettingSubHeader("shields & filter lists") }
                        item {
                            SettingToggleRow(
                                title = "ad & tracker blocker",
                                subtitle = "blocks known ad/tracker hosts (${filterStats.domainRuleCount} domain rules, ${filterStats.cosmeticRuleCount} cosmetic rules).",
                                checked = settings.adBlockEnabled,
                                onCheckedChange = { onSetBoolean("adblock_enabled", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "weekly filter updates",
                                subtitle = "refresh EasyList & EasyPrivacy rules automatically on unmetered Wi-Fi.",
                                checked = settings.weeklyFilterUpdate,
                                onCheckedChange = { onSetBoolean("weekly_filter_update", it) }
                            )
                        }
                        item {
                            HopButton(text = "update filter lists now", onClick = onUpdateFiltersNow, modifier = Modifier.fillMaxWidth())
                        }

                        item { SettingSubHeader("chromium tls & transport security") }
                        item {
                            SettingToggleRow(
                                title = "block mixed content",
                                subtitle = "never load insecure http:// scripts, images, or frames on https:// pages.",
                                checked = settings.blockMixedContent,
                                onCheckedChange = { onSetBoolean("block_mixed_content", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "https-first upgrades",
                                subtitle = "automatically upgrade http:// navigation to https:// when supported.",
                                checked = settings.httpsFirst,
                                onCheckedChange = { onSetBoolean("https_first", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "strict https-only gate",
                                subtitle = "show an interstitial warning before loading unencrypted http:// sites.",
                                checked = settings.strictHttpsOnly,
                                onCheckedChange = { onSetBoolean("strict_https_only", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "safe browsing checks",
                                subtitle = "warn on known phishing and malware URLs via Android WebView Safe Browsing.",
                                checked = settings.safeBrowsingEnabled,
                                onCheckedChange = { onSetBoolean("safe_browsing", it) }
                            )
                        }

                        item { SettingSubHeader("privacy headers & fingerprint defense") }
                        item {
                            SettingToggleRow(
                                title = "send sec-gpc privacy header",
                                subtitle = "broadcast Global Privacy Control (Sec-GPC: 1) Do-Not-Sell signal.",
                                checked = settings.globalPrivacyControl,
                                onCheckedChange = { onSetBoolean("global_privacy_control", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "strip x-requested-with header",
                                subtitle = "hide Android WebView app package identifier from remote servers.",
                                checked = settings.stripRequestedWith,
                                onCheckedChange = { onSetBoolean("strip_requested_with", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "anti-fingerprint clamp",
                                subtitle = "restrict Battery Status API and clamp hardware concurrency / memory hints.",
                                checked = settings.antiFingerprint,
                                onCheckedChange = { onSetBoolean("anti_fingerprint", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "block webrtc ip leaks",
                                subtitle = "disable RTCPeerConnection to prevent local/VPN IP address leakage.",
                                checked = settings.blockWebRtcLeaks,
                                onCheckedChange = { onSetBoolean("block_webrtc_leaks", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "prompt before external apps",
                                subtitle = "confirm intent:// and custom scheme links before leaving HOP sandbox.",
                                checked = settings.externalAppPrompt,
                                onCheckedChange = { onSetBoolean("external_app_prompt", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "block third-party cookies",
                                subtitle = "prevents cross-site tracking cookies inside WebView.",
                                checked = settings.blockThirdPartyCookies,
                                onCheckedChange = { onSetBoolean("block_3p_cookies", it) }
                            )
                        }

                        item { SettingSubHeader("page engine & permissions") }
                        item {
                            SettingToggleRow(
                                title = "back-forward cache (bfcache)",
                                subtitle = "enable Chromium instant back/forward page navigation when supported.",
                                checked = settings.backForwardCache,
                                onCheckedChange = { onSetBoolean("back_forward_cache", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "passkeys / webauthn",
                                subtitle = "allow hardware security keys and Android Credential Manager passkeys.",
                                checked = settings.webAuthnEnabled,
                                onCheckedChange = { onSetBoolean("web_authn_enabled", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "block media autoplay",
                                subtitle = "require a tap gesture before video or audio can start playing.",
                                checked = settings.blockAutoplay,
                                onCheckedChange = { onSetBoolean("block_autoplay", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "block remote webfonts",
                                subtitle = "skip downloading custom web fonts and save bandwidth on slow connections.",
                                checked = settings.blockWebFonts,
                                onCheckedChange = { onSetBoolean("block_web_fonts", it) }
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "enable javascript",
                                subtitle = "turn off for maximum script isolation (may break interactive web apps).",
                                checked = settings.javaScriptEnabled,
                                onCheckedChange = { onSetBoolean("javascript_enabled", it) }
                            )
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("data saver images", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DataSaverImageMode.entries.forEach { m ->
                                        HopChip(
                                            label = m.label,
                                            selected = settings.dataSaverImageMode == m,
                                            onClick = { onSetDataSaverImages(m) }
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("page text zoom", style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                                    Text("${settings.textZoom}%", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
                                }
                                Slider(
                                    value = settings.textZoom.toFloat(),
                                    onValueChange = { onSetInt("text_zoom", (it / 5f).roundToInt() * 5) },
                                    valueRange = 75f..175f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = palette.accent,
                                        activeTrackColor = palette.accent,
                                        inactiveTrackColor = palette.divider
                                    )
                                )
                            }
                        }

                        item { SettingSubHeader("session security") }
                        item {
                            SettingToggleRow(
                                title = "biometric lock",
                                subtitle = "require device biometric or PIN authentication when opening HOP.",
                                checked = settings.biometricLockEnabled,
                                onCheckedChange = onToggleBiometricLock
                            )
                        }
                        item {
                            SettingToggleRow(
                                title = "clear data on exit",
                                subtitle = "wipe history, cache, and cookies when leaving the app.",
                                checked = settings.clearOnExit,
                                onCheckedChange = { onSetBoolean("clear_on_exit", it) }
                            )
                        }
                        item {
                            HopButton(
                                text = "clear browsing data...",
                                danger = true,
                                onClick = onOpenClearData,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (sitePermissions.isNotEmpty()) {
                            item { SettingSubHeader("saved site permissions") }
                            items(sitePermissions, key = { "${it.origin}_${it.permissionType}" }) { perm ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(corner)
                                        .background(palette.surface)
                                        .border(1.dp, palette.divider, corner)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(perm.origin, style = MaterialTheme.typography.bodySmall, color = palette.onSurface)
                                        Text(
                                            text = "${perm.permissionType.lowercase()} · ${if (perm.granted) "allowed" else "blocked"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (perm.granted) palette.accent else palette.danger
                                        )
                                    }
                                    IconButton(onClick = { onRevokePermission(perm.origin, perm.permissionType) }) {
                                        HopIcon(HopIcons.Trash, contentDescription = "Revoke", tint = palette.muted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    SettingsCategory.ROUTE -> {
                        item {
                            RouteSettingsSection(
                                settings = settings,
                                routeState = routeState,
                                onApplyRoute = onApplyRoute,
                                onNewTorIdentity = onNewTorIdentity
                            )
                        }
                    }

                    SettingsCategory.DATA -> {
                        item {
                            SettingActionRow("userscripts", "manage local javascript userscripts injected into matched sites.", onOpenUserscripts)
                        }
                        item {
                            SettingActionRow("export bookmarks (html)", "save a standard Netscape HTML bookmark file.", onExportBookmarksHtml)
                        }
                        item {
                            SettingActionRow("import bookmarks (html)", "restore bookmarks from a Netscape HTML export.", onImportBookmarksHtml)
                        }
                        item {
                            SettingActionRow("export full backup (json)", "save bookmarks, speed dials, custom search engines, and userscripts.", onExportFullJson)
                        }
                        item {
                            SettingActionRow("import full backup (json)", "restore a previously exported HOP JSON backup.", onImportFullJson)
                        }
                    }

                    SettingsCategory.ABOUT -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(corner)
                                    .background(palette.surface)
                                    .border(1.dp, palette.divider, corner)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HopLogoMark(size = 24.dp)
                                    Text("HOP ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily), color = palette.onBackground)
                                }
                                Text("minimalist, privacy-first terminal browser for Android.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            }
                        }
                        item { SettingActionRow("stats.today", "view blocked trackers, chart, and top blocked domains.", onOpenStats) }
                        item { SettingActionRow("commands & bangs (:help)", "list all colon commands and search bangs.", onOpenHelp) }
                        item { SettingActionRow("diagnostics", "inspect WebView capabilities, logs, and crash traces.", onOpenDiagnostics) }
                        item { SettingActionRow("open source licenses", "view third-party licenses including Tor, OkHttp, CameraX, and ZXing.", onOpenLicenses) }
                    }
                }

                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    if (showAddEngineDialog) {
        var name by remember { mutableStateOf("") }
        var bang by remember { mutableStateOf("") }
        var template by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        HopDialog(
            onDismiss = { showAddEngineDialog = false },
            title = "add custom search engine",
            subtitle = "use %s where the search query should be inserted.",
            buttons = {
                HopButton(text = "cancel", onClick = { showAddEngineDialog = false })
                Spacer(Modifier.width(8.dp))
                HopButton(
                    text = "add",
                    primary = true,
                    onClick = {
                        if (name.isBlank() || bang.isBlank() || !template.contains("%s")) {
                            err = "name, !bang, and a URL containing %s are required."
                        } else {
                            onAddCustomEngine(name.trim(), bang.trim().removePrefix("!"), template.trim())
                            showAddEngineDialog = false
                        }
                    }
                )
            }
        ) {
            HopTextField(value = name, onValueChange = { name = it; err = null }, placeholder = "Kagi", label = "name")
            HopTextField(value = bang, onValueChange = { bang = it; err = null }, placeholder = "k", label = "bang (without !)")
            HopTextField(
                value = template,
                onValueChange = { template = it; err = null },
                placeholder = "https://kagi.com/search?q=%s",
                label = "url template",
                errorText = err
            )
        }
    }

    gesturePickerTarget?.let { (prefKey, title, current) ->
        HopDialog(
            onDismiss = { gesturePickerTarget = null },
            title = title,
            subtitle = "choose what this gesture triggers."
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GestureAction.entries.forEach { action ->
                    val selected = action == current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(corner)
                            .background(if (selected) palette.accent.copy(alpha = 0.14f) else palette.background)
                            .border(1.dp, if (selected) palette.accent else palette.divider, corner)
                            .clickable {
                                onSetString(prefKey, action.id)
                                gesturePickerTarget = null
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(action.label, style = MaterialTheme.typography.bodyMedium, color = if (selected) palette.accent else palette.onSurface)
                        if (selected) {
                            HopIcon(HopIcons.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteSettingsSection(
    settings: HopSettings,
    routeState: RouteState,
    onApplyRoute: (RouteMode, DnsPreset, TorBridgeMode, String) -> Unit,
    onNewTorIdentity: () -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)
    var customBridgeDraft by remember(settings.torCustomBridgeLine) {
        mutableStateOf(settings.torCustomBridgeLine)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Honest status card
        val statusColor = when (routeState.status) {
            RouteStatus.CONNECTED -> palette.accent
            RouteStatus.CONNECTING -> palette.warning
            RouteStatus.FAILED -> palette.danger
            RouteStatus.DIRECT -> palette.muted
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(corner)
                .background(palette.surface)
                .border(1.dp, statusColor.copy(alpha = 0.7f), corner)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "status: ${routeState.status.name.lowercase()}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                    color = statusColor
                )
                Text(
                    text = routeState.mode.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.onBackground
                )
            }
            Text(
                text = routeState.statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurface
            )
            if (routeState.mode == RouteMode.TOR && routeState.status == RouteStatus.CONNECTING) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(palette.divider)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((routeState.bootstrapPct / 100f).coerceIn(0.05f, 1f))
                            .height(4.dp)
                            .background(palette.warning)
                    )
                }
            }
            if (routeState.verifiedSummary.isNotBlank()) {
                Text(
                    text = routeState.verifiedSummary,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.accent
                )
            }
            if (!routeState.lastError.isNullOrBlank()) {
                Text(
                    text = routeState.lastError,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.danger
                )
            }
        }

        // Mode picker
        Text("route mode", style = MaterialTheme.typography.labelMedium, color = palette.muted)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RouteMode.entries.forEach { mode ->
                HopChip(
                    label = mode.label,
                    selected = settings.routeMode == mode,
                    onClick = {
                        onApplyRoute(mode, settings.dnsPreset, settings.torBridgeMode, settings.torCustomBridgeLine)
                    },
                    modifier = Modifier.weight(1f).testTag("route_mode_${mode.id}")
                )
            }
        }

        if (settings.routeMode == RouteMode.SECURE_DNS) {
            Text("doh resolver preset", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DnsPreset.entries.forEach { preset ->
                    HopChip(
                        label = preset.label,
                        selected = settings.dnsPreset == preset,
                        onClick = {
                            onApplyRoute(RouteMode.SECURE_DNS, preset, settings.torBridgeMode, settings.torCustomBridgeLine)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Text(
                text = "routes HOP WebView HTTP/HTTPS connections through an on-device encrypted DNS-over-HTTPS proxy. Your external IP address remains visible to websites.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
        }

        if (settings.routeMode == RouteMode.TOR) {
            HopButton(
                text = "new tor identity (new circuit)",
                enabled = routeState.status == RouteStatus.CONNECTED,
                onClick = onNewTorIdentity,
                modifier = Modifier.fillMaxWidth()
            )

            Text("bridges & censorship bypass", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TorBridgeMode.entries.forEach { bMode ->
                    HopChip(
                        label = when (bMode) {
                            TorBridgeMode.NONE -> "none"
                            TorBridgeMode.SNOWFLAKE -> "snowflake"
                            TorBridgeMode.OBFS4 -> "obfs4"
                        },
                        selected = settings.torBridgeMode == bMode,
                        onClick = {
                            onApplyRoute(RouteMode.TOR, settings.dnsPreset, bMode, customBridgeDraft)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (settings.torBridgeMode == TorBridgeMode.OBFS4) {
                HopTextField(
                    value = customBridgeDraft,
                    onValueChange = { customBridgeDraft = it },
                    placeholder = "obfs4 IP:PORT FINGERPRINT cert=... iat-mode=0",
                    label = "custom obfs4 bridge line",
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4
                )
                HopButton(
                    text = "apply obfs4 bridge",
                    primary = true,
                    onClick = {
                        onApplyRoute(RouteMode.TOR, settings.dnsPreset, TorBridgeMode.OBFS4, customBridgeDraft.trim())
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(
                text = "WebRTC peer connections and media device APIs are blocked inside WebView while Tor is active. Route applies strictly to HOP WebView traffic; external Android apps and intents use your device network.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
        }

        if (settings.routeMode == RouteMode.DIRECT) {
            Text(
                text = "direct connection uses Android's standard network stack. Switch to Secure DNS for encrypted DoH lookup inside WebView, or Tor for circuit-isolated WebView browsing with strict fail-closed proxy enforcement.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
        }
    }
}

@Composable
private fun SettingSubHeader(title: String) {
    val palette = LocalHopPalette.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
        color = palette.accent,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(corner)
            .background(palette.surface)
            .border(1.dp, palette.divider, corner)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = palette.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.muted)
        }
        HopSquareSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(corner)
            .background(palette.surface)
            .border(1.dp, palette.divider, corner)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = palette.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.muted)
        }
        HopIcon(HopIcons.ChevronRight, contentDescription = null, tint = palette.muted, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun GestureSettingRow(
    title: String,
    description: String,
    current: GestureAction,
    onClick: () -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(corner)
            .background(palette.surface)
            .border(1.dp, palette.divider, corner)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = palette.onBackground)
            Text(description, style = MaterialTheme.typography.bodySmall, color = palette.muted)
        }
        Text(
            text = current.label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun buildSearchableSettingEntries(query: String): List<Triple<SettingsCategory, String, String>> {
    val all = listOf(
        Triple(SettingsCategory.GENERAL, "default search engine", "choose DuckDuckGo, Google, Startpage, Kagi, or custom !bangs"),
        Triple(SettingsCategory.GENERAL, "hero animation", "horizon sunset, starfield, rain, mountains, orbit, or off"),
        Triple(SettingsCategory.GENERAL, "speed dial style", "icons, list, or large tiles"),
        Triple(SettingsCategory.GENERAL, "command bar position", "place command bar at bottom or top"),
        Triple(SettingsCategory.GENERAL, "immersive fullscreen", "hide Android system status and navigation bars"),
        Triple(SettingsCategory.LOOK, "theme studio", "accent color, custom full theme seed, wallpaper dim & crop"),
        Triple(SettingsCategory.LOOK, "ui font & scale", "JetBrains Mono, Space Grotesk, or Lora Serif"),
        Triple(SettingsCategory.LOOK, "corner radius & density", "adjust sharpness and spacing"),
        Triple(SettingsCategory.GESTURES, "swipe address bar", "switch tabs or run action when swiping bar"),
        Triple(SettingsCategory.GESTURES, "long-press back / bar", "customize hold shortcuts"),
        Triple(SettingsCategory.PRIVACY, "ad & tracker blocker", "EasyList / EasyPrivacy + cosmetic CSS blocking"),
        Triple(SettingsCategory.PRIVACY, "tls, mixed content & strict https-only", "block mixed content, enforce HTTPS, inspect X.509 certificates"),
        Triple(SettingsCategory.PRIVACY, "gpc, x-requested-with & webrtc guard", "Sec-GPC privacy header, strip app header, anti-fingerprint, WebRTC leak block"),
        Triple(SettingsCategory.PRIVACY, "external intent gate, bfcache & passkeys", "confirm external app launches, Back-Forward cache, WebAuthn"),
        Triple(SettingsCategory.PRIVACY, "https-first & cookies", "block third-party cookies and upgrade to HTTPS"),
        Triple(SettingsCategory.PRIVACY, "biometric lock", "lock HOP with device fingerprint or PIN"),
        Triple(SettingsCategory.PRIVACY, "clear browsing data", "wipe history, cache, cookies, site storage, downloads, form data"),
        Triple(SettingsCategory.ROUTE, "route (direct / secure dns / tor)", "encrypted DoH resolver or embedded Tor onion routing + bridges"),
        Triple(SettingsCategory.DATA, "userscripts", "manage custom JavaScript per site"),
        Triple(SettingsCategory.DATA, "bookmarks & json backup", "export and import bookmarks HTML or full JSON"),
        Triple(SettingsCategory.ABOUT, "diagnostics & crash logs", "inspect WebView capabilities and local logs"),
        Triple(SettingsCategory.ABOUT, "open source licenses", "credits and licenses for libraries used")
    )
    return all.filter { (_, title, desc) ->
        title.contains(query, ignoreCase = true) || desc.contains(query, ignoreCase = true)
    }
}
